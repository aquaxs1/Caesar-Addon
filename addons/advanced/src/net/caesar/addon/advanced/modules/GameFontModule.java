package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.minecraft.class_11719;
import net.minecraft.class_2960;

/**
 * Font Changer: draws every Minecraft text (chat, menus, tooltips, signs, scoreboard) in another font.
 * Ported from the "Game Font" option of SoberClient by Violet (GPL-3.0). The fonts are bundled unmodified under their
 * own licenses (SIL Open Font License 1.1, Apache 2.0, Ubuntu Font Licence), see FONT-LICENSES.txt.
 */
public final class GameFontModule extends ClientModule {
    /** Families: title, then the font file stem for the weights Regular, Medium, Bold, Black. */
    private static final String[][] FAMILIES = {
        {"Inter", "inter_regular", "inter_regular", "inter_bold", "inter_bold"},
        {"Geist", "geist_medium", "geist_medium", "geist_semibold", "geist_semibold"},
        {"Ubuntu", "ubuntu_regular", "ubuntu_medium", "ubuntu_bold", "ubuntu_bold"},
        {"Roboto", "roboto_regular", "roboto_medium", "roboto_bold", "roboto_black"},
        {"Montserrat", "montserrat_regular", "montserrat_medium", "montserrat_bold", "montserrat_black"},
        {"Source Sans", "sourcesans_regular", "sourcesans_semibold", "sourcesans_bold", "sourcesans_bold"},
        {"Nunito", "nunito_regular", "nunito_regular", "nunito_regular", "nunito_regular"},
        {"Xuong", "xuong_regular", "xuong_regular", "xuong_regular", "xuong_regular"},
        {"Isometra", "isometra_regular", "isometra_regular", "isometra_regular", "isometra_regular"},
        {"Roboto Mono", "robotomono_regular", "robotomono_medium", "robotomono_bold", "robotomono_bold"},
        {"Edu QLD Hand", "eduqldhand_regular", "eduqldhand_regular", "eduqldhand_bold", "eduqldhand_bold"},
        {"Black Ops One", "blackopsone_regular", "blackopsone_regular", "blackopsone_regular", "blackopsone_regular"},
        {"Caveat", "caveat_regular", "caveat_regular", "caveat_bold", "caveat_bold"},
    };
    private static final String[] WEIGHTS = {"Regular", "Medium", "Bold", "Black"};
    private static final class_11719 UNIFONT = new class_11719.class_11721(class_2960.method_60656("uniform"));
    private static volatile GameFontModule instance;

    private final ModeSetting font = this.addSetting("font", new ModeSetting("Font", "Inter", titles()));
    private final ModeSetting weight = this.addSetting("weight", new ModeSetting("Weight", "Regular", WEIGHTS));

    private String cachedKey;
    private class_11719 cached;

    public GameFontModule() {
        super("game-font", "Font Changer", "Draws all Minecraft text (chat, menus, tooltips, signs, scoreboard) in another font.", ModuleCategory.VISUALS);
        this.weight.visibleWhen(() -> hasWeights(this.font.get()));
        instance = this;
    }

    private static String[] titles() {
        String[] out = new String[FAMILIES.length + 2];
        for (int i = 0; i < FAMILIES.length; i++) {
            out[i] = FAMILIES[i][0];
        }
        out[FAMILIES.length] = "Unifont";
        out[FAMILIES.length + 1] = "Minecraft";
        return out;
    }

    private static boolean hasWeights(String title) {
        for (String[] f : FAMILIES) {
            if (f[0].equals(title)) {
                return !f[1].equals(f[4]);
            }
        }
        return false;
    }

    private class_11719 current() {
        String key = this.font.get() + "|" + this.weight.get();
        if (!key.equals(this.cachedKey)) {
            this.cachedKey = key;
            this.cached = null;
            if ("Unifont".equals(this.font.get())) {
                this.cached = UNIFONT;
            }
            for (String[] f : FAMILIES) {
                if (f[0].equals(this.font.get())) {
                    int w = Math.max(0, java.util.Arrays.asList(WEIGHTS).indexOf(this.weight.get()));
                    this.cached = new class_11719.class_11721(class_2960.method_60655("caesar", "game/" + f[1 + w]));
                }
            }
        }
        return this.cached;
    }

    /** Called by GameFontMixin for every text Minecraft draws: swaps the default font, keeps all special fonts. */
    public static class_11719 swap(class_11719 source) {
        GameFontModule module = instance;
        if (module == null || !module.isEnabled() || source == null || !source.equals(class_11719.field_61972)) {
            return source;
        }
        class_11719 chosen = module.current();
        return chosen == null ? source : chosen;
    }
}
