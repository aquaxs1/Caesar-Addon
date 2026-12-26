package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import imgui.ImDrawData;
import net.caesar.addon.advanced.modules.Glass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Liquid glass inside ImGui's own drawing order: pictures with the glass number are drawn by the glass shader (Glass). */
@Pseudo
@Mixin(targets = "imgui.gl3.ImGuiImplGl3", remap = false)
public abstract class GlassHookMixin {
    @Inject(method = "renderDrawData", at = @At("HEAD"), require = 0)
    private void caesar$beforeGlass(ImDrawData data, CallbackInfo ci) {
        Glass.before(data.getDisplaySizeX() * data.getFramebufferScaleX(), data.getDisplaySizeY() * data.getFramebufferScaleY());
    }

    /** Only the call in the draw loop (the second one gives Minecraft its texture back). */
    @WrapOperation(method = "renderDrawData", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL32;glBindTexture(II)V", ordinal = 0), require = 0)
    private void caesar$glass(int target, int texture, Operation<Void> original) {
        if (!Glass.bind(texture)) {
            original.call(target, texture);
        }
    }

    @Inject(method = "renderDrawData", at = @At("RETURN"), require = 0)
    private void caesar$afterGlass(ImDrawData data, CallbackInfo ci) {
        Glass.after();
    }
}
