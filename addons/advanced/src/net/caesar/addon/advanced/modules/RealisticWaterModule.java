package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.impl.render.PinkWater;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1920;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_310;
import net.minecraft.class_3610;
import net.minecraft.class_3612;
import net.minecraft.class_4076;
import net.minecraft.class_638;
import net.minecraft.class_7285;
import net.minecraft.class_761;

/**
 * Water that reads its own depth: the tint runs from a light shallow colour near the shore to a dark deep colour over deep
 * water, shallow water is easier to see through, and you can see further underwater. A style replaces the biome water
 * colours ("Natural" keeps them and only shades them by depth). Depth shading and clarity need the vanilla chunk renderer;
 * with Sodium only the style colour and the underwater view apply. Only you see any of it.
 *
 * <p>The colour and the see-through amount are worked out per water block while chunk meshes are built (on the worker
 * threads), from a snapshot of the settings. Changing a colour setting rebuilds the chunk sections that hold water.
 */
public final class RealisticWaterModule extends ClientModule {
    static final String NATURAL = "Natural";
    static final String CUSTOM = "Custom";
    /** Depth (in blocks of water) at which the deep colour is reached. */
    private static final int MAX_DEPTH = 10;
    private static final ThreadLocal<float[]> ALPHA = ThreadLocal.withInitial(() -> new float[]{1.0f});
    private static volatile Look look;

    private final ModeSetting style = this.addSetting("style", new ModeSetting("Style", NATURAL, NATURAL, "Tropical", "Deep Blue", "Crystal", CUSTOM));
    private final ColorSetting shallow = this.addSetting("shallow", new ColorSetting("Shallow Color", 0xFF3CE0CF));
    private final ColorSetting deep = this.addSetting("deep", new ColorSetting("Deep Color", 0xFF0A3C7A));
    private final BooleanSetting depth = this.addSetting("depth", new BooleanSetting("Depth Shading", true));
    private final NumberSetting clarity = this.addSetting("clarity", new NumberSetting("Clarity (%)", 35.0f, 0.0f, 90.0f).step(5.0f));
    private final NumberSetting view = this.addSetting("view", new NumberSetting("Underwater View", 2.0f, 1.0f, 4.0f).step(0.25f));
    private final BooleanSetting fog = this.addSetting("fog", new BooleanSetting("Tint Underwater Fog", true));

    private long rebuildAt;

    public RealisticWaterModule() {
        super("realistic-water", "Realistic Water", "Water shaded by depth, clearer shallows and more view underwater (only you see it).", ModuleCategory.VISUALS);
        this.shallow.visibleWhen(() -> this.style.is(CUSTOM));
        this.deep.visibleWhen(() -> this.style.is(CUSTOM));
        this.fog.visibleWhen(() -> !this.style.is(NATURAL));
        Runnable recolour = this::recoloured;
        this.style.onChange(recolour);
        this.shallow.onChange(recolour);
        this.deep.onChange(recolour);
        this.depth.onChange(recolour);
        this.clarity.onChange(recolour);
        Runnable retune = () -> {
            if (this.isEnabled()) {
                look = this.snapshot();
            }
        };
        this.view.onChange(retune);
        this.fog.onChange(retune);
    }

    @Override
    protected void onEnable() {
        look = this.snapshot();
        this.rebuildAt = 0L;
        refresh();
    }

    @Override
    protected void onDisable() {
        look = null;
        this.rebuildAt = 0L;
        refresh();
    }

    private void recoloured() {
        if (!this.isEnabled()) {
            return;
        }
        look = this.snapshot();
        // sliders fire many changes while dragged: rebuild once they settle
        this.rebuildAt = System.currentTimeMillis() + 400L;
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        if (this.rebuildAt != 0L && System.currentTimeMillis() >= this.rebuildAt) {
            this.rebuildAt = 0L;
            refresh();
        }
    }

    private Look snapshot() {
        String s = this.style.get();
        int shallowRgb;
        int deepRgb;
        float extraClarity = 0.0f;
        switch (s) {
            case "Tropical" -> {
                shallowRgb = 0x3CE0CF;
                deepRgb = 0x0A6E9E;
            }
            case "Deep Blue" -> {
                shallowRgb = 0x2F80D9;
                deepRgb = 0x0A1E55;
            }
            case "Crystal" -> {
                shallowRgb = 0xA0F2FF;
                deepRgb = 0x3B8FD4;
                extraClarity = 0.2f;
            }
            case CUSTOM -> {
                shallowRgb = this.shallow.rgb();
                deepRgb = this.deep.rgb();
            }
            default -> {
                shallowRgb = 0;
                deepRgb = 0;
            }
        }
        float see = Math.min(0.9f, this.clarity.get() / 100.0f + extraClarity);
        return new Look(NATURAL.equals(s), shallowRgb & 0xFFFFFF, deepRgb & 0xFFFFFF, this.depth.get(), see, this.view.get(), this.fog.get());
    }

    /** Rebuilds every loaded chunk section that holds water, so the new colours show at once. Game thread only. */
    private static void refresh() {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        class_761 renderer = mc.field_1769;
        if (level == null || renderer == null || mc.field_1773 == null) {
            return;
        }
        level.method_23784();
        class_4076 at = class_4076.method_18680(mc.field_1773.method_19418().method_71156());
        int radius = mc.field_1690.method_38521() + 1;
        for (int x = at.method_18674() - radius; x <= at.method_18674() + radius; x++) {
            for (int z = at.method_18687() - radius; z <= at.method_18687() + radius; z++) {
                class_2818 chunk = level.method_2935().method_21730(x, z);
                if (chunk == null) {
                    continue;
                }
                class_2826[] sections = chunk.method_12006();
                for (int i = 0; i < sections.length; i++) {
                    class_2826 section = sections[i];
                    if (section == null || section.method_38292() || !section.method_19523(RealisticWaterModule::holdsWater)) {
                        continue;
                    }
                    renderer.method_8571(x, chunk.method_31604(i), z);
                }
            }
        }
    }

    private static boolean holdsWater(class_2680 state) {
        return class_3612.field_15910.method_15780(state.method_26227().method_15772());
    }

    // ---- hooks (called from the mixins; the first three run on chunk-build worker threads) ----

    /** Fluid renderer, start of one fluid block: lava and other fluids keep full opacity. */
    public static void beginFluid() {
        if (look != null) {
            ALPHA.get()[0] = 1.0f;
        }
    }

    /** Fluid renderer: the tint of one water block (rgb is the biome-blended colour). Also picks its see-through amount. */
    public static int tint(class_1920 world, class_2338 pos, class_3610 fluid, int rgb) {
        Look l = look;
        if (l == null) {
            return rgb;
        }
        float[] alpha = ALPHA.get();
        if (PinkWater.shows()) {
            alpha[0] = 1.0f;
            return rgb;
        }
        float t = l.depth ? depthShare(world, pos, fluid) : 0.5f;
        alpha[0] = 1.0f - l.clarity * (1.0f - t);
        if (l.natural) {
            return l.depth ? mix(mix(rgb, 0xFFFFFF, 0.22f), scale(rgb, 0.5f), t) : rgb;
        }
        return mix(l.shallow, l.deep, t);
    }

    /** Fluid renderer: vertex alpha for the block set up by {@link #tint}. */
    public static float alpha() {
        return look == null ? 1.0f : ALPHA.get()[0];
    }

    /** Biome water colour (used by Sodium, cauldrons and the vanilla blend): a style's middle colour. */
    public static int biomeWater(int rgb) {
        Look l = look;
        if (l == null || l.natural || PinkWater.shows()) {
            return rgb;
        }
        return rgb & 0xFF000000 | mix(l.shallow, l.deep, 0.5f);
    }

    /** Underwater fog distances. */
    public static void underwater(class_7285 fog) {
        Look l = look;
        if (l == null || l.view <= 1.0f) {
            return;
        }
        fog.field_60584 = further(fog.field_60584, l.view);
        fog.field_60099 = further(fog.field_60099, l.view);
        fog.field_60100 = further(fog.field_60100, l.view);
    }

    /** Underwater fog colour: leans to the style's deep colour at the fog's own brightness. */
    public static int underwaterColour(int argb) {
        Look l = look;
        if (l == null || l.natural || !l.fog || PinkWater.shows()) {
            return argb;
        }
        float lum = luminance(argb);
        float deepLum = Math.max(luminance(l.deep), 0.02f);
        int target = scale(l.deep, Math.min(4.0f, lum / deepLum));
        return argb & 0xFF000000 | mix(argb & 0xFFFFFF, target, 0.65f);
    }

    private static float further(float end, float k) {
        return Math.min(end * k, Math.max(end, 256.0f));
    }

    /**
     * 0 for shallow water, 1 for deep. Only the top block of a body of still water counts the water below it; blocks with
     * water above sit inside the body (their faces show only from underwater) and take the deep colour; flowing water
     * (streams, falls, spreading edges) stays light. Stays within one chunk section of the block, which the mesh region
     * always covers.
     */
    private static float depthShare(class_1920 world, class_2338 pos, class_3610 fluid) {
        try {
            if (!fluid.method_15771()) {
                return 0.15f;
            }
            class_2338.class_2339 at = pos.method_25503();
            if (water(world, at.method_10098(class_2350.field_11036))) {
                return 1.0f;
            }
            at.method_10101(pos);
            int depth = 1;
            while (depth < MAX_DEPTH && water(world, at.method_10098(class_2350.field_11033))) {
                depth++;
            }
            float x = (depth - 1) / (float) (MAX_DEPTH - 1);
            return 1.0f - (1.0f - x) * (1.0f - x);
        } catch (RuntimeException outsideRegion) {
            return 0.5f;
        }
    }

    private static boolean water(class_1920 world, class_2338 pos) {
        return class_3612.field_15910.method_15780(world.method_8316(pos).method_15772());
    }

    static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
        int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
        int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return r << 16 | g << 8 | bl;
    }

    static int scale(int rgb, float k) {
        int r = Math.min(255, Math.round((rgb >> 16 & 0xFF) * k));
        int g = Math.min(255, Math.round((rgb >> 8 & 0xFF) * k));
        int b = Math.min(255, Math.round((rgb & 0xFF) * k));
        return r << 16 | g << 8 | b;
    }

    private static float luminance(int rgb) {
        return (0.2126f * (rgb >> 16 & 0xFF) + 0.7152f * (rgb >> 8 & 0xFF) + 0.0722f * (rgb & 0xFF)) / 255.0f;
    }

    record Look(boolean natural, int shallow, int deep, boolean depth, float clarity, float view, boolean fog) {
    }
}
