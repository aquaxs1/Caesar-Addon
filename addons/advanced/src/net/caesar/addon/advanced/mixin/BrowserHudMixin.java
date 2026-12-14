package net.caesar.addon.advanced.mixin;

import net.anubis.client.gui.HudRenderer;
import net.caesar.addon.advanced.modules.BrowserModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hides the HUD while the in-game browser is open. */
@Mixin(value = HudRenderer.class, remap = false)
public abstract class BrowserHudMixin {
    @Inject(method = "hasWork", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$hideForBrowser(CallbackInfoReturnable<Boolean> cir) {
        if (BrowserModule.screenOpen) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$skipRender(CallbackInfo ci) {
        if (BrowserModule.screenOpen) {
            ci.cancel();
        }
    }
}
