/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.sun.jna.Platform
 */
package net.caesar.client.gui.screen;

import com.sun.jna.Platform;
import net.caesar.client.module.impl.misc.client.NoInvLeakModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1041;
import net.minecraft.class_310;

@Environment(value=EnvType.CLIENT)
public final class BorderlessFullscreen {
    private BorderlessFullscreen() {
    }

    public static boolean wanted() {
        return Platform.isWindows() && NoInvLeakModule.wantsBorderless();
    }

    public static void tick() {
        class_1041 window = class_310.method_1551().method_22683();
        if (!window.method_4498()) {
            return;
        }
        Switchable switchable = (Switchable)((Object)window);
        if (BorderlessFullscreen.wanted() != switchable.caesar$isBorderless()) {
            switchable.caesar$reapplyMode();
        }
    }

    @Environment(value=EnvType.CLIENT)
    public static interface Switchable {
        public boolean caesar$isBorderless();

        public void caesar$reapplyMode();
    }
}
