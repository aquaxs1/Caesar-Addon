package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.MouseInputEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1041;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_442;

/** Click Effects: every click in a menu throws something, from a plain ring to laurel leaves. The pieces are ClickFx. */
public final class ClickEffectsModule extends ClientModule {
    private static final String RIPPLE = "Ripple", CONFETTI = "Confetti", LAUREL = "Laurel Leaves", SPARKS = "Sparks", STARS = "Stars", BUBBLES = "Bubbles";
    private static final int[] LEAVES = {0xFF5E8C3A, 0xFF7FAE4C, 0xFFA9C46A, 0xFFE3C565, 0xFFC99A3B};
    private static ClickEffectsModule instance;

    private final ModeSetting effect = this.addSetting("effect", new ModeSetting("Effect", RIPPLE, RIPPLE, CONFETTI, LAUREL, SPARKS, STARS, BUBBLES));
    private final ModeSetting where = this.addSetting("where", new ModeSetting("Where", "Caesar Menus", "Caesar Menus", "All Menus"));
    private final ModeSetting colors = this.addSetting("colors", new ModeSetting("Colors", "Accent", "Accent", "Rainbow", "Custom"));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Custom Color", 0xFFE8BE5A));
    private final NumberSetting amount = this.addSetting("amount", new NumberSetting("Amount", 14, 4, 40).step(1));
    private final NumberSetting size = this.addSetting("size", new NumberSetting("Size", 1.0f, 0.5f, 2.5f).step(0.1f));
    private final BooleanSetting trail = this.addSetting("trail", new BooleanSetting("Cursor Trail", false));

    public ClickEffectsModule() {
        super("click-effects", "Click Effects", "Clicks in menus make rings, confetti, laurel leaves, sparks, stars or bubbles. Works in the Caesar menus or in every menu.", ModuleCategory.VISUALS);
        this.color.visibleWhen(() -> this.colors.is("Custom"));
        this.amount.visibleWhen(() -> !this.effect.is(RIPPLE));
        instance = this;
    }

    @Override
    public boolean enabledByDefault() {
        return true;
    }

    private boolean fits(class_437 screen) {
        if (screen == null) {
            return false;
        }
        String name = screen.getClass().getName();
        return this.where.is("All Menus") || screen instanceof class_442 || name.contains(".caesar.") || name.contains(".anubis.");
    }

    @EventHandler
    public void onMouse(MouseInputEvent event) {
        class_310 mc = class_310.method_1551();
        if (event.action == 1 && event.button <= 1 && this.fits(mc.field_1755)) {
            class_1041 w = mc.method_22683();
            float k = w.method_4489() / (float) Math.max(1, w.method_4480());
            this.at((float) mc.field_1729.method_1603() * k, (float) mc.field_1729.method_1604() * k, w.method_4506() / 1080.0f * this.size.get());
        }
    }

    private int[] palette() {
        return switch (this.colors.get()) {
            case "Rainbow" -> new int[]{0xFFFF5D6C, 0xFFFFA24D, 0xFFFFE066, 0xFF63D68B, 0xFF5CB8FF, 0xFFB48CFF};
            case "Custom" -> mix(this.color.argb() | 0xFF000000);
            default -> mix(SoftUi.accent());
        };
    }

    private static int[] mix(int c) {
        return new int[]{c, c, GuiStyles.lerp(c, 0xFFFFFFFF, 0.4f), GuiStyles.lerp(c, 0xFFFFFFFF, 0.75f)};
    }

    private void at(float x, float y, float u) {
        int[] c = this.palette();
        int n = Math.round(this.amount.get());
        switch (this.effect.get()) {
            case CONFETTI -> ClickFx.burst(ClickFx.BAR, x, y, c, n, u, 1);
            case LAUREL -> ClickFx.burst(ClickFx.LEAF, x, y, LEAVES, n, u, 1);
            case SPARKS -> ClickFx.burst(ClickFx.SPARK, x, y, c, n, u, 1);
            case STARS -> ClickFx.burst(ClickFx.STAR, x, y, c, n, u, 0.9f);
            case BUBBLES -> ClickFx.burst(ClickFx.BUBBLE, x, y, c, n, u, 0.6f);
            default -> ClickFx.ring(x, y, c[1], 46 * u, 0.55f);
        }
        ClickFx.ring(x, y, c[2], 24 * u, 0.36f);
    }

    /** Colour of the light behind the cursor, or 0 when there is none in this menu. */
    static int trail() {
        ClickEffectsModule m = instance;
        return m != null && m.isEnabled() && m.trail.get() && m.fits(class_310.method_1551().field_1755) ? m.palette()[1] : 0;
    }

    static float trailSize() {
        return instance == null ? 1 : instance.size.get();
    }
}
