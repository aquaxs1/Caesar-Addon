import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

import java.nio.file.*;

/** Startbildschirm: Sand-Partikel aus, Icons unten rechts -> EdgeDock-Seitenleiste. Arbeitet auf dem bereits umbenannten Baum. */
public class MenuPatch {
    static final String PKG = "net/caesar/client/gui/mainmenu/";

    public static void main(String[] a) throws Exception {
        Path root = Paths.get(a[0]);
        patch(root.resolve(PKG + "DuskScene.class"), MenuPatch::noSand);
        patch(root.resolve(PKG + "DuskMenu.class"), MenuPatch::dock);
    }

    interface Fix { void apply(ClassNode cn); }

    static void patch(Path p, Fix f) throws Exception {
        ClassNode cn = new ClassNode();
        new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        f.apply(cn);
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
    }

    static void noSand(ClassNode cn) {
        for (MethodNode m : cn.methods) {
            if (!m.name.equals("sand")) continue;
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            if (m.localVariables != null) m.localVariables.clear();
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            m.maxStack = 0;
            System.out.println("  DuskScene.sand -> leer");
        }
    }

    static void dock(ClassNode cn) {
        for (MethodNode m : cn.methods) {
            if (m.name.equals("icon")) {
                m.access &= ~Opcodes.ACC_PRIVATE; // fuer EdgeDock im selben Paket
                System.out.println("  DuskMenu.icon -> package-private");
            }
            if (!m.name.equals("render")) continue;
            AbstractInsnNode start = null;
            for (AbstractInsnNode n : m.instructions) {
                if (n instanceof LdcInsnNode l && Float.valueOf(0.7f).equals(l.cst)) { start = n.getPrevious(); break; }
            }
            if (start == null || start.getOpcode() != Opcodes.ALOAD) throw new IllegalStateException("Icon-Block nicht gefunden");
            AbstractInsnNode n = start;
            while (n != null && n.getOpcode() != Opcodes.RETURN) {
                AbstractInsnNode next = n.getNext();
                if (!(n instanceof LabelNode)) m.instructions.remove(n);
                n = next;
            }
            if (m.localVariables != null) m.localVariables.removeIf(v -> v.index >= 7);
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PKG + "EdgeDock", "draw", "(L" + PKG + "MenuContext;)V", false));
            m.instructions.insertBefore(n, call);
            System.out.println("  DuskMenu.render: Icons -> EdgeDock.draw");
        }
    }
}
