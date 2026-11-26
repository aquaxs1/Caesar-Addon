/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.world.NoRenderModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_12077;
import net.minecraft.class_243;
import net.minecraft.class_4066;
import net.minecraft.class_4184;
import net.minecraft.class_4597;
import net.minecraft.class_638;
import net.minecraft.class_9976;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_9976.class})
public abstract class MixinNoRenderWeather {
    @Inject(method={"method_62320"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$hideWeather(class_4597 bufferSource, class_243 camera, class_12077 state, CallbackInfo ci) {
        if (NoRenderModule.hideWeather()) {
            ci.cancel();
        }
    }

    @Inject(method={"method_62319"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$hideRainSplashes(class_638 level, class_4184 camera, int ticks, class_4066 particles, int radius, CallbackInfo ci) {
        if (NoRenderModule.hideWeather()) {
            ci.cancel();
        }
    }
}
