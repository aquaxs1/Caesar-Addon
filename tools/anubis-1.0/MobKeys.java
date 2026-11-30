import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Re-wires Android key state into the mobile client: records key callbacks and polls through CaesarKeys. */
public class MobKeys {
    static int changes;
    public static void main(String[] a) throws Exception {
        Path root = Path.of(a[0]);
        patch(root.resolve("net/caesar/client/imgui/ImGuiManager$1.class"), MobKeys::record);
        patch(root.resolve("net/caesar/client/input/CaesarKeyPolling.class"), MobKeys::polling);
        for (String c : new String[]{"net/caesar/client/gui/ClickGuiRenderer.class", "net/caesar/addon/advanced/modules/ShulkerPreviewModule.class"}) {
            patch(root.resolve(c), MobKeys::getKey);
        }
        System.out.println("changes: " + changes);
    }
    interface Fix { void apply(ClassNode cn); }
    static void patch(Path p, Fix f) throws Exception {
        ClassNode cn = new ClassNode();
        new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        f.apply(cn);
        ClassWriter cw = new ClassWriter(p.toString().endsWith("CaesarKeyPolling.class") ? ClassWriter.COMPUTE_FRAMES : ClassWriter.COMPUTE_MAXS);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
    }
    static void record(ClassNode cn) {
        for (MethodNode m : cn.methods) {
            if (m.name.equals("keyCallback") && m.desc.equals("(JIIII)V")) {
                InsnList in = new InsnList();
                in.add(new VarInsnNode(Opcodes.LLOAD, 1));
                in.add(new VarInsnNode(Opcodes.ILOAD, 3));
                in.add(new VarInsnNode(Opcodes.ILOAD, 5));
                in.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "imgui/glfw/CaesarKeys", "record", "(JII)V", false));
                m.instructions.insert(in);
                changes++;
            }
        }
    }
    static void polling(ClassNode cn) {
        for (MethodNode m : cn.methods) {
            if (m.name.equals("isKeyDown") && m.desc.equals("(Lnet/minecraft/class_1041;I)Z")) {
                InsnList in = new InsnList();
                LabelNode desktop = new LabelNode(), no = new LabelNode(), end = new LabelNode();
                in.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "imgui/glfw/CaesarKeys", "isAndroid", "()Z", false));
                in.add(new JumpInsnNode(Opcodes.IFEQ, desktop));
                in.add(new VarInsnNode(Opcodes.ALOAD, 0));
                in.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/class_1041", "method_4490", "()J", false));
                in.add(new VarInsnNode(Opcodes.ILOAD, 1));
                in.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "imgui/glfw/CaesarKeys", "getKey", "(JI)I", false));
                in.add(new InsnNode(Opcodes.ICONST_1));
                in.add(new JumpInsnNode(Opcodes.IF_ICMPNE, no));
                in.add(new InsnNode(Opcodes.ICONST_1));
                in.add(new InsnNode(Opcodes.IRETURN));
                in.add(no);
                in.add(new InsnNode(Opcodes.ICONST_0));
                in.add(new InsnNode(Opcodes.IRETURN));
                in.add(desktop);
                in.add(new VarInsnNode(Opcodes.ALOAD, 0));
                in.add(new VarInsnNode(Opcodes.ILOAD, 1));
                in.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/class_3675", "method_15987", "(Lnet/minecraft/class_1041;I)Z", false));
                in.add(new InsnNode(Opcodes.IRETURN));
                m.instructions = in;
                m.tryCatchBlocks.clear();
                m.localVariables = null;
                changes++;
            }
        }
    }
    static void getKey(ClassNode cn) {
        for (MethodNode m : cn.methods) {
            for (AbstractInsnNode n : m.instructions) {
                if (n instanceof MethodInsnNode mi && mi.owner.equals("org/lwjgl/glfw/GLFW") && mi.name.equals("glfwGetKey") && mi.desc.equals("(JI)I")) {
                    mi.owner = "imgui/glfw/CaesarKeys";
                    mi.name = "getKey";
                    changes++;
                }
            }
        }
    }
}
