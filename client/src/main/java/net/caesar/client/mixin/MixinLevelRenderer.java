/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.sugar.Local
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.caesar.client.event.impl.Render3DEvent;
import net.caesar.client.mixin.AccessorGameRenderer;
import net.caesar.client.module.impl.render.world.NoRenderModule;
import net.caesar.client.util.render.ShaderOverlay;
import net.caesar.client.util.render.TracerEngine;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_12180;
import net.minecraft.class_310;
import net.minecraft.class_4184;
import net.minecraft.class_4604;
import net.minecraft.class_5636;
import net.minecraft.class_758;
import net.minecraft.class_761;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_761.class})
public abstract class MixinLevelRenderer {
    @ModifyArg(method={"method_22710"}, at=@At(value="INVOKE", target="Lnet/minecraft/class_863;method_23099(Lnet/minecraft/class_4604;DDDF)V"), index=0)
    private class_4604 caesar$onRenderLevel(class_4604 frustum, @Local(argsOnly=true, ordinal=0) Matrix4f viewRotation, @Local(argsOnly=true, ordinal=1) Matrix4f projection) {
        float partialTick = class_310.method_1551().method_61966().method_60637(false);
        TracerEngine.beginFrame(viewRotation, projection);
        try (class_12180.class_12181 capture = ShaderOverlay.capture();){
            Render3DEvent.dispatch(partialTick, frustum);
        }
        return frustum;
    }

    @ModifyArg(method={"method_22710"}, at=@At(value="INVOKE", target="Lnet/minecraft/class_761;method_62199(Lnet/minecraft/class_9909;Lnet/minecraft/class_12075;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Matrix4f;)V"), index=2)
    private GpuBufferSlice caesar$noFluidFogOnTop(GpuBufferSlice fog, @Local(argsOnly=true) class_4184 camera) {
        return MixinLevelRenderer.caesar$onTopFog(fog, camera);
    }

    @Unique
    private static GpuBufferSlice caesar$onTopFog(GpuBufferSlice fog, class_4184 camera) {
        if (camera.method_19334() == class_5636.field_27888) {
            return fog;
        }
        return ((AccessorGameRenderer)((Object)class_310.method_1551().field_1773)).caesar$getFogRenderer().method_71109(class_758.class_4596.field_60101);
    }

    @Inject(method={"method_22710"}, at={@At(value="TAIL")})
    private void caesar$overlayAfterShaderPack(CallbackInfo ci, @Local(argsOnly=true) GpuBufferSlice fog, @Local(argsOnly=true) class_4184 camera, @Local(argsOnly=true, ordinal=0) Matrix4f viewRotation, @Local(argsOnly=true, ordinal=1) Matrix4f projection) {
        if (ShaderOverlay.pending()) {
            ShaderOverlay.render(camera, viewRotation, projection, fog, MixinLevelRenderer.caesar$onTopFog(fog, camera));
        }
    }

    @Inject(method={"method_22710"}, at={@At(value="TAIL")})
    private void caesar$worldFogForHand(CallbackInfo ci, @Local(argsOnly=true) GpuBufferSlice fog, @Local(argsOnly=true) class_4184 camera) {
        if (camera.method_19334() != class_5636.field_27888) {
            RenderSystem.setShaderFog(fog);
        }
    }

    @Inject(method={"method_43788"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$keepSkyDuringBlindnessDarkness(class_4184 camera, CallbackInfoReturnable<Boolean> cir) {
        if (NoRenderModule.hideBlindnessDarkness()) {
            cir.setReturnValue(false);
        }
    }
}
