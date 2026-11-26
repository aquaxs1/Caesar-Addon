/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyExpressionValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.render.esp.XrayModule;
import net.caesar.client.module.impl.render.world.FullbrightModule;
import net.caesar.client.module.impl.render.world.NoRenderModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_765;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_765.class})
public abstract class MixinLightTexture {
    @Shadow
    @Final
    private GpuTexture field_57927;

    @Inject(method={"method_3313"}, at={@At(value="FIELD", target="Lnet/minecraft/class_765;field_4135:Z", opcode=181, shift=At.Shift.AFTER)}, cancellable=true)
    private void caesar$xrayFullbright(float partialTick, CallbackInfo ci) {
        if (XrayModule.active != null) {
            RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.field_57927, -1);
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method={"method_3313"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_746;method_66279(Lnet/minecraft/class_6880;F)F")})
    private float caesar$hideDarknessPulse(float blendFactor) {
        if (NoRenderModule.hideBlindnessDarkness()) {
            return 0.0f;
        }
        return blendFactor;
    }

    @ModifyArg(method={"method_3313"}, at=@At(value="INVOKE", target="Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;", ordinal=6), index=0)
    private float caesar$fullbrightGamma(float gamma) {
        FullbrightModule fullbright = ModuleRegistry.get(FullbrightModule.class);
        if (fullbright != null && fullbright.isEnabled()) {
            return fullbright.gamma();
        }
        return gamma;
    }
}
