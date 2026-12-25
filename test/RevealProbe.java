package bftest;
import java.util.*;
import net.minecraft.*;
import static bftest.TitleProbe.*;
import static bftest.BaseProbe.*;
/** Test only: the server hides the ground below Y 0 and shows it a few blocks at a time while you walk (caesar.xray.drip). Nobody lives there: every find is false. */
public class RevealProbe {
    static final Set<String> FLAGS = new TreeSet<>();
    static class_2680 real(class_2338 p) { class_3218 w = mc().method_1576().method_30002(); return w.method_14178().method_12123(p.method_10263() >> 4, p.method_10260() >> 4) ? w.method_8320(p) : null; }
    static Object opt(Object o, String f) { try { return get(o, f); } catch (Throwable e) { return null; } }
    static Object shownBlocks() { try { return Class.forName("net.caesar.testserver.AntiXray").getField("dripped").get(null); } catch (Throwable e) { return "-"; } }
    static int size(Object o) { return o instanceof Map<?, ?> m ? m.size() : o instanceof Collection<?> c ? c.size() : -1; }
    /** What the client sees there, lava it sees within 4 blocks, and how many blocks of full light are near. */
    static String around(class_2338 at) { int seen = 0, full = 0, hid = 0, near = 0; var w = mc().field_1687; for (int dx = -4; dx <= 4; dx++) for (int dy = -4; dy <= 4; dy++) for (int dz = -4; dz <= 4; dz++) { class_2338 q = at.method_10069(dx, dy, dz); class_2680 c = w.method_8320(q), r = real(q); int l = w.method_8314(class_1944.field_9282, q); var d = w.method_2935().method_12130().method_15562(class_1944.field_9282).method_15544(class_4076.method_18682(q)); l = d == null ? 0 : d.method_12139(q.method_10263() & 15, q.method_10264() & 15, q.method_10260() & 15); if (l == 15) { full++; if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) == 1) near++; } if (c.method_27852(class_2246.field_10164)) seen++; if (r != null && r.method_27852(class_2246.field_10164)) hid++; }
        return "client " + class_7923.field_41175.method_10221(w.method_8320(at).method_26204()).method_12832() + " lava seen " + seen + " of " + hid + " full " + full + " touching " + near; }
    /** What the finders say, and what is really there. */
    static void state(String t) { on(() -> { try {
        StringBuilder b = new StringBuilder(t).append(": ");
        Object a = module("Activity Tracker"); int best = 0; String why = "";
        for (Object s : ((Map<?, ?>) get(a, "spots")).values()) { float sc = (float) get(s, "score"); if (sc > best) { best = (int) sc; Object k = get(s, "kinds"); if (k instanceof Map<?, ?> km && !km.isEmpty() && !(km.values().iterator().next() instanceof Integer)) { StringBuilder w = new StringBuilder(); km.forEach((n, v) -> { try { w.append(n).append(' ').append(get(v, "count")).append(' '); } catch (Throwable e) { } }); why = w.toString(); } else why = String.valueOf(k); } }
        b.append("ACTIVITY flagged ").append(size(get(a, "flagged"))).append(" sure ").append(size(opt(a, "sure"))).append(" best ").append(best).append(" {").append(why).append("}");
        Object l = module("Light Finder"); int lamps = 0, real = 0, natural = 0, nothing = 0, air = 0; StringBuilder ex = new StringBuilder();
        for (Object p : (List<?>) get(l, "places")) for (Object x : (List<?>) get(p, "lights")) { lamps++; java.lang.reflect.Method mx = x.getClass().getDeclaredMethod("x"), my = x.getClass().getDeclaredMethod("y"), mz = x.getClass().getDeclaredMethod("z"), ml = x.getClass().getDeclaredMethod("level"); for (var q : new java.lang.reflect.Method[]{mx, my, mz, ml}) q.setAccessible(true);
            class_2338 at = new class_2338((int) mx.invoke(x), (int) my.invoke(x), (int) mz.invoke(x)); class_2680 r = real(at), c = mc().field_1687.method_8320(at); int lv = (int) ml.invoke(x); String id = r == null ? "?" : class_7923.field_41175.method_10221(r.method_26204()).method_12832();
            if (r != null && r.method_26213() > 0) { if (id.matches("lava|glow_lichen|cave_vines.*|magma_block|.*amethyst.*|sculk.*|.*_ore")) { natural++; if (ex.length() < 420) ex.append(" <").append(id).append(' ').append(lv).append(" at ").append(at.method_23854()).append(' ').append(around(at)).append('>'); } else { real++; if (real <= 6) ex.append(" {").append(id).append(' ').append(lv).append(" at ").append(at.method_23854()).append('}'); } } else nothing++;
            if (c.method_26215()) air++; if (ex.length() < 260 && (r == null || r.method_26213() == 0)) ex.append(" [").append(lv).append(" at ").append(at.method_23854()).append(" client ").append(class_7923.field_41175.method_10221(c.method_26204()).method_12832()).append(" real ").append(id).append(']'); }
        b.append(" | LIGHT lamps ").append(lamps).append(" real ").append(real).append(" natural ").append(natural).append(" nothing ").append(nothing).append(" (client air ").append(air).append(") changes ").append(size(get(l, "changes"))).append(ex);
        Object goal = get(l, "goal"); if (goal != null) b.append(" goal ").append(LightProbe.call(goal, "summary")).append(" score ").append(LightProbe.call(goal, "score"));
        b.append(" | shown ").append(shownBlocks()).append(" fps ").append(mc().method_47599());
        log(b.toString()); } catch (Throwable e) { log("FAIL state " + e); e.printStackTrace(System.out); } }); sleep(150); }
    /** Flies through the ground at an even speed. */
    static void fly(double x0, double y, double z, double speed, double seconds, String t) {
        long start = System.currentTimeMillis(), said = 0; int n = 0;
        while (true) { double s = (System.currentTimeMillis() - start) / 1000.0; if (s > seconds) break; double x = x0 + speed * s;
            on(() -> { var p = mc().field_1724; p.method_18799(class_243.field_1353); p.method_5814(x, y, z); }); sleep(50);
            if (s - said >= 10) { said = (long) s; state(t + " " + said + "s"); } }
    }
    /** Somebody digs a tunnel, builds a small base and lives there, 30 blocks from the player. */
    static void server(Runnable r) { mc().method_1576().execute(() -> { try { r.run(); } catch (Throwable e) { log("FAIL server " + e); } }); }
    static void dig(int x, int y, int z) {
        cmd("fill " + (x + 20) + " " + (y - 4) + " " + (z - 8) + " " + (x + 60) + " " + (y + 5) + " " + (z + 8) + " deepslate"); sleep(3000); on(() -> { try { LightProbe.call(module("Activity Tracker"), "reset"); } catch (Throwable e) { log("FAIL " + e); } }); sleep(300); state("before");
        for (int i = 0; i < 24; i++) { int bx = x + 26 + i; server(() -> { var w = mc().method_1576().method_30002(); w.method_22352(new class_2338(bx, y + 1, z), false); w.method_22352(new class_2338(bx, y, z), false); }); sleep(350); if (i % 6 == 5) state("dug " + (i + 1) * 2 + " blocks"); }
        String[] b = {"chest", "crafting_table", "furnace", "torch", "red_bed[part=foot,facing=east]", "ender_chest", "torch", "hopper", "barrel"};
        for (int i = 0; i < b.length; i++) { cmd("setblock " + (x + 30 + 2 * i) + " " + y + " " + z + " " + b[i]); sleep(400); if (i % 3 == 2) state("placed " + (i + 1)); }
        LightProbe.pngc("dig"); sleep(3000); state("after"); log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
    /** A base that grows step by step: when does Base Finder ping, and when does the find list pass it on? */
    static void finds(String t) { on(() -> { try { Object b = module("Base Finder"); StringBuilder o = new StringBuilder(t).append(": Base Finder flagged "); java.lang.reflect.Method pct = null; for (var m : b.getClass().getDeclaredMethods()) if (m.getName().equals("percent")) pct = m; pct.setAccessible(true); for (Object f : ((Map<?, ?>) get(b, "flagged")).values()) o.append(pct.invoke(b, f)).append("% "); o.append(" sure ").append(size(get(b, "sure")));
        Class<?> fl = Class.forName(b.getClass().getPackageName() + ".FindLog"); Object log = null; for (var f : fl.getDeclaredFields()) if (f.getType() == fl) { f.setAccessible(true); log = f.get(null); }
        for (Object e : (List<?>) get(log, "entries")) o.append("\n[TP]    list ").append(get(e, "pct")).append("% ").append(get(e, "modules")).append(": ").append(get(e, "reasons")).append(" at ").append(LightProbe.call(e, "x")).append(' ').append(LightProbe.call(e, "z"));
        log(o.toString()); } catch (Throwable e) { log("FAIL finds " + e); e.printStackTrace(System.out); } }); sleep(150); }
    static void rise(int x, int y, int z) {
        cmd("fill " + (x - 20) + " " + (y - 4) + " " + (z - 20) + " " + (x + 20) + " " + (y + 5) + " " + (z + 20) + " stone"); cmd("fill " + (x + 1) + " " + y + " " + (z + 1) + " " + (x + 12) + " " + (y + 2) + " " + (z + 12) + " air"); sleep(5000); finds("empty room");
        String[][] steps = {{"crafting_table", "furnace"}, {"chest"}, {"chest", "chest"}, {"red_bed[part=foot,facing=east]", "anvil"}, {"ender_chest", "hopper"}, {"shulker_box"}, {"chest", "chest", "chest", "barrel"}, {"shulker_box", "shulker_box", "beacon"}}; int n = 0;
        for (String[] st : steps) { for (String b : st) { cmd("setblock " + (x + 2 + n % 5 * 2) + " " + y + " " + (z + 2 + n / 5 * 2) + " " + b); n++; } sleep(5000); finds("+ " + String.join(", ", st)); }
        log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
    /** What Light Finder makes of a natural structure the server keeps to itself. */
    static int[] locate(String what) throws Exception { cmd("locate structure " + what); sleep(2500); int[] r = null; for (String l : java.nio.file.Files.readAllLines(java.nio.file.Path.of("run.log"), java.nio.charset.StandardCharsets.ISO_8859_1)) { var m = java.util.regex.Pattern.compile("nearest " + what + ".* is at \\[(-?\\d+), ~, (-?\\d+)").matcher(l); if (m.find()) r = new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))}; } return r; }
    static void levels(String t, int x, int z) { on(() -> { try { Map<String, Integer> all = new TreeMap<>(), kept = new TreeMap<>(); Class<?> scan = Class.forName(module("Light Finder").getClass().getPackageName() + ".LampScan"); java.lang.reflect.Method sc = null; for (var m : scan.getDeclaredMethods()) if (m.getName().equals("scan")) sc = m; sc.setAccessible(true);
        for (int cx = (x >> 4) - 3; cx <= (x >> 4) + 3; cx++) for (int cz = (z >> 4) - 3; cz <= (z >> 4) + 3; cz++) { Object r = sc.invoke(null, mc().field_1687, cx, cz, 0, 5); if (r == null) continue; Map<Long, Integer> peaks = (Map<Long, Integer>) get(r, "peaks"); for (var e : peaks.entrySet()) { class_2338 at = class_2338.method_10092(e.getKey()); class_2680 b = real(at); if (b == null || b.method_26213() < e.getValue()) continue; all.merge(String.format("%02d %s", e.getValue(), class_7923.field_41175.method_10221(b.method_26204()).method_12832()), 1, Integer::sum); } }
        log(t + " light there: " + all);
        for (Object p : (List<?>) get(module("Light Finder"), "places")) { StringBuilder b = new StringBuilder(); b.append(LightProbe.call(p, "summary")).append(" score ").append(LightProbe.call(p, "score")).append(" percent ").append(LightProbe.call(p, "percent")); kept.merge(b.toString(), 1, Integer::sum); } log(t + " places: " + kept); } catch (Throwable e) { log("FAIL levels " + e); e.printStackTrace(System.out); } }); }
    static void structures() { try {
        mode("Both");
        for (String what : System.getProperty("probe.what", "minecraft:trial_chambers,minecraft:ancient_city").split(",")) { int[] at = locate(what); if (at == null) { log("not found: " + what); continue; }
            cmd("tp Probe " + (at[0] + 8) + " 90 " + (at[1] + 8)); sleep(1500); LightProbe.loaded(at[0], at[1], 3); sleep(9000); levels(what + " at " + at[0] + " " + at[1], at[0], at[1]); state(what); }
        log("DONE"); sleep(300); Runtime.getRuntime().halt(0); } catch (Throwable e) { log("FAIL " + e); } }
    static void mode(String v) { on(() -> { try { Object s = get(module("Light Finder"), "mode"); s.getClass().getMethod("set", String.class).invoke(s, v); } catch (Throwable e) { log("FAIL " + e); } }); sleep(100); }
    static void run() {
        double x = Double.parseDouble(System.getProperty("probe.x", "1500")), z = Double.parseDouble(System.getProperty("probe.z", "1500")), y = Double.parseDouble(System.getProperty("probe.y", "-48"));
        cmd("difficulty peaceful"); cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamemode spectator Probe");
        cmd("tp Probe " + x + " " + y + " " + z + " -90 0"); sleep(1500); LightProbe.loaded((int) x, (int) z, 3);
        en("Activity Tracker"); en("Light Finder"); mode(System.getProperty("probe.mode", "Both")); en("Base Finder");
        for (String o : System.getProperty("probe.off", "").split(",")) if (!o.isEmpty()) bool(o.split(":")[0], o.split(":")[1], false);
        if (System.getProperty("probe.base").equals("revealrise")) { rise(1504, -40, 1504); return; }
        if (System.getProperty("probe.base").equals("revealst")) { structures(); return; }
        if (System.getProperty("probe.base").equals("revealdig")) { dig((int) x, (int) y, (int) z); return; }
        sleep(500); state("start"); fly(x, y, z, Double.parseDouble(System.getProperty("probe.speed", "5")), Double.parseDouble(System.getProperty("probe.secs", "60")), "fly"); state("end"); sleep(3000); state("3 s later");
        LightProbe.pngc("end"); log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
}
