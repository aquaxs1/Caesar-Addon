import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/** Moves/renames client classes per map.txt, then widens access where a move would break package-private access. */
public class Restructure {
    static Map<String, ClassNode> nodes = new TreeMap<>();

    public static void main(String[] a) throws Exception {
        Path in = Path.of(a[0]), out = Path.of(a[1]), mapFile = Path.of(a[2]);
        Map<String, String> top = new LinkedHashMap<>();
        for (String l : Files.readAllLines(mapFile)) { if (l.isBlank()) continue; String[] p = l.trim().split("\\s+"); top.put(p[0], p[1]); }
        List<Path> files;
        try (Stream<Path> s = Files.walk(in.resolve("net"))) { files = s.filter(p -> p.toString().endsWith(".class")).toList(); }
        Map<String, String> map = new HashMap<>();
        for (Path f : files) {
            String name = in.relativize(f).toString().replace('\\', '/');
            name = name.substring(0, name.length() - 6);
            String outer = name.contains("$") ? name.substring(0, name.indexOf('$')) : name;
            if (top.containsKey(outer)) map.put(name, top.get(outer) + name.substring(outer.length()));
        }
        Remapper rm = new SimpleRemapper(map);
        for (Path f : files) {
            ClassReader cr = new ClassReader(Files.readAllBytes(f));
            ClassNode cn = new ClassNode();
            cr.accept(new ClassRemapper(cn, rm), 0);
            if (map.containsKey(cr.getClassName())) { String n = cn.name.substring(cn.name.lastIndexOf('/') + 1); int d = n.indexOf('$'); cn.sourceFile = (d < 0 ? n : n.substring(0, d)) + ".java"; }
            nodes.put(cn.name, cn);
        }
        int widened = widen();
        // delete old files in out that moved, write all
        for (Path f : files) {
            String name = in.relativize(f).toString().replace('\\', '/');
            if (map.containsKey(name.substring(0, name.length() - 6))) Files.deleteIfExists(out.resolve(name));
        }
        for (ClassNode cn : nodes.values()) {
            ClassWriter cw = new ClassWriter(0);
            cn.accept(cw);
            Path p = out.resolve(cn.name + ".class");
            Files.createDirectories(p.getParent());
            Files.write(p, cw.toByteArray());
        }
        System.out.println("moved classes: " + map.size() + ", access widened: " + widened);
        StringBuilder sb = new StringBuilder();
        map.forEach((k, v) -> { if (!k.contains("$")) sb.append(k).append(" -> ").append(v).append('\n'); });
        Files.writeString(out.resolve("../restructure-moves.txt"), sb.toString());
    }

    static String pkg(String n) { int i = n.lastIndexOf('/'); return i < 0 ? "" : n.substring(0, i); }
    static boolean ours(String n) { return nodes.containsKey(n); }
    static int count = 0;

    static void publicClass(String n) {
        ClassNode c = nodes.get(n);
        if (c == null) return;
        if ((c.access & Opcodes.ACC_PUBLIC) == 0) { c.access = (c.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC; count++; }
        for (ClassNode o : nodes.values())
            for (InnerClassNode ic : o.innerClasses)
                if (ic.name.equals(n) && (ic.access & Opcodes.ACC_PUBLIC) == 0) ic.access = (ic.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
    }

    static int pub(int acc) { return (acc & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC; }

    /** find declaring class of field/method walking supers (ours only) */
    static Object[] resolve(String owner, String name, String desc, boolean method) {
        String c = owner;
        Deque<String> todo = new ArrayDeque<>(); todo.add(owner);
        Set<String> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            c = todo.poll();
            if (!seen.add(c)) continue;
            ClassNode cn = nodes.get(c);
            if (cn == null) continue;
            if (method) { for (MethodNode m : cn.methods) if (m.name.equals(name) && m.desc.equals(desc)) return new Object[]{cn, m}; }
            else { for (FieldNode f : cn.fields) if (f.name.equals(name) && f.desc.equals(desc)) return new Object[]{cn, f}; }
            if (cn.superName != null) todo.add(cn.superName);
            todo.addAll(cn.interfaces);
        }
        return null;
    }

    static boolean isSub(String sub, String sup) {
        String c = sub;
        while (c != null) { if (c.equals(sup)) return true; ClassNode n = nodes.get(c); c = n == null ? null : n.superName; }
        return false;
    }

    static void needMember(String from, String owner, String name, String desc, boolean method) {
        if (!ours(owner)) return;
        Object[] r = resolve(owner, name, desc, method);
        if (r == null) return;
        ClassNode d = (ClassNode) r[0];
        int acc = method ? ((MethodNode) r[1]).access : ((FieldNode) r[1]).access;
        if ((acc & Opcodes.ACC_PUBLIC) != 0) return;
        if ((acc & Opcodes.ACC_PRIVATE) != 0) return; // nestmate access, nests move together
        boolean samePkg = pkg(from).equals(pkg(d.name));
        boolean ok = samePkg;
        if (ok) return;
        if (method) ((MethodNode) r[1]).access = pub(acc); else ((FieldNode) r[1]).access = pub(acc);
        count++;
    }

    static void needType(String from, String t) {
        if (t == null) return;
        while (t.startsWith("[")) t = t.substring(1);
        if (t.startsWith("L") && t.endsWith(";")) t = t.substring(1, t.length() - 1);
        if (!ours(t)) return;
        ClassNode c = nodes.get(t);
        if ((c.access & Opcodes.ACC_PUBLIC) != 0 && innerPublic(t)) return;
        if (!pkg(from).equals(pkg(t))) publicClass(t);
    }

    static boolean innerPublic(String t) {
        for (ClassNode o : nodes.values()) for (InnerClassNode ic : o.innerClasses) if (ic.name.equals(t) && (ic.access & Opcodes.ACC_PUBLIC) == 0) return false;
        return true;
    }

    static void needDesc(String from, String desc) {
        for (Type t : descTypes(desc)) if (t.getSort() == Type.OBJECT || t.getSort() == Type.ARRAY) needType(from, t.getDescriptor());
    }

    static List<Type> descTypes(String desc) {
        List<Type> l = new ArrayList<>();
        if (desc.startsWith("(")) { l.addAll(Arrays.asList(Type.getArgumentTypes(desc))); l.add(Type.getReturnType(desc)); }
        else l.add(Type.getType(desc));
        return l;
    }

    static int widen() {
        // 1. overriding of package-private methods across packages
        for (ClassNode c : nodes.values()) {
            for (MethodNode m : c.methods) {
                if ((m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) != 0 || m.name.startsWith("<")) continue;
                for (ClassNode s : nodes.values()) {
                    if (s == c || !isSub(s.name, c.name)) continue;
                    for (MethodNode sm : s.methods)
                        if (sm.name.equals(m.name) && sm.desc.equals(m.desc) && (sm.access & Opcodes.ACC_PRIVATE) == 0 && !pkg(s.name).equals(pkg(c.name))) {
                            m.access = pub(m.access); sm.access = pub(sm.access); count++;
                        }
                }
            }
        }
        // 2. references
        for (ClassNode c : nodes.values()) {
            String f = c.name;
            needType(f, "L" + c.superName + ";");
            for (String i : c.interfaces) needType(f, "L" + i + ";");
            for (FieldNode fn : c.fields) needDesc(f, fn.desc);
            for (MethodNode m : c.methods) {
                needDesc(f, m.desc);
                if (m.instructions == null) continue;
                for (AbstractInsnNode in : m.instructions) {
                    if (in instanceof MethodInsnNode mi) { needType(f, mi.owner.startsWith("[") ? mi.owner : "L" + mi.owner + ";"); needDesc(f, mi.desc); needMember(f, mi.owner, mi.name, mi.desc, true); }
                    else if (in instanceof FieldInsnNode fi) { needType(f, "L" + fi.owner + ";"); needDesc(f, fi.desc); needMember(f, fi.owner, fi.name, fi.desc, false); }
                    else if (in instanceof TypeInsnNode ti) needType(f, ti.desc.startsWith("[") ? ti.desc : "L" + ti.desc + ";");
                    else if (in instanceof LdcInsnNode li && li.cst instanceof Type t) needType(f, t.getDescriptor());
                    else if (in instanceof MultiANewArrayInsnNode ma) needType(f, ma.desc);
                    else if (in instanceof InvokeDynamicInsnNode id) {
                        needDesc(f, id.desc);
                        for (Object o : id.bsmArgs) if (o instanceof Handle h) { needType(f, "L" + h.getOwner() + ";"); needMember(f, h.getOwner(), h.getName(), h.getDesc(), h.getTag() >= Opcodes.H_INVOKEVIRTUAL); }
                    }
                }
                for (TryCatchBlockNode tc : m.tryCatchBlocks) if (tc.type != null) needType(f, "L" + tc.type + ";");
            }
        }
        return count;
    }
}
