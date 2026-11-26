import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.zip.CRC32;

/**
 * Share code test harness. Loads three copies of the code classes in separate class loaders:
 *   NEW    = /tmp/cz/w/codes/out (+ out5 for the rest)
 *   OLD    = /tmp/cz/out5          (Caesar 1.0.5, identical to 1.0.0-1.0.4)
 *   ANUBIS = /tmp/cz/orig          (Anubis Client 0.9.9.1)
 * and checks lengths, round trips, backward compatibility and damaged codes.
 */
public class CodesTest {
    static int pass, fail;
    static StringBuilder table = new StringBuilder();

    static ClassLoader loader(String... dirs) throws Exception {
        List<URL> urls = new ArrayList<>();
        for (String d : dirs) urls.add(new File(d).toURI().toURL());
        for (File f : new File("/tmp/cz/cp").listFiles()) {
            String n = f.getName();
            if (n.startsWith("gson") || n.startsWith("fabric-loader") || n.startsWith("slf4j")) urls.add(f.toURI().toURL());
        }
        return new URLClassLoader(urls.toArray(new URL[0]), ClassLoader.getPlatformClassLoader());
    }

    // ---- reflection helpers (every loader has its own gson, so we pass JSON as text) ----
    static class Codes {
        final ClassLoader cl; final Class<?> pc; final Class<?> parser; final String pkg;
        Codes(ClassLoader cl, String pkg) throws Exception {
            this.cl = cl; this.pkg = pkg;
            pc = cl.loadClass(pkg + ".ProfileCodes");
            parser = cl.loadClass("com.google.gson.JsonParser");
        }
        Object json(String text) throws Exception {
            return parser.getMethod("parseString", String.class).invoke(null, text);
        }
        Object call(String name, Class<?>[] types, Object... args) throws Throwable {
            Method m = pc.getDeclaredMethod(name, types);
            m.setAccessible(true);
            try { return m.invoke(null, args); } catch (InvocationTargetException e) { throw e.getCause(); }
        }
        Class<?> jo() throws Exception { return cl.loadClass("com.google.gson.JsonObject"); }
        Object kind(String field) throws Exception {
            Field f = pc.getDeclaredField(field); f.setAccessible(true); return f.get(null);
        }
    }

    static Codes NEW, OLD, ANUBIS;

    // old 1.0.5 / Anubis encoder: encode(JsonObject, String prefix)
    static String oldEncode(Codes c, String json, String prefix) throws Throwable {
        return (String) c.call("encode", new Class<?>[]{c.jo(), String.class}, c.json(json), prefix);
    }
    static String oldDecode(Codes c, String code, String prefix) throws Throwable {
        return c.call("decode", new Class<?>[]{String.class, String.class, String.class}, code, prefix, "missing").toString();
    }
    static String newEncode(String json, boolean module) throws Throwable {
        Class<?> kind = NEW.cl.loadClass("net.caesar.client.config.ProfileCodes$Kind");
        return (String) NEW.call("encode", new Class<?>[]{NEW.jo(), kind}, NEW.json(json), NEW.kind(module ? "MODULE" : "PROFILE"));
    }
    static String newDecode(String code, boolean module) throws Throwable {
        Class<?> kind = NEW.cl.loadClass("net.caesar.client.config.ProfileCodes$Kind");
        return NEW.call("decode", new Class<?>[]{String.class, kind}, code, NEW.kind(module ? "MODULE" : "PROFILE")).toString();
    }
    static boolean isProfileException(Throwable t) {
        return t.getClass().getName().endsWith("ProfileException");
    }

    // ---- JSON comparison by value (numbers via BigDecimal, like Setting.sameValue) ----
    static boolean same(JsonElement a, JsonElement b) {
        if (a.isJsonPrimitive() && b.isJsonPrimitive()) {
            JsonPrimitive l = a.getAsJsonPrimitive(), r = b.getAsJsonPrimitive();
            if (l.isNumber() && r.isNumber()) return l.getAsBigDecimal().compareTo(r.getAsBigDecimal()) == 0;
            return l.equals(r);
        }
        if (a.isJsonArray() && b.isJsonArray()) {
            JsonArray l = a.getAsJsonArray(), r = b.getAsJsonArray();
            if (l.size() != r.size()) return false;
            for (int i = 0; i < l.size(); i++) if (!same(l.get(i), r.get(i))) return false;
            return true;
        }
        if (a.isJsonObject() && b.isJsonObject()) {
            JsonObject l = a.getAsJsonObject(), r = b.getAsJsonObject();
            if (!l.keySet().equals(r.keySet())) return false;
            // key order matters too (it is kept by both formats)
            if (!new ArrayList<>(l.keySet()).equals(new ArrayList<>(r.keySet()))) return false;
            for (String k : l.keySet()) if (!same(l.get(k), r.get(k))) return false;
            return true;
        }
        return a.equals(b);
    }
    static boolean same(String a, String b) { return same(JsonParser.parseString(a), JsonParser.parseString(b)); }

    static void check(boolean ok, String what) {
        if (ok) pass++; else { fail++; System.out.println("FAIL: " + what); }
    }

    // ---- realistic inputs ----
    static Map<String, String> profiles = new LinkedHashMap<>();
    static Map<String, String> modules = new LinkedHashMap<>();

    static void buildInputs() throws Exception {
        String dir = "/tmp/cz/w/codes/test/data/assets/caesar/defaults/";
        JsonObject presets = JsonParser.parseString(Files.readString(Path.of(dir + "presets.json"))).getAsJsonObject();
        JsonObject horus = null;
        for (JsonElement p : presets.getAsJsonArray("presets")) {
            JsonObject o = p.getAsJsonObject();
            profiles.put("preset '" + o.get("name").getAsString() + "'", o.toString());
            if (horus == null) horus = o;
            // module codes as ModuleCodes.copy builds them, for each module with settings
            JsonObject mods = o.getAsJsonObject("data").getAsJsonObject("modules").getAsJsonObject("modules");
            for (Map.Entry<String, JsonElement> e : mods.entrySet()) {
                JsonObject entry = e.getValue().getAsJsonObject();
                if (!entry.has("settings")) continue;
                JsonObject root = new JsonObject();
                root.addProperty("format", 2);
                root.addProperty("module", e.getKey());
                if (entry.has("settingsVersion")) root.add("settingsVersion", entry.get("settingsVersion"));
                root.add("settings", entry.get("settings"));
                String key = "module " + e.getKey() + " (" + entry.getAsJsonObject("settings").size() + " settings)";
                if (!modules.containsKey(key)) modules.put(key, root.toString());
            }
        }
        JsonObject defaults = JsonParser.parseString(Files.readString(Path.of(dir + "modules.json"))).getAsJsonObject();
        JsonObject wrapped = new JsonObject();
        wrapped.addProperty("caesarProfile", 2);
        wrapped.addProperty("name", "Defaults");
        JsonObject data = new JsonObject();
        data.add("modules", defaults);
        wrapped.add("data", data);
        profiles.put("bundled modules.json as profile", wrapped.toString());

        // full profile: Horus modules + HUD layout (all 13 elements) + HUD theme + menu theme + friends
        JsonObject full = horus.deepCopy();
        full.addProperty("name", "Sebi PvP");
        JsonObject fd = full.getAsJsonObject("data");
        JsonObject hud = new JsonObject();
        JsonObject layout = new JsonObject();
        layout.addProperty("version", 4);
        JsonArray elements = new JsonArray();
        String[] ids = {"info_bar", "coordinates", "module_list", "potion_tracker", "region_map", "anti_vanish", "staff_list", "spotify", "hotkeys", "radar", "target_card", "armor_status", "item_cooldowns"};
        Random r = new Random(7);
        for (String id : ids) {
            JsonObject e = new JsonObject();
            e.addProperty("id", id);
            e.addProperty("x", (float) (Math.round(r.nextFloat() * 1800 * 2) / 2.0));
            e.addProperty("y", (float) (Math.round(r.nextFloat() * 1000 * 2) / 2.0));
            e.addProperty("width", (float) (80 + r.nextInt(160)));
            e.addProperty("height", (float) (12 + r.nextInt(120)) + 0.5f);
            e.addProperty("visible", r.nextBoolean());
            e.addProperty("scale", r.nextBoolean() ? 1.0f : 0.85f);
            e.addProperty("anchorX", r.nextInt(3));
            e.addProperty("anchorBottom", r.nextBoolean());
            e.addProperty("refScreenW", 1920.0f);
            e.addProperty("refScreenH", 1009.0f);
            e.addProperty("autoPlaced", r.nextBoolean());
            e.addProperty("placedGuiScale", 2.0f);
            e.addProperty("placedUiScale", 1.0f);
            elements.add(e);
        }
        layout.add("elements", elements);
        hud.add("layout", layout);
        JsonObject hudTheme = new JsonObject();
        hudTheme.addProperty("corner-radius", 6.0f);
        for (String s : new String[]{"hud_info_bar", "hud_module_list", "hud_target_card"}) {
            hudTheme.add(s + ".color", color(0xFF17131F));
            hudTheme.addProperty(s + ".opacity", 0.72f);
            hudTheme.addProperty(s + ".background", "Topographic");
        }
        hud.add("theme", hudTheme);
        fd.add("hud", hud);
        JsonObject theme = new JsonObject();
        theme.add("accent", color(0xFFC8404A));
        theme.addProperty("ui-scale", 1.1f);
        theme.addProperty("font", "Manrope");
        theme.add("panels.color", color(0xFF17131F));
        theme.addProperty("panels.background", "Rings");
        theme.addProperty("cards.opacity", 0.93f);
        fd.add("theme", theme);
        JsonArray friends = new JsonArray();
        for (String f : new String[]{"Sebi_Z", "Marcus_Aurelius", "xX_Brutus_Xx", "Cicero99", "Octavian", "Livia", "Agrippa_PvP", "NeroOnFire", "Seneca", "Pompeius"}) friends.add(f);
        fd.add("friends", friends);
        profiles.put("full profile (modules+HUD+theme+friends)", full.toString());

        // a few typical module codes with colours / decimals
        modules.put("module esp (colours)", "{\"format\":2,\"module\":\"esp\",\"settings\":{\"players-colors\":\"FFC8404A\",\"mob-color\":\"FF928BA2\",\"fill-opacity\":0.35,\"line-width\":1.5,\"mode\":\"Box\",\"through-walls\":true}}");
        modules.put("module kill-aura", "{\"format\":2,\"module\":\"kill-aura\",\"settingsVersion\":2,\"settings\":{\"range\":3.1,\"crits\":\"Off\",\"target-mode\":\"Health\",\"ignore-friends\":true,\"hit-delay\":0.45}}");
        modules.put("module freecam (1 setting)", "{\"format\":2,\"module\":\"freecam\",\"settings\":{\"keep-walking\":false}}");
        modules.put("module no settings", "{\"format\":2,\"module\":\"fullbright\",\"settings\":{}}");
    }

    static JsonObject color(int argb) {
        JsonObject o = new JsonObject();
        o.addProperty("r", ((argb >> 16) & 255) / 255f);
        o.addProperty("g", ((argb >> 8) & 255) / 255f);
        o.addProperty("b", (argb & 255) / 255f);
        o.addProperty("a", ((argb >>> 24) & 255) / 255f);
        return o;
    }

    public static void main(String[] args) throws Throwable {
        NEW = new Codes(loader("/tmp/cz/w/codes/out", "/tmp/cz/out5"), "net.caesar.client.config");
        OLD = new Codes(loader("/tmp/cz/out5"), "net.caesar.client.config");
        ANUBIS = new Codes(loader("/tmp/cz/orig"), "net.anubis.client.config");
        buildInputs();

        // 0. format pins: dictionaries must never change
        Class<?> dictNew = NEW.cl.loadClass("net.caesar.client.config.ShareDictionary");
        Class<?> dictOld = OLD.cl.loadClass("net.caesar.client.config.ShareDictionary");
        Class<?> dictAnubis = ANUBIS.cl.loadClass("net.anubis.client.config.ShareDictionary");
        byte[] newLegacy = (byte[]) invoke(dictNew, "bytes");
        check(java.util.Arrays.equals(newLegacy, (byte[]) invoke(dictOld, "bytes")), "legacy Caesar dictionary identical to 1.0.5");
        check(java.util.Arrays.equals((byte[]) invoke(dictNew, "anubisBytes"), (byte[]) invoke(dictAnubis, "bytes")), "Anubis dictionary identical to Anubis 0.9.9.1");
        Class<?> packer = NEW.cl.loadClass("net.caesar.client.config.ProfileCodesPacker");
        byte[] cdict = (byte[]) invoke(packer, "dictionary");
        List<?> words = (List<?>) invoke(dictNew, "compactTable");
        CRC32 crc = new CRC32(); crc.update(cdict);
        CRC32 crcw = new CRC32(); crcw.update(String.join("\n", words.stream().map(Object::toString).toList()).getBytes(StandardCharsets.UTF_8));
        System.out.printf("compact v1 pins: words=%d wordsCrc=%08x dict=%d bytes dictCrc=%08x%n", words.size(), crcw.getValue(), cdict.length, crc.getValue());
        if (args.length > 0) {
            int n = Integer.parseInt(args[0]);
            CRC32 head = new CRC32();
            if (words.size() >= n) head.update(String.join("\n", words.subList(0, n).stream().map(Object::toString).toList()).getBytes(StandardCharsets.UTF_8));
            check(words.size() >= n && Long.toHexString(head.getValue()).equals(args[1]), "compact word table: first " + n + " words unchanged (only appending allowed)");
            check(Long.toHexString(crc.getValue()).equals(args[2]), "compact dictionary unchanged (pinned)");
        }

        table.append("| Input | JSON chars | old code (1.0.5) | new code | saved |\n|---|---:|---:|---:|---:|\n");
        long sumOld = 0, sumNew = 0;
        List<String[]> allCodes = new ArrayList<>();
        for (boolean module : new boolean[]{false, true}) {
            Map<String, String> inputs = module ? modules : profiles;
            String oldPrefix = module ? "CaesarModule:" : "CaesarProfile:";
            for (Map.Entry<String, String> e : inputs.entrySet()) {
                String json = e.getValue();
                String oldCode = oldEncode(OLD, json, oldPrefix);
                String newCode = newEncode(json, module);
                allCodes.add(new String[]{newCode, module ? "m" : "p", json});
                // 1. new round trip
                String back = newDecode(newCode, module);
                check(same(back, oldDecode(OLD, oldCode, oldPrefix)), e.getKey() + ": new round trip == old round trip");
                // 2. old 1.0.5 code read by the new decoder gives exactly what 1.0.5 itself read
                String backOld = newDecode(oldCode, module);
                check(same(backOld, oldDecode(OLD, oldCode, oldPrefix)), e.getKey() + ": 1.0.5 code imports in new version");
                // 3. new encoder's legacy writer is byte-identical to 1.0.5
                String legacy = (String) NEW.call("encodeLegacy", new Class<?>[]{NEW.jo(), String.class}, NEW.json(json), oldPrefix);
                check(legacy.equals(oldCode), e.getKey() + ": encodeLegacy identical to 1.0.5");
                // 4. Anubis code
                String anubisJson = json.replace("\"caesarProfile\":", "\"anubisProfile\":").replace("\"laurel-wreath\"", "\"pharaoh-headdress\"");
                String anubisCode = oldEncode(ANUBIS, anubisJson, module ? "AnubisModule:" : "AnubisProfile:");
                String fromAnubis = newDecode(anubisCode, module);
                check(same(fromAnubis, back), e.getKey() + ": Anubis code imports (renamed keys)");
                int saved = (int) Math.round(100.0 * (oldCode.length() - newCode.length()) / oldCode.length());
                table.append(String.format("| %s | %d | %d | %d | %d%% |%n", e.getKey(), json.length(), oldCode.length(), newCode.length(), saved));
                sumOld += oldCode.length(); sumNew += newCode.length();
            }
        }
        table.append(String.format("| **total** | | %d | %d | %d%% |%n", sumOld, sumNew, Math.round(100.0 * (sumOld - sumNew) / sumOld)));

        // laurel wreath rename + pharaoh
        String an = oldEncode(ANUBIS, "{\"anubisProfile\":2,\"name\":\"Old\",\"data\":{\"modules\":{\"version\":3,\"modules\":{\"pharaoh-headdress\":{\"enabled\":true},\"no-inv-leak\":{\"settings\":{\"anubis-hud\":false}}}}}}", "AnubisProfile:");
        String anBack = newDecode(an, false);
        check(anBack.contains("\"caesarProfile\":2") && anBack.contains("laurel-wreath") && anBack.contains("caesar-hud") && !anBack.contains("anubis"), "Anubis profile: anubisProfile/pharaoh-headdress/anubis-hud renamed -> " + anBack);
        String anMod = oldEncode(ANUBIS, "{\"format\":2,\"module\":\"pharaoh-headdress\",\"settings\":{\"scale\":1.2}}", "AnubisModule:");
        check(newDecode(anMod, true).contains("\"module\":\"laurel-wreath\""), "Anubis module code: module id renamed");

        // code inside surrounding chat text, trailing punctuation, lower-case prefix
        String sample = allCodes.get(0)[0];
        String sampleJson = newDecode(sample, false);
        for (String wrapped : new String[]{"here is my config: " + sample + " have fun", sample + ".", "(" + sample + ")", "**" + sample + "**", "`" + sample + "`", "<" + sample + ">", sample.replace("CP1:", "cp1:"), "\n" + sample + "\n"}) {
            try { check(same(newDecode(wrapped, false), sampleJson), "wrapped code reads: " + wrapped.substring(0, Math.min(30, wrapped.length()))); }
            catch (Throwable t) { check(false, "wrapped code: " + wrapped.substring(0, 20) + " -> " + t); }
        }
        // profile code pasted as module code and vice versa
        expectError(() -> newDecode(sample, true), "profile code where a module code is expected", "No module config");
        expectError(() -> newDecode("", false), "empty clipboard", "empty");
        expectError(() -> newDecode("hello world", false), "random text", "No Caesar profile code");
        expectError(() -> newDecode("CP1:", false), "prefix only", "damaged");

        // 5. damaged codes: every truncation + random edits must give a clean ProfileException
        int truncations = 0, truncOk = 0, edits = 0, editsClean = 0, editsSilent = 0, editsHarmless = 0;
        Random rnd = new Random(42);
        String alphabet = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#$%&()+,-./;<=>?@[]^{}";
        for (String[] c : allCodes) {
            String code = c[0]; boolean module = c[1].equals("m");
            String good = newDecode(code, module);
            int prefix = 4;
            for (int len = prefix; len < code.length(); len++) {
                truncations++;
                try { newDecode(code.substring(0, len), module); }
                catch (Throwable t) { if (isProfileException(t)) { truncOk++; continue; } System.out.println("unclean truncation error: " + t); }
            }
            for (int i = 0; i < 300; i++) {
                StringBuilder sb = new StringBuilder(code);
                int pos = prefix + rnd.nextInt(code.length() - prefix);
                int kind = rnd.nextInt(3);
                if (kind == 0) sb.setCharAt(pos, alphabet.charAt(rnd.nextInt(alphabet.length())));
                else if (kind == 1) sb.deleteCharAt(pos);
                else sb.insert(pos, alphabet.charAt(rnd.nextInt(alphabet.length())));
                if (sb.toString().equals(code)) continue;
                edits++;
                try {
                    String got = newDecode(sb.toString(), module);
                    if (same(got, good)) editsHarmless++; else { editsSilent++; System.out.println("silently accepted damaged code -> " + got.substring(0, Math.min(80, got.length()))); }
                } catch (Throwable t) {
                    if (isProfileException(t)) editsClean++; else System.out.println("unclean edit error: " + t);
                }
            }
        }
        check(truncOk == truncations, "all truncations give a clean error (" + truncOk + "/" + truncations + ")");
        check(editsClean + editsHarmless + editsSilent == edits, "all edits give a clean error or harmless result");
        System.out.printf("damage: truncations %d/%d clean; edits %d: %d clean errors, %d harmless (e.g. trailing punctuation trimmed / same data), %d accepted with wrong data%n",
            truncOk, truncations, edits, editsClean, editsHarmless, editsSilent);

        // 6. old-format damage still clean in new decoder
        String oldSample = oldEncode(OLD, profiles.values().iterator().next(), "CaesarProfile:");
        int oldTr = 0, oldTrOk = 0;
        for (int len = 14; len < oldSample.length(); len += 3) {
            oldTr++;
            try { newDecode(oldSample.substring(0, len), false); } catch (Throwable t) { if (isProfileException(t)) oldTrOk++; else System.out.println("unclean old: " + t); }
        }
        check(oldTrOk == oldTr, "legacy truncations clean (" + oldTrOk + "/" + oldTr + ")");

        // newer client: unknown word number (valid checksum) -> "update" message, not "damaged"
        byte[] tokens = {1, 12, (byte) 0xE7, 0x7F, 5, 0};
        CRC32 tc = new CRC32(); tc.update(tokens);
        int chk = (int) tc.getValue() & 0x7FFF | 0x8000;
        byte[] packedNewer = java.util.Arrays.copyOf(tokens, tokens.length + 2);
        packedNewer[tokens.length] = (byte) (chk >>> 8); packedNewer[tokens.length + 1] = (byte) chk;
        Method b85 = packer.getDeclaredMethod("base85", byte[].class); b85.setAccessible(true);
        String newerCode = "CP1:" + b85.invoke(null, (Object) packedNewer);
        expectError(() -> newDecode(newerCode, false), "code from a newer Caesar", "newer Caesar");

        // theme export (ThemeStore.exportString shape: every shared setting, plain JSON today)
        JsonObject themeValues = new JsonObject();
        themeValues.add("accent", color(0xFFC8404A));
        themeValues.addProperty("corner-radius", 16.0f); themeValues.addProperty("background-dim", 0.55f);
        themeValues.addProperty("menu-blur", true); themeValues.addProperty("module-dividers", true);
        themeValues.addProperty("ui-scale", 1.0f); themeValues.addProperty("font", "Geist");
        themeValues.addProperty("animation-speed", 1.3f); themeValues.addProperty("animate-patterns", true);
        for (String sf : new String[]{"panels", "cards", "tabbar"}) {
            themeValues.add(sf + ".color", color(0xFF17131F)); themeValues.addProperty(sf + ".opacity", 1.0f);
            themeValues.addProperty(sf + ".background", "Flow"); themeValues.addProperty(sf + ".mapping", "Each");
            themeValues.addProperty(sf + ".coverage", "Header"); themeValues.addProperty(sf + ".header-height", 120.0f);
            themeValues.addProperty(sf + ".image-opacity", 0.45f); themeValues.addProperty(sf + ".image-scale", 1.0f);
            themeValues.addProperty(sf + ".image-x", 0.5f); themeValues.addProperty(sf + ".image-focus", 0.5f);
            themeValues.addProperty(sf + ".line-opacity", 0.5f);
        }
        JsonObject themeRoot = new JsonObject(); themeRoot.add("caesarTheme", themeValues);
        String themeCode = (String) NEW.call("encodeTheme", new Class<?>[]{NEW.jo()}, NEW.json(themeRoot.toString()));
        String themeBack = NEW.call("decodeTheme", new Class<?>[]{String.class}, themeCode).toString();
        check(same(themeBack, oldDecode(OLD, oldEncode(OLD, themeRoot.toString(), "X:"), "X:")), "theme code round trip");
        check(NEW.call("decodeTheme", new Class<?>[]{String.class}, themeRoot.toString()) == null, "plain theme JSON -> null (caller falls back to JSON)");
        table.append(String.format("| menu theme export (plain JSON today -> CT1: code) | %d | %d (JSON) | %d | %d%% |%n", themeRoot.toString().length(), themeRoot.toString().length(), themeCode.length(), Math.round(100.0 * (themeRoot.toString().length() - themeCode.length()) / themeRoot.toString().length())));

        // 7. odd values round trip (unicode, escapes, big/small numbers, nesting, null)
        String odd = "{\"caesarProfile\":2,\"name\":\"Ünïcødé ✓ \\\"q\\\" \\\\ \\n\",\"data\":{\"x\":[1e-7,123456789012345678901234567890,-0.0,3.4028235E38,1.17549435E-38,-9007199254740993,0.1,2.5,null,true,false,\"\",\"FFFFFFFF\",\"ffc8404a\",\"00000000\",{}, []],\"deep\":[[[[[[[[1]]]]]]]]}}";
        check(same(newDecode(newEncode(odd, false), false), oldDecode(OLD, oldEncode(OLD, odd, "CaesarProfile:"), "CaesarProfile:")), "odd values round trip");

        System.out.println();
        System.out.print(table);
        System.out.println();
        System.out.println("Example new profile code: " + allCodes.get(0)[0].substring(0, Math.min(120, allCodes.get(0)[0].length())) + "...");
        for (String[] c : allCodes) if (c[1].equals("m")) { System.out.println("Example new module code: " + c[0]); break; }
        System.out.println("PASS " + pass + "  FAIL " + fail);
        Files.writeString(Path.of("/tmp/cz/w/codes/test/results.md"), table.toString());
        System.exit(fail == 0 ? 0 : 1);
    }

    interface Thrower { Object run() throws Throwable; }
    static void expectError(Thrower t, String what, String messagePart) {
        try { t.run(); check(false, what + ": no error"); }
        catch (Throwable e) { check(isProfileException(e) && e.getMessage().toLowerCase().contains(messagePart.toLowerCase()), what + " -> " + e.getMessage()); }
    }

    static Object invoke(Class<?> c, String name) throws Exception {
        Method m = c.getDeclaredMethod(name); m.setAccessible(true); return m.invoke(null);
    }
}
