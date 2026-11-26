import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/** Rewrites references to members removed in Anubis 1.0. arg: class dir (in place) */
public class Fix10 {
    public static void main(String[] a) throws Exception {
        List<Path> files; try (Stream<Path> s = Files.walk(Paths.get(a[0]))) { files = s.filter(p -> p.toString().endsWith(".class")).collect(Collectors.toList()); }
        for (Path p : files) {
            ClassNode cn = new ClassNode(); new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
            int n = 0;
            for (MethodNode m : cn.methods) {
                for (AbstractInsnNode i : m.instructions.toArray()) {
                    if (i instanceof MethodInsnNode mi) {
                        String k = mi.owner + "." + mi.name + mi.desc; InsnList r = new InsnList();
                        switch (k) {
                            case "net/anubis/client/util/MobilePerformance.uiSegments(IF)I" -> r.add(new InsnNode(Opcodes.POP));
                            case "net/anubis/client/util/MobilePerformance.segments(II)I" -> r.add(new InsnNode(Opcodes.POP));
                            case "net/anubis/client/util/MobilePerformance.active()Z",
                                 "net/anubis/client/gui/AndroidSystemPicker.blocksEditor()Z",
                                 "net/anubis/client/gui/AndroidSystemPicker.handleEscape()Z",
                                 "imgui/AnubisAndroidNative.isAndroidRuntime()Z" -> r.add(new InsnNode(Opcodes.ICONST_0));
                            case "net/anubis/client/gui/AndroidSystemPicker.render()V",
                                 "net/anubis/client/gui/AndroidSystemPicker.cancel()V",
                                 "imgui/AnubisAndroidNative.prepare()V" -> r.add(new InsnNode(Opcodes.NOP));
                            case "imgui/glfw/AnubisKeys.getKey(JI)I" -> r.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/lwjgl/glfw/GLFW", "glfwGetKey", "(JI)I", false));
                            case "net/anubis/client/module/impl/client/RegionMapModule.cellSize()F" -> { r.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, mi.owner, "squareSize", "()F", false)); r.add(new LdcInsnNode(3.6f)); r.add(new InsnNode(Opcodes.FMUL)); }
                            case "net/anubis/client/module/impl/client/RegionMapModule.cellGap()F" -> { r.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, mi.owner, "squareSize", "()F", false)); r.add(new LdcInsnNode(0.45f)); r.add(new InsnNode(Opcodes.FMUL)); }
                            default -> { continue; }
                        }
                        m.instructions.insertBefore(i, r); m.instructions.remove(i); n++;
                    }
                }
                if (cn.name.equals("net/anubis/client/config/ThemeStore") && (m.name.equals("load") || m.name.equals("save")) && m.desc.equals("()V")) {
                    for (AbstractInsnNode i : m.instructions.toArray()) {
                        if (i.getOpcode() != Opcodes.ICONST_3) continue;
                        AbstractInsnNode nx = i.getNext(); while (nx != null && nx.getOpcode() < 0) nx = nx.getNext();
                        boolean hit = nx != null && (nx.getOpcode() == Opcodes.IF_ICMPLE || (nx instanceof MethodInsnNode v && v.owner.equals("java/lang/Integer") && v.name.equals("valueOf")));
                        if (hit) { m.instructions.set(i, new InsnNode(Opcodes.ICONST_4)); n++; }
                    }
                }
            }
            if (cn.name.equals("net/anubis/client/config/ThemeStore")) for (FieldNode f : cn.fields) if (f.name.equals("CONFIG_VERSION")) f.value = 4;
            if (n == 0) continue;
            ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS); cn.accept(w); Files.write(p, w.toByteArray());
            System.out.println(cn.name + ": " + n + " fixes");
        }
    }
}
