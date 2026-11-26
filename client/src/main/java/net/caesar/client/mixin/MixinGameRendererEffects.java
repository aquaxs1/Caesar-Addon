/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyExpressionValue
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caesar.client.module.impl.misc.client.FreecamModule;
import net.caesar.client.module.impl.render.world.NoRenderModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1799;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_757.class})
public abstract class MixinGameRendererEffects {
    @ModifyExpressionValue(method={"method_3172"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_5498;method_31034()Z")})
    private boolean caesar$freecamHands(boolean firstPerson) {
        FreecamModule freecam = FreecamModule.active;
        return freecam != null && freecam.keepHands() || firstPerson;
    }

    @Inject(method={"method_3189"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$cancelTotemAnimation(class_1799 stack, CallbackInfo ci) {
        if (NoRenderModule.hideTotemAnimation()) {
            ci.cancel();
        }
    }

    @WrapOperation(method={"method_3188"}, at={@At(value="INVOKE", target="Ljava/lang/Math;max(FF)F")})
    private float caesar$cancelNauseaWobble(float portal, float nausea, Operation<Float> original) {
        if (NoRenderModule.hideNauseaPortal()) {
            return 0.0f;
        }
        return ((Float)original.call(new Object[]{Float.valueOf(portal), Float.valueOf(nausea)})).floatValue();
    }
}
