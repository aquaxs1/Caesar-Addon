package bftest;

import java.lang.reflect.*;
import java.util.List;
import net.minecraft.*;

/** Test only: checks the 2.1.1 fixes (panel click, list limit, hidden menus, seed button, far marks). */
public class FixProbe implements net.fabricmc.api.ClientModInitializer {
    static int x0, y0, z0;
    static void log(String s) { System.out.println("[FIX] " + s); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    static class_310 mc() { return class_310.method_1551(); }
    static <T> T call(java.util.concurrent.Callable<T> c) {
        java.util.concurrent.CompletableFuture<T> f = new java.util.concurrent.CompletableFuture<>();
        mc().execute(() -> { try { f.complete(c.call()); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); f.complete(null); } });
        try { return f.get(20, java.util.concurrent.TimeUnit.SECONDS); } catch (Exception e) { log("FAIL wait " + e); return null; }
    }
    static void shot(String name) { sleep(1500); try { new ProcessBuilder("import", "-window", "root", "/tmp/mcgame/fix_" + name + ".png").inheritIO().start().waitFor(); log("shot " + name); } catch (Exception e) { log("FAIL shot " + e); } }
    static Class<?> reg() throws Exception { return Class.forName("net.caesar.client.module.ModuleRegistry"); }
    static Object module(String name) throws Exception { return reg().getMethod("byName", String.class).invoke(null, name); }
    static Object setting(Object m, String name) throws Exception {
        for (Object s : (List<?>) m.getClass().getMethod("settings").invoke(m)) if (name.equals(s.getClass().getMethod("name").invoke(s))) return s;
        throw new IllegalStateException("no setting " + name);
    }
    static Object field(Object o, String name) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) { try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) { } }
        throw new NoSuchFieldException(name);
    }
    static Object stat(String cls, String method, Class<?>[] types, Object... args) throws Exception {
        Method m = Class.forName(cls).getDeclaredMethod(method, types); m.setAccessible(true); return m.invoke(null, args);
    }
    static final String P = "net.caesar.addon.advanced.modules.";
    static void cmd(String c) {
        Object server = mc().method_1576();
        try {
            Object cm = server.getClass().getMethod("method_3734").invoke(server);
            Object src = server.getClass().getMethod("method_3739").invoke(server);
            Method exec = cm.getClass().getMethod("method_44252", Class.forName("net.minecraft.class_2168"), String.class);
            ((java.util.concurrent.Executor) server).execute(() -> { try { exec.invoke(cm, src, c); } catch (Throwable e) { log("FAIL cmd " + c + " " + e); } });
        } catch (Throwable e) { log("FAIL cmd " + e); }
        sleep(200);
    }
    static void dumpChat() {
        call(() -> {
            Field f = class_338.class.getDeclaredField("field_2061"); f.setAccessible(true);
            for (Object line : (List<?>) f.get(mc().field_1705.method_1743()))
                for (Field c : line.getClass().getDeclaredFields()) if (class_2561.class.isAssignableFrom(c.getType())) { c.setAccessible(true); log("chat: " + ((class_2561) c.get(line)).getString()); }
            return null;
        });
    }
    @Override public void onInitializeClient() { Thread t = new Thread(FixProbe::main0); t.setDaemon(true); t.start(); }

    static void main0() { try { main1(); } catch (Throwable t) { log("FAIL " + t); t.printStackTrace(System.out); System.exit(1); } }
    static void main1() throws Exception {
        sleep(Long.getLong("probe.delay", 20000));
        mc().execute(() -> { try { Class.forName("net.minecraft.class_525").getMethod("method_31130", class_310.class, Runnable.class).invoke(null, mc(), (Runnable) () -> {}); } catch (Throwable e) { log("FAIL w1 " + e); } });
        sleep(8000);
        mc().execute(() -> { try { Method m = class_525.class.getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(mc().field_1755); } catch (Throwable e) { log("FAIL w2 " + e); } });
        for (int i = 0; i < 240 && mc().field_1724 == null; i++) sleep(1000);
        sleep(6000);
        class_2338 p = mc().field_1724.method_24515();
        x0 = p.method_10263(); y0 = p.method_10264(); z0 = p.method_10260();
        log("spawn " + x0 + " " + y0 + " " + z0);
        cmd("gamemode creative @p"); cmd("time set 6000"); cmd("gamerule doDaylightCycle false");

        // B. Sniper Auto Price + Flipper Hold mode
        log("B1 " + call(() -> {
            Object m = module("AH Sniper");
            StringBuilder names = new StringBuilder();
            for (Object st : (List<?>) m.getClass().getMethod("settings").invoke(m)) names.append(st.getClass().getMethod("name").invoke(st)).append(", ");
            Object auto = setting(m, "Auto Price");
            auto.getClass().getMethod("set", boolean.class).invoke(auto, true);
            m.getClass().getMethod("setEnabled", boolean.class).invoke(m, true);
            return "settings: " + names;
        }));
        sleep(14000);
        log("B2 " + call(() -> { Object m = module("AH Sniper"); return "sniper enabled after failed AH: " + m.getClass().getMethod("isEnabled").invoke(m); }));
        log("B3 " + call(() -> {
            Object m = module("Auction Flipper");
            Object mode = setting(m, "Mode");
            return "flipper modes: " + mode.getClass().getMethod("modes").invoke(mode);
        }));
        call(() -> { Object m = module("Auction Flipper"); Object mode = setting(m, "Mode"); mode.getClass().getMethod("set", String.class).invoke(mode, "Hold");
            Object it = setting(m, "Items"); it.getClass().getMethod("clear").invoke(it); it.getClass().getMethod("addValue", String.class).invoke(it, "minecraft:elytra");
            m.getClass().getMethod("setEnabled", boolean.class).invoke(m, true); return null; });
        sleep(3000);
        shot("B4_hold_hud");
        sleep(9000);
        FixProbe.class.getDeclaredMethod("dumpChat").invoke(null);
        log("DONE"); sleep(1000); System.exit(0);
    }
}
