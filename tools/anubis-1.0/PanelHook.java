import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/**
 * Caesar Panel: routes the ClickGUI's module lists through PanelView so it can show only Anubis or only Caesar modules,
 * and calls PanelView.frame() at the end of render() for the switch. Straight-line edits only, frames stay valid.
 * Usage: PanelHook <ClickGuiRenderer class file> <namespace, e.g. net/caesar/client> <PanelView internal name>
 */
public class PanelHook {
    public static void main(String[] a) throws Exception {
        Path p = Path.of(a[0]);
        String reg = a[1] + "/module/ModuleRegistry", view = a[2];
        ClassNode cn = new ClassNode();
        new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        int lists = 0, revs = 0, search = 0, frames = 0;
        for (MethodNode m : cn.methods) {
            for (AbstractInsnNode n : m.instructions.toArray()) {
                if (n instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESTATIC && mi.owner.equals(reg)) {
                    if (mi.name.equals("inCategory")) {
                        mi.owner = view;
                        lists++;
                    } else if (mi.name.equals("revision")) {
                        mi.owner = view;
                        revs++;
                    } else if (mi.name.equals("all") && m.name.equals("searchModules")) {
                        mi.owner = view;
                        search++;
                    }
                }
                if (m.name.equals("render") && m.desc.equals("()V") && n.getOpcode() == Opcodes.RETURN) {
                    m.instructions.insertBefore(n, new MethodInsnNode(Opcodes.INVOKESTATIC, view, "frame", "()V", false));
                    frames++;
                }
            }
        }
        if (lists < 1 || revs < 1 || search != 1 || frames < 1) throw new IllegalStateException("PanelHook: lists " + lists + " revs " + revs + " search " + search + " frames " + frames);
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
        System.out.println("PanelHook " + p.getFileName() + ": " + lists + " lists, " + revs + " revisions, " + search + " search, " + frames + " frame hooks");
    }
}
