package net.caesar.addon.advanced.modules;

import java.util.concurrent.ThreadLocalRandom;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.EventPriority;
import net.anubis.client.event.impl.PlayerAttackEntityEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2828;
import net.minecraft.class_310;
import net.minecraft.class_634;
import net.minecraft.class_746;

/**
 * Silent Aim: the moment you attack, a rotation packet that looks at the target goes out first and your real rotation
 * goes out right after the attack. Your own camera never turns.
 *
 * Units: yaw and pitch in degrees, Minecraft convention (yaw 0 = +Z, pitch -90 = straight up). The aim point is picked
 * inside the target's bounding box, so a very close target is aimed at its nearest point instead of its centre.
 */
public final class SilentAimModule extends ClientModule {
    private final ModeSetting point = this.addSetting("point", new ModeSetting("Aim Point", "Chest", "Head", "Chest", "Feet", "Closest"));
    private final NumberSetting range = this.addSetting("range", new NumberSetting("Max Range", 6.0f, 3.0f, 8.0f).step(0.1f));
    private final NumberSetting jitter = this.addSetting("jitter", new NumberSetting("Jitter (deg)", 0.4f, 0.0f, 3.0f).step(0.1f));
    private final BooleanSetting playersOnly = this.addSetting("players-only", new BooleanSetting("Players Only", false));
    private final BooleanSetting restore = this.addSetting("restore", new BooleanSetting("Send Real Rotation After", true));

    private boolean busy;

    public SilentAimModule() {
        super("silent-aim", "Silent Aim", "Aims at the target for the server only when you attack. Your camera stays where it is.", ModuleCategory.COMBAT);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onAttack(PlayerAttackEntityEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        class_634 handler = mc.method_1562();
        class_1297 target = event.target;
        if (this.busy || me == null || handler == null || target == null || event.isCancelled()) {
            return;
        }
        if (!(target instanceof class_1309) || (this.playersOnly.get() && !(target instanceof class_1657))) {
            return;
        }
        if (me.method_5858(target) > (double) this.range.get() * this.range.get()) {
            return;
        }
        class_243 at = this.aimPoint(me, target);
        double dx = at.field_1352 - me.method_33571().field_1352;
        double dy = at.field_1351 - me.method_33571().field_1351;
        double dz = at.field_1350 - me.method_33571().field_1350;
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (!Double.isFinite(flat) || !Double.isFinite(dy)) {
            return;
        }
        float j = this.jitter.get();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0) + (j > 0 ? (float) r.nextDouble(-j, j) : 0.0f);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, flat)) + (j > 0 ? (float) r.nextDouble(-j, j) : 0.0f);
        pitch = Math.max(-90.0f, Math.min(90.0f, pitch));
        this.busy = true;
        try {
            handler.method_52787(new class_2828.class_2831(yaw, pitch, me.method_24828(), me.field_5976));
        } finally {
            this.busy = false;
        }
        if (this.restore.get()) {
            float realYaw = me.method_36454(), realPitch = me.method_36455();
            boolean ground = me.method_24828(), wall = me.field_5976;
            mc.execute(() -> {
                class_634 h = class_310.method_1551().method_1562();
                if (h != null) {
                    h.method_52787(new class_2828.class_2831(realYaw, realPitch, ground, wall));
                }
            });
        }
    }

    private class_243 aimPoint(class_746 me, class_1297 target) {
        class_238 box = target.method_5829();
        double cx = (box.field_1323 + box.field_1320) / 2.0, cz = (box.field_1321 + box.field_1324) / 2.0;
        double h = box.field_1325 - box.field_1322;
        switch (this.point.get()) {
            case "Head":
                return new class_243(cx, box.field_1322 + h * 0.92, cz);
            case "Feet":
                return new class_243(cx, box.field_1322 + h * 0.1, cz);
            case "Closest": {
                class_243 eye = me.method_33571();
                return new class_243(clamp(eye.field_1352, box.field_1323, box.field_1320), clamp(eye.field_1351, box.field_1322, box.field_1325), clamp(eye.field_1350, box.field_1321, box.field_1324));
            }
            default:
                return new class_243(cx, box.field_1322 + h * 0.6, cz);
        }
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
