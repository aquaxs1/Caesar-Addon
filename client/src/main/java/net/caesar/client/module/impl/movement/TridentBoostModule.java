/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.movement;

import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class TridentBoostModule
extends ClientModule {
    public static volatile TridentBoostModule active;
    private final NumberSetting boost = this.addSetting("boost", new NumberSetting("Boost", 2.0f, 0.1f, 10.0f).step(0.1f));
    private final BooleanSetting outOfWater = this.addSetting("out-of-water", new BooleanSetting("Out Of Water", true));

    public TridentBoostModule() {
        super("trident-boost", "Trident Boost", "Boosts you when using riptide with a trident.", ModuleCategory.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        active = this;
    }

    @Override
    protected void onDisable() {
        active = null;
    }

    public static double riptideMultiplier() {
        TridentBoostModule module = active;
        return module != null ? (double)module.boost.get() : 1.0;
    }

    public static boolean allowOutOfWater() {
        TridentBoostModule module = active;
        return module != null && module.outOfWater.get();
    }
}
