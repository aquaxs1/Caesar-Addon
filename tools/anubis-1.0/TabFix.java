import java.nio.file.*;
import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/**
 * Adds tabs to the ClickGUI dock by rewriting the ClickGuiRenderer$Tab enum: SETTINGS between THEME and CONFIG and
 * BROWSER after FRIENDS. The renderer has no case for them, so the addon draws their content (SettingsTab, GuiStyleMixin).
 * javac compiled the renderer's switches on Tab as tableswitches on ordinal(), so every ordinal() that feeds a switch
 * is mapped back to the old ordinal (new tabs map to -1, the default branch); the dock layout keeps the new order.
 * Usage: TabFix <ClickGuiRenderer$Tab class file> [NAME:Label ...]  (default: the full Caesar order)
 */
public class TabFix {
    public static void main(String[] a) throws Exception {
        Path p = Path.of(a[0]);
        List<String[]> tabs = new ArrayList<>();
        String[] order = a.length > 1 ? Arrays.copyOfRange(a, 1, a.length)
            : new String[]{"MODULES:Modules", "HUD:HUD", "THEME:Theme", "SETTINGS:Settings", "CONFIG:Config", "FRIENDS:Friends", "BROWSER:Browser"};
        for (String s : order) {
            tabs.add(s.split(":", 2));
        }
        ClassNode cn = new ClassNode();
        new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        String self = cn.name, desc = "L" + self + ";";
        Set<String> have = new HashSet<>();
        for (FieldNode f : cn.fields) {
            have.add(f.name);
        }
        for (String[] t : tabs) {
            if (!have.contains(t[0])) {
                cn.fields.add(cn.fields.size() - 2, new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ENUM, t[0], desc, null, null));
            }
        }
        int done = 0;
        for (MethodNode m : cn.methods) {
            if (m.name.equals("<clinit>")) {
                InsnList l = new InsnList();
                for (int i = 0; i < tabs.size(); i++) {
                    l.add(new TypeInsnNode(Opcodes.NEW, self));
                    l.add(new InsnNode(Opcodes.DUP));
                    l.add(new LdcInsnNode(tabs.get(i)[0]));
                    l.add(new LdcInsnNode(i));
                    l.add(new LdcInsnNode(tabs.get(i)[1]));
                    l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, self, "<init>", "(Ljava/lang/String;ILjava/lang/String;)V", false));
                    l.add(new FieldInsnNode(Opcodes.PUTSTATIC, self, tabs.get(i)[0], desc));
                }
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, self, "$values", "()[" + desc, false));
                l.add(new FieldInsnNode(Opcodes.PUTSTATIC, self, "$VALUES", "[" + desc));
                l.add(new InsnNode(Opcodes.RETURN));
                m.instructions = l;
                m.tryCatchBlocks.clear();
                m.localVariables = null;
                done++;
            } else if (m.name.equals("$values")) {
                InsnList l = new InsnList();
                l.add(new LdcInsnNode(tabs.size()));
                l.add(new TypeInsnNode(Opcodes.ANEWARRAY, self));
                for (int i = 0; i < tabs.size(); i++) {
                    l.add(new InsnNode(Opcodes.DUP));
                    l.add(new LdcInsnNode(i));
                    l.add(new FieldInsnNode(Opcodes.GETSTATIC, self, tabs.get(i)[0], desc));
                    l.add(new InsnNode(Opcodes.AASTORE));
                }
                l.add(new InsnNode(Opcodes.ARETURN));
                m.instructions = l;
                m.localVariables = null;
                done++;
            }
        }
        if (done != 2) throw new IllegalStateException("TabFix: patched " + done + " of 2 methods");
        // legacy ordinal table: new ordinal -> ordinal the renderer was compiled with
        List<String> old = new ArrayList<>();
        for (FieldNode f : cn.fields) {
            if ((f.access & Opcodes.ACC_ENUM) != 0 && !Set.of("SETTINGS", "BROWSER").contains(f.name)) {
                old.add(f.name);
            }
        }
        cn.fields.add(new FieldNode(Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_SYNTHETIC, "caesar$LEGACY", "[I", null, null));
        for (MethodNode m : cn.methods) {
            if (m.name.equals("<clinit>")) {
                InsnList l = new InsnList();
                l.add(new LdcInsnNode(tabs.size()));
                l.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_INT));
                for (int i = 0; i < tabs.size(); i++) {
                    l.add(new InsnNode(Opcodes.DUP));
                    l.add(new LdcInsnNode(i));
                    l.add(new LdcInsnNode(old.indexOf(tabs.get(i)[0])));
                    l.add(new InsnNode(Opcodes.IASTORE));
                }
                l.add(new FieldInsnNode(Opcodes.PUTSTATIC, self, "caesar$LEGACY", "[I"));
                m.instructions.insertBefore(m.instructions.getLast(), l);
            }
        }
        MethodNode legacy = new MethodNode(Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, "caesar$legacy", "(I)I", null, null);
        legacy.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, self, "caesar$LEGACY", "[I"));
        legacy.instructions.add(new VarInsnNode(Opcodes.ILOAD, 0));
        legacy.instructions.add(new InsnNode(Opcodes.IALOAD));
        legacy.instructions.add(new InsnNode(Opcodes.IRETURN));
        cn.methods.add(legacy);
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
        // the renderer: ordinal() right before a switch -> legacy ordinal
        Path rp = p.resolveSibling(p.getFileName().toString().replace("$Tab.class", ".class"));
        ClassNode rn = new ClassNode();
        new ClassReader(Files.readAllBytes(rp)).accept(rn, 0);
        int switches = 0;
        for (MethodNode m : rn.methods) {
            for (AbstractInsnNode n : m.instructions.toArray()) {
                if (n instanceof MethodInsnNode mi && mi.owner.equals(self) && mi.name.equals("ordinal")) {
                    AbstractInsnNode next = mi.getNext();
                    while (next != null && next.getOpcode() < 0) {
                        next = next.getNext();
                    }
                    if (next != null && (next.getOpcode() == Opcodes.TABLESWITCH || next.getOpcode() == Opcodes.LOOKUPSWITCH)) {
                        m.instructions.insert(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, self, "caesar$legacy", "(I)I", false));
                        switches++;
                    }
                }
            }
        }
        if (switches < 2) throw new IllegalStateException("TabFix: only " + switches + " Tab switches found");
        ClassWriter rw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        rn.accept(rw);
        Files.write(rp, rw.toByteArray());
        System.out.println("TabFix: " + tabs.size() + " tabs in " + p.getFileName() + ", " + switches + " switches remapped");
    }
}
