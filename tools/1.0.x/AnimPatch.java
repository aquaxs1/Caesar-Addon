import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;

/** Startbildschirm 1.0.3: eigene Emblem-Animation, Sonnenstrahlen, neue Icons, geaenderte Einblend-Bewegung. */
public class AnimPatch {
    static final String PKG = "net/caesar/client/gui/mainmenu/";
    static Path root;

    public static void main(String[] a) throws Exception {
        root = Paths.get(a[0]);
        patch("DuskEmblem", cn -> {
            delegate(cn, "draw", "CaesarEmblem", "draw");
            delegate(cn, "buttonPass", "CaesarEmblem", "buttonPass");
            delegate(cn, "breath", "CaesarEmblem", "breath");
        });
        patch("MenuIcons", cn -> {
            for (String n : new String[] {"person", "globe", "figure", "folder", "scroll"}) delegate(cn, n, "RomanIcons", n);
        });
        patch("DuskScene", cn -> {
            MethodNode m = method(cn, "sun");
            InsnList pre = new InsnList();
            pre.add(new VarInsnNode(Opcodes.ALOAD, 0));
            for (int i = 1; i <= 5; i++) pre.add(new VarInsnNode(Opcodes.FLOAD, i));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PKG + "SunRays", "draw", m.desc, false));
            m.instructions.insert(pre);
            m.maxStack = Math.max(m.maxStack, 6);
            ldc(m, 0.8f, 0.5f);
            System.out.println("  DuskScene.sun: + SunRays");
        });
        patch("DuskMenu", cn -> {
            ldc(method(cn, "item"), 8.0f, -10.0f);
            ldc(method(cn, "render"), 0.05f, 0.08f);
        });
    }

    interface Fix { void apply(ClassNode cn); }

    static void patch(String name, Fix f) throws Exception {
        Path p = root.resolve(PKG + name + ".class");
        ClassNode cn = new ClassNode();
        new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        f.apply(cn);
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
    }

    static MethodNode method(ClassNode cn, String name) {
        for (MethodNode m : cn.methods) if (m.name.equals(name)) return m;
        throw new IllegalStateException(cn.name + "." + name + " fehlt");
    }

    /** Ersetzt den Rumpf einer statischen Methode durch einen Aufruf mit denselben Parametern. */
    static void delegate(ClassNode cn, String name, String owner, String target) {
        MethodNode m = method(cn, name);
        m.instructions.clear();
        m.tryCatchBlocks.clear();
        if (m.localVariables != null) m.localVariables.clear();
        int slot = 0;
        int stack = 0;
        for (Type t : Type.getArgumentTypes(m.desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
            stack += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PKG + owner, target, m.desc, false));
        m.instructions.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
        m.maxStack = Math.max(stack, Type.getReturnType(m.desc).getSize());
        System.out.println("  " + cn.name.substring(PKG.length()) + "." + name + " -> " + owner + "." + target);
    }

    static void ldc(MethodNode m, float from, float to) {
        int n = 0;
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof LdcInsnNode l && Float.valueOf(from).equals(l.cst)) { l.cst = to; n++; }
        }
        if (n != 1) throw new IllegalStateException(m.name + ": " + n + "x " + from);
        System.out.println("  " + m.name + ": " + from + " -> " + to);
    }
}
