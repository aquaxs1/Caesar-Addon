/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.world.MotionBlurModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_757;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_757.class})
public abstract class MixinMotionBlurGameRenderer {
    @Inject(method={"method_3192"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_758;method_71108()V")})
    private void caesar$motionBlur(class_9779 deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (MotionBlurModule.active != null) {
            MotionBlurModule.afterWorld(renderLevel);
        }
    }
}
