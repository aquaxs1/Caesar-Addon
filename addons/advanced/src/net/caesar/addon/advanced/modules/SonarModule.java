package net.caesar.addon.advanced.modules;

import java.util.HashMap;
import java.util.Map;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_746;

/** A ring pulses out from you every few seconds; players (and optionally mobs) light up for a moment when it passes them. */
public final class SonarModule extends ClientModule {
    private final NumberSetting range = this.addSetting("range", new NumberSetting("Range", 48.0f, 8.0f, 128.0f).step(4.0f));
    private final NumberSetting interval = this.addSetting("interval", new NumberSetting("Interval (s)", 3.0f, 1.0f, 15.0f).step(0.5f));
    private final NumberSetting speed = this.addSetting("speed", new NumberSetting("Speed (blocks/s)", 32.0f, 8.0f, 96.0f).step(4.0f));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFF55D2C8));
    private final ColorSetting hitColor = this.addSetting("hit-color", new ColorSetting("Ping Color", 0xFFE05050));
    private final BooleanSetting mobs = this.addSetting("mobs", new BooleanSetting("Mobs", false));

    private long start = System.currentTimeMillis();
    private final Map<Integer, Long> pinged = new HashMap<>();

    public SonarModule() {
        super("sonar", "Sonar", "A ring pulses out from you and makes players it passes light up for a moment.", ModuleCategory.VISUALS);
    }

    @Override
    protected void onEnable() {
        this.start = System.currentTimeMillis();
        this.pinged.clear();
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (mc.field_1687 == null || me == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long period = (long) (this.interval.get() * 1000.0f);
        float max = this.range.get();
        double r = (now - this.start) % period / 1000.0 * this.speed.get();
        long pulse = (now - this.start) / period;
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        class_243 at = me.method_30950(event.partialTick);
        if (r <= max) {
            float fade = (float) (1.0 - r / max);
            Shapes.ring(lines, at.field_1352, at.field_1351 + 0.05, at.field_1350, r, 0, Shapes.withAlpha(this.color.rgb(), 0.85f * fade), 2.5f, 96);
            if (r > 1.5) {
                Shapes.ring(lines, at.field_1352, at.field_1351 + 0.05, at.field_1350, r - 1.2, 0, Shapes.withAlpha(this.color.rgb(), 0.35f * fade), 1.5f, 96);
            }
        }
        for (class_1297 e : mc.field_1687.method_18112()) {
            if (e == me || !(e instanceof class_1657 || this.mobs.get() && e instanceof class_1309)) {
                continue;
            }
            double dx = e.method_23317() - at.field_1352, dz = e.method_23321() - at.field_1350;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > max) {
                continue;
            }
            if (r >= d && r <= max) {
                Long last = this.pinged.get(e.method_5628());
                if (last == null || last < now - period / 2) {
                    this.pinged.put(e.method_5628(), now);
                }
            }
            Long hit = this.pinged.get(e.method_5628());
            if (hit != null && now - hit < 1500L) {
                float a = 1.0f - (now - hit) / 1500.0f;
                class_243 p = e.method_30950(event.partialTick);
                double hw = e.method_17681() / 2.0;
                lines.box(new class_238(p.field_1352 - hw, p.field_1351, p.field_1350 - hw, p.field_1352 + hw, p.field_1351 + e.method_17682(), p.field_1350 + hw), Shapes.withAlpha(this.hitColor.rgb(), a), 2.0f);
            }
        }
        if (this.pinged.size() > 256) {
            this.pinged.values().removeIf(t -> now - t > 5000L);
        }
        if (pulse < 0) {
            this.start = now;
        }
    }
}
