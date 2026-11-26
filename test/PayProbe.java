package bftest;

import java.lang.reflect.*;
import java.util.List;
import net.minecraft.*;

/** Test only: enables Pay Mod, sends /pay commands and screenshots the action bar. */
public class PayProbe implements net.fabricmc.api.ClientModInitializer {
    static void log(String s) { System.out.println("[PAY] " + s); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    static class_310 mc() { return class_310.method_1551(); }
    static void on(Runnable r) { mc().execute(() -> { try { r.run(); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } }); }
    static void shot(String name) { try { new ProcessBuilder("import", "-window", "root", "/tmp/mcgame/pay_" + name + ".png").inheritIO().start().waitFor(); log("shot " + name); } catch (Exception e) { log("FAIL shot " + e); } }
    static Class<?> reg() throws Exception { try { return Class.forName("net.anubis.client.module.ModuleRegistry"); } catch (ClassNotFoundException e) { return Class.forName("net.caesar.client.module.ModuleRegistry"); } }
    static Object module(String name) throws Exception { return reg().getMethod("byName", String.class).invoke(null, name); }
    static void send(String c) { on(() -> { try {
        class_408 scr = new class_408("", false); mc().method_1507(scr);
        Field f = class_408.class.getDeclaredField("field_2382"); f.setAccessible(true);
        ((class_342) f.get(scr)).method_1852("/" + c);
        scr.method_25404(new class_11908(257, 28, 0));
        log("typed /" + c);
    } catch (Throwable e) { log("FAIL send " + e); e.printStackTrace(System.out); } }); }
    static void chat() {
        on(() -> { try {
            Field f = class_338.class.getDeclaredField("field_2061"); f.setAccessible(true);
            for (Object line : (List<?>) f.get(mc().field_1705.method_1743()))
                for (Field c : line.getClass().getDeclaredFields()) if (class_2561.class.isAssignableFrom(c.getType())) { c.setAccessible(true); log("chat: " + ((class_2561) c.get(line)).getString()); }
        } catch (Throwable e) { log("FAIL chat " + e); } });
    }
    @Override public void onInitializeClient() { Thread t = new Thread(PayProbe::main0); t.setDaemon(true); t.start(); }
    static void main0() {
        sleep(Long.getLong("probe.delay", 15000));
        on(() -> { try { Class.forName("net.minecraft.class_525").getMethod("method_31130", class_310.class, Runnable.class).invoke(null, mc(), (Runnable) () -> {}); } catch (Throwable e) { log("FAIL w1 " + e); } });
        sleep(8000);
        on(() -> { try { Method m = class_525.class.getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(mc().field_1755); } catch (Throwable e) { log("FAIL w2 " + e); } });
        for (int i = 0; i < 180 && mc().field_1724 == null; i++) sleep(1000);
        sleep(6000);
        on(() -> { try { Object m = module("Pay Mod"); log("module " + (m == null ? "MISSING" : m.getClass().getName())); m.getClass().getMethod("setEnabled", boolean.class).invoke(m, true); log("enabled " + m.getClass().getMethod("isEnabled").invoke(m)); } catch (Throwable e) { log("FAIL enable " + e); } });
        sleep(1000);
        send("pay Steve 2m");
        sleep(1500);
        shot("a");
        send("pay Notch 1.5k");
        sleep(800);
        send("pay Bad");
        sleep(800);
        shot("b");
        send("pay Alex 750");
        sleep(800);
        chat();
        sleep(1000);
        log("DONE");
    }
}
