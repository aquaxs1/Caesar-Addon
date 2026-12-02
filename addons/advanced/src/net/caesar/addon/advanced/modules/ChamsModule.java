package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.WorldQuads;
import net.minecraft.class_1657;
import net.minecraft.class_243;
import net.minecraft.class_310;

/** Filled, see-through body shapes (head, body, arms, legs) on players, visible through walls. */
public final class ChamsModule extends ClientModule {
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFC8404A));
    private final ColorSetting friendColor = this.addSetting("near-color", new ColorSetting("Close Color", 0xFFF0CB78));
    private final NumberSetting opacity = this.addSetting("opacity", new NumberSetting("Opacity", 0.35f, 0.05f, 0.9f).step(0.05f));
    private final NumberSetting range = this.addSetting("range", new NumberSetting("Range", 96.0f, 8.0f, 256.0f).step(8.0f));
    private final BooleanSetting throughWalls = this.addSetting("through-walls", new BooleanSetting("Through Walls", true));
    private final BooleanSetting self = this.addSetting("self", new BooleanSetting("Self In F5", false));

    public ChamsModule() {
        super("chams", "Chams", "Coloured see-through player bodies, also through walls.", ModuleCategory.VISUALS);
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1687 == null || mc.field_1724 == null) {
            return;
        }
        WorldQuads q = WorldQuads.layer(this.throughWalls.get());
        double maxSq = this.range.get() * this.range.get();
        boolean firstPerson = mc.field_1690.method_31044().method_31034();
        for (class_1657 p : mc.field_1687.method_18456()) {
            if (p == mc.field_1724 && (!this.self.get() || firstPerson) || p.method_5767() || p.method_7325()) {
                continue;
            }
            if (p.method_5858(mc.field_1724) > maxSq) {
                continue;
            }
            float pt = event.partialTick;
            class_243 at = p.method_30950(pt);
            float yaw = p.field_6220 + (p.field_6283 - p.field_6220) * pt;
            boolean sneak = p.method_18276();
            int rgb = p.method_5858(mc.field_1724) < 64.0 ? this.friendColor.rgb() : this.color.rgb();
            int argb = Shapes.withAlpha(rgb, this.opacity.get());
            double x = at.field_1352, y = at.field_1351, z = at.field_1350;
            double drop = sneak ? 0.2 : 0.0;
            double legTop = 0.75, bodyTop = 1.5 - drop;
            // legs
            double[] off = side(yaw, 0.125);
            Shapes.box(q, x + off[0], y + legTop / 2, z + off[1], 0.12, legTop / 2, 0.12, yaw, argb);
            Shapes.box(q, x - off[0], y + legTop / 2, z - off[1], 0.12, legTop / 2, 0.12, yaw, argb);
            // body and arms
            double bodyMid = legTop + (bodyTop - legTop) / 2, bodyHalf = (bodyTop - legTop) / 2;
            Shapes.box(q, x, y + bodyMid, z, 0.25, bodyHalf, 0.13, yaw, argb);
            double[] arm = side(yaw, 0.375);
            Shapes.box(q, x + arm[0], y + bodyMid, z + arm[1], 0.12, bodyHalf, 0.12, yaw, argb);
            Shapes.box(q, x - arm[0], y + bodyMid, z - arm[1], 0.12, bodyHalf, 0.12, yaw, argb);
            // head turns with the head yaw
            float headYaw = p.field_6259 + (p.field_6241 - p.field_6259) * pt;
            Shapes.box(q, x, y + bodyTop + 0.25, z, 0.25, 0.25, 0.25, headYaw, argb);
        }
    }

    /** Offset to the player's left side for a given yaw. */
    private static double[] side(float yaw, double d) {
        double r = Math.toRadians(yaw);
        return new double[]{Math.cos(r) * d, Math.sin(r) * d};
    }
}
