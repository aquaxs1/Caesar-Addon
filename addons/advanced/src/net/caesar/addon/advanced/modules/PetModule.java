package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.anubis.client.util.WorldQuads;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_746;

/** A small floating cube that follows you around, bobbing and spinning. Only you see it. */
public final class PetModule extends ClientModule {
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFF0CB78));
    private final BooleanSetting rainbow = this.addSetting("rainbow", new BooleanSetting("Rainbow", false));
    private final NumberSetting size = this.addSetting("size", new NumberSetting("Size", 0.35f, 0.15f, 0.8f).step(0.05f));
    private final NumberSetting follow = this.addSetting("follow", new NumberSetting("Follow Speed", 0.08f, 0.02f, 0.3f).step(0.01f));

    private double px, py, pz;
    private boolean placed;
    private long lastFrame;

    public PetModule() {
        super("pet", "Pet", "A small floating cube follows you around (only you see it).", ModuleCategory.VISUALS);
        this.color.visibleWhen(() -> !this.rainbow.get());
    }

    @Override
    protected void onEnable() {
        this.placed = false;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (me == null || mc.field_1687 == null) {
            this.placed = false;
            return;
        }
        class_243 at = me.method_30950(event.partialTick);
        double yaw = Math.toRadians(me.method_36454());
        // hover behind the right shoulder
        double tx = at.field_1352 - Math.cos(yaw) * 0.8 + Math.sin(yaw) * 0.6;
        double tz = at.field_1350 - Math.sin(yaw) * 0.8 - Math.cos(yaw) * 0.6;
        double ty = at.field_1351 + me.method_17682() + 0.2;
        long now = System.nanoTime();
        float dt = this.lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - this.lastFrame) / 1.0e9f);
        this.lastFrame = now;
        if (!this.placed || (tx - this.px) * (tx - this.px) + (tz - this.pz) * (tz - this.pz) > 400) {
            this.px = tx;
            this.py = ty;
            this.pz = tz;
            this.placed = true;
        }
        double k = 1.0 - Math.pow(1.0 - this.follow.get(), dt * 60.0);
        this.px += (tx - this.px) * k;
        this.py += (ty - this.py) * k;
        this.pz += (tz - this.pz) * k;
        double t = System.currentTimeMillis() / 1000.0;
        double bob = Math.sin(t * 2.2) * 0.12;
        float spin = (float) (t * 60.0 % 360.0);
        double h = this.size.get() / 2.0;
        int rgb = this.rainbow.get() ? java.awt.Color.HSBtoRGB((float) (t * 0.15 % 1.0), 0.6f, 1.0f) & 0xFFFFFF : this.color.rgb();
        double cy = this.py + bob;
        Shapes.box(WorldQuads.layer(false), this.px, cy, this.pz, h, h, h, spin, Shapes.withAlpha(rgb, 0.55f));
        Shapes.box(WorldQuads.layer(false), this.px, cy, this.pz, h * 0.45, h * 0.45, h * 0.45, -spin * 2, Shapes.withAlpha(0xFFFFFF, 0.8f));
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        Shapes.ring(lines, this.px, this.py - 0.35, this.pz, h * (1.1 + bob), 0, Shapes.withAlpha(rgb, 0.5f), 1.5f, 24);
    }
}
