package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.minecraft.class_10055;
import net.minecraft.class_11890;
import net.minecraft.class_12079;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_8685;

/**
 * Capes: a Caesar cape with the eagle in different animated styles. Only you see it.
 * Ported from the Capes module of SoberClient by Violet (GPL-3.0), redrawn with the Caesar artwork.
 */
public final class CapesModule extends ClientModule {
    private static final class_12079.class_12081 ELYTRA = new class_12079.class_10726(class_2960.method_60656("entity/equipment/wings/elytra"));
    private static volatile CapesModule instance;
    private static boolean broken;

    final ModeSetting style = this.addSetting("style", new ModeSetting("Style", Style.CaesarShine.label, Style.labels()));
    private final BooleanSetting effects = this.addSetting("effects", new BooleanSetting("Effects", true));
    private final BooleanSetting alwaysShow = this.addSetting("always-show", new BooleanSetting("Always Show", true));

    public CapesModule() {
        super("caesar-capes", "Capes", "A Caesar cape with the eagle in different animated styles. Only you see it.", ModuleCategory.VISUALS);
        instance = this;
    }

    /** Called by AccessoryLayerMixin after the player's render state was filled. */
    /** The cape stays visible on top of a 3D Character. */
    public static boolean showsOnCharacter() {
        CapesModule module = instance;
        return module != null && module.isEnabled();
    }

    /** Cape texture for this render state when it is your own player and Capes is on, else null. */
    public static class_2960 capeFor(class_10055 state) {
        CapesModule module = instance;
        if (module == null || !module.isEnabled() || broken || state == null) {
            return null;
        }
        net.minecraft.class_746 self = class_310.method_1551().field_1724;
        if (self == null || state.field_53528 != self.method_5628()) {
            return null;
        }
        try {
            return CapeTexture.asset(Style.of(module.style.get()), module.effects.get()).comp_3627();
        } catch (Throwable t) {
            broken = true;
            return null;
        }
    }

    public static void apply(class_11890 entity, class_10055 state) {
        CapesModule module = instance;
        if (module == null || !module.isEnabled() || entity != class_310.method_1551().field_1724) {
            return;
        }
        if (broken) {
            return;
        }
        class_12079.class_12081 cape;
        try {
            cape = CapeTexture.asset(Style.of(module.style.get()), module.effects.get());
        } catch (Throwable t) {
            // Painting needs Java's image library (java.awt), which some mobile launchers leave out.
            broken = true;
            return;
        }
        class_8685 skin = state.field_53520;
        state.field_53520 = new class_8685(skin.comp_1626(), cape, skin.comp_1628() != null ? skin.comp_1628() : ELYTRA, skin.comp_1629(), skin.comp_1630());
        if (module.alwaysShow.get()) {
            state.field_53532 = true;
        }
    }

    public enum Style {
        Caesar("Caesar"),
        CaesarShine("Caesar Shine"),
        NeonEagle("Neon Eagle"),
        Drip("Drip"),
        Wreath("Wreath"),
        Wordmark("Wordmark"),
        Lightning("Lightning"),
        NightSky("Night Sky"),
        Smoke("Smoke"),
        Chrome("Chrome"),
        Legion("Legion"),
        Galaxy("Galaxy"),
        Aurora("Aurora"),
        Lava("Lava"),
        Ocean("Ocean"),
        Sakura("Sakura"),
        Matrix("Matrix"),
        Synthwave("Synthwave");

        final String label;

        Style(String label) {
            this.label = label;
        }

        static String[] labels() {
            Style[] all = values();
            String[] out = new String[all.length];
            for (int i = 0; i < all.length; i++) {
                out[i] = all[i].label;
            }
            return out;
        }

        static Style of(String label) {
            for (Style s : values()) {
                if (s.label.equals(label)) {
                    return s;
                }
            }
            return CaesarShine;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }
}
