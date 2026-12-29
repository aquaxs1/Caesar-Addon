package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.PerformanceModeModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F11 on Windows: a window without a frame over the whole screen, which the client only had for "Stream Only". The
 * graphics driver does not change its mode then, and other windows can lie on top without the game going black.
 */
@Pseudo
@Mixin(targets = "net/anubis/client/gui/BorderlessFullscreen", remap = false)
public abstract class BorderlessMixin {
    @Inject(method = "wanted", at = @At("HEAD"), cancellable = true, require = 0)
    private static void caesar$borderless(CallbackInfoReturnable<Boolean> cir) {
        if (PerformanceModeModule.borderless()) {
            cir.setReturnValue(true);
        }
    }
}
