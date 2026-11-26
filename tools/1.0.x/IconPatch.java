import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;

/** MenuIcons.ankh -> RomanIcons.standard (Standarte statt Ankh in der Seitenleiste). */
public class IconPatch {
    public static void main(String[] a) throws Exception {
        String pkg = "net/caesar/client/gui/mainmenu/";
        Path p = Paths.get(a[0]).resolve(pkg + "MenuIcons.class");
        ClassNode cn = new ClassNode();
        new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        for (MethodNode m : cn.methods) {
            if (!m.name.equals("ankh")) continue;
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            if (m.localVariables != null) m.localVariables.clear();
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.FLOAD, 1));
            m.instructions.add(new VarInsnNode(Opcodes.FLOAD, 2));
            m.instructions.add(new VarInsnNode(Opcodes.FLOAD, 3));
            m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 4));
            m.instructions.add(new VarInsnNode(Opcodes.FLOAD, 5));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, pkg + "RomanIcons", "standard", m.desc, false));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            m.maxStack = 6;
            System.out.println("  MenuIcons.ankh -> RomanIcons.standard " + m.desc);
        }
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
    }
}
