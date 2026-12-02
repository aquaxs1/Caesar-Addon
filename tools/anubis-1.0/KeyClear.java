import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/**
 * ClickGUI keybind fix: routes scanPressedKey() through KeyScan.filter and makes a second click/tap on the
 * bind chip ("##bind" for modules, "##keyval" for key settings) clear the bind instead of only cancelling.
 * Straight-line inserts only, so the existing stack-map frames stay valid.
 * Usage: KeyClear <ClickGuiRenderer class file> <namespace, e.g. net/caesar/client> <KeyScan internal name>
 */
public class KeyClear {
    public static void main(String[] a) throws Exception {
        Path p = Path.of(a[0]);
        String ns = a[1], scan = a[2], cgr = ns + "/gui/ClickGuiRenderer";
        ClassNode cn = new ClassNode();
        new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        int filters = 0, clears = 0;
        for (MethodNode m : cn.methods) {
            for (AbstractInsnNode n : m.instructions.toArray()) {
                if (n instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESTATIC && mi.owner.equals(cgr) && mi.name.equals("scanPressedKey") && mi.desc.equals("()I")) {
                    m.instructions.insert(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, scan, "filter", "(I)I", false));
                    filters++;
                }
                if (n instanceof LdcInsnNode l && ("##bind".equals(l.cst) || "##keyval".equals(l.cst))) {
                    boolean module = "##bind".equals(l.cst);
                    String field = module ? "listeningModule" : "listeningKeySetting";
                    // first "this.<field> = null" after the chip call is the cancel branch
                    AbstractInsnNode c = l;
                    while (c != null && !(c instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTFIELD && f.name.equals(field) && c.getPrevious().getOpcode() == Opcodes.ACONST_NULL)) c = c.getNext();
                    if (c == null) throw new IllegalStateException("cancel branch not found for " + l.cst);
                    AbstractInsnNode thisLoad = c.getPrevious().getPrevious();
                    InsnList in = new InsnList();
                    if (module) {
                        in.add(new VarInsnNode(Opcodes.ALOAD, 1));
                        in.add(new InsnNode(Opcodes.ICONST_M1));
                        in.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ns + "/module/ClientModule", "setKeybind", "(I)V", false));
                    } else {
                        // the start branch right after stores the setting: this.listeningKeySetting = <aload n>
                        AbstractInsnNode s = c.getNext();
                        while (s != null && !(s instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTFIELD && f.name.equals(field) && s.getPrevious().getOpcode() == Opcodes.ALOAD)) s = s.getNext();
                        if (s == null) throw new IllegalStateException("key setting local not found");
                        in.add(new VarInsnNode(Opcodes.ALOAD, ((VarInsnNode) s.getPrevious()).var));
                        in.add(new InsnNode(Opcodes.ICONST_M1));
                        in.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ns + "/module/setting/KeySetting", "setValue", "(I)V", false));
                    }
                    m.instructions.insertBefore(thisLoad, in);
                    clears++;
                }
            }
        }
        if (filters != 2 || clears != 2) throw new IllegalStateException("expected 2+2 patches, got " + filters + "+" + clears);
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
        System.out.println("KeyClear " + p.getFileName() + ": " + filters + " filters, " + clears + " clears");
    }
}
