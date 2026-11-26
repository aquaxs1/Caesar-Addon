package caesartest;

import com.google.gson.*;
import java.lang.reflect.*;
import org.spongepowered.asm.mixin.MixinEnvironment;

/** Test-only probe: forces mixin targets to load, round-trips Caesar codes through Anubis, then opens the click GUI. */
public class Probe implements net.fabricmc.api.ClientModInitializer {
    static void log(String s) { System.out.println("[PROBE] " + s); }

    @Override public void onInitializeClient() {
        Thread t = new Thread(() -> {
            try { Thread.sleep(Long.getLong("probe.delay", 12000)); } catch (InterruptedException e) { return; }
            run(Probe::checks);
            try { Thread.sleep(2000); } catch (InterruptedException e) { return; }
            run(Probe::openGui);
            if (Boolean.getBoolean("probe.world")) world();
            if (Boolean.getBoolean("probe.features")) { sleep(6000); Features.run(); }
            if (Boolean.getBoolean("probe.server")) serverLoop();
        });
        t.setDaemon(true);
        t.start();
    }

    static void run(Runnable r) {
        try {
            Class<?> mc = Class.forName("net.minecraft.class_310");
            Object inst = mc.getMethod("method_1551").invoke(null);
            ((java.util.concurrent.Executor) inst).execute(() -> { try { r.run(); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } });
        } catch (Throwable e) { log("FAIL " + e); }
    }

    static Method m(Class<?> c, String n, Class<?>... p) throws Exception { Method x = c.getDeclaredMethod(n, p); x.setAccessible(true); return x; }

    static void checks() {
        try { MixinEnvironment.getCurrentEnvironment().audit(); log("audit done"); } catch (Throwable e) { log("FAIL audit " + e); e.printStackTrace(System.out); }
        try {
            Class<?> cpc = Class.forName("net.caesar.addon.classic.codes.ProfileCodes");
            Class<?> kind = Class.forName("net.caesar.addon.classic.codes.ProfileCodes$Kind");
            Class<?> apc = Class.forName("net.anubis.client.config.ProfileCodes");
            JsonObject j = new JsonObject();
            j.addProperty("name", "probe");
            JsonObject mods = new JsonObject(); mods.addProperty("caesar-hud", true); j.add("modules", mods);
            for (String k : new String[]{"PROFILE", "MODULE"}) {
                Field f = cpc.getDeclaredField(k); f.setAccessible(true);
                String code = (String) m(cpc, "encode", JsonObject.class, kind).invoke(null, j, f.get(null));
                String pre = k.equals("PROFILE") ? "AnubisProfile:" : "AnubisModule:";
                Object back = m(apc, "decode", String.class, String.class, String.class).invoke(null, code, pre, "missing");
                log(k + " code " + code.substring(0, Math.min(14, code.length())) + "... -> " + back);
            }
            Class<?> ts = Class.forName("net.anubis.client.config.ThemeStore");
            Object store = ts.getMethod("get").invoke(null);
            String exp = (String) ts.getMethod("exportString").invoke(store);
            log("anubis theme export " + exp.substring(0, Math.min(60, exp.length())));
            log("anubis theme reimport " + ts.getMethod("importString", String.class).invoke(store, exp));
            JsonObject tj = JsonParser.parseString(exp.trim().startsWith("{") ? exp : "{}").getAsJsonObject();
            String ct = (String) m(cpc, "encodeTheme", JsonObject.class).invoke(null, tj);
            log("caesar theme " + ct.substring(0, Math.min(14, ct.length())) + "... import -> " + ts.getMethod("importString", String.class).invoke(store, ct));
        } catch (Throwable e) { log("FAIL codes " + e + (e.getCause() != null ? " / " + e.getCause() : "")); e.printStackTrace(System.out); }
    }

    static Object mc() throws Exception { return Class.forName("net.minecraft.class_310").getMethod("method_1551").invoke(null); }
    static Object field(Object o, String n) throws Exception { Field f = o.getClass().getField(n); return f.get(o); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }

    static void world() {
        run(() -> { try {
            Object mc = mc();
            mc.getClass().getMethod("method_1507", Class.forName("net.minecraft.class_437")).invoke(mc, (Object) null);
            Class.forName("net.minecraft.class_525").getMethod("method_31130", Class.forName("net.minecraft.class_310"), Runnable.class).invoke(null, mc, (Runnable) () -> {});
            log("create world screen requested");
        } catch (Throwable e) { log("FAIL world1 " + e); e.printStackTrace(System.out); } });
        sleep(8000);
        run(() -> { try {
            Object scr = field(mc(), "field_1755");
            log("screen " + (scr == null ? null : scr.getClass().getName()));
            Method m = Class.forName("net.minecraft.class_525").getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(scr);
            log("createLevel invoked");
        } catch (Throwable e) { log("FAIL world2 " + e); e.printStackTrace(System.out); } });
        for (int i = 0; i < 120; i++) { sleep(1000); try { if (field(mc(), "field_1724") != null) break; } catch (Exception e) {} }
        sleep(5000);
        run(() -> { try {
            Object mc = mc();
            Object player = field(mc, "field_1724");
            log("in world, player " + player);
            Object mod = Class.forName("net.anubis.client.module.ModuleRegistry").getMethod("byName", String.class).invoke(null, "Activity Tracker");
            mod.getClass().getMethod("setEnabled", boolean.class).invoke(mod, true);
            int x = (int) (double) player.getClass().getMethod("method_23317").invoke(player);
            int z = (int) (double) player.getClass().getMethod("method_23321").invoke(player);
            Object server = mc.getClass().getMethod("method_1576").invoke(mc);
            Object cm = server.getClass().getMethod("method_3734").invoke(server);
            Object src = server.getClass().getMethod("method_3739").invoke(server);
            Method exec = cm.getClass().getMethod("method_44252", Class.forName("net.minecraft.class_2168"), String.class);
            int bx = x + 40, bz = z + 40;
            String[] cmds = {
                "fill " + (bx - 3) + " -21 " + (bz - 3) + " " + (bx + 3) + " -18 " + (bz + 3) + " air",
                "summon armor_stand " + bx + " -21 " + bz,
                "summon armor_stand " + (bx + 1) + " -21 " + bz,
                "summon minecart " + bx + " -21 " + (bz + 1),
                "setblock " + (bx + 2) + " -21 " + (bz + 2) + " chest",
                "setblock " + (bx - 2) + " -21 " + (bz - 2) + " furnace",
                "summon armor_stand " + (x + 5) + " 100 " + z,
            };
            ((java.util.concurrent.Executor) server).execute(() -> {
                for (String c : cmds) { try { exec.invoke(cm, src, c); log("ran /" + c); } catch (Throwable e) { log("FAIL cmd " + c + " " + e); } }
            });
        } catch (Throwable e) { log("FAIL world3 " + e); e.printStackTrace(System.out); } });
        sleep(5000);
        run(() -> { try {
            Object mod = Class.forName("net.anubis.client.module.ModuleRegistry").getMethod("byName", String.class).invoke(null, "Activity Tracker");
            for (Object st : (java.util.List<?>) mod.getClass().getMethod("settings").invoke(mod))
                if (st.getClass().getSimpleName().equals("ActionSetting") && st.getClass().getMethod("name").invoke(st).equals("Print Hotspots")) st.getClass().getMethod("run").invoke(st);
            log("printed");
        } catch (Throwable e) { log("FAIL world4 " + e); e.printStackTrace(System.out); } });
    }

    static void serverLoop() {
        sleep(3000);
        run(() -> { try { Object mc = mc(); mc.getClass().getMethod("method_1507", Class.forName("net.minecraft.class_437")).invoke(mc, (Object) null); log("gui closed"); Object fs = Class.forName("net.anubis.client.module.ModuleRegistry").getMethod("byName", String.class).invoke(null, "Fake Stats"); if (fs != null) { fs.getClass().getMethod("setEnabled", boolean.class).invoke(fs, false); log("fake stats off"); } } catch (Throwable e) { log("FAIL close " + e); } });
        for (int i = 0; i < 40; i++) {
            sleep(15000);
            run(() -> { try {
                Object mc = mc();
                Object player = field(mc, "field_1724");
                if (player != null) {
                    Object w = field(mc, "field_1687");
                    Method gs = w.getClass().getMethod("method_8320", Class.forName("net.minecraft.class_2338"));
                    Constructor<?> bp = Class.forName("net.minecraft.class_2338").getConstructor(int.class, int.class, int.class);
                    int px = (int) Math.floor((double) player.getClass().getMethod("method_23317").invoke(player)) >> 4;
                    int pz = (int) Math.floor((double) player.getClass().getMethod("method_23321").invoke(player)) >> 4;
                    StringBuilder sb = new StringBuilder();
                    for (int[] o : new int[][]{{0, 0}, {1, 0}, {3, 3}}) {
                        int air = 0, other = 0;
                        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = -60; y < 0; y++) {
                            Object st = gs.invoke(w, bp.newInstance(((px + o[0]) << 4) + x, y, ((pz + o[1]) << 4) + z));
                            String n = st.toString();
                            if (n.contains("air")) air++; else if (!n.contains("deepslate}") ) other++;
                        }
                        sb.append(" chunk+").append(o[0]).append(",").append(o[1]).append(" below0 air=").append(air).append(" nonDeepslate=").append(other);
                    }
                    log("xray" + sb);
                    int below = 0, total = 0;
                    for (Object e : (Iterable<?>) w.getClass().getMethod("method_18112").invoke(w)) {
                        if (e == player) continue;
                        total++;
                        if ((int) e.getClass().getMethod("method_31478").invoke(e) < 0) below++;
                    }
                    log("entities total=" + total + " below0=" + below);
                    Object inv = player.getClass().getMethod("method_31548").invoke(player);
                    Object st0 = inv.getClass().getMethod("method_5438", int.class).invoke(inv, 0);
                    Object lore = st0.getClass().getMethod("method_58694", Class.forName("net.minecraft.class_9331")).invoke(st0, Class.forName("net.minecraft.class_9334").getField("field_49632").get(null));
                    log("slot0 " + st0 + " lore=" + lore);
                    try {
                        Object sbd = w.getClass().getMethod("method_8428").invoke(w);
                        Class<?> slotC = Class.forName("net.minecraft.class_8646");
                        Object belowObj = sbd.getClass().getMethod("method_1189", slotC).invoke(sbd, slotC.getEnumConstants()[2]);
                        Object sc = belowObj == null ? null : sbd.getClass().getMethod("method_55430", Class.forName("net.minecraft.class_9015"), Class.forName("net.minecraft.class_266")).invoke(sbd, player, belowObj);
                        Object fmt = sc == null ? null : sc.getClass().getMethod("method_55400").invoke(sc);
                        log("belowObjName obj=" + belowObj + " score=" + (sc == null ? null : sc.getClass().getMethod("method_55397").invoke(sc)) + " format=" + fmt);
                        Object nh = mc.getClass().getMethod("method_1562").invoke(mc);
                        Object uuid = player.getClass().getMethod("method_5667").invoke(player);
                        Object entry = nh.getClass().getMethod("method_2871", java.util.UUID.class).invoke(nh, uuid);
                        log("tab name=" + entry.getClass().getMethod("method_2971").invoke(entry));
                    } catch (Throwable e) { log("FAIL board " + e); }
                }
                if (player != null) log("player at " + player.getClass().getMethod("method_23317").invoke(player) + " " + player.getClass().getMethod("method_23318").invoke(player) + " " + player.getClass().getMethod("method_23321").invoke(player));
                Object mod = Class.forName("net.anubis.client.module.ModuleRegistry").getMethod("byName", String.class).invoke(null, "Activity Tracker");
                for (Object st : (java.util.List<?>) mod.getClass().getMethod("settings").invoke(mod))
                    if (st.getClass().getSimpleName().equals("ActionSetting") && st.getClass().getMethod("name").invoke(st).equals("Print Hotspots")) st.getClass().getMethod("run").invoke(st);
                log("printed");
            } catch (Throwable e) { log("FAIL loop " + e); } });
        }
    }

    static void openGui() {
        try {
            Class<?> mc = Class.forName("net.minecraft.class_310");
            Object inst = mc.getMethod("method_1551").invoke(null);
            Object screen = Class.forName("net.anubis.client.gui.ImGuiScreen").getConstructor().newInstance();
            mc.getMethod("method_1507", Class.forName("net.minecraft.class_437")).invoke(inst, screen);
            log("gui opened");
            Class<?> reg = Class.forName("net.anubis.client.module.ModuleRegistry");
            for (String n : new String[]{"Activity Tracker", "Caesar Discord", "Anubis Discord"}) {
                Object mod = reg.getMethod("byName", String.class).invoke(null, n);
                log("module " + n + " -> " + (mod == null ? "MISSING" : mod.getClass().getName()));
                if (mod != null && n.equals("Activity Tracker")) { mod.getClass().getMethod("setEnabled", boolean.class).invoke(mod, true); log("tracker enabled " + mod.getClass().getMethod("isEnabled").invoke(mod)); }
            }
        } catch (Throwable e) { log("FAIL gui " + e); e.printStackTrace(System.out); }
    }
}
