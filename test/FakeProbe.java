package bftest;

import java.lang.reflect.Method;
import net.minecraft.*;

/** Test only: player above Y 0. A: sounds from below Y 0. B: a storage room below Y 0 whose block entities are missing (anti-xray style). */
public class FakeProbe extends ScProbe {
    @Override public void onInitializeClient() { Thread t = new Thread(FakeProbe::run); t.setDaemon(true); t.start(); }
    static int px, pz;
    static void run() {
        sleep(Long.getLong("probe.delay", 15000));
        on(() -> { try { Class.forName("net.minecraft.class_525").getMethod("method_31130", class_310.class, Runnable.class).invoke(null, mc(), (Runnable) () -> {}); } catch (Throwable e) { log("FAIL w1 " + e); } });
        sleep(8000);
        on(() -> { try { Method m = class_525.class.getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(mc().field_1755); } catch (Throwable e) { log("FAIL w2 " + e); } });
        for (int i = 0; i < 180 && mc().field_1724 == null; i++) sleep(1000);
        sleep(6000);
        enable("Base Finder");
        sleep(3000);
        on(() -> { px = mc().field_1724.method_31477(); pz = mc().field_1724.method_31479(); log("player at " + px + " " + mc().field_1724.method_23318() + " " + pz); });
        sleep(500);
        // A: sounds 70 blocks east, Y -20, nothing built there
        String[] s = {"block.chest.open", "block.furnace.fire_crackle", "block.chest.close", "block.deepslate.break", "block.barrel.open", "block.wooden_door.open", "entity.item.pickup", "block.anvil.use", "block.chest.open", "block.stone.place"};
        for (String snd : s) { cmd("playsound minecraft:" + snd + " block @a " + (px + 30) + " -10 " + (pz + 5) + " 8 1 0"); sleep(1200); }
        sleep(3000);
        log("--- A done"); chat(); sleep(500);
        // B: storage room 60 blocks west at Y -30
        int bx = px - 60, bz = pz - 5;
        cmd("fill " + bx + " -31 " + bz + " " + (bx + 10) + " -27 " + (bz + 10) + " minecraft:air");
        cmd("fill " + bx + " -31 " + bz + " " + (bx + 10) + " -31 " + (bz + 10) + " minecraft:polished_deepslate");
        for (int i = 1; i < 10; i += 2) { cmd("setblock " + (bx + i) + " -30 " + (bz + 1) + " minecraft:chest"); cmd("setblock " + (bx + i) + " -30 " + (bz + 9) + " minecraft:barrel"); }
        cmd("setblock " + (bx + 1) + " -30 " + (bz + 5) + " minecraft:furnace");
        cmd("setblock " + (bx + 9) + " -30 " + (bz + 6) + " minecraft:enchanting_table");
        cmd("setblock " + (bx + 5) + " -30 " + (bz + 5) + " minecraft:red_bed[facing=north,part=foot]");
        cmd("setblock " + (bx + 5) + " -30 " + (bz + 4) + " minecraft:red_bed[facing=north,part=head]");
        sleep(3000);
        // strip the block entities on the client, as if the server never sent them
        on(() -> { try {
            int n = 0;
            for (int cx = (bx >> 4); cx <= ((bx + 10) >> 4); cx++) for (int cz = (bz >> 4); cz <= ((bz + 10) >> 4); cz++) {
                class_2818 ch = mc().field_1687.method_8497(cx, cz);
                for (class_2338 p : new java.util.ArrayList<>(ch.method_12214().keySet())) if (p.method_10264() < 0) { ch.method_12041(p); n++; }
            }
            Object bf = module("Base Finder"); Method r = bf.getClass().getDeclaredMethod("rescan"); r.setAccessible(true); r.invoke(bf);
            log("stripped " + n + " block entities, rescan");
        } catch (Throwable t) { log("FAIL strip " + t); t.printStackTrace(System.out); } });
        sleep(12000);
        on(() -> { try {
            Object bf = module("Base Finder"); java.lang.reflect.Field f = bf.getClass().getDeclaredField("finds"); f.setAccessible(true);
            for (Object o : ((it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<?>) f.get(bf)).values()) {
                java.lang.reflect.Field sc = o.getClass().getDeclaredField("score"); sc.setAccessible(true);
                java.lang.reflect.Field cx = o.getClass().getDeclaredField("cx"); cx.setAccessible(true);
                java.lang.reflect.Field cz = o.getClass().getDeclaredField("cz"); cz.setAccessible(true);
                Method r = o.getClass().getDeclaredMethod("reasons", int.class); r.setAccessible(true);
                float v = sc.getFloat(o); if (v >= 6) log("find " + cx.get(o) + "," + cz.get(o) + " score " + v + " : " + r.invoke(o, 8));
            }
        } catch (Throwable t) { log("FAIL finds " + t); } });
        sleep(500);
        log("--- B done"); chat(); sleep(800);
        log("DONE");
    }
}
