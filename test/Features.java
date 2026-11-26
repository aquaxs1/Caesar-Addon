package caesartest;

import java.lang.reflect.*;
import java.util.List;
import net.minecraft.*;

/** Test-only: drives the new Caesar modules in a singleplayer world and takes screenshots. */
final class Features {
    static void log(String s) { System.out.println("[FEAT] " + s); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    static class_310 mc() { return class_310.method_1551(); }
    static void on(Runnable r) { mc().execute(() -> { try { r.run(); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } }); }
    static void shot(String name) {
        try { new ProcessBuilder("import", "-window", "root", "/tmp/mcgame/f_" + name + ".png").inheritIO().start().waitFor(); log("shot " + name); } catch (Exception e) { log("FAIL shot " + e); }
    }
    static Class<?> reg() throws Exception {
        try { return Class.forName("net.anubis.client.module.ModuleRegistry"); } catch (ClassNotFoundException e) { return Class.forName("net.caesar.client.module.ModuleRegistry"); }
    }
    static Object module(String name) throws Exception { return reg().getMethod("byName", String.class).invoke(null, name); }
    static void enable(String name) {
        try { Object m = module(name); if (m == null) { log("MISSING " + name); return; } m.getClass().getMethod("setEnabled", boolean.class).invoke(m, true); log("enabled " + name + " = " + m.getClass().getMethod("isEnabled").invoke(m)); } catch (Throwable e) { log("FAIL enable " + name + " " + e); }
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
    static void hover(class_465<?> screen, class_1735 slot) throws Exception {
        double scale = (double) mc().method_22683().method_4480() / screen.field_22789;
        int gx = f(class_465.class, "field_2776").getInt(screen) + slot.field_7873 + 8, gy = f(class_465.class, "field_2800").getInt(screen) + slot.field_7872 + 8;
        Field fx = class_312.class.getDeclaredField("field_1795"), fy = class_312.class.getDeclaredField("field_1794");
        fx.setAccessible(true); fy.setAccessible(true);
        fx.setDouble(mc().field_1729, gx * scale); fy.setDouble(mc().field_1729, gy * scale);
    }
    static Field f(Class<?> c, String n) throws Exception { Field x = c.getDeclaredField(n); x.setAccessible(true); return x; }

    static void run() {
        on(() -> { for (String n : new String[]{"Shulker Preview", "AH Price History", "Logout Spots", "Death Point"}) enable(n); });
        cmd("give Tester shulker_box[container=[{slot:0,item:{id:\"diamond\",count:5}},{slot:4,item:{id:\"golden_apple\",count:3}},{slot:13,item:{id:\"netherite_ingot\",count:1}},{slot:26,item:{id:\"ender_pearl\",count:16}}]]");
        cmd("time set day");
        sleep(2500);
        on(() -> { class_490 s = new class_490(mc().field_1724); mc().method_1507(s); });
        sleep(1500);
        on(() -> { try {
            class_465<?> s = (class_465<?>) mc().field_1755;
            for (class_1735 sl : s.method_17577().field_7761) if (sl.method_7677().method_7909() == class_1802.field_8545) { hover(s, sl); log("hover shulker slot"); break; }
        } catch (Throwable e) { log("FAIL hover " + e); } });
        sleep(1500); shot("shulker");
        // fake auction house
        on(() -> { try {
            class_1277 inv = new class_1277(27);
            double[] prices = {1200, 1500, 1300, 1250, 1400, 1350};
            for (int i = 0; i < prices.length; i++) {
                class_1799 st = new class_1799(class_1802.field_8477, 1);
                st.method_57379(class_9334.field_49632, new class_9290(List.of(class_2561.method_43470("Seller: Bob" + i), class_2561.method_43470("Price: $" + (prices[i] / 1000.0) + "K"))));
                inv.method_5447(i, st);
            }
            class_1799 cheap = new class_1799(class_1802.field_8477, 2);
            cheap.method_57379(class_9334.field_49632, new class_9290(List.of(class_2561.method_43470("Seller: Cheap"), class_2561.method_43470("Price: $1.8K"))));
            inv.method_5447(10, cheap);
            class_1707 h = class_1707.method_19245(1, mc().field_1724.method_31548(), inv);
            mc().method_1507(new class_476(h, mc().field_1724.method_31548(), class_2561.method_43470("Auction House (Page 1)")));
            log("fake AH open");
        } catch (Throwable e) { log("FAIL ah " + e); e.printStackTrace(System.out); } });
        sleep(2500);
        on(() -> { try { class_465<?> s = (class_465<?>) mc().field_1755; hover(s, s.method_17577().field_7761.get(10)); } catch (Throwable e) { log("FAIL hover2 " + e); } });
        sleep(1500); shot("ah");
        on(() -> { try { class_465<?> s = (class_465<?>) mc().field_1755; List<class_2561> tt = s.method_17577().field_7761.get(10).method_7677().method_7950(class_1792.class_9635.field_51353, mc().field_1724, class_1836.field_41070); for (class_2561 t : tt) log("tooltip: " + t.getString()); } catch (Throwable e) { log("FAIL tt " + e); } });
        sleep(500);
        on(() -> mc().method_1507(null));
        sleep(500);
        cmd("kill Tester");
        sleep(2500); shot("dead");
        on(() -> mc().field_1724.method_7331());
        sleep(3000);
        cmd("tp Tester ~25 ~ ~ 90 10");
        sleep(3000); shot("deathpoint");
        // region map
        on(() -> { try {
            for (Object m : (java.util.Collection<?>) reg().getMethod("all").invoke(null)) if (m.getClass().getSimpleName().equals("RegionMapModule")) { m.getClass().getMethod("setEnabled", boolean.class).invoke(m, true); log("region map " + m.getClass().getMethod("name").invoke(m)); }
        } catch (Throwable e) { log("FAIL region " + e); } });
        sleep(2000); shot("region_closed");
        on(() -> { try { Class<?> r; try { r = Class.forName("net.anubis.client.gui.RegionMapRenderer"); } catch (ClassNotFoundException e) { r = Class.forName("net.caesar.client.gui.RegionMapRenderer"); }
            r.getMethod("setExpanded", boolean.class).invoke(null, !(boolean) r.getMethod("expanded").invoke(null)); log("region toggled -> " + r.getMethod("expanded").invoke(null)); } catch (Throwable e) { log("FAIL toggle " + e); } });
        sleep(2000); shot("region_toggled");
        log("done");
    }
}
