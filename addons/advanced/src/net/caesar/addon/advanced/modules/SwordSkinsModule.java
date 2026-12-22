package net.caesar.addon.advanced.modules;

import java.util.HashMap;
import java.util.Map;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.minecraft.class_2960;

/**
 * Sword Skins: shows swords with another picture in the hand and the inventory. Enchantment glint and swing stay the
 * game's own. Only you see it. The pictures are Caesar's own pixel art (tools/anubis-1.0/sword_skins.py).
 */
public final class SwordSkinsModule extends ClientModule {
    /** Texture id, then the name shown in the menu. */
    static final String[][] STYLES = {
        {"gladius", "Gladius"},
        {"eagle", "Golden Eagle"},
        {"katana", "Katana"},
        {"flamberge", "Flamberge"},
        {"plasma_red", "Plasma Red"},
        {"plasma_blue", "Plasma Blue"},
        {"plasma_green", "Plasma Green"},
        {"frost", "Frost"},
        {"inferno", "Inferno"},
        {"void", "Void"},
        {"sakura", "Sakura"},
        {"crystal", "Crystal"},
        {"emerald", "Emerald"},
        {"bone", "Bone Saw"},
        {"candy", "Candy Cane"},
        {"shadow", "Shadow"}
    };
    private static final Map<String, class_2960> MODELS = new HashMap<>();
    private static volatile SwordSkinsModule instance;

    final ModeSetting style = this.addSetting("style", new ModeSetting("Style", STYLES[0][1], titles()));
    private final BooleanSetting netheriteOnly = this.addSetting("netherite-only", new BooleanSetting("Only Netherite & Diamond", false));

    public SwordSkinsModule() {
        super("sword-skins", "Sword Skins", "Gives every sword another look in the hand and the inventory, from the Gladius to glowing plasma blades. Only you see it.", ModuleCategory.VISUALS);
        instance = this;
        for (String[] s : STYLES) {
            MODELS.put(s[1], class_2960.method_60655("caesar", "sword/" + s[0]));
        }
    }

    private static String[] titles() {
        String[] out = new String[STYLES.length];
        for (int i = 0; i < STYLES.length; i++) {
            out[i] = STYLES[i][1];
        }
        return out;
    }

    /** Called by TotemModelMixin with the item model id of a stack. */
    public static class_2960 model(class_2960 model) {
        SwordSkinsModule module = instance;
        if (module == null || !module.isEnabled() || !"minecraft".equals(model.method_12836()) || !model.method_12832().endsWith("_sword")) {
            return model;
        }
        if (module.netheriteOnly.get() && !model.method_12832().startsWith("netherite") && !model.method_12832().startsWith("diamond")) {
            return model;
        }
        return MODELS.getOrDefault(module.style.get(), model);
    }
}
