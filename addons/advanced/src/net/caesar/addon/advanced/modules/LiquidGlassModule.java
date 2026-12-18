package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_10055;
import net.minecraft.class_310;

/**
 * Liquid Glass: your own player model as glossy glass. The skin is drawn see-through and tinted, then a moving shine
 * (the enchantment glint) runs over it. Made after the Liquid Glass player material of Larp Client, built with
 * Minecraft's own render types (no shaders or files from it). Only you see it.
 */
public final class LiquidGlassModule extends ClientModule {
    private static volatile LiquidGlassModule instance;

    private final NumberSetting opacity = this.addSetting("opacity", new NumberSetting("Glass Opacity", 0.55f, 0.1f, 1.0f).step(0.05f));
    private final ColorSetting tint = this.addSetting("tint", new ColorSetting("Tint", 0xFFC8ECFF));
    private final NumberSetting tintStrength = this.addSetting("tint-strength", new NumberSetting("Tint Strength", 0.45f, 0.0f, 1.0f).step(0.05f));
    private final BooleanSetting shine = this.addSetting("shine", new BooleanSetting("Gloss Shine", true));

    public LiquidGlassModule() {
        super("liquid-glass", "Liquid Glass", "Your player model looks like glossy glass: see-through, tinted, with a moving shine. Only you see it.", ModuleCategory.VISUALS);
        instance = this;
    }

    /** True when this render state is your own player and the module is on. */
    public static boolean applies(Object state) {
        LiquidGlassModule m = instance;
        if (m == null || !m.isEnabled() || !(state instanceof class_10055 avatar)) {
            return false;
        }
        var self = class_310.method_1551().field_1724;
        return self != null && avatar.field_53528 == self.method_5628();
    }

    /** ARGB colour for the glass pass: the model's colour mixed toward the tint, with the glass opacity. */
    public static int color(int argb) {
        LiquidGlassModule m = instance;
        int t = m.tint.argb();
        float k = m.tintStrength.get();
        int r = mix((argb >> 16) & 0xFF, (t >> 16) & 0xFF, k), g = mix((argb >> 8) & 0xFF, (t >> 8) & 0xFF, k), b = mix(argb & 0xFF, t & 0xFF, k);
        int a = Math.round(((argb >>> 24) & 0xFF) * m.opacity.get());
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int mix(int a, int b, float k) {
        return Math.max(0, Math.min(255, Math.round(a + (b - a) * k)));
    }

    public static boolean shine() {
        LiquidGlassModule m = instance;
        return m != null && m.shine.get();
    }
}
