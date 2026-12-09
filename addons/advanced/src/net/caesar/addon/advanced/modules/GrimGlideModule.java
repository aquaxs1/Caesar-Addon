package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_746;

/**
 * Grim Glide: steers your elytra pitch with the vanilla glide equations so the flight stays inside what a movement
 * simulation expects. It never sends extra packets and never touches velocity; it only turns your pitch, a little per
 * tick, towards the pitch whose simulated flight scores best. That is why it does not trip movement prediction.
 *
 * Coordinate system: yaw in degrees (0 = +Z), pitch in degrees (-90 = up), velocity in blocks per tick, y up.
 * Physics (LivingEntity glide travel, 1.21): gravity 0.08, drag 0.99 / 0.98 / 0.99. Fireworks and collisions are not
 * modelled, so the planner re-runs every tick from the real velocity.
 */
public final class GrimGlideModule extends ClientModule {
    private static final double GRAVITY = 0.08;

    private final ModeSetting mode = this.addSetting("mode", new ModeSetting("Mode", "Distance", "Distance", "Level"));
    private final NumberSetting maxLoss = this.addSetting("max-loss", new NumberSetting("Max Altitude Loss", 12.0f, 0.0f, 60.0f).step(1.0f));
    private final NumberSetting horizon = this.addSetting("horizon", new NumberSetting("Look Ahead (ticks)", 30.0f, 10.0f, 80.0f).step(5.0f));
    private final NumberSetting turn = this.addSetting("turn", new NumberSetting("Pitch Speed (deg/tick)", 6.0f, 1.0f, 20.0f).step(1.0f));
    private final NumberSetting minPitch = this.addSetting("min-pitch", new NumberSetting("Climb Limit (deg)", 50.0f, 10.0f, 80.0f).step(5.0f));
    private final NumberSetting maxPitch = this.addSetting("max-pitch", new NumberSetting("Dive Limit (deg)", 40.0f, 10.0f, 80.0f).step(5.0f));

    private double floorY = Double.NaN;

    public GrimGlideModule() {
        super("grim-glide", "Grim Glide", "Steers your elytra pitch with the vanilla glide physics for far, smooth flights that stay inside movement prediction.", ModuleCategory.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        this.floorY = Double.NaN;
    }

    @EventHandler(stage = Stage.PRE)
    public void onTick(TickEvent event) {
        class_746 p = class_310.method_1551().field_1724;
        if (p == null || !p.method_6128()) {
            this.floorY = Double.NaN;
            return;
        }
        double y = p.method_23318();
        if (Double.isNaN(this.floorY)) {
            this.floorY = y - this.maxLoss.get();
        }
        boolean level = this.mode.is("Level");
        // the floor follows you up, never down: climbing earns altitude to spend later
        this.floorY = Math.max(this.floorY, y - this.maxLoss.get());
        class_243 v = p.method_18798();
        float yaw = p.method_36454();
        float best = p.method_36455();
        double bestScore = Double.NEGATIVE_INFINITY;
        int steps = this.horizon.getInt();
        for (float cand = -this.minPitch.get(); cand <= this.maxPitch.get(); cand += 2.5f) {
            double[] end = simulate(v.field_1352, v.field_1351, v.field_1350, yaw, cand, steps, y, this.floorY);
            if (end == null) {
                continue;
            }
            double forward = end[0] * -Math.sin(Math.toRadians(yaw)) + end[1] * Math.cos(Math.toRadians(yaw));
            double score = level ? -Math.abs(end[3] - y) * 4.0 + end[2] * 8.0 : forward + end[2] * 6.0;
            if (score > bestScore) {
                bestScore = score;
                best = cand;
            }
        }
        if (bestScore == Double.NEGATIVE_INFINITY) {
            best = -this.minPitch.get(); // every path dips under the floor: climb as hard as allowed
        }
        float now = p.method_36455();
        float step = this.turn.get();
        float next = now + Math.max(-step, Math.min(step, best - now));
        if (Float.isFinite(next)) {
            p.method_36457(Math.max(-90.0f, Math.min(90.0f, next)));
        }
    }

    /**
     * Rolls the vanilla glide forward with a fixed pitch. Returns {dx, dz, horizontalSpeed, finalY}, or null when the
     * path drops under the floor (the candidate is not allowed).
     */
    static double[] simulate(double vx, double vy, double vz, float yaw, float pitch, int ticks, double y0, double floorY) {
        double x = 0, z = 0, y = y0;
        double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
        double lx = -Math.sin(yr) * Math.cos(pr), ly = -Math.sin(pr), lz = Math.cos(yr) * Math.cos(pr);
        double hLook = Math.sqrt(lx * lx + lz * lz);
        double cos = Math.cos(pr);
        double cos2 = cos * cos;
        for (int i = 0; i < ticks; i++) {
            double hv = Math.sqrt(vx * vx + vz * vz);
            vy += GRAVITY * (-1.0 + cos2 * 0.75);
            if (vy < 0.0 && hLook > 0.0) {
                double d = vy * -0.1 * cos2;
                vx += lx * d / hLook;
                vy += d;
                vz += lz * d / hLook;
            }
            if (pr < 0.0 && hLook > 0.0) {
                double d = hv * -Math.sin(pr) * 0.04;
                vx += -lx * d / hLook;
                vy += d * 3.2;
                vz += -lz * d / hLook;
            }
            if (hLook > 0.0) {
                vx += (lx / hLook * hv - vx) * 0.1;
                vz += (lz / hLook * hv - vz) * 0.1;
            }
            vx *= 0.99;
            vy *= 0.98;
            vz *= 0.99;
            x += vx;
            y += vy;
            z += vz;
            if (y < floorY) {
                return null;
            }
        }
        return new double[]{x, z, Math.sqrt(vx * vx + vz * vz), y};
    }
}
