package bftest;
import java.lang.reflect.*;
import java.util.*;
import static bftest.TitleProbe.*;
import static bftest.BaseProbe.*;
/** Test only: Light Finder with blocks below Y 0 hidden by the server (caesar-xray) and in natural terrain. */
public class LightProbe {
    static Object call(Object o, String m) throws Exception { Method x = o.getClass().getDeclaredMethod(m); x.setAccessible(true); return x.invoke(o); }
    static void dump(String t) { on(() -> { try { Object m = module("Light Finder"); Object goal = get(m, "goal"); StringBuilder b = new StringBuilder(); int n = 0;
        for (Object p : (List<?>) get(m, "places")) { if (n++ > 12) break; b.append("\n[TP]    ").append(call(p, "summary")).append(" score ").append(call(p, "score")).append(p == goal ? " GOAL " : " ").append(get(p, "visited")).append(' '); int k = 0; for (Object l : (List<?>) get(p, "lights")) { if (k++ < 8) b.append(l.toString().replaceAll("Light.x=|, [yzlh][a-z]*=", " ")).append(' '); } }
        String pct = "-"; if (goal != null) { Method d = goal.getClass().getDeclaredMethod("distance", net.minecraft.class_243.class); d.setAccessible(true); double dist = (double) d.invoke(goal, mc().field_1724.method_33571()); Method q = m.getClass().getDeclaredMethod("percent", double.class); q.setAccessible(true); pct = q.invoke(null, dist) + "% at " + Math.round(dist) + "m"; }
        log(t + ": places=" + ((List<?>) get(m, "places")).size() + " chunks=" + ((Map<?, ?>) get(m, "lights")).size() + " flagged=" + ((Map<?, ?>) get(m, "flagged")).size() + " goal " + pct + " fps " + mc().method_47599() + b); } catch (Throwable e) { log("FAIL dump " + e); e.printStackTrace(System.out); } }); sleep(200); }
    static void png(String n) { if (true) return; sleep(1200); try { new ProcessBuilder("import", "-window", "root", "/tmp/w/light_" + n + ".png").start().waitFor(); } catch (Exception e) { } }
    static void seen(int x, int y, int z) { on(() -> log("client sees " + mc().field_1687.method_8320(new net.minecraft.class_2338(x, y, z)) + " light " + mc().field_1687.method_8314(net.minecraft.class_1944.field_9282, new net.minecraft.class_2338(x, y, z)))); sleep(150); }
    static void loaded(int bx, int bz, int r) { long t0 = System.currentTimeMillis(); int n = 0; for (int i = 0; i < 80; i++) { n = 0; try { for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (mc().field_1687.method_2935().method_12123((bx >> 4) + x, (bz >> 4) + z)) n++; } catch (Throwable e) { } if (n == (2 * r + 1) * (2 * r + 1)) break; sleep(500); } log("loaded " + n + " chunks in " + (System.currentTimeMillis() - t0) + " ms"); sleep(4000); }
    static void ch(String t) { on(() -> { try { Object m = module("Light Finder"); StringBuilder b = new StringBuilder(); for (Object e : ((Map<?, ?>) get(m, "changes")).values()) { net.minecraft.class_2338 p = (net.minecraft.class_2338) get(e, "pos"); b.append(" | ").append(get(e, "what")).append(" chunk+").append((p.method_10263() >> 4) - 188).append(',').append((p.method_10260() >> 4) - 188).append(" ").append(p.method_23854()).append(" lvl ").append(get(e, "level")).append(" n=").append(get(e, "count")); }
        Object g = get(m, "goal"); log(t + ": " + ((Map<?, ?>) get(m, "changes")).size() + " own " + ((java.util.Set<?>) get(m, "own")).size() + " known " + ((Map<?, ?>) get(m, "known")).size() + " goal " + (g == null ? "-" : call(g, "summary")) + b); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } }); sleep(150); }
    static void clear() { on(() -> { try { call(module("Light Finder"), "reset"); } catch (Throwable e) { log("FAIL " + e); } }); sleep(150); }
    static void changes() {
        en("Light Finder"); on(() -> { try { Object s = get(module("Light Finder"), "mode"); s.getClass().getMethod("set", String.class).invoke(s, "Changes"); } catch (Throwable e) { log("FAIL " + e); } });
        cmd("tp Probe 3016 70 3016 -90 25"); sleep(2000); loaded(3008, 3008, 3); ch("natural, just loaded");
        if (System.getProperty("probe.base").equals("lightct")) { sleep(8000); ch("natural A, 12 s later"); cmd("tp Probe 6000 90 6000"); sleep(1500); loaded(6000, 6000, 3); sleep(8000); ch("natural B, untouched"); log("DONE"); sleep(300); Runtime.getRuntime().halt(0); }
        for (int d = 0; d <= 6; d++) { int x = 3016 + d * 16; cmd("fill " + (x - 3) + " -32 3013 " + (x + 3) + " -28 3019 stone"); cmd("fill " + (x - 2) + " -31 3014 " + (x + 2) + " -29 3018 air"); } sleep(4000); ch("rooms dug"); clear();
        for (int d = 0; d <= 6; d++) cmd("setblock " + (3016 + d * 16) + " -31 3016 torch"); sleep(3500); ch("torches on (chunk +0..+6)"); pngc("on"); clear();
        for (int d = 0; d <= 6; d++) cmd("setblock " + (3016 + d * 16) + " -31 3016 air"); sleep(3500); ch("torches off"); clear();
        for (int d = 0; d <= 6; d++) cmd("setblock " + (3014 + d * 16) + " -31 3016 redstone_wire"); sleep(2500); ch("redstone wire"); pngc("red"); clear();
        for (int d = 0; d <= 6; d++) cmd("setblock " + (3014 + d * 16) + " 5 3016 redstone_lamp"); sleep(1500); ch("above Y 0 (expect 0)"); clear();
        cmd("tp Probe 3016 -29 3016"); sleep(1500); cmd("setblock 3018 -31 3016 torch"); sleep(2500); ch("own chunk below 0 (expect no +0)");
        cmd("tp Probe 6000 90 6000"); sleep(1500); ch("rtp (expect 0)"); loaded(6000, 6000, 3); sleep(5000); ch("new terrain, untouched");
        log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
    static void clear2() { on(() -> { try { ((java.util.Map<?, ?>) get(module("Light Finder"), "changes")).clear(); } catch (Throwable e) { log("FAIL " + e); } }); sleep(100); }
    static void reveal(String n) { // the server shows light it kept to itself
        on(() -> { try { Object m = module("Light Finder"); Object level = get(m, "trackedLevel"); java.util.Map<Long, Object> known = (java.util.Map<Long, Object>) get(m, "known");
            java.lang.reflect.Method cmp = null, snap = null; for (java.lang.reflect.Method x : m.getClass().getDeclaredMethods()) { x.setAccessible(true); if (x.getName().equals("compare")) cmp = x; if (x.getName().equals("snapshot")) snap = x; }
            java.lang.reflect.Constructor<?> c = cmp.getParameterTypes()[1].getDeclaredConstructors()[0]; c.setAccessible(true); int k = 0;
            for (long key : new java.util.ArrayList<>(known.keySet())) { int cx = (int) key, cz = (int) (key >> 32); Object now = snap.invoke(null, level, cx, cz); java.util.Map<Integer, byte[]> real = (java.util.Map<Integer, byte[]>) get(now, "sections");
                boolean lit = false; for (byte[] b : real.values()) for (byte v : b) lit |= v != 0; if (!lit) continue; k++; java.util.Map<Integer, byte[]> old = (java.util.Map<Integer, byte[]>) get(known.get(key), "sections"); old.replaceAll((a, b) -> new byte[2048]);
                cmp.invoke(m, level, c.newInstance(cx, cz, false, real), System.currentTimeMillis() + 0L); }
            log(n + ": " + k + " lit chunks shown at once, suspects " + ((java.util.List<?>) get(m, "suspects")).size()); } catch (Throwable e) { log("FAIL " + e); } });
        sleep(2500); ch(n); clear();
    }
    static void nature() {
        en("Light Finder"); on(() -> { try { Object s = get(module("Light Finder"), "mode"); s.getClass().getMethod("set", String.class).invoke(s, "Changes"); } catch (Throwable e) { log("FAIL " + e); } });
        if (System.getProperty("probe.base").contains("natr")) { cmd("tp Probe 6000 90 6000"); sleep(1500); loaded(6000, 6000, 3); sleep(3000); ch("new terrain (0)"); for (int y = -4; y <= 0; y++) for (int d = -1; d <= 1; d++) seen(6056 + d, y, 5988); reveal("reveal, natural terrain (0)"); log("DONE"); sleep(300); Runtime.getRuntime().halt(0); }
        cmd("tp Probe 3016 70 3016 -90 25"); sleep(1500); loaded(3008, 3008, 3);
        for (int d = 0; d <= 6; d++) { int x = 3016 + d * 16; cmd("fill " + (x - 7) + " -33 3009 " + (x + 7) + " -26 3023 stone"); cmd("fill " + (x - 6) + " -32 3010 " + (x + 6) + " -27 3022 air"); } sleep(3500); ch("rooms dug (0)"); clear();
        String[][] t = {{"glow_lichen[down=true]", "-32"}, {"cave_vines[berries=true]", "-27"}, {"lava", "-32"}, {"sea_pickle[pickles=4,waterlogged=true]", "-32"}, {"magma_block", "-32"}, {"amethyst_cluster", "-32"}};
        boolean two = System.getProperty("probe.base").contains("natt"); if (!two) for (String[] b : t) { for (int d = 0; d <= 6; d++) cmd("setblock " + (3016 + d * 16) + " " + b[1] + " 3016 " + b[0]); sleep(4000); ch(b[0] + " on (0)"); clear();
            for (int d = 0; d <= 6; d++) cmd("fill " + (3010 + d * 16) + " -32 3010 " + (3022 + d * 16) + " -27 3022 air"); sleep(b[0].equals("lava") ? 6000 : 2500); ch(b[0] + " off (0)"); clear(); }
        if (!two) { log("DONE"); sleep(300); Runtime.getRuntime().halt(0); }
        for (int d = 0; d <= 6; d++) { cmd("setblock " + (3012 + d * 16) + " -32 3012 glow_lichen[down=true]"); cmd("setblock " + (3012 + d * 16) + " -27 3020 cave_vines[berries=true]"); } sleep(2500); clear();
        for (int d = 0; d <= 6; d++) cmd("setblock " + (3019 + d * 16) + " -32 3016 torch"); sleep(3000); ch("torch next to lichen and berries (6)"); clear();
        for (int d = 0; d <= 6; d++) cmd("setblock " + (3019 + d * 16) + " -32 3016 air"); sleep(3000); ch("torch off (6)"); clear();
        for (int k = 0; k < 2; k++) { for (int d = 0; d <= 6; d++) cmd("setblock " + (3022 + d * 16) + " -32 3022 " + (k == 0 ? "redstone_torch" : "air")); sleep(3000); ch("redstone torch " + k); clear2(); }
        reveal("reveal, torches gone"); cmd("tp Probe 6000 90 6000"); sleep(1500); loaded(6000, 6000, 3); sleep(3000); ch("new terrain (0)"); reveal("reveal, natural terrain (0)");
        log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
    static void pngc(String n) { sleep(700); try { new ProcessBuilder("import", "-window", "root", "/tmp/w/lc_" + System.getProperty("probe.base") + "_" + n + ".png").start().waitFor(); } catch (Exception e) { } }
    static void chk() { on(() -> { try { Object m = module("Light Finder"); log("lit " + ((java.util.Set<?>) get(m, "lit")).size() + " of " + ((java.util.Set<?>) get(m, "scanned")).size()); call(m, "check"); } catch (Throwable e) { log("FAIL " + e); } }); sleep(200); }
    static void bool2() { on(() -> { try { Object s = get(module("Light Finder"), "mode"); s.getClass().getMethod("set", String.class).invoke(s, "Lamps"); } catch (Throwable e) { log("FAIL " + e); } }); sleep(100); }
    static void run() {
        cmd("difficulty peaceful"); cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamemode spectator Probe");
        bool("Light Finder", "ignoreTorches", Boolean.getBoolean("probe.notorch"));
        if (System.getProperty("probe.base").startsWith("lightc")) changes();
        if (System.getProperty("probe.base").startsWith("lightnat")) nature();
        bool2();
        if (System.getProperty("probe.base").equals("lightn")) {
            en("Light Finder"); for (int[] p : new int[][]{{0, 0}}) { cmd("tp Probe " + p[0] + " 80 " + p[1]); sleep(2000); loaded(p[0], p[1], 3); dump("natural " + p[0]); chk(); }
            log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
        }
        cmd("tp Probe 3008 70 3008"); sleep(2000); loaded(3008, 3008, 3);
        for (int y = -60; y < 0; y += 8) cmd("fill 2976 " + y + " 2976 3055 " + Math.min(-1, y + 4) + " 2990 stone");
        for (int x = 2976; x < 3056; x += 16) for (int z = 2976; z < 3040; z += 16) for (int y = -62; y < 0; y += 31) cmd("fill " + x + " " + y + " " + z + " " + (x + 15) + " " + (y + 30) + " " + (z + 15) + " stone");
        cmd("fill 3040 -32 3004 3048 -29 3012 air"); for (String p : new String[]{"3041 -32 3005", "3047 -32 3005", "3044 -32 3011"}) cmd("setblock " + p + " torch"); // base
        cmd("fill 2984 -40 2984 2990 -39 2990 lava"); cmd("setblock 2990 -20 3030 air"); cmd("setblock 2990 -21 3030 glowstone"); cmd("setblock 2996 -21 3030 glowstone"); // lava pool, single glowstone
        sleep(1500); cmd("tp Probe -4000 90 -4000"); sleep(6000); en("Light Finder"); sleep(1000);
        cmd("tp Probe 3008 70 3008 -90 20"); sleep(2000); loaded(3008, 3008, 3); seen(3041, -32, 3005); seen(3042, -32, 3005); seen(2985, -39, 2985); dump("surface 70, first look"); chk(); png("far"); sleep(7000); dump("surface 70 (expect base 3 torches + glowstone, no lava)");
        cmd("tp Probe 3010 -28 3008 -90 0"); sleep(2500); dump("30 m west of the base"); png("mid");
        cmd("tp Probe 3044 -12 3008 -90 0"); sleep(2500); dump("above the base"); png("above");
        cmd("tp Probe 3044 -31 3008 180 10"); sleep(2500); dump("inside (expect 100%, visited)"); png("there");
        cmd("tp Probe 3020 -30 3020 90 0"); sleep(2500); dump("left (expect glowstone as goal)"); png("next");
        bool("Light Finder", "ignoreNatural", false); sleep(5000); dump("with lava");
        bool("Light Finder", "ignoreNatural", true); cmd("setblock 3041 -32 3005 stone"); sleep(6000); dump("one torch removed");
        cmd("tp Probe 3200 70 3008"); sleep(2500); loaded(3200, 3008, 2); cmd("fill 3188 -32 2998 3214 -29 3014 air"); for (int i = 0; i < 10; i++) cmd("setblock " + (3190 + i % 5 * 5) + " -32 " + (3001 + i / 5 * 8) + (i % 2 == 0 ? " lantern" : " sea_lantern")); sleep(1000);
        cmd("tp Probe 6000 90 6000"); sleep(1200); dump("right after rtp (expect none of the old)"); sleep(5000);
        cmd("tp Probe 3200 70 3008"); sleep(2500); loaded(3200, 3008, 3); sleep(8000); dump("a base with ten lanterns, from the surface (expect 80 % or more)"); on(() -> { try { for (Object p : (List<?>) get(module("Light Finder"), "places")) log("percent " + call(p, "summary") + " " + call(p, "percent")); } catch (Throwable e) { log("FAIL " + e); } }); sleep(200);
        log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
}
