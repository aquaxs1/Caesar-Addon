package bftest;

import java.lang.reflect.*;
import java.util.List;
import net.minecraft.*;

/** Test only: enables Pay Mod, sends /pay commands and screenshots the action bar. */
public class ScProbe implements net.fabricmc.api.ClientModInitializer {
    static void log(String s) { System.out.println("[SC] " + s); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    static class_310 mc() { return class_310.method_1551(); }
    static void on(Runnable r) { mc().execute(() -> { try { r.run(); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } }); }
    static void shot(String name) { on(() -> mc().method_1507(null)); sleep(1200); try { new ProcessBuilder("import", "-window", "root", "/tmp/mcgame/sc_" + name + ".png").inheritIO().start().waitFor(); log("shot " + name); } catch (Exception e) { log("FAIL shot " + e); } }
    static Class<?> reg() throws Exception { try { return Class.forName("net.anubis.client.module.ModuleRegistry"); } catch (ClassNotFoundException e) { return Class.forName("net.caesar.client.module.ModuleRegistry"); } }
    static Object module(String name) throws Exception { return reg().getMethod("byName", String.class).invoke(null, name); }
    static void send(String c) { on(() -> { try {
        class_408 scr = new class_408("", false); mc().method_1507(scr);
        Field f = class_408.class.getDeclaredField("field_2382"); f.setAccessible(true);
        ((class_342) f.get(scr)).method_1852("/" + c);
        scr.method_25404(new class_11908(257, 28, 0));
        log("typed /" + c);
    } catch (Throwable e) { log("FAIL send " + e); e.printStackTrace(System.out); } }); }
    static void cmd(String c) {
        Object server = mc().method_1576();
        try {
            Object cm = server.getClass().getMethod("method_3734").invoke(server);
            Object src = server.getClass().getMethod("method_3739").invoke(server);
            Method exec = cm.getClass().getMethod("method_44252", Class.forName("net.minecraft.class_2168"), String.class);
            ((java.util.concurrent.Executor) server).execute(() -> { try { exec.invoke(cm, src, c); log("ran /" + c); } catch (Throwable e) { log("FAIL cmd " + e); } });
        } catch (Throwable e) { log("FAIL cmd " + e); }
    }
    static void enable(String name) { on(() -> { try { Object m = module(name); log(name + " " + (m == null ? "MISSING" : "ok")); m.getClass().getMethod("setEnabled", boolean.class).invoke(m, true); } catch (Throwable e) { log("FAIL enable " + e); } }); }
    static void rows(String tag) { on(() -> { try {
        class_269 sb = mc().field_1687.method_8428();
        { class_266 t = sb.method_1170("test"); log(tag + " test.board==world.board " + (t != null && t.method_1117() == sb) + " ; slot=" + (sb.method_1189(class_8646.field_45157) == null ? "null" : sb.method_1189(class_8646.field_45157).method_1113())); }
        for (String on : new String[]{"test", "anubis_fs"}) { class_266 o2 = sb.method_1170(on); if (o2 == null) { log(tag + " objective " + on + " missing"); continue; } int n = 0, hidden = 0; for (class_9011 e : sb.method_1184(o2)) { n++; if (e.method_55385()) hidden++; } log(tag + " objective " + on + " entries=" + n + " hidden=" + hidden); }
        class_266 obj = sb.method_1189(class_8646.field_45157);
        if (obj == null) { log(tag + " no sidebar"); return; }
        StringBuilder out = new StringBuilder(tag + " [" + obj.method_1113() + "] title=" + obj.method_1114().getString());
        for (class_9011 e : sb.method_1184(obj)) {
            if (e.method_55385()) continue;
            String name = class_268.method_1142(sb.method_1164(e.comp_2127()), e.method_55387()).getString();
            String num = e.method_55386(obj.method_55380(class_9025.field_47567)).getString();
            out.append(" | ").append(name).append("=").append(num);
        }
        log(out.toString());
    } catch (Throwable t) { log("FAIL rows " + t); } }); sleep(300); }
    static void chat() {
        on(() -> { try {
            Field f = class_338.class.getDeclaredField("field_2061"); f.setAccessible(true);
            for (Object line : (List<?>) f.get(mc().field_1705.method_1743()))
                for (Field c : line.getClass().getDeclaredFields()) if (class_2561.class.isAssignableFrom(c.getType())) { c.setAccessible(true); log("chat: " + ((class_2561) c.get(line)).getString()); }
        } catch (Throwable e) { log("FAIL chat " + e); } });
    }
    @Override public void onInitializeClient() { Thread t = new Thread(ScProbe::main0); t.setDaemon(true); t.start(); }
    static void main0() {
        sleep(Long.getLong("probe.delay", 15000));
        on(() -> { try { Class.forName("net.minecraft.class_525").getMethod("method_31130", class_310.class, Runnable.class).invoke(null, mc(), (Runnable) () -> {}); } catch (Throwable e) { log("FAIL w1 " + e); } });
        sleep(8000);
        on(() -> { try { Method m = class_525.class.getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(mc().field_1755); } catch (Throwable e) { log("FAIL w2 " + e); } });
        for (int i = 0; i < 180 && mc().field_1724 == null; i++) sleep(1000);
        sleep(6000);
        enable("Pay Mod"); on(() -> { try { log("scoreboard module present: " + (module("Scoreboard Mod") != null)); } catch (Throwable t) { log("FAIL " + t); } });
        cmd("scoreboard objectives add test dummy {\"text\":\"Caesar SMP\"}");
        cmd("scoreboard players set Money test 1000");
        cmd("scoreboard players set Kills test 7");
        cmd("scoreboard players set Shards test 33");
        sleep(500); cmd("scoreboard objectives setdisplay sidebar test");
        sleep(2500);
        rows("start"); cmd("scoreboard players set Kills test 8"); sleep(1500); rows("after server update"); shot("a");
        send("sb set money 1b"); sleep(1500); rows("set 1b");
        for (int i = 0; i < 4; i++) { send("pay Steve 30m"); sleep(1500); rows("pay " + (i + 1)); }
         chat(); sleep(800);
        log("DONE");
    }
}
