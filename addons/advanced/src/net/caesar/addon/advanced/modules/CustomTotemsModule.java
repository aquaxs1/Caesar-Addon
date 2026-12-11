package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2960;

/**
 * Custom Totems: shows the totem of undying in another style in your hand, your inventory and the pop animation.
 * Only you see it. Ported from the Custom Totems module of SoberClient by Violet (GPL-3.0), textures included.
 */
public final class CustomTotemsModule extends ClientModule {
    private static final class_2960 VANILLA = class_2960.method_60656("totem_of_undying");
    /** Texture id, then the name shown in the menu. */
    private static final String[][] STYLES = {
        {"shadow", "Shadow"},
        {"frost_ghost", "Frost Ghost"},
        {"xkisses_pink_blue", "Xkisses Pink Blue"},
        {"blue_eyes", "Blue Eyes"},
        {"stone_statue", "Stone Statue"},
        {"mini", "Mini"},
        {"violet_eyes", "Violet Eyes"},
        {"red_eyes", "Red Eyes"},
        {"gentleman", "Gentleman"},
        {"void", "Void"},
        {"silver", "Silver"},
        {"ember", "Ember"},
        {"steve", "Steve"},
        {"pale_emerald", "Pale Emerald"},
        {"classic_dusk", "Classic Dusk"},
        {"classic_ash", "Classic Ash"},
        {"slime", "Slime"},
        {"amethyst_blob", "Amethyst Blob"},
        {"nightshade", "Nightshade"},
        {"ice", "Ice"},
        {"blaze", "Blaze"},
        {"lime", "Lime"},
        {"ender", "Ender"},
        {"rose", "Rose"},
        {"aqua", "Aqua"},
        {"coral", "Coral"},
        {"pearl", "Pearl"},
        {"emerald", "Emerald"},
        {"lavender", "Lavender"},
        {"ruby", "Ruby"},
        {"sapphire", "Sapphire"},
        {"gold", "Gold"},
        {"mint", "Mint"},
        {"bubblegum", "Bubblegum"},
        {"demon_eyes", "Demon Eyes"},
        {"snow", "Snow"},
        {"neon_lime", "Neon Lime"},
        {"copper", "Copper"},
        {"salmon", "Salmon"},
        {"navy", "Navy"},
        {"crimson", "Crimson"},
        {"lilac", "Lilac"},
        {"peach", "Peach"},
        {"teal", "Teal"},
        {"jade", "Jade"},
        {"ghost", "Ghost"},
        {"sakura", "Sakura"},
        {"sky", "Sky"},
        {"inferno", "Inferno"},
        {"magenta", "Magenta"},
        {"glacier", "Glacier"},
        {"zombie", "Zombie"},
        {"frost", "Frost"},
        {"cherry", "Cherry"},
        {"snowman", "Snowman"},
        {"antlers", "Antlers"},
        {"gray_figure", "Gray Figure"},
        {"royal_violet", "Royal Violet"},
        {"purple_gaze", "Purple Gaze"},
        {"marble", "Marble"},
        {"pale_watcher", "Pale Watcher"},
        {"shade", "Shade"},
        {"santa", "Santa"},
        {"pink_gaze", "Pink Gaze"},
        {"green_gaze", "Green Gaze"},
        {"statue", "Statue"},
        {"batman", "Batman"},
        {"demon", "Demon"},
        {"redstone", "Redstone"},
        {"mint_gaze", "Mint Gaze"},
        {"rose_gaze", "Rose Gaze"},
        {"cat", "Cat"},
        {"pink_figure", "Pink Figure"},
        {"hellspawn", "Hellspawn"},
        {"sunset", "Sunset"},
        {"dark_figure", "Dark Figure"},
        {"orchid", "Orchid"},
        {"classic_hd", "Classic HD"},
        {"crystal", "Crystal"},
        {"purple_hd", "Purple HD"},
        {"pink_ghost", "Pink Ghost"},
        {"tiny", "Tiny"},
        {"honey", "Honey"},
        {"skull", "Skull"},
        {"polar", "Polar"},
        {"emerald_gaze", "Emerald Gaze"},
        {"monkey", "Monkey"},
        {"ocean_gaze", "Ocean Gaze"},
        {"pocket", "Pocket"},
        {"lilac_figure", "Lilac Figure"},
        {"bright_hd", "Bright HD"},
        {"blush", "Blush"},
        {"robot", "Robot"},
        {"pink_robot", "Pink Robot"},
        {"dark_statue", "Dark Statue"},
        {"spirit", "Spirit"},
        {"wisp", "Wisp"}
    };
    private static volatile CustomTotemsModule instance;

    private final ModeSetting style = this.addSetting("style", new ModeSetting("Style", STYLES[0][1], titles()));
    private String cachedTitle;
    private class_2960 cachedModel;

    public CustomTotemsModule() {
        super("custom-totems", "Custom Totems", "Swaps the totem of undying for another totem style in your hand, inventory and the pop animation. Only you see it.", ModuleCategory.VISUALS);
        instance = this;
    }

    private static String[] titles() {
        String[] out = new String[STYLES.length];
        for (int i = 0; i < STYLES.length; i++) {
            out[i] = STYLES[i][1];
        }
        return out;
    }

    private class_2960 current() {
        String title = this.style.get();
        if (!title.equals(this.cachedTitle)) {
            this.cachedTitle = title;
            this.cachedModel = null;
            for (String[] s : STYLES) {
                if (s[1].equals(title)) {
                    this.cachedModel = class_2960.method_60655("caesar", "totem/" + s[0]);
                }
            }
        }
        return this.cachedModel;
    }

    /** Called by TotemModelMixin with the item model id of a stack. */
    public static class_2960 model(class_1799 stack, class_2960 model) {
        CustomTotemsModule module = instance;
        if (module == null || !module.isEnabled() || !VANILLA.equals(model) || !stack.method_31574(class_1802.field_8288)) {
            return model;
        }
        class_2960 chosen = module.current();
        return chosen == null ? model : chosen;
    }
}
