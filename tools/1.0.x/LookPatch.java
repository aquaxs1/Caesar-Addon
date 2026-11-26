import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
import java.util.*;

/** 1.0.5: eigener Caesar-Look. Menue-Schrift Cinzel, roemische Farbpalette in den Menues, Imperial-Standardtheme. */
public class LookPatch {
    static final String GUI = "net/caesar/client/gui/";
    static final String MM = GUI + "mainmenu/";
    static final String[] UI_CLASSES = {MM + "ConnectionsPanel", MM + "MultiplayerOverlay", MM + "DuskWidgets", MM + "CommunityPopup",
            MM + "CreditsPopup", MM + "EdgeDock", MM + "DuskMenu", MM + "PlayerFaces", GUI + "LoadingScreens"};
    static final Map<Integer, Integer> PALETTE = new LinkedHashMap<>();
    static {
        PALETTE.put(0xFFF2B23A, 0xFFC8404A); // Gold-Akzent -> Kaiserrot
        PALETTE.put(0xFFFFD27A, 0xFFF0CB78); // Hover-Gold -> antikes Gold
        PALETTE.put(0xFFEBC06A, 0xFFE6BE6E); // Tag-Gold
        PALETTE.put(0xFFF1E6D2, 0xFFF4F0E9); // Sand-Text -> Marmor
        PALETTE.put(0xFF8F7F66, 0xFF928BA2); // Braungrau -> Violettgrau
        PALETTE.put(0xFFB8A588, 0xFFB7AFC6); // Icon-Sand -> Marmorgrau
        PALETTE.put(0xFF0A0705, 0xFF0B0910);
        PALETTE.put(0xFF141316, 0xFF17131F);
        PALETTE.put(0xFF140D08, 0xFF130E1A);
    }
    static int changes;

    public static void main(String[] a) throws Exception {
        Path root = Paths.get(a[0]);
        for (String c : UI_CLASSES) {
            edit(root, c, LookPatch::palette);
        }
        edit(root, "net/caesar/client/imgui/ImGuiManager", LookPatch::fonts);
        edit(root, "net/caesar/client/config/ThemeStore", LookPatch::theme);
        System.out.println("changes " + changes);
    }

    interface Fix { void apply(ClassNode cn); }

    static void edit(Path root, String name, Fix fix) throws Exception {
        Path p = root.resolve(name + ".class");
        ClassNode cn = new ClassNode();
        ClassReader cr = new ClassReader(Files.readAllBytes(p));
        cr.accept(cn, 0);
        fix.apply(cn);
        ClassWriter cw = new ClassWriter(cr, ClassWriter.COMPUTE_MAXS);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
    }

    static Integer intOf(AbstractInsnNode i) {
        if (i instanceof LdcInsnNode l && l.cst instanceof Integer v) return v;
        if (i instanceof IntInsnNode n && (i.getOpcode() == Opcodes.SIPUSH || i.getOpcode() == Opcodes.BIPUSH)) return n.operand;
        return null;
    }

    static void palette(ClassNode cn) {
        int before = changes;
        for (MethodNode m : cn.methods) {
            for (AbstractInsnNode i : m.instructions.toArray()) {
                Integer v = intOf(i);
                if (v != null && PALETTE.containsKey(v)) {
                    m.instructions.set(i, new LdcInsnNode(PALETTE.get(v)));
                    changes++;
                }
            }
        }
        System.out.println(cn.name + " palette " + (changes - before));
    }

    static void fonts(ClassNode cn) {
        Map<Float, Float> sizes = Map.of(24.0f, 21.0f, 15.0f, 14.0f, 20.0f, 18.0f, 32.0f, 28.0f);
        int hits = 0;
        for (MethodNode m : cn.methods) {
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (i instanceof LdcInsnNode l && "/assets/caesar/fonts/rajdhani-bold.ttf".equals(l.cst)) {
                    l.cst = "/assets/caesar/fonts/cinzel-bold.ttf";
                    AbstractInsnNode next = i.getNext();
                    if (next instanceof LdcInsnNode f && f.cst instanceof Float size && sizes.containsKey(size)) {
                        f.cst = sizes.get(size);
                        hits++;
                    }
                    changes++;
                }
            }
        }
        System.out.println("fonts resized " + hits);
        if (hits != 4) throw new IllegalStateException("expected 4 menu font sizes, got " + hits);
    }

    static void theme(ClassNode cn) {
        Map<Integer, Integer> map = Map.of(0xFF3478F6, 0xFFC8323E, 0xFF1F2228, 0xFF1E1A25, 0xFF17191E, 0xFF16131C);
        int hits = 0;
        for (MethodNode m : cn.methods) {
            for (AbstractInsnNode i : m.instructions.toArray()) {
                Integer v = intOf(i);
                if (v != null && map.containsKey(v)) {
                    m.instructions.set(i, new LdcInsnNode(map.get(v)));
                    hits++;
                }
                if (i instanceof LdcInsnNode l && "Default".equals(l.cst) && m.name.equals("<clinit>")) {
                    l.cst = "Imperial";
                    hits++;
                }
            }
        }
        System.out.println("theme " + hits);
        changes += hits;
    }
}
