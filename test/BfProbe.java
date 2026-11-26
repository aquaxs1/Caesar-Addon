package bftest;

import java.lang.reflect.*;
import java.util.List;
import net.minecraft.*;

/** Test only: builds a fake base with an activated spawner plus an untouched spawner and drives Base Finder. */
public class BfProbe implements net.fabricmc.api.ClientModInitializer {
    static void log(String s) { System.out.println("[BF] " + s); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    static class_310 mc() { return class_310.method_1551(); }
    static void on(Runnable r) { mc().execute(() -> { try { r.run(); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } }); }
    static void shot(String name) { try { new ProcessBuilder("import", "-window", "root", "/tmp/mcgame/bf_" + name + ".png").inheritIO().start().waitFor(); log("shot " + name); } catch (Exception e) { log("FAIL shot " + e); } }
    static Class<?> reg() throws Exception { try { return Class.forName("net.anubis.client.module.ModuleRegistry"); } catch (ClassNotFoundException e) { return Class.forName("net.caesar.client.module.ModuleRegistry"); } }
    static Object module(String name) throws Exception { return reg().getMethod("byName", String.class).invoke(null, name); }
    static void action(String mod, String name) {
        on(() -> { try { Object m = module(mod);
            for (Object st : (List<?>) m.getClass().getMethod("settings").invoke(m))
                if (st.getClass().getSimpleName().equals("ActionSetting") && st.getClass().getMethod("name").invoke(st).equals(name)) { st.getClass().getMethod("run").invoke(st); log("action " + name); }
        } catch (Throwable e) { log("FAIL action " + e); } });
    }
    static void cmd(String c) {
        Object server = mc().method_1576();
        try {
            Object cm = server.getClass().getMethod("method_3734").invoke(server);
            Object src = server.getClass().getMethod("method_3739").invoke(server);
            Method exec = cm.getClass().getMethod("method_44252", Class.forName("net.minecraft.class_2168"), String.class);
            ((java.util.concurrent.Executor) server).execute(() -> { try { exec.invoke(cm, src, c); log("ran /" + c); } catch (Throwable e) { log("FAIL cmd " + e); } });
        } catch (Throwable e) { log("FAIL cmd " + e); }
    }

    @Override public void onInitializeClient() {
        Thread t = new Thread(BfProbe::main0); t.setDaemon(true); t.start();
    }

    static void main0() {
        sleep(Long.getLong("probe.delay", 15000));
        on(() -> { try { Class.forName("net.minecraft.class_525").getMethod("method_31130", class_310.class, Runnable.class).invoke(null, mc(), (Runnable) () -> {}); log("create world screen"); } catch (Throwable e) { log("FAIL w1 " + e); } });
        sleep(8000);
        on(() -> { try { Method m = class_525.class.getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(mc().field_1755); log("createLevel"); } catch (Throwable e) { log("FAIL w2 " + e); e.printStackTrace(System.out); } });
        for (int i = 0; i < 180 && mc().field_1724 == null; i++) sleep(1000);
        sleep(6000);
        int[] p = new int[2];
        on(() -> { p[0] = mc().field_1724.method_31477(); p[1] = mc().field_1724.method_31479(); log("player at " + p[0] + " " + p[1]); });
        sleep(1000);
        int x = p[0], z = p[1];
        int bx = x + 40, bz = z + 8, by = -30;
        cmd("gamerule doDaylightCycle false"); cmd("time set day");
        // fake base: activated spawner (Delay != 20), storage, shulker, ender chest, bed, sign, item frame, concrete
        cmd("fill " + (bx - 4) + " " + by + " " + (bz - 4) + " " + (bx + 4) + " " + (by + 4) + " " + (bz + 4) + " air");
        cmd("fill " + (bx - 4) + " " + (by - 1) + " " + (bz - 4) + " " + (bx + 4) + " " + (by - 1) + " " + (bz + 4) + " white_concrete");
        cmd("setblock " + bx + " " + by + " " + bz + " spawner{Delay:5s,SpawnData:{entity:{id:\"minecraft:zombie\"}}}");
        cmd("setblock " + (bx + 2) + " " + by + " " + bz + " chest");
        cmd("setblock " + (bx + 3) + " " + by + " " + bz + " chest");
        cmd("setblock " + (bx - 2) + " " + by + " " + bz + " shulker_box");
        cmd("setblock " + (bx - 3) + " " + by + " " + bz + " ender_chest");
        cmd("setblock " + bx + " " + by + " " + (bz + 3) + " hopper");
        cmd("setblock " + (bx + 1) + " " + by + " " + (bz - 3) + " oak_sign");
        cmd("setblock " + (bx - 1) + " " + by + " " + (bz - 3) + " torch");
        cmd("summon item_frame " + (bx + 1) + " " + (by + 1) + " " + (bz + 4) + " {Facing:2b}");
        // control: untouched spawner far away in another chunk, nothing else around it
        int ux = x - 56, uz = z - 40;
        cmd("setblock " + ux + " -40 " + uz + " spawner{SpawnData:{entity:{id:\"minecraft:skeleton\"}}}");
        sleep(4000);
        on(() -> { try { Object m = module("Base Finder"); log("module " + (m == null ? "MISSING" : m.getClass().getName())); m.getClass().getMethod("setEnabled", boolean.class).invoke(m, false); m.getClass().getMethod("setEnabled", boolean.class).invoke(m, true); log("enabled " + m.getClass().getMethod("isEnabled").invoke(m)); } catch (Throwable e) { log("FAIL enable " + e); } });
        // grown amethyst three chunks away (growth scan) and buds appearing far away (live growth)
        int gx = x - 48, gz = z + 48;
        cmd("fill " + gx + " 119 " + gz + " " + (gx + 4) + " 119 " + (gz + 4) + " smooth_basalt");
        cmd("fill " + gx + " 120 " + gz + " " + (gx + 4) + " 120 " + (gz + 4) + " amethyst_cluster");
        sleep(66000);
        int lx = x + 8, lz = z - 224;
        cmd("fill " + lx + " 119 " + lz + " " + (lx + 2) + " 119 " + lz + " stone");
        sleep(1500);
        for (int i = 0; i < 3; i++) { cmd("setblock " + (lx + i) + " 120 " + lz + " small_amethyst_bud"); sleep(400); }
        sleep(14000);
        action("Base Finder", "Print List");
        sleep(1500);
        on(() -> { try {
            Field f = class_338.class.getDeclaredField("field_2061"); f.setAccessible(true);
            for (Object line : (List<?>) f.get(mc().field_1705.method_1743())) {
                for (Field c : line.getClass().getDeclaredFields()) if (class_2561.class.isAssignableFrom(c.getType())) { c.setAccessible(true); log("chat: " + ((class_2561) c.get(line)).getString()); }
            }
        } catch (Throwable e) { log("FAIL chat " + e); } });
        // look toward the base so labels show
        on(() -> { mc().field_1724.method_36456((float) Math.toDegrees(Math.atan2(-40, 8))); mc().field_1724.method_36457(55f); });
        sleep(3000);
        shot(System.getProperty("shot","base"));
        sleep(500);
        try { java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("caesar/base-finder");
            try (var s = java.nio.file.Files.list(dir)) { s.forEach(f -> { try { log("log " + f.getFileName() + ":\n" + java.nio.file.Files.readString(f)); } catch (Exception e) {} }); } } catch (Exception e) { log("no log dir " + e); }
        log("DONE");
    }
}
