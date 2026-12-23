package bftest;
import java.lang.reflect.*;
import java.util.*;
import static bftest.TitleProbe.*;
import static bftest.BaseProbe.*;
/** Test only: Auto Tunnel Runner in built scenes and tunnel detection in natural terrain; signs in Base Finder. */
public class TunnelProbe {
    static void state(String t) { on(() -> { try { Object m = module("Auto Tunnel Runner"); var p = mc().field_1724; log(t + String.format(" on=%s %s step=%s/%d pos %.1f %.1f %.1f hp=%.0f bar=%s", m.getClass().getMethod("isEnabled").invoke(m), get(m, "phase"), get(m, "step"), ((List<?>) get(m, "path")).size(), p.method_23317(), p.method_23318(), p.method_23321(), p.method_6032(), get(m, "bar"))); } catch (Throwable e) { log("FAIL " + e); } }); }
    static volatile boolean on;
    static boolean running() { on(() -> { try { Object m = module("Auto Tunnel Runner"); on = (Boolean) m.getClass().getMethod("isEnabled").invoke(m); } catch (Throwable e) { log("FAIL " + e); } }); sleep(150); return on; }
    static void box() { for (int x = 0; x < 64; x += 32) for (int z = 0; z < 64; z += 32) cmd("fill " + x + " -36 " + z + " " + (x + 31) + " -6 " + (z + 31) + " deepslate"); }
    static void run() {
        String t = System.getProperty("probe.base").substring(6);
        cmd("difficulty peaceful"); cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamemode spectator Probe"); cmd("tp Probe 20.5 " + (t.equals("surface") ? "120" : "-20") + " 20.5 0 0"); sleep(5000);
        if (t.equals("natural")) {
            for (int[] at : new int[][]{{20, 20}, {1500, 1500}, {-2500, 900}, {4000, -3000}}) {
                cmd("tp Probe " + at[0] + " 0 " + at[1]); sleep(16000);
                on(() -> { try { Class<?> c = Class.forName("net.caesar.addon.advanced.modules.TunnelMap"); Constructor<?> k = c.getDeclaredConstructor(); k.setAccessible(true); Object map = k.newInstance(); Method m = null; for (Method x : c.getDeclaredMethods()) if (x.getName().equals("tick")) m = x; m.setAccessible(true); long a = System.nanoTime(), worst = 0; int n = 0; boolean done = false;
                    while (!done && n < 400) { long b = System.nanoTime(); done = (Boolean) m.invoke(map, mc().field_1687, at[0], at[1], 4, 10); worst = Math.max(worst, System.nanoTime() - b); n++; }
                    Method l = c.getDeclaredMethod("tunnels"); l.setAccessible(true); log("natural " + at[0] + "," + at[1] + " done=" + done + " ticks=" + n + " total ms=" + (System.nanoTime() - a) / 1000000 + " worst ms=" + worst / 1000000 + " tunnels=" + l.invoke(map)); } catch (Throwable e) { log("FAIL nat " + e + e.getCause()); } }); sleep(1500);
            }
            log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
        }
        if (t.equals("signs")) {
            cmd("fill 16 -30 16 31 -20 31 stone"); cmd("fill 18 -28 18 28 -26 28 air"); for (int i = 0; i < 10; i++) cmd("setblock " + (18 + i) + " -28 20 oak_sign");
            en("Base Finder"); sleep(14000);
            on(() -> { try { Object m = module("Base Finder"); for (Object f : ((Map<?, ?>) get(m, "finds")).values()) if (get(f, "why").toString().contains("sign")) log("find " + get(f, "cx") + "," + get(f, "cz") + " score " + get(f, "score") + " " + get(f, "why")); } catch (Throwable e) { log("FAIL " + e); } });
            sleep(500); log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
        }
        box(); sleep(1000);
        cmd("give Probe netherite_pickaxe[enchantments={efficiency:5}]"); cmd("give Probe diamond_shovel");
        String start = "20.5 -20 20.5 0 0"; cmd("fill 20 -20 20 20 -19 20 air");
        if ((t.equals("bend") || t.startsWith("rtp"))) { cmd("fill 10 -20 10 40 -19 10 air"); cmd("fill 40 -20 10 40 -19 40 air"); cmd("setblock 40 -20 41 chest"); }
        if (t.equals("wide")) { cmd("fill 4 -30 30 55 -28 32 air"); cmd("setblock 30 -31 31 torch"); cmd("setblock 56 -30 31 barrel"); cmd("fill 3 -30 30 3 -28 32 deepslate"); }
        if (t.equals("one")) { cmd("fill 24 -22 12 24 -22 50 air"); cmd("setblock 24 -22 51 chest"); }
        if (t.equals("none") ) { cmd("setblock 20 -20 26 lava"); cmd("setblock 21 -19 27 lava"); cmd("fill 12 -20 48 50 -19 48 air"); cmd("setblock 51 -20 48 chest"); num("Auto Tunnel Runner", "range", 16); }
        if (t.equals("surface")) { cmd("fill 6 -22 30 50 -21 30 air"); cmd("setblock 51 -22 30 chest"); cmd("setblock 5 -22 30 chest"); cmd("spreadplayers 20 20 0 1 false Probe"); start = null; }
        if (t.equals("pond")) { cmd("fill 14 -20 14 26 -18 26 air"); cmd("fill 17 -22 17 23 -21 23 water"); cmd("fill 4 -20 34 50 -19 34 air"); cmd("setblock 51 -20 34 chest"); start = "20.5 -21 20.5 0 0"; }
        if (start != null) cmd("tp Probe " + start);
        cmd("gamemode survival Probe"); cmd("effect give Probe night_vision infinite 0 true"); cmd("effect give Probe haste infinite 1 true"); sleep(3000); state("start");
        en("Auto Tunnel Runner"); int i = 0;
        for (; i < Integer.getInteger("probe.n", 30); i++) { sleep(2000); state("t" + i * 2); if (t.equals("rtp") && i >= 9 && i % 3 == 0) on(() -> { var p = mc().field_1724; StringBuilder b = new StringBuilder(); try { b.append(get(module("Auto Tunnel Runner"), "path").toString().replace("class_2338", "").replaceAll("[xyz]=", "")).append(" mining ").append(get(module("Auto Tunnel Runner"), "mining")); } catch (Throwable e) { } log("PATH " + b);
            for (int y = p.method_31478() + 2; y > p.method_31478() - 7; y--) { b = new StringBuilder("SL y" + y + " "); for (int x = -8; x <= 8; x++) { String n = net.minecraft.class_7923.field_41175.method_10221(mc().field_1687.method_8320(new net.minecraft.class_2338(p.method_31477() + x, y, p.method_31479())).method_26204()).method_12832(); b.append(String.format("%-5.5s ", n)); } log(b.toString()); } }); if (!running() && !running()) { sleep(1500); if (!running()) break; } if (i == 4 && t.startsWith("rtp")) { cmd("tp Probe " + (t.equals("rtp") ? "3000.5 120 3000.5" : "-2500.5 120 900.5")); cmd("effect give Probe slow_falling 20 1 true"); } if (i == 4) try { new ProcessBuilder("import", "-window", "root", "/tmp/w/run_" + t + ".png").start().waitFor(); } catch (Exception e) { } }
        state("end"); sleep(500); log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
}
