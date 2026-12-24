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
    static void png(String n) { sleep(1200); try { new ProcessBuilder("import", "-window", "root", "/tmp/w/light_" + n + ".png").start().waitFor(); } catch (Exception e) { } }
    static void seen(int x, int y, int z) { on(() -> log("client sees " + mc().field_1687.method_8320(new net.minecraft.class_2338(x, y, z)) + " light " + mc().field_1687.method_8314(net.minecraft.class_1944.field_9282, new net.minecraft.class_2338(x, y, z)))); sleep(150); }
    static void loaded(int bx, int bz, int r) { long t0 = System.currentTimeMillis(); int n = 0; for (int i = 0; i < 80; i++) { n = 0; try { for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (mc().field_1687.method_2935().method_12123((bx >> 4) + x, (bz >> 4) + z)) n++; } catch (Throwable e) { } if (n == (2 * r + 1) * (2 * r + 1)) break; sleep(500); } log("loaded " + n + " chunks in " + (System.currentTimeMillis() - t0) + " ms"); sleep(4000); }
    static void chk() { on(() -> { try { Object m = module("Light Finder"); log("lit " + ((java.util.Set<?>) get(m, "lit")).size() + " of " + ((java.util.Set<?>) get(m, "scanned")).size()); call(m, "check"); } catch (Throwable e) { log("FAIL " + e); } }); sleep(200); }
    static void run() {
        cmd("difficulty peaceful"); cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamemode spectator Probe");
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
        cmd("tp Probe 3008 70 3008 -90 20"); sleep(2000); loaded(3008, 3008, 3); seen(3041, -32, 3005); seen(3042, -32, 3005); seen(2985, -39, 2985); dump("surface 70 (expect base 3 torches + glowstone, no lava)"); chk(); png("far");
        cmd("tp Probe 3010 -28 3008 -90 0"); sleep(2500); dump("30 m west of the base"); png("mid");
        cmd("tp Probe 3044 -12 3008 -90 0"); sleep(2500); dump("above the base"); png("above");
        cmd("tp Probe 3044 -31 3008 180 10"); sleep(2500); dump("inside (expect 100%, visited)"); png("there");
        cmd("tp Probe 3020 -30 3020 90 0"); sleep(2500); dump("left (expect glowstone as goal)"); png("next");
        bool("Light Finder", "ignoreNatural", false); sleep(5000); dump("with lava");
        bool("Light Finder", "ignoreNatural", true); cmd("setblock 3041 -32 3005 stone"); sleep(6000); dump("one torch removed");
        cmd("tp Probe 6000 90 6000"); sleep(1200); dump("right after rtp (expect none of the old)"); sleep(300);
        log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
}
