/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.input;

import imgui.glfw.CaesarKeys;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1041;
import net.minecraft.class_3675;

@Environment(value=EnvType.CLIENT)
public final class CaesarKeyPolling {
    private CaesarKeyPolling() {
    }

    public static boolean isKeyDown(class_1041 window, int key) {
        return CaesarKeys.isAndroid() ? CaesarKeys.getKey(window.method_4490(), key) == 1 : class_3675.method_15987(window, key);
    }
}
