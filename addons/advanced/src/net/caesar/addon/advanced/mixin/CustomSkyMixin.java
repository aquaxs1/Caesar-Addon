package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.CustomSkyModule;
import net.minecraft.class_12076;
import net.minecraft.class_12131;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_638;
import net.minecraft.class_9975;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom Sky: draws the picture skies in place of (or over) the vanilla sky parts. Optional (require = 0). */
@Mixin(value = class_9975.class, remap = false)
public abstract class CustomSkyMixin {
    @Inject(method = "method_74926", at = @At("RETURN"), require = 0, remap = false)
    private void caesar$customSkyState(class_638 level, float partialTick, class_4184 camera, class_12076 state, CallbackInfo ci) {
        CustomSkyModule.extract(state);
    }

    @Inject(method = "method_62302", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$customSkyDisc(int colour, CallbackInfo ci) {
        if (CustomSkyModule.replaceDisc()) {
            ci.cancel();
        }
    }

    @Inject(method = "method_62302", at = @At("TAIL"), require = 0, remap = false)
    private void caesar$customSkyOverlay(int colour, CallbackInfo ci) {
        CustomSkyModule.overlayDisc();
    }

    @Inject(method = "method_62306", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$customSkySunrise(class_4587 pose, float sunAngle, int colour, CallbackInfo ci) {
        if (CustomSkyModule.hideSunrise()) {
            ci.cancel();
        }
    }

    @Inject(method = "method_62310", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$customSkyStars(float brightness, class_4587 pose, CallbackInfo ci) {
        if (CustomSkyModule.hideStars()) {
            ci.cancel();
        }
    }

    @Inject(method = "method_62305", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$customSkyDarkDisc(CallbackInfo ci) {
        if (CustomSkyModule.hideDarkDisc()) {
            ci.cancel();
        }
    }

    @Inject(method = "method_62303", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$customSkySun(float alpha, class_4587 pose, CallbackInfo ci) {
        if (CustomSkyModule.hideSunAndMoon()) {
            ci.cancel();
        }
    }

    @Inject(method = "method_62304", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$customSkyMoon(class_12131 phase, float alpha, class_4587 pose, CallbackInfo ci) {
        if (CustomSkyModule.hideSunAndMoon()) {
            ci.cancel();
        }
    }

    @Inject(method = "method_62312", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$customSkyEnd(CallbackInfo ci) {
        if (CustomSkyModule.replaceEnd()) {
            ci.cancel();
        }
    }
}
