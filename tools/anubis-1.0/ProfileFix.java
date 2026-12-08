import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
import java.util.*;

/**
 * Restores the Anubis words that the Anubis -> Caesar rebrand also replaced inside the share-code reader,
 * so profile codes made in Anubis Client open in Caesar again:
 * - ProfileCodes.parseObject: a root with "anubisProfile" (and no "caesarProfile") is converted,
 * - ProfileCodes.fromCaesar: the words it converts from are the Anubis ones,
 * - ProfileCodes.<clinit>: the old Anubis prefixes are "AnubisProfile:" / "AnubisModule:",
 * - ShareDictionary.anubisBytes: the dictionary of old Anubis codes uses the Anubis words.
 * Usage: java ProfileFix <classes dir>. Safe to run twice (it only touches the exact rebranded pairs).
 */
public class ProfileFix {
    static int changes;

    public static void main(String[] a) throws Exception {
        Path dir = Path.of(a[0], "net/caesar/client/config");
        patch(dir.resolve("ProfileCodes.class"), ProfileFix::codes);
        patch(dir.resolve("ShareDictionary.class"), ProfileFix::dictionary);
        System.out.println("ProfileFix: " + changes + " strings restored");
    }

    interface Fix { void run(ClassNode cn); }

    static void patch(Path p, Fix f) throws Exception {
        ClassNode cn = new ClassNode();
        new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
        f.run(cn);
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        Files.write(p, cw.toByteArray());
    }

    static MethodNode method(ClassNode cn, String name) {
        for (MethodNode m : cn.methods) if (m.name.equals(name)) return m;
        throw new IllegalStateException("no method " + name);
    }

    static List<LdcInsnNode> ldcs(MethodNode m) {
        List<LdcInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode n : m.instructions) if (n instanceof LdcInsnNode l && l.cst instanceof String) out.add(l);
        return out;
    }

    /** In the first pair of identical consecutive strings equal to from, set element which (0 or 1) to to. */
    static void pair(MethodNode m, String from, String to, int which) {
        List<LdcInsnNode> l = ldcs(m);
        for (int i = 0; i + 1 < l.size(); i++) {
            if (from.equals(l.get(i).cst) && from.equals(l.get(i + 1).cst)) {
                l.get(i + which).cst = to;
                changes++;
                return;
            }
        }
    }

    static void codes(ClassNode cn) {
        MethodNode clinit = method(cn, "<clinit>");
        pair(clinit, "CaesarProfile:", "AnubisProfile:", 1);
        pair(clinit, "CaesarModule:", "AnubisModule:", 1);
        MethodNode from = method(cn, "fromCaesar");
        pair(from, "\"caesarProfile\":", "\"anubisProfile\":", 0);
        pair(from, "\"laurel-wreath\"", "\"pharaoh-headdress\"", 0);
        pair(from, "\"caesar-hud\":", "\"anubis-hud\":", 0);
        pair(method(cn, "parseObject"), "caesarProfile", "anubisProfile", 0);
    }

    static void dictionary(ClassNode cn) {
        MethodNode m = method(cn, "anubisBytes");
        pair(m, "\"laurel-wreath\":{", "\"pharaoh-headdress\":{", 1);
        pair(m, "\"caesar-hud\":", "\"anubis-hud\":", 1);
        pair(m, "{\"caesarProfile\":1,", "{\"anubisProfile\":1,", 1);
    }
}
