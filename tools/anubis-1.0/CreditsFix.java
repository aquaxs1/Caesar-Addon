import java.nio.file.Files;
import java.nio.file.Path;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Adds a line to the static CREDITS list of the main menu's CreditsPopup (List.of(...) in the static initializer).
 * Usage: java CreditsFix <CreditsPopup.class or .bin> "<credit line>". Does nothing when the line is already there.
 */
public final class CreditsFix {
    public static void main(String[] args) throws Exception {
        Path file = Path.of(args[0]);
        String line = args[1];
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(file)).accept(node, 0);
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<clinit>")) {
                continue;
            }
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof LdcInsnNode ldc && line.equals(ldc.cst)) {
                    System.out.println("CreditsFix: already there in " + file);
                    return;
                }
            }
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC && call.owner.equals("java/util/List") && call.name.equals("of")) {
                    int count = org.objectweb.asm.Type.getArgumentTypes(call.desc).length;
                    if (count >= 10) {
                        // List.of has no fixed-arity overload past 10: copy into an ArrayList, add, and freeze again.
                        AbstractInsnNode store = call.getNext();
                        while (store != null && store.getOpcode() != Opcodes.PUTSTATIC) {
                            store = store.getNext();
                        }
                        if (store == null) {
                            throw new IllegalStateException("No PUTSTATIC after List.of in " + file);
                        }
                        org.objectweb.asm.tree.InsnList add = new org.objectweb.asm.tree.InsnList();
                        add.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, "java/util/ArrayList"));
                        add.add(new org.objectweb.asm.tree.InsnNode(Opcodes.DUP_X1));
                        add.add(new org.objectweb.asm.tree.InsnNode(Opcodes.SWAP));
                        add.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/util/ArrayList", "<init>", "(Ljava/util/Collection;)V", false));
                        add.add(new org.objectweb.asm.tree.InsnNode(Opcodes.DUP));
                        add.add(new LdcInsnNode(line));
                        add.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/util/ArrayList", "add", "(Ljava/lang/Object;)Z", false));
                        add.add(new org.objectweb.asm.tree.InsnNode(Opcodes.POP));
                        add.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/List", "copyOf", "(Ljava/util/Collection;)Ljava/util/List;", true));
                        m.instructions.insertBefore(store, add);
                        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                        node.accept(writer);
                        Files.write(file, writer.toByteArray());
                        System.out.println("CreditsFix: appended \"" + line + "\" to " + file);
                        return;
                    }
                    m.instructions.insertBefore(call, new LdcInsnNode(line));
                    call.desc = "(" + "Ljava/lang/Object;".repeat(count + 1) + ")Ljava/util/List;";
                    ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                    node.accept(writer);
                    Files.write(file, writer.toByteArray());
                    System.out.println("CreditsFix: added \"" + line + "\" to " + file);
                    return;
                }
            }
        }
        throw new IllegalStateException("No List.of in the static initializer of " + file);
    }
}
