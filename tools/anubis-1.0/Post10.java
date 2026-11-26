import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;

/** Caesar standalone: the Anubis signed-build check does not apply to this fork (own mod id, unsigned). */
public class Post10 {
    public static void main(String[] a) throws Exception {
        Path p = Paths.get(a[0], "net/caesar/client/security/OfficialBuild.class");
        ClassNode cn = new ClassNode(); new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        String res = "net/caesar/client/security/OfficialBuild$Result", st = "net/caesar/client/security/OfficialBuild$State";
        for (MethodNode m : cn.methods) if (m.name.equals("check") && m.desc.equals("()L" + res + ";")) {
            m.instructions.clear(); m.tryCatchBlocks.clear(); if (m.localVariables != null) m.localVariables.clear();
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, res));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, st, "NOT_CHECKED", "L" + st + ";"));
            m.instructions.add(new LdcInsnNode("Caesar Client is a separate build of Anubis (GPL-3.0); the Anubis release signature does not apply"));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, res, "<init>", "(L" + st + ";Ljava/lang/String;)V", false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            System.out.println("OfficialBuild.check -> NOT_CHECKED");
        }
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cn.accept(w); Files.write(p, w.toByteArray());
    }
}
