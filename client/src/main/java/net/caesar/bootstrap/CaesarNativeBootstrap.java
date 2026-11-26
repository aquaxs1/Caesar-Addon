/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.bootstrap;

import imgui.CaesarAndroidNative;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class CaesarNativeBootstrap
implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        CaesarAndroidNative.prepare();
    }
}
