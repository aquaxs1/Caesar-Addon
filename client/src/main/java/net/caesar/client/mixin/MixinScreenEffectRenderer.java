/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyExpressionValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.caesar.client.module.impl.render.view.CustomFovModule;
import net.caesar.client.module.impl.render.world.NoRenderModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1058;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_4603;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_4603.class})
public abstract class MixinScreenEffectRenderer {
    @ModifyExpressionValue(method={"method_23067"}, at={@At(value="NEW", target="()Lnet/minecraft/class_4587;")})
    private class_4587 caesar$undoCustomFov(class_4587 poseStack) {
        float scale = CustomFovModule.screenEffectScale();
        if (scale != 1.0f) {
            poseStack.method_23760().method_23761().scale(scale, scale, 1.0f);
        }
        return poseStack;
    }

    @Inject(method={"method_23070"}, at={@At(value="HEAD")}, cancellable=true)
    private static void caesar$cancelFireOverlay(class_4587 poseStack, class_4597 bufferSource, class_1058 sprite, CallbackInfo ci) {
        if (NoRenderModule.hideFireOverlay()) {
            ci.cancel();
        }
    }
}
