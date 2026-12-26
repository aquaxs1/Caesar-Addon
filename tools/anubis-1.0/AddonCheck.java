import java.lang.reflect.Member;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;

/**
 * Checks an addon against the Anubis jar it runs on, without starting the game: do all classes, fields and methods it
 * uses exist, may it use them, and do its mixins find what they look for? A mistake here either stops Anubis at its start
 * or switches a part of the addon off without a word.
 *
 * Usage: AddonCheck (addon jar) (Anubis jar) (intermediary client jar). Ends with 1 when something is wrong.
 */
public final class AddonCheck {
    private static final int READ = ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG;
    private static final String CLIENT = "net/anubis/client", CAESAR = "net/caesar/", GAME = "net/minecraft/";

    /** Classes as they are in the jars, before the addon's plugin changes them. */
    private final Map<String, byte[]> original = new HashMap<>();
    private final Map<String, byte[]> own = new HashMap<>();
    /** Classes as they are in the game, after the plugin. */
    private final Map<String, ClassNode> world = new HashMap<>();
    private final Map<String, ClassNode> mixins = new HashMap<>();
    private final TreeMap<String, TreeSet<String>> problems = new TreeMap<>();
    private int references, targets, optional;

    public static void main(String[] args) throws Exception {
        AddonCheck c = new AddonCheck();
        read(args[2], c.original);
        read(args[1], c.original);
        read(args[0], c.own);
        c.prepare(args[0]);
        c.checkMixins();
        c.checkReferences();
        c.problems.forEach((what, where) -> System.out.println("  " + what + "\n      in " + String.join(", ", where.stream().limit(6).toList())
            + (where.size() > 6 ? " and " + (where.size() - 6) + " more" : "")));
        System.out.println(Path.of(args[0]).getFileName() + ": " + c.references + " references and " + c.targets + " mixin targets checked, "
            + c.problems.size() + " problems (" + c.optional + " optional hooks have no target here)");
        System.exit(c.problems.isEmpty() ? 0 : 1);
    }

    private static void read(String jar, Map<String, byte[]> to) throws Exception {
        try (ZipFile zip = new ZipFile(jar)) {
            for (ZipEntry e : Collections.list(zip.entries())) {
                if (e.getName().endsWith(".class")) {
                    to.put(e.getName().substring(0, e.getName().length() - 6), zip.getInputStream(e).readAllBytes());
                }
            }
        }
    }

    private static ClassNode node(byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, READ);
        return n;
    }

    private ClassNode find(String name) {
        return this.world.computeIfAbsent(name, k -> this.own.containsKey(k) ? node(this.own.get(k)) : this.original.containsKey(k) ? node(this.original.get(k)) : null);
    }

    private void problem(String what, String where) {
        this.problems.computeIfAbsent(what, k -> new TreeSet<>()).add(where);
    }

    /** Lets the addon's own plugin change the client's classes, just as Mixin does in the game. */
    private void prepare(String addon) throws Exception {
        String pluginName = this.own.keySet().stream().filter(n -> n.endsWith("/swap/SwapPlugin")).findFirst().orElseThrow().replace('/', '.');
        try (URLClassLoader loader = new URLClassLoader(new URL[]{Path.of(addon).toUri().toURL()}, AddonCheck.class.getClassLoader())) {
            IMixinConfigPlugin plugin = (IMixinConfigPlugin) loader.loadClass(pluginName).getConstructor().newInstance();
            for (byte[] bytes : this.own.values()) {
                ClassNode c = node(bytes);
                if (mixinOf(c) != null) {
                    this.mixins.put(c.name, c);
                }
            }
            for (boolean before : new boolean[]{true, false}) {
                for (ClassNode mixin : this.mixins.values()) {
                    for (String target : targetsOf(mixin)) {
                        String name = target.replace('/', '.'), by = mixin.name.replace('/', '.');
                        if (find(target) == null) {
                            continue;
                        }
                        if (before) {
                            plugin.preApply(name, find(target), by, null);
                        } else {
                            plugin.postApply(name, find(target), by, null);
                        }
                    }
                }
            }
        }
    }

    // ---- mixins ----

    private static AnnotationNode mixinOf(ClassNode c) {
        return annotations(c.visibleAnnotations, c.invisibleAnnotations).stream().filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElse(null);
    }

    private static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
        List<AnnotationNode> all = new ArrayList<>();
        if (a != null) {
            all.addAll(a);
        }
        if (b != null) {
            all.addAll(b);
        }
        return all;
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i < a.values.size(); i += 2) {
            if (a.values.get(i).equals(key)) {
                return a.values.get(i + 1);
            }
        }
        return null;
    }

    private static List<String> targetsOf(ClassNode mixin) {
        List<String> names = new ArrayList<>();
        AnnotationNode a = mixinOf(mixin);
        if (value(a, "value") instanceof List<?> types) {
            types.forEach(t -> names.add(((Type) t).getInternalName()));
        }
        if (value(a, "targets") instanceof List<?> texts) {
            texts.forEach(t -> names.add(((String) t).replace('.', '/')));
        }
        return names;
    }

    private void checkMixins() {
        for (ClassNode mixin : this.mixins.values()) {
            boolean pseudo = annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations).stream().anyMatch(a -> a.desc.endsWith("/Pseudo;"));
            for (String name : targetsOf(mixin)) {
                this.targets++;
                ClassNode target = find(name);
                if (target == null) {
                    if (pseudo) {
                        this.optional++;
                    } else if (!name.startsWith("net/fabricmc/")) {
                        problem("missing mixin target " + name, mixin.name);
                    }
                    continue;
                }
                // Mixin looks for shadowed members before the plugin swaps the class, so they must be in both
                ClassNode before = this.original.containsKey(name) ? node(this.original.get(name)) : target;
                for (FieldNode f : mixin.fields) {
                    if (shadow(annotations(f.visibleAnnotations, f.invisibleAnnotations)) && !(has(before, f) && has(target, f))) {
                        problem("missing shadow field " + f.name + " in " + name, mixin.name);
                    }
                }
                for (MethodNode m : mixin.methods) {
                    List<AnnotationNode> all = annotations(m.visibleAnnotations, m.invisibleAnnotations);
                    if (shadow(all) && !(has(before, m) && has(target, m))) {
                        problem("missing shadow method " + m.name + m.desc + " in " + name, mixin.name);
                    }
                    for (AnnotationNode a : all) {
                        if (value(a, "method") instanceof List<?> selectors) {
                            boolean soft = Integer.valueOf(0).equals(value(a, "require")), hit = false;
                            for (Object s : selectors) {
                                hit |= hook(mixin, m, a, target, (String) s);
                            }
                            if (!hit && soft) {
                                this.optional++;
                            } else if (!hit) {
                                problem("hook without target " + m.name + " -> " + name + " " + selectors, mixin.name);
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean shadow(List<AnnotationNode> all) {
        return all.stream().anyMatch(a -> a.desc.endsWith("/Shadow;"));
    }

    private static boolean has(ClassNode c, FieldNode f) {
        return c.fields.stream().anyMatch(x -> x.name.equals(f.name) && x.desc.equals(f.desc));
    }

    private static boolean has(ClassNode c, MethodNode m) {
        return c.methods.stream().anyMatch(x -> x.name.equals(m.name) && x.desc.equals(m.desc));
    }

    /** True when the handler m finds its place in the target; reports a handler that Mixin would refuse. */
    private boolean hook(ClassNode mixin, MethodNode m, AnnotationNode a, ClassNode target, String selector) {
        int open = selector.indexOf('(');
        String name = open < 0 ? selector : selector.substring(0, open), desc = open < 0 ? null : selector.substring(open);
        boolean every = name.equals("*"), hit = false;
        for (MethodNode t : target.methods) {
            if (!every && !t.name.equals(name) || desc != null && !t.desc.equals(desc)) {
                continue;
            }
            if (callSite(a, t)) {
                hit = true;
                if ((m.access & Opcodes.ACC_STATIC) == 0 && (t.access & Opcodes.ACC_STATIC) != 0) {
                    problem("handler " + m.name + " must be static, as " + target.name + "." + t.name + " is", mixin.name);
                }
                if (a.desc.endsWith("/Inject;") && !fits(m, t)) {
                    problem("handler " + m.name + m.desc + " does not fit " + t.name + t.desc, mixin.name);
                }
            }
            if (!every && desc == null) {
                break; // without a descriptor Mixin takes the first method of that name only
            }
        }
        return hit;
    }

    /** The call or field the hook asks for (@At target) is in the method; hooks at the start or end always fit. */
    private static boolean callSite(AnnotationNode a, MethodNode t) {
        Object at = value(a, "at");
        List<?> places = at instanceof List<?> l ? l : at == null ? List.of() : List.of(at);
        for (Object p : places) {
            String kind = (String) value((AnnotationNode) p, "value"), wanted = (String) value((AnnotationNode) p, "target");
            if (wanted == null || !kind.equals("INVOKE") && !kind.equals("FIELD")) {
                return true;
            }
            for (AbstractInsnNode i : t.instructions) {
                String is = i instanceof MethodInsnNode c ? "L" + c.owner + ";" + c.name + c.desc : i instanceof FieldInsnNode f ? "L" + f.owner + ";" + f.name + ":" + f.desc : "";
                if (is.startsWith(wanted)) {
                    return true;
                }
            }
        }
        return places.isEmpty();
    }

    /** An @Inject handler takes all parameters of its target or none, then the callback. */
    private static boolean fits(MethodNode handler, MethodNode target) {
        Type[] has = Type.getArgumentTypes(handler.desc), wants = Type.getArgumentTypes(target.desc);
        int n = 0;
        while (n < has.length && !has[n].getDescriptor().contains("CallbackInfo")) {
            n++;
        }
        if (n != 0 && n != wants.length) {
            return false;
        }
        boolean coerced = handler.visibleParameterAnnotations != null || handler.invisibleParameterAnnotations != null;
        for (int i = 0; i < n; i++) {
            if (!has[i].equals(wants[i]) && !coerced) {
                return false;
            }
        }
        return true;
    }

    // ---- references ----

    private void checkReferences() {
        for (String name : this.own.keySet()) {
            ClassNode c = find(name);
            List<String> from = this.mixins.containsKey(name) ? targetsOf(c).stream().filter(t -> find(t) != null).toList() : List.of(name);
            for (MethodNode m : c.methods) {
                for (AbstractInsnNode i : m.instructions) {
                    String where = c.name + "." + m.name;
                    if (i instanceof MethodInsnNode x) {
                        reference(x.owner, x.name, x.desc, false, from, where);
                    } else if (i instanceof FieldInsnNode x) {
                        reference(x.owner, x.name, x.desc, true, from, where);
                    } else if (i instanceof TypeInsnNode x) {
                        reference(x.desc, null, null, false, from, where);
                    } else if (i instanceof LdcInsnNode x && x.cst instanceof Type t && t.getSort() == Type.OBJECT) {
                        reference(t.getInternalName(), null, null, false, from, where);
                    } else if (i instanceof InvokeDynamicInsnNode x) {
                        for (Object o : x.bsmArgs) {
                            if (o instanceof Handle h) {
                                reference(h.getOwner(), h.getName(), h.getDesc(), h.getTag() <= Opcodes.H_PUTSTATIC, from, where);
                            }
                        }
                    }
                }
            }
        }
    }

    private void reference(String type, String name, String desc, boolean field, List<String> from, String where) {
        String owner = type.startsWith("[") ? Type.getType(type).getElementType().getInternalName() : type;
        boolean client = owner.startsWith(CLIENT) || owner.startsWith(CAESAR);
        if (!client && !owner.startsWith(GAME)) {
            return;
        }
        this.references++;
        ClassNode c = find(owner);
        if (c == null) {
            problem("missing class " + owner, where);
            return;
        }
        Object[] member = name == null ? null : member(owner, name, desc, field);
        if (name != null && member == null && !outside(owner, name, field)) {
            problem("missing " + (field ? "field " : "method ") + owner + "." + name + desc, where);
        }
        // Minecraft's own members are opened by access wideners, which are not read here; a mixin's own members move with it
        if (!client || this.mixins.containsKey(owner)) {
            return;
        }
        for (String f : from) {
            if (!allowed(f, owner, c.access & ~Opcodes.ACC_SUPER)) {
                problem("no access to class " + owner, where);
            }
            if (member != null && !((String) member[0]).startsWith(GAME) && !allowed(f, (String) member[0], (Integer) member[1])) {
                problem("no access to " + owner + "." + name + desc, where);
            }
        }
    }

    /** Declaring class and access of a member, searched upwards. */
    private Object[] member(String owner, String name, String desc, boolean field) {
        ClassNode c = find(owner);
        if (c == null) {
            return null;
        }
        if (field) {
            for (FieldNode f : c.fields) {
                if (f.name.equals(name) && f.desc.equals(desc)) {
                    return new Object[]{c.name, f.access};
                }
            }
        } else {
            for (MethodNode m : c.methods) {
                if (m.name.equals(name) && m.desc.equals(desc)) {
                    return new Object[]{c.name, m.access};
                }
            }
        }
        for (String up : parents(c)) {
            Object[] found = member(up, name, desc, field);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static List<String> parents(ClassNode c) {
        List<String> up = new ArrayList<>(c.interfaces);
        if (c.superName != null) {
            up.add(c.superName);
        }
        return up;
    }

    /** A parent outside the jars has the member: Java's own classes are asked for its name, a library can have anything. */
    private boolean outside(String owner, String name, boolean field) {
        ClassNode c = find(owner);
        if (c != null) {
            return !"<init>".equals(name) && parents(c).stream().anyMatch(up -> outside(up, name, field));
        }
        if (!owner.startsWith("java/")) {
            return true;
        }
        try {
            for (Class<?> k = Class.forName(owner.replace('/', '.')); k != null; k = k.getSuperclass()) {
                for (Member m : field ? k.getDeclaredFields() : k.getDeclaredMethods()) {
                    if (m.getName().equals(name)) {
                        return true;
                    }
                }
                for (Class<?> up : k.getInterfaces()) {
                    if (outside(up.getName().replace('.', '/'), name, field)) {
                        return true;
                    }
                }
            }
            return false;
        } catch (ClassNotFoundException e) {
            return true;
        }
    }

    private boolean allowed(String from, String owner, int access) {
        if ((access & Opcodes.ACC_PUBLIC) != 0 || outer(from).equals(outer(owner))) {
            return true;
        }
        if ((access & Opcodes.ACC_PRIVATE) != 0) {
            return false;
        }
        if (from.substring(0, from.lastIndexOf('/')).equals(owner.substring(0, owner.lastIndexOf('/')))) {
            return true;
        }
        if ((access & Opcodes.ACC_PROTECTED) != 0) {
            for (ClassNode c = find(from); c != null; c = c.superName == null ? null : find(c.superName)) {
                if (c.name.equals(owner)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String outer(String name) {
        int i = name.indexOf('$');
        return i < 0 ? name : name.substring(0, i);
    }
}
