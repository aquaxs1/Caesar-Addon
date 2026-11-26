/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.misc.automation;

import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class SlowSwingModule
extends ClientModule {
    private final NumberSetting speed = this.addSetting("speed", new NumberSetting("Speed", 0.25f, 0.1f, 2.0f).step(0.05f));

    public SlowSwingModule() {
        super("slow-swing", "Slow Swing", "Control hand swing animation speed.", ModuleCategory.MISC);
    }

    public int getModifiedSwingDuration(int vanilla) {
        float s = this.speed.get();
        if (s <= 0.0f) {
            s = 0.1f;
        }
        int modified = Math.round((float)vanilla / s);
        return Math.max(1, modified);
    }
}
