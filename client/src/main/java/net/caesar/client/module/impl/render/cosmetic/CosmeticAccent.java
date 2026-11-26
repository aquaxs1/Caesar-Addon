/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.cosmetic;

import net.caesar.client.config.ThemeStore;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.client.HudModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class CosmeticAccent {
    private CosmeticAccent() {
    }

    public static int argb() {
        HudModule hud = ModuleRegistry.get(HudModule.class);
        int argb = hud != null && hud.customAccent() ? hud.accentArgb() : ThemeStore.get().accent.argb();
        return argb | 0xFF000000;
    }
}
