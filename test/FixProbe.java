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
    @Override public void onInitializeClient() { Thread t = new Thread(FixProbe::main0); t.setDaemon(true); t.start(); }

    static void main0() {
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

        // 1. Caesar Panel: a click in Integrated mode opens its settings card
        Object r1 = call(() -> {
            Object screen = Class.forName("net.caesar.client.gui.ImGuiScreen").getConstructor().newInstance();
            mc().method_1507((class_437) screen);
            return "opened";
        });
        sleep(2000);
        Object r1b = call(() -> {
            Object panel = module("Caesar Panel");
            panel.getClass().getMethod("onClick").invoke(panel);
            Object gui = field(mc().field_1755, "clickGui");
            Object open = field(gui, "settingsModule");
            return open == panel ? "PASS panel settings open" : "FAIL panel settings = " + open;
        });
        log("1 " + r1b);
        shot("1_panel");
        call(() -> { mc().method_1507(null); return null; });
        sleep(800);

        // 3. list limit + All Items
        log("3 " + call(() -> {
            Object m = module("Auction Flipper");
            Object items = setting(m, "Items");
            for (int i = 0; i < 100; i++) items.getClass().getMethod("add").invoke(items);
            int size = (Integer) items.getClass().getMethod("size").invoke(items);
            boolean more = (Boolean) items.getClass().getMethod("canAdd").invoke(items);
            List<?> all = (List<?>) stat(P + "AuctionFlipperModule", "everyItem", new Class<?>[0]);
            setting(m, "Clear Items").getClass().getMethod("run").invoke(setting(m, "Clear Items"));
            int after = (Integer) items.getClass().getMethod("size").invoke(items);
            return (size == 104 && more && after == 0 ? "PASS" : "FAIL") + " list size " + size + " canAdd " + more + ", all items " + all.size() + ", after clear " + after;
        }));
        // 2. plain-copy rule
        log("2 " + call(() -> {
            StringBuilder out = new StringBuilder(); boolean ok = true;
            for (class_1792 it : new class_1792[]{class_1802.field_8367, class_1802.field_8288, class_1802.field_8833, class_1802.field_22020, class_1802.field_8463}) {
                boolean plain = (Boolean) stat(P + "Ah", "plain", new Class<?>[]{class_1799.class, class_1792.class}, new class_1799(it), it);
                ok &= plain; out.append(it).append('=').append(plain).append(' ');
            }
            class_1799 sword = new class_1799(class_1802.field_8802);
            sword.method_57379(net.minecraft.class_9334.field_49641, Boolean.TRUE);
            boolean glinted = (Boolean) stat(P + "Ah", "plain", new Class<?>[]{class_1799.class, class_1792.class}, sword, class_1802.field_8802);
            class_1799 named = new class_1799(class_1802.field_8288);
            named.method_57379(net.minecraft.class_9334.field_49631, class_2561.method_43470("x"));
            boolean namedPlain = (Boolean) stat(P + "Ah", "plain", new Class<?>[]{class_1799.class, class_1792.class}, named, class_1802.field_8288);
            return (ok && !glinted && !namedPlain ? "PASS" : "FAIL") + " " + out + "glintSword=" + glinted + " namedTotem=" + namedPlain;
        }));

        // 4. hidden menu: open a chest without its screen, read it, then your own inventory interrupts
        int cx = x0 + 2, cy = y0, cz = z0;
        cmd("fill " + (x0 - 2) + " " + (cy - 1) + " " + (z0 - 2) + " " + (x0 + 4) + " " + (cy - 1) + " " + (z0 + 2) + " minecraft:stone");
        cmd("fill " + (x0 - 2) + " " + cy + " " + (z0 - 2) + " " + (x0 + 4) + " " + (cy + 4) + " " + (z0 + 2) + " minecraft:air");
        cmd("setblock " + cx + " " + cy + " " + cz + " minecraft:chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:5},{Slot:13b,id:\"minecraft:totem_of_undying\",count:1}]}");
        cmd("tp @p " + (x0 + 0.5) + " " + cy + " " + (z0 + 0.5) + " -90 30");
        sleep(1500);
        Runnable openChest = () -> {
            class_746 me = mc().field_1724;
            class_2338 pos = new class_2338(cx, cy, cz);
            mc().field_1761.method_2896(me, class_1268.field_5808, new class_3965(class_243.method_24953(pos), class_2350.field_11036, pos, false));
        };
        call(() -> { stat(P + "HiddenMenus", "begin", new Class<?>[0]); openChest.run(); return null; });
        sleep(1500);
        log("4a " + call(() -> {
            class_746 me = mc().field_1724;
            boolean noScreen = mc().field_1755 == null;
            boolean handler = me.field_7512 != me.field_7498;
            boolean open = (Boolean) stat(P + "Menus", "containerOpen", new Class<?>[0]);
            String title = (String) stat(P + "Menus", "title", new Class<?>[0]);
            List<?> stacks = (List<?>) stat(P + "Menus", "stacks", new Class<?>[0]);
            String s0 = stacks.isEmpty() ? "-" : ((class_1799) stacks.get(0)).toString();
            String s13 = stacks.size() > 13 ? ((class_1799) stacks.get(13)).toString() : "-";
            return (noScreen && handler && open && s0.contains("diamond") ? "PASS" : "FAIL") + " screen=" + mc().field_1755 + " handler=" + handler + " containerOpen=" + open + " title=" + title + " slots=" + stacks.size() + " [0]=" + s0 + " [13]=" + s13;
        }));
        shot("4a_hidden_chest");
        log("4b " + call(() -> {
            // a click in the hidden menu works (take the totem)
            boolean clicked = (Boolean) stat(P + "Menus", "click", new Class<?>[]{int.class, int.class, class_1713.class}, 13, 0, class_1713.field_7794);
            return "click=" + clicked;
        }));
        sleep(800);
        log("4c " + call(() -> {
            int totems = mc().field_1724.method_31548().method_18861(class_1802.field_8288);
            return (totems > 0 ? "PASS" : "FAIL") + " totems in inventory after shift-click: " + totems;
        }));
        cmd("gamemode survival @p"); sleep(500);
        call(() -> { mc().method_1507(new class_490(mc().field_1724)); return null; });
        sleep(800);
        log("4d " + call(() -> {
            class_746 me = mc().field_1724;
            boolean inter = (Boolean) stat(P + "HiddenMenus", "interrupted", new Class<?>[0]);
            return (inter && me.field_7512 == me.field_7498 && mc().field_1755 instanceof class_490 ? "PASS" : "FAIL") + " interrupted=" + inter + " screen=" + mc().field_1755 + " handlerReset=" + (me.field_7512 == me.field_7498);
        }));
        shot("4d_own_inventory");
        call(() -> { stat(P + "HiddenMenus", "end", new Class<?>[0]); mc().method_1507(null); return null; });
        cmd("gamemode creative @p");
        sleep(800);
        // with the chat open: the chest stays hidden, chat stays open, end() closes the chest
        call(() -> { mc().method_1507(new class_408("", false)); stat(P + "HiddenMenus", "begin", new Class<?>[0]); openChest.run(); return null; });
        sleep(1500);
        log("4e " + call(() -> {
            class_746 me = mc().field_1724;
            boolean ok = mc().field_1755 instanceof class_408 && me.field_7512 != me.field_7498;
            stat(P + "HiddenMenus", "end", new Class<?>[0]);
            boolean closed = me.field_7512 == me.field_7498 && mc().field_1755 instanceof class_408;
            return (ok && closed ? "PASS" : "FAIL") + " chat kept=" + (mc().field_1755 instanceof class_408) + " hiddenOpen=" + ok + " closedAfterEnd=" + closed;
        }));
        call(() -> { mc().method_1507(null); return null; });
        sleep(500);
        // normal (not hidden) opening still shows the chest
        call(() -> { openChest.run(); return null; });
        sleep(1200);
        log("4f " + call(() -> (mc().field_1755 instanceof class_465<?> ? "PASS" : "FAIL") + " normal open screen=" + mc().field_1755));
        call(() -> { mc().field_1724.method_7346(); return null; });
        sleep(500);

        // 5. DonutSMP seed button (value not logged)
        log("5 " + call(() -> {
            Object bf = module("Base Finder");
            Object btn = setting(bf, "Use DonutSMP Seed");
            btn.getClass().getMethod("run").invoke(btn);
            String v = (String) setting(bf, "World Seed").getClass().getMethod("get").invoke(setting(bf, "World Seed"));
            String v2 = v; setting(bf, "World Seed").getClass().getMethod("set", String.class).invoke(setting(bf, "World Seed"), "");
            return (v2.matches("-?\\d{10,20}") ? "PASS" : "FAIL") + " seed set, " + v2.length() + " chars";
        }));

        // 7. Base Finder keeps far marks
        call(() -> { Object bf = module("Base Finder"); bf.getClass().getMethod("setEnabled", boolean.class).invoke(bf, true); return null; });
        int bx = x0 + 20, bz = z0 + 20;
        cmd("fill " + bx + " " + (y0 - 1) + " " + bz + " " + (bx + 6) + " " + (y0 - 1) + " " + (bz + 1) + " minecraft:chest");
        cmd("fill " + bx + " " + y0 + " " + bz + " " + (bx + 6) + " " + y0 + " " + bz + " minecraft:furnace");
        cmd("fill " + bx + " " + (y0 + 1) + " " + bz + " " + (bx + 6) + " " + (y0 + 1) + " " + bz + " minecraft:barrel");
        cmd("setblock " + bx + " " + (y0 - 2) + " " + (bz + 3) + " minecraft:spawner");
        cmd("tp @p " + (bx + 3) + " " + (y0 + 3) + " " + (bz + 6));
        sleep(12000);
        Object[] key = new Object[1];
        log("7a " + call(() -> {
            Object bf = module("Base Finder");
            Object flagged = field(bf, "flagged");
            Object shown = field(bf, "shown");
            return "flagged=" + flagged.getClass().getMethod("size").invoke(flagged) + " shown=" + shown.getClass().getMethod("size").invoke(shown);
        }));
        cmd("tp @p " + (bx + 600) + " " + (y0 + 40) + " " + bz);
        sleep(10000);
        log("7b " + call(() -> {
            Object bf = module("Base Finder");
            Object flagged = field(bf, "flagged");
            Object shown = field(bf, "shown");
            int f = (Integer) flagged.getClass().getMethod("size").invoke(flagged), s = (Integer) shown.getClass().getMethod("size").invoke(shown);
            return (f > 0 && s > 0 ? "PASS" : "FAIL") + " 600 blocks away: flagged=" + f + " shown=" + s;
        }));
        call(() -> { Object bf = module("Base Finder"); Object k = setting(bf, "Keep Far Marks"); k.getClass().getMethod("set", boolean.class).invoke(k, false); return null; });
        sleep(3000);
        log("7c " + call(() -> {
            Object bf = module("Base Finder");
            int s = (Integer) field(bf, "shown").getClass().getMethod("size").invoke(field(bf, "shown"));
            return (s == 0 ? "PASS" : "FAIL") + " Keep Far Marks off: shown=" + s;
        }));
        log("DONE"); sleep(1000); System.exit(0);
    }
}
