package bftest;

import java.lang.reflect.*;
import net.minecraft.*;

/** Test only: Base Finder label cards, info box when looking at the chunk or the label, old hits dropped after a teleport. */
public class UiProbe extends ScProbe {
    @Override public void onInitializeClient() { Thread t = new Thread(UiProbe::run); t.setDaemon(true); t.start(); }
    static int px, py, pz, bx, bz;
    static Object bf() throws Exception { return module("Base Finder"); }
    static Object field(String n) throws Exception { Object m = bf(); Field f = m.getClass().getDeclaredField(n); f.setAccessible(true); return f.get(m); }
    static void face(double tx, double ty, double tz) { on(() -> {
        class_746 p = mc().field_1724; double dx = tx - p.method_23317(), dy = ty - p.method_23320(), dz = tz - p.method_23321();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)); float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        p.method_36456(yaw); p.method_36457(pitch); log("face yaw " + yaw + " pitch " + pitch); }); }
    static void state(String tag) { on(() -> { try {
        Object hov = field("hovered");
        log(tag + ": flagged=" + ((java.util.Map<?, ?>) field("flagged")).size() + " shown=" + ((java.util.Set<?>) field("shown")).size() + " hovered=" + (hov != null));
    } catch (Throwable t) { log("FAIL state " + t); } }); sleep(300); }
    static void run() {
        sleep(Long.getLong("probe.delay", 15000));
        on(() -> { try { Class.forName("net.minecraft.class_525").getMethod("method_31130", class_310.class, Runnable.class).invoke(null, mc(), (Runnable) () -> {}); } catch (Throwable e) { log("FAIL w1 " + e); } });
        sleep(8000);
        on(() -> { try { Method m = class_525.class.getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(mc().field_1755); } catch (Throwable e) { log("FAIL w2 " + e); } });
        for (int i = 0; i < 180 && mc().field_1724 == null; i++) sleep(1000);
        sleep(6000);
        cmd("gamemode creative @a"); cmd("time set noon"); cmd("weather clear"); cmd("gamerule doDaylightCycle false");
        enable("Base Finder");
        sleep(2000);
        on(() -> { px = mc().field_1724.method_31477(); py = (int) mc().field_1724.method_23318(); pz = mc().field_1724.method_31479(); log("player at " + px + " " + py + " " + pz); });
        sleep(500);
        // a small storage room on the ground 28 blocks north
        bx = ((px >> 4) << 4) + 2; bz = ((pz >> 4) << 4) - 30; int y = py;
        cmd("fill " + bx + " " + (y - 1) + " " + bz + " " + (bx + 10) + " " + (y - 1) + " " + (bz + 10) + " minecraft:stone_bricks");
        cmd("fill " + bx + " " + y + " " + bz + " " + (bx + 10) + " " + (y + 4) + " " + (bz + 10) + " minecraft:air");
        for (int i = 1; i < 10; i += 2) { cmd("setblock " + (bx + i) + " " + y + " " + (bz + 1) + " minecraft:chest"); cmd("setblock " + (bx + i) + " " + y + " " + (bz + 9) + " minecraft:barrel"); }
        cmd("setblock " + (bx + 1) + " " + y + " " + (bz + 5) + " minecraft:furnace");
        cmd("setblock " + (bx + 9) + " " + y + " " + (bz + 6) + " minecraft:enchanting_table");
        cmd("setblock " + (bx + 5) + " " + y + " " + (bz + 5) + " minecraft:red_bed[facing=north,part=foot]");
        cmd("setblock " + (bx + 5) + " " + y + " " + (bz + 4) + " minecraft:red_bed[facing=north,part=head]");
        // look somewhere else first (east, slightly up) so neither the chunk nor the label is aimed at
        on(() -> { mc().field_1724.method_36456(-90f); mc().field_1724.method_36457(-10f); });
        for (int i = 0; i < 40; i++) { int[] n = {0}; on(() -> { try { n[0] = ((java.util.Map<?, ?>) field("flagged")).size(); } catch (Throwable t) { } }); sleep(500); if (n[0] > 0) break; }
        sleep(1000);
        shot("bf_toast"); state("east");
        // look straight at the base chunk / its label
        face(bx + 5.5, y + 3.0, bz + 5.5); sleep(1500);
        shot("bf_look"); state("looking at base");
        // open chat, point the mouse at the label
        on(() -> mc().method_1507(new class_408("", false))); sleep(800);
        // turn a bit so the crosshair is off the base chunks but the label is still on screen
        on(() -> { mc().field_1724.method_36456(mc().field_1724.method_36454() + 28f); }); sleep(800);
        state("turned away, chat open, mouse not on label");
        on(() -> { try {
            Object find = ((java.util.Map<?, ?>) field("flagged")).values().iterator().next();
            Method c = find.getClass().getDeclaredMethod("center"); c.setAccessible(true);
            class_243 at = (class_243) c.invoke(find);
            class_1041 win = mc().method_22683();
            float[] sp = net.anubis.client.gui.WorldLabel.project(mc(), at, win.method_4486(), win.method_4502());
            if (sp == null) { log("label not on screen"); return; }
            double gx = sp[0] * win.method_4480() / win.method_4486(), gy = (sp[1] - 22 * 1.0) * win.method_4507() / win.method_4502();
            Field fx = class_312.class.getDeclaredField("field_1795"); fx.setAccessible(true); fx.setDouble(mc().field_1729, gx);
            Field fy = class_312.class.getDeclaredField("field_1794"); fy.setAccessible(true); fy.setDouble(mc().field_1729, gy);
            log("mouse at label " + sp[0] + "," + sp[1]);
        } catch (Throwable t) { log("FAIL mouse " + t); t.printStackTrace(System.out); } });
        sleep(800);
        try { new ProcessBuilder("import", "-window", "root", "/tmp/mcgame/sc_bf_mouse.png").inheritIO().start().waitFor(); log("shot bf_mouse"); } catch (Exception e) { log("FAIL shot"); }
        state("chat + mouse on label");
        on(() -> mc().method_1507(null)); sleep(500);
        // teleport far away: old hits must go
        cmd("tp @p " + (px + 3000) + " 120 " + (pz + 3000));
        sleep(6000);
        face(px, 60, pz); sleep(800);
        state("after teleport");
        shot("bf_teleport");
        log("DONE");
    }
}
