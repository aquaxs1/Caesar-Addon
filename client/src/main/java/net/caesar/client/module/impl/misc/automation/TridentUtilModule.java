/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.misc.automation;

import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class TridentUtilModule
extends ClientModule {
    private final NumberSetting chargeScale = this.addSetting("scale", new NumberSetting("Charge Scale", 0.0f, 0.0f, 1.0f).step(0.1f));
    private final BooleanSetting noWater = this.addSetting("no-water", new BooleanSetting("No Water", true));

    public TridentUtilModule() {
        super("trident-util", "Trident Util", "Use tridents out of water and charge them faster.", ModuleCategory.DONUT);
    }

    private static TridentUtilModule active() {
        TridentUtilModule module = ModuleRegistry.get(TridentUtilModule.class);
        return module != null && module.isEnabled() ? module : null;
    }

    public static boolean allowOutOfWater() {
        TridentUtilModule module = TridentUtilModule.active();
        return module != null && module.noWater.get();
    }

    public static int minChargeTicks(int vanilla) {
        TridentUtilModule module = TridentUtilModule.active();
        if (module == null) {
            return vanilla;
        }
        return Math.max(1, Math.round((float)vanilla * module.chargeScale.get()));
    }
}
