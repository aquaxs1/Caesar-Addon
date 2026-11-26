import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Method-level 3-way merge of class files. args: baseDir oursDir theirsDir outDir class... (internal names) */
public class Merge3 {
    static ClassNode read(Path p) throws IOException {
        if (!Files.exists(p)) return null;
        ClassNode cn = new ClassNode(); new ClassReader(Files.readAllBytes(p)).accept(cn, ClassReader.EXPAND_FRAMES); canon(cn); return cn;
    }
    /** rename lambda$x$N to names derived from caller + position, so the three sides line up */
    static void canon(ClassNode cn) {
        Map<String, MethodNode> byName = new HashMap<>();
        for (MethodNode m : cn.methods) if (m.name.startsWith("lambda$")) byName.put(m.name + m.desc, m);
        Map<String, String> ren = new HashMap<>();
        Deque<Object[]> work = new ArrayDeque<>();
        for (MethodNode m : cn.methods) if (!m.name.startsWith("lambda$")) work.add(new Object[]{m, m.name.replace("<init>", "new").replace("<clinit>", "static") + "$" + Integer.toHexString(m.desc.hashCode())});
        while (!work.isEmpty()) {
            Object[] w = work.poll(); MethodNode m = (MethodNode) w[0]; String key = (String) w[1]; int idx = 0;
            for (AbstractInsnNode n : m.instructions) if (n instanceof InvokeDynamicInsnNode d) for (Object arg : d.bsmArgs) if (arg instanceof Handle h && h.getOwner().equals(cn.name) && h.getName().startsWith("lambda$")) {
                String id = h.getName() + h.getDesc(); if (ren.containsKey(id) || !byName.containsKey(id)) continue;
                String nn = "lambda$c$" + key + "$" + (idx++); ren.put(id, nn); work.add(new Object[]{byName.get(id), nn.substring(9)});
            }
        }
        for (MethodNode m : cn.methods) {
            for (AbstractInsnNode n : m.instructions) if (n instanceof InvokeDynamicInsnNode d) for (int i = 0; i < d.bsmArgs.length; i++) if (d.bsmArgs[i] instanceof Handle h && h.getOwner().equals(cn.name) && ren.containsKey(h.getName() + h.getDesc()))
                d.bsmArgs[i] = new Handle(h.getTag(), h.getOwner(), ren.get(h.getName() + h.getDesc()), h.getDesc(), h.isInterface());
        }
        for (MethodNode m : cn.methods) { String nn = ren.get(m.name + m.desc); if (nn != null) m.name = nn; }
    }
    static String text(MethodNode m) {
        Textifier t = new Textifier();
        MethodVisitor tv = new TraceMethodVisitor(t);
        MethodVisitor filter = new MethodVisitor(Opcodes.ASM9, tv) {
            public void visitLineNumber(int l, Label s) {}
            public void visitFrame(int a, int b, Object[] c, int d, Object[] e) {}
            public void visitLocalVariable(String n, String d, String s, Label a, Label b, int i) {}
            public void visitParameter(String n, int a) {}
            public void visitMaxs(int a, int b) {}
            public AnnotationVisitor visitLocalVariableAnnotation(int a, TypePath b, Label[] c, Label[] d, int[] e, String f, boolean g) { return null; }
        };
        m.accept(filter);
        StringWriter sw = new StringWriter(); t.print(new PrintWriter(sw));
        return (m.access & ~Opcodes.ACC_SYNTHETIC) + " " + sw;
    }
    static Map<String, MethodNode> methods(ClassNode c) { Map<String, MethodNode> r = new LinkedHashMap<>(); if (c != null) for (MethodNode m : c.methods) r.put(m.name + m.desc, m); return r; }
    static Map<String, FieldNode> fields(ClassNode c) { Map<String, FieldNode> r = new LinkedHashMap<>(); if (c != null) for (FieldNode f : c.fields) r.put(f.name + ":" + f.desc, f); return r; }
    static String ftext(FieldNode f) { return f.access + " " + f.signature + " " + f.value; }

    /** constant-only difference between base and ours method: returns map or null */
    static Map<Object, Object> constDiff(MethodNode b, MethodNode o) {
        AbstractInsnNode[] bi = real(b), oi = real(o);
        if (bi.length != oi.length) return null;
        Map<Object, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < bi.length; i++) {
            Object cb = cst(bi[i]), co = cst(oi[i]);
            if (cb != null && co != null) { if (!cb.equals(co)) { Object prev = map.put(cb, co); if (prev != null && !prev.equals(co)) return null; } continue; }
            if (!same(bi[i], oi[i])) return null;
        }
        return map;
    }
    static AbstractInsnNode[] real(MethodNode m) { List<AbstractInsnNode> l = new ArrayList<>(); for (AbstractInsnNode n : m.instructions) if (n.getOpcode() >= 0) l.add(n); return l.toArray(new AbstractInsnNode[0]); }
    static Object cst(AbstractInsnNode n) {
        if (n instanceof LdcInsnNode l && (l.cst instanceof String || l.cst instanceof Integer || l.cst instanceof Float)) return l.cst;
        if (n instanceof IntInsnNode i && n.getOpcode() != Opcodes.NEWARRAY) return i.operand;
        int op = n.getOpcode(); if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return op - Opcodes.ICONST_0;
        return null;
    }
    static boolean same(AbstractInsnNode a, AbstractInsnNode b) {
        if (a.getOpcode() != b.getOpcode()) return false;
        if (a instanceof MethodInsnNode x && b instanceof MethodInsnNode y) return x.owner.equals(y.owner) && x.name.equals(y.name) && x.desc.equals(y.desc);
        if (a instanceof FieldInsnNode x && b instanceof FieldInsnNode y) return x.owner.equals(y.owner) && x.name.equals(y.name) && x.desc.equals(y.desc);
        if (a instanceof TypeInsnNode x && b instanceof TypeInsnNode y) return x.desc.equals(y.desc);
        if (a instanceof LdcInsnNode x && b instanceof LdcInsnNode y) return Objects.equals(x.cst, y.cst);
        if (a instanceof VarInsnNode x && b instanceof VarInsnNode y) return x.var == y.var;
        if (a instanceof IincInsnNode x && b instanceof IincInsnNode y) return x.var == y.var && x.incr == y.incr;
        if (a instanceof JumpInsnNode x && b instanceof JumpInsnNode y) return pos(x.label) == pos(y.label);
        if (a instanceof MultiANewArrayInsnNode x && b instanceof MultiANewArrayInsnNode y) return x.desc.equals(y.desc) && x.dims == y.dims;
        if (a instanceof TableSwitchInsnNode x && b instanceof TableSwitchInsnNode y) return x.min == y.min && x.max == y.max;
        if (a instanceof LookupSwitchInsnNode x && b instanceof LookupSwitchInsnNode y) return x.keys.equals(y.keys);
        if (a instanceof InvokeDynamicInsnNode x && b instanceof InvokeDynamicInsnNode y) return x.name.equals(y.name) && x.desc.equals(y.desc) && Arrays.deepToString(x.bsmArgs).equals(Arrays.deepToString(y.bsmArgs));
        return true;
    }
    static int pos(LabelNode l) { int i = 0; for (AbstractInsnNode n = l; n != null; n = n.getPrevious()) if (n.getOpcode() >= 0) i++; return i; }
    static void applyConst(MethodNode m, Map<Object, Object> map) {
        for (AbstractInsnNode n : m.instructions) {
            Object c = cst(n); if (c == null || !map.containsKey(c)) continue;
            Object v = map.get(c);
            AbstractInsnNode rep;
            if (v instanceof String || v instanceof Float) rep = new LdcInsnNode(v);
            else { int x = (Integer) v; rep = (x >= -1 && x <= 5) ? new InsnNode(Opcodes.ICONST_0 + x) : (x >= -128 && x <= 127) ? new IntInsnNode(Opcodes.BIPUSH, x) : (x >= -32768 && x <= 32767) ? new IntInsnNode(Opcodes.SIPUSH, x) : new LdcInsnNode(x); }
            if (c instanceof String != v instanceof String) continue;
            m.instructions.set(n, rep);
        }
    }

    public static void main(String[] a) throws Exception {
        Path base = Paths.get(a[0]), ours = Paths.get(a[1]), theirs = Paths.get(a[2]), out = Paths.get(a[3]);
        int conflicts = 0;
        for (int k = 4; k < a.length; k++) {
            String name = a[k];
            ClassNode b = read(base.resolve(name + ".class")), o = read(ours.resolve(name + ".class")), t = read(theirs.resolve(name + ".class"));
            String outer = name.contains("$") ? name.substring(0, name.indexOf('$')) : name;
            if (System.getProperty("ours", "").contains(outer + ",")) { System.out.println("OURS-WHOLE " + name); write(out, name, o); continue; }
            if (System.getProperty("graft", "").contains(outer + ",") && t != null && b != null) { write(out, name, graft(o, t)); System.out.println("GRAFT " + name); continue; }
            if (System.getProperty("theirs", "").contains(outer + ",")) { System.out.println("THEIRS-WHOLE " + name); continue; }
            ClassNode res; Set<String> prunable = new HashSet<>();
            if (o == null) { System.out.println("SKIP " + name + " (not ours)"); continue; }
            if (t == null) { System.out.println("GONE " + name + (b != null ? " (removed in theirs)" : " (ours-only, keep)")); if (b == null) write(out, name, o); continue; }
            if (b == null) { System.out.println("BOTHNEW " + name + " -> ours"); write(out, name, o); continue; }
            // class-wide string map from constant-only diffs
            Map<String, MethodNode> mb = methods(b), mo = methods(o), mt = methods(t);
            Map<Object, Object> strMap = new LinkedHashMap<>();
            for (String key : mb.keySet()) if (mo.containsKey(key)) { Map<Object, Object> d = constDiff(mb.get(key), mo.get(key)); if (d != null) d.forEach((x, y) -> { if (x instanceof String) strMap.put(x, y); }); }
            res = new ClassNode(); o.accept(res);   // start from ours (class header, attrs)
            if (o.access == b.access) res.access = t.access;
            if (Objects.equals(o.superName, b.superName)) res.superName = t.superName;
            if (o.interfaces.equals(b.interfaces)) res.interfaces = t.interfaces;
            // fields
            Map<String, FieldNode> fb = fields(b), fo = fields(o), ft = fields(t);
            List<FieldNode> nf = new ArrayList<>();
            Set<String> fkeys = new LinkedHashSet<>(); fkeys.addAll(fo.keySet()); fkeys.addAll(ft.keySet());
            for (String key : fkeys) {
                FieldNode x = fb.get(key), y = fo.get(key), z = ft.get(key);
                if (y != null && z != null) nf.add(x != null && ftext(x).equals(ftext(y)) ? z : y);
                else if (y != null) { if (x == null) nf.add(y); else System.out.println("  field dropped by theirs, ours keeps: " + key + (ftext(x).equals(ftext(y)) ? " (unchanged -> drop)" : " CHANGED")); if (x != null && !ftext(x).equals(ftext(y))) nf.add(y); }
                else if (z != null) { if (x == null) nf.add(z); /* removed by ours: drop */ }
            }
            res.fields = nf;
            List<MethodNode> nm = new ArrayList<>();
            Set<String> keys = new LinkedHashSet<>(); keys.addAll(mo.keySet()); keys.addAll(mt.keySet());
            StringBuilder log = new StringBuilder();
            for (String key : keys) {
                MethodNode x = mb.get(key), y = mo.get(key), z = mt.get(key);
                if (y != null && z != null) {
                    if (x == null) { log.append("  CONFLICT(both added) ").append(key).append('\n'); conflicts++; nm.add(y); continue; }
                    String tx = text(x), ty = text(y), tz = text(z);
                    if (ty.equals(tx)) nm.add(z);
                    else if (tz.equals(tx) || tz.equals(ty)) nm.add(y);
                    else {
                        Map<Object, Object> d = constDiff(x, y);
                        if (d != null) { MethodNode c = new MethodNode(Opcodes.ASM9, z.access, z.name, z.desc, z.signature, z.exceptions.toArray(new String[0])); z.accept(c); applyConst(c, d); c.access = y.access; nm.add(c); log.append("  merged(const) ").append(key).append(' ').append(d).append(d.isEmpty() && x.access == y.access ? " NONCONST-DIFF?" : "").append('\n'); }
                        else { log.append("  CONFLICT ").append(key).append('\n'); conflicts++; nm.add(y); }
                    }
                } else if (y != null) {
                    if (x == null) nm.add(y);
                    else if (text(x).equals(text(y))) { log.append("  theirs-removed(prunable) ").append(key).append('\n'); nm.add(y); prunable.add(key); }
                    else { log.append("  KEEP-OURS(theirs removed, ours changed) ").append(key).append('\n'); nm.add(y); if ((y.access & Opcodes.ACC_PUBLIC) == 0) prunable.add(key); }
                } else {
                    if (x == null) { MethodNode c = new MethodNode(Opcodes.ASM9, z.access, z.name, z.desc, z.signature, z.exceptions.toArray(new String[0])); z.accept(c); String before = text(c); applyConst(c, strMap); nm.add(c); if ((z.access & Opcodes.ACC_PRIVATE) != 0) prunable.add(key); log.append("  add(theirs) ").append(key).append(before.equals(text(c)) ? "" : " +strMap " + strMap).append('\n'); }
                    else log.append("  drop(ours removed) ").append(key).append('\n');
                }
            }
            for (MethodNode m : nm) if (m.name.startsWith("lambda$")) prunable.add(m.name + m.desc);
            boolean changed = true;
            while (changed) {
                changed = false; Set<String> refd = new HashSet<>();
                for (MethodNode m : nm) for (AbstractInsnNode n : m.instructions) {
                    if (n instanceof MethodInsnNode mi && mi.owner.equals(name)) refd.add(mi.name + mi.desc);
                    if (n instanceof InvokeDynamicInsnNode d) for (Object arg : d.bsmArgs) if (arg instanceof Handle h) refd.add(h.getName() + h.getDesc());
                }
                for (Iterator<MethodNode> it = nm.iterator(); it.hasNext(); ) { MethodNode m = it.next(); String k2 = m.name + m.desc; if (prunable.contains(k2) && !refd.contains(k2)) { it.remove(); changed = true; log.append("  pruned ").append(k2).append('\n'); } }
            }
            // fields referenced but missing -> bring back
            Set<String> have = new HashSet<>(); for (FieldNode f : nf) have.add(f.name + ":" + f.desc);
            for (MethodNode m : nm) for (AbstractInsnNode n : m.instructions) if (n instanceof FieldInsnNode fi && fi.owner.equals(name) && have.add(fi.name + ":" + fi.desc)) {
                FieldNode f = fo.containsKey(fi.name + ":" + fi.desc) ? fo.get(fi.name + ":" + fi.desc) : ft.get(fi.name + ":" + fi.desc);
                if (f != null) { nf.add(f); log.append("  field restored ").append(fi.name).append('\n'); } else log.append("  FIELD MISSING ").append(fi.name).append('\n');
            }
            res.methods = nm;
            // inner classes / nest members union
            Set<String> inn = new HashSet<>(); for (InnerClassNode ic : res.innerClasses) inn.add(ic.name);
            for (InnerClassNode ic : t.innerClasses) if (inn.add(ic.name)) res.innerClasses.add(ic);
            if (t.nestMembers != null) { if (res.nestMembers == null) res.nestMembers = new ArrayList<>(); for (String s : t.nestMembers) if (!res.nestMembers.contains(s)) res.nestMembers.add(s); }
            System.out.println("MERGE " + name); System.out.print(log);
            write(out, name, res);
        }
        System.out.println("conflicts: " + conflicts);
    }
    /** ours whole + members only theirs has; <clinit> = theirs then ours */
    static ClassNode graft(ClassNode o, ClassNode t) {
        ClassNode r = new ClassNode(); o.accept(r);
        Map<String, MethodNode> mo = methods(r); Map<String, FieldNode> fo = fields(r);
        for (FieldNode f : t.fields) if (!fo.containsKey(f.name + ":" + f.desc)) { r.fields.add(f); System.out.println("  graft field " + f.name); }
        for (MethodNode m : t.methods) {
            String k = m.name + m.desc;
            if (k.equals("<clinit>()V") && mo.containsKey(k)) {
                MethodNode oc = mo.get(k);
                MethodNode c = new MethodNode(Opcodes.ASM9, oc.access, oc.name, oc.desc, null, null);
                MethodVisitor first = new MethodVisitor(Opcodes.ASM9, c) {
                    public void visitInsn(int op) { if (op != Opcodes.RETURN) super.visitInsn(op); }
                    public void visitLocalVariable(String n, String d, String s, Label a, Label b, int i) {}
                    public void visitMaxs(int a, int b) {} public void visitEnd() {}
                };
                m.accept(first);
                MethodVisitor second = new MethodVisitor(Opcodes.ASM9, c) {
                    public void visitLocalVariable(String n, String d, String s, Label a, Label b, int i) {}
                };
                oc.accept(second);
                r.methods.remove(oc); r.methods.add(c); System.out.println("  graft clinit");
            } else if (!mo.containsKey(k)) { r.methods.add(m); System.out.println("  graft method " + k); }
        }
        for (InnerClassNode ic : t.innerClasses) if (r.innerClasses.stream().noneMatch(x -> x.name.equals(ic.name))) r.innerClasses.add(ic);
        if (t.nestMembers != null) { if (r.nestMembers == null) r.nestMembers = new ArrayList<>(); for (String s2 : t.nestMembers) if (!r.nestMembers.contains(s2)) r.nestMembers.add(s2); }
        return r;
    }
    static void write(Path out, String name, ClassNode c) throws IOException {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS); c.accept(w);
        Path p = out.resolve(name + ".class"); Files.createDirectories(p.getParent()); Files.write(p, w.toByteArray());
    }
}
