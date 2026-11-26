import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/** Anubis -> Caesar: Klassen/Pakete umbenennen, Texte ersetzen, Credits + Lorbeerkranz einhaengen. */
public class Rebrand {
    static final String KEEP_NATIVE = "net/anubis/client/gui/AndroidSystemPicker";
    static final String PROTECT_URL = "https://github.com/4ldenz/Anubis-client";
    static final String[] PROTECT = {"Discord will show \"Anubis\"", "Anubis Client by 4ldenz", "Opens the Anubis Discord invite.", "Anubis Discord", "anubis-discord", "Anubis Accounts", PROTECT_URL, "discord.gg/anubis", "arm64-v8a/libanubis_picker.so", "libanubis_picker.so", "anubis-system-picker-", "anubis.image."};

    static final String[][] TEXT = {
        {"Pharaoh Headdress", "Laurel Wreath"},
        {"Puts a pharaoh headdress on your player model.", "Puts a golden laurel wreath on your head."},
        {"pharaoh-headdress", "laurel-wreath"},
        {"anubisplus", "caesar"},
        {"Anubis+", "Caesar"},
        {"com.example.client.mixin", "net.caesar.client.mixin"},
        {"com/example/client/mixin", "net/caesar/client/mixin"},
        {"ANUBIS", "CAESAR"},
        {"Anubis", "Caesar"},
        {"anubis", "caesar"},
    };

    static String text(String s) {
        Map<String, String> hold = new LinkedHashMap<>();
        int i = 0;
        for (String p : PROTECT) {
            if (s.contains(p)) {
                String key = "\u0000P" + (i++) + "\u0000";
                hold.put(key, p);
                s = s.replace(p, key);
            }
        }
        for (String[] r : TEXT) s = s.replace(r[0], r[1]);
        for (var e : hold.entrySet()) s = s.replace(e.getKey(), e.getValue());
        return s;
    }

    static String mapName(String n) {
        if (n.startsWith(KEEP_NATIVE)) return n;
        String out = n;
        if (n.startsWith("net/anubis/")) out = "net/caesar/" + n.substring(11);
        else if (n.startsWith("com/example/client/mixin/")) out = "net/caesar/client/mixin/" + n.substring(25);
        else if (!n.startsWith("imgui/Anubis") && !n.startsWith("imgui/gl3/Anubis") && !n.startsWith("imgui/glfw/Anubis")) return n;
        return out.replace("Anubis", "Caesar");
    }

    static final Remapper REMAP = new Remapper() {
        @Override public String map(String internalName) { return mapName(internalName); }
        @Override public String mapMethodName(String owner, String name, String desc) { return fix(name); }
        @Override public String mapFieldName(String owner, String name, String desc) { return fix(name); }
        @Override public String mapInvokeDynamicMethodName(String name, String desc) { return fix(name); }
        @Override public Object mapValue(Object v) {
            if (v instanceof String s) return text(s);
            return super.mapValue(v);
        }
        String fix(String n) { n = n.replace("$anubis$", "$caesar$").replace("ANUBIS", "CAESAR").replace("Anubis", "Caesar"); return n.startsWith("anubis$") ? "caesar$" + n.substring(7) : n; }
    };

    static byte[] transformClass(byte[] in, String path) {
        ClassReader cr = new ClassReader(in);
        ClassNode cn = new ClassNode();
        boolean keepStrings = cr.getClassName().startsWith(KEEP_NATIVE);
        Remapper rm = keepStrings ? new Remapper() {
            @Override public String map(String n) { return mapName(n); }
        } : REMAP;
        cr.accept(new ClassRemapper(cn, rm), 0);

        if (cn.sourceFile != null && !keepStrings) cn.sourceFile = cn.sourceFile.replace("Anubis", "Caesar");
        if (cn.name.equals("net/caesar/client/gui/mainmenu/CreditsPopup")) patchCredits(cn);
        if (cn.name.equals("net/caesar/client/module/impl/render/PharaohMesh")) patchMesh(cn);

        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        return cw.toByteArray();
    }

    static void patchCredits(ClassNode cn) {
        for (MethodNode m : cn.methods) for (AbstractInsnNode n : m.instructions) if (n instanceof LdcInsnNode l && "Anubis Client by 4ldenz".equals(l.cst)) { System.out.println("  credits already present"); return; }
        for (MethodNode m : cn.methods) {
            if (!m.name.equals("<clinit>")) continue;
            for (AbstractInsnNode n : m.instructions) {
                if (n instanceof LdcInsnNode l && "jeff".equals(l.cst)) {
                    m.instructions.insertBefore(n, new LdcInsnNode("Anubis Client by 4ldenz"));
                }
                if (n instanceof MethodInsnNode mi && mi.owner.equals("java/util/List") && mi.name.equals("of")
                        && mi.desc.equals("(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/util/List;")) {
                    mi.desc = "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/util/List;";
                }
            }
            m.maxStack = Math.max(m.maxStack, 4);
            System.out.println("  credits patched");
        }
    }

    static void patchMesh(ClassNode cn) {
        String owner = "net/caesar/client/module/impl/render/LaurelMesh";
        String meshDesc = "()Lnet/caesar/client/module/impl/render/PharaohMesh;";
        for (MethodNode m : cn.methods) {
            String target = null;
            if (m.name.equals("head") && m.desc.equals("(IIZ)Lnet/caesar/client/module/impl/render/PharaohMesh;")) target = "head";
            if (m.name.equals("body") && m.desc.equals("(IIZZ)Lnet/caesar/client/module/impl/render/PharaohMesh;")) target = "empty";
            if (target == null) continue;
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            if (m.localVariables != null) m.localVariables.clear();
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, target, meshDesc, false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 1;
            System.out.println("  mesh." + m.name + " -> LaurelMesh." + target);
        }
    }

    static String mapPath(String p) {
        if (p.endsWith(".class")) return mapName(p.substring(0, p.length() - 6)) + ".class";
        if (p.startsWith("net/anubis/compat/android-picker/")) return p; // native, unveraendert
        if (p.equals("LICENSE_anubis")) return "LICENSE";
        return p.replace("assets/anubis/", "assets/caesar/")
                .replace("META-INF/anubis-compat/", "META-INF/caesar-compat/")
                .replace("anubis.mixins.json", "caesar.mixins.json")
                .replace("anubis.indigo.mixins.json", "caesar.indigo.mixins.json")
                .replace("anubis.easyplace.mixins.json", "caesar.easyplace.mixins.json");
    }

    public static void main(String[] a) throws Exception {
        Path src = Paths.get(a[0]), dst = Paths.get(a[1]);
        List<Path> files;
        try (Stream<Path> s = Files.walk(src)) { files = s.filter(Files::isRegularFile).toList(); }
        int classes = 0, texts = 0;
        for (Path f : files) {
            String rel = src.relativize(f).toString().replace('\\', '/');
            String out = mapPath(rel);
            Path o = dst.resolve(out);
            Files.createDirectories(o.getParent());
            byte[] data = Files.readAllBytes(f);
            if (rel.endsWith(".class")) {
                data = transformClass(data, rel);
                classes++;
            } else if (rel.endsWith(".json") || rel.endsWith(".mcmeta") || rel.endsWith(".fsh") || rel.endsWith(".vsh") || rel.equals("META-INF/MANIFEST.MF")) {
                data = text(new String(data, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
                texts++;
            }
            Files.write(o, data);
        }
        System.out.println("classes " + classes + ", text files " + texts);
    }
}
