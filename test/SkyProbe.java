package bftest;

import java.lang.reflect.*;
import java.util.List;
import net.minecraft.*;

/** Test only: builds a stepped water pool and screenshots Custom Sky and Realistic Water. */
public class SkyProbe implements net.fabricmc.api.ClientModInitializer {
    static int x0, z0;
    static void log(String s) { System.out.println("[SKY] " + s); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    static class_310 mc() { return class_310.method_1551(); }
    static void on(Runnable r) { mc().execute(() -> { try { r.run(); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } }); }
    static void shot(String name) { sleep(2500); try { new ProcessBuilder("import", "-window", "root", "/tmp/mcgame/sky_" + name + ".png").inheritIO().start().waitFor(); log("shot " + name + " fps=" + mc().method_47599()); } catch (Exception e) { log("FAIL shot " + e); } }
    static Class<?> reg() throws Exception { try { return Class.forName("net.caesar.client.module.ModuleRegistry"); } catch (ClassNotFoundException e) { return Class.forName("net.anubis.client.module.ModuleRegistry"); } }
    static Object module(String name) throws Exception { return reg().getMethod("byName", String.class).invoke(null, name); }
    static boolean enabled(String name) { try { Object m = module(name); return m != null && (Boolean) m.getClass().getMethod("isEnabled").invoke(m); } catch (Throwable e) { log("FAIL enabled " + e); return false; } }
    static void enable(String name, boolean v) { on(() -> { try { Object m = module(name); log(name + " " + (m == null ? "MISSING" : "-> " + v)); m.getClass().getMethod("setEnabled", boolean.class).invoke(m, v); } catch (Throwable e) { log("FAIL enable " + name + " " + e); e.printStackTrace(System.out); } }); sleep(400); }
    static void set(String name, String setting, String value) { on(() -> { try {
        Object m = module(name);
        for (Object s : (List<?>) m.getClass().getMethod("settings").invoke(m)) {
            if (setting.equals(s.getClass().getMethod("name").invoke(s))) {
                Method modes = s.getClass().getMethod("modes");
                log(name + "." + setting + " modes=" + modes.invoke(s) + " -> " + value);
                s.getClass().getMethod("set", String.class).invoke(s, value);
                return;
            }
        }
        log("FAIL no setting " + setting);
    } catch (Throwable e) { log("FAIL set " + e); e.printStackTrace(System.out); } }); sleep(400); }
    static void cmd(String c) {
        Object server = mc().method_1576();
        try {
            Object cm = server.getClass().getMethod("method_3734").invoke(server);
            Object src = server.getClass().getMethod("method_3739").invoke(server);
            Method exec = cm.getClass().getMethod("method_44252", Class.forName("net.minecraft.class_2168"), String.class);
            ((java.util.concurrent.Executor) server).execute(() -> { try { exec.invoke(cm, src, c); log("ran /" + c); } catch (Throwable e) { log("FAIL cmd " + c + " " + e); } });
        } catch (Throwable e) { log("FAIL cmd " + e); }
        sleep(150);
    }
    static void view(double x, double y, double z, float yaw, float pitch) { cmd("tp @p " + x + " " + y + " " + z + " " + yaw + " " + pitch); sleep(1500); }
    static void chat() {
        on(() -> { try {
            Field f = class_338.class.getDeclaredField("field_2061"); f.setAccessible(true);
            for (Object line : (List<?>) f.get(mc().field_1705.method_1743()))
                for (Field c : line.getClass().getDeclaredFields()) if (class_2561.class.isAssignableFrom(c.getType())) { c.setAccessible(true); log("chat: " + ((class_2561) c.get(line)).getString()); }
        } catch (Throwable e) { log("FAIL chat " + e); } });
        sleep(300);
    }
    static void hud(boolean hidden) { on(() -> { try { Field f = class_315.class.getField("field_1842"); f.setBoolean(mc().field_1690, hidden); } catch (Throwable e) { log("FAIL hud " + e); } }); }
    @Override public void onInitializeClient() { Thread t = new Thread(SkyProbe::main0); t.setDaemon(true); t.start(); }

    static void dusk() {
        enable("Realistic Water", true); set("Realistic Water", "Style", "Tropical");
        cmd("time set 12600"); view(x0 - 30.5, 172, z0 + 0.5, 90, -8); sleep(4000); shot("d1_vanilla_dusk_west");
        enable("Custom Sky", true); sleep(7000); shot("d2_clearday_dusk_glow");
        set("Custom Sky", "Sunset Glow", "off"); sleep(1500);
        on(() -> { try { Object m = module("Custom Sky"); for (Object s : (List<?>) m.getClass().getMethod("settings").invoke(m)) if ("Sunset Glow".equals(s.getClass().getMethod("name").invoke(s))) { s.getClass().getMethod("set", boolean.class).invoke(s, false); log("glow off"); } } catch (Throwable e) { log("FAIL glow " + e); } });
        sleep(1500); shot("d3_clearday_dusk_noglow");
        on(() -> { try { Object m = module("Custom Sky"); for (Object s : (List<?>) m.getClass().getMethod("settings").invoke(m)) if ("Sunset Glow".equals(s.getClass().getMethod("name").invoke(s))) { s.getClass().getMethod("set", boolean.class).invoke(s, true); log("glow on"); } } catch (Throwable e) { log("FAIL glow " + e); } });
        cmd("time set 23300"); view(x0 - 30.5, 172, z0 + 0.5, -90, -8); sleep(3000); shot("d4_clearday_dawn_east");
        cmd("time set 12600"); set("Custom Sky", "Day Sky", "Sunset"); sleep(8000); view(x0 - 30.5, 172, z0 + 0.5, 90, -8); shot("d5_sunset_dusk_west");
        cmd("time set 1000"); view(x0 - 30.5, 172, z0 + 0.5, -90, 10); sleep(2000); shot("d6_sunset_morning_east");
        chat(); log("DONE"); sleep(1000); System.exit(0);
    }

    static void main0() {
        sleep(Long.getLong("probe.delay", 20000));
        on(() -> { try { Class.forName("net.minecraft.class_525").getMethod("method_31130", class_310.class, Runnable.class).invoke(null, mc(), (Runnable) () -> {}); } catch (Throwable e) { log("FAIL w1 " + e); } });
        sleep(8000);
        on(() -> { try { Method m = class_525.class.getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(mc().field_1755); } catch (Throwable e) { log("FAIL w2 " + e); } });
        for (int i = 0; i < 240 && mc().field_1724 == null; i++) sleep(1000);
        log("player " + (mc().field_1724 != null));
        sleep(5000);
        class_2338 p = mc().field_1724.method_24515();
        x0 = p.method_10263(); z0 = p.method_10260();
        log("spawn " + x0 + " " + p.method_10264() + " " + z0);
        for (String g : new String[]{"advance_time", "doDaylightCycle", "advance_weather", "doWeatherCycle"}) cmd("gamerule " + g + " false");
        cmd("weather clear"); cmd("time set 6000"); cmd("gamemode spectator @p");
        int xa = x0 - 21, xb = x0 + 21, za = z0 - 21, zb = z0 + 21;
        cmd("fill " + xa + " 150 " + za + " " + xb + " 166 " + zb + " minecraft:stone");
        cmd("fill " + (xa + 1) + " 151 " + (za + 1) + " " + (xb - 1) + " 166 " + (zb - 1) + " minecraft:water");
        int[] depths = {1, 2, 3, 4, 5, 6, 8, 10, 12, 14};
        for (int i = 0; i < depths.length; i++) {
            int x = x0 - 20 + 3 * i;
            cmd("fill " + x + " 151 " + (za + 1) + " " + (x + 2) + " " + (166 - depths[i]) + " " + (zb - 1) + " minecraft:sand");
        }
        hud(true);
        if (Boolean.getBoolean("probe.dusk")) { dusk(); return; }
        view(x0 - 30.5, 172, z0 + 0.5, -90, 15);
        sleep(8000);
        log("modules: sky=" + enabled("Custom Sky") + " water=" + enabled("Realistic Water") + " atmosphere=" + enabled("Atmosphere"));
        shot("01_vanilla_pool");
        view(x0 - 30.5, 172, z0 + 0.5, -90, -30); shot("02_vanilla_sky");

        enable("Realistic Water", true);
        view(x0 - 30.5, 172, z0 + 0.5, -90, 15); shot("03_water_natural");
        set("Realistic Water", "Style", "Tropical"); shot("04_water_tropical");
        set("Realistic Water", "Style", "Crystal"); shot("05_water_crystal");
        set("Realistic Water", "Style", "Deep Blue"); shot("06_water_deepblue");
        set("Realistic Water", "Style", "Tropical");

        enable("Custom Sky", true); sleep(6000);
        shot("07_sky_clearday_pool");
        view(x0 - 30.5, 172, z0 + 0.5, -90, -30); shot("08_sky_clearday");
        view(x0 - 30.5, 172, z0 + 0.5, 90, -30); shot("09_sky_clearday_west");
        cmd("time set 12600"); view(x0 - 30.5, 172, z0 + 0.5, 90, -8); shot("10_sky_dusk_west");
        cmd("time set 18000"); view(x0 - 30.5, 172, z0 + 0.5, -90, -45); sleep(4000); shot("11_sky_night");
        set("Custom Sky", "Night Sky", "Nebula"); sleep(8000); shot("12_sky_nebula");
        cmd("time set 6000"); set("Custom Sky", "Day Sky", "Sunset"); sleep(8000);
        view(x0 - 30.5, 172, z0 + 0.5, 90, -15); shot("13_sky_sunset_style_west");
        view(x0 - 30.5, 172, z0 + 0.5, -90, -15); shot("14_sky_sunset_style_east");
        set("Custom Sky", "Day Sky", "Clear Day"); sleep(3000);

        view(x0 + 15.5, 158, z0 + 0.5, 90, 0); sleep(9000); shot("15_underwater_tropical");
        set("Realistic Water", "Underwater View", "1.0"); shot("16_underwater_view1");
        enable("Realistic Water", false); shot("17_underwater_vanilla");

        view(x0 - 30.5, 172, z0 + 0.5, -90, 15);
        enable("Atmosphere", true); sleep(1500);
        log("after Atmosphere on: sky=" + enabled("Custom Sky") + " atmosphere=" + enabled("Atmosphere"));
        enable("Atmosphere", false);
        enable("Custom Sky", true); sleep(3000);
        log("custom sky again: sky=" + enabled("Custom Sky") + " atmosphere=" + enabled("Atmosphere"));
        enable("Custom Sky", false); shot("18_all_off");
        hud(false); sleep(500); chat();
        log("DONE"); sleep(1000); System.exit(0);
    }
}
