/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.world.JumpCirclesModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_11658;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_761;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_761.class})
public abstract class MixinJumpCirclesLevelRenderer {
    @Inject(method={"method_62206"}, at={@At(value="HEAD")})
    private void caesar$jumpCircles(class_4587 poseStack, class_4597.class_4598 crumblingBuffers, class_11658 levelRenderState, CallbackInfo ci) {
        if (JumpCirclesModule.active != null) {
            JumpCirclesModule.renderLevel(levelRenderState.field_63082);
        }
    }
}
