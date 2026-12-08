package net.caesar.addon.advanced.mixin;

import net.anubis.client.module.ClientModule;
import net.caesar.addon.advanced.modules.SniperAutoPrice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AH Sniper "Auto Price": works out Buy Below and Sell Price from the AH before sniping. Optional (require = 0). */
@Pseudo
@Mixin(targets = {"net.caesar.client.module.impl.donutmacros.AhSniperModule", "net.anubis" + ".client.module.impl.donutmacros.AhSniperModule"}, remap = false)
public abstract class AhSniperAutoPriceMixin {
    @Inject(method = "<init>", at = @At("TAIL"), require = 0, remap = false)
    private void caesar$autoPriceSettings(CallbackInfo ci) {
        SniperAutoPrice.install((ClientModule) (Object) this);
    }

    @Inject(method = "onEnable", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$autoPrice(CallbackInfo ci) {
        if (SniperAutoPrice.beforeEnable((ClientModule) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "onDisable", at = @At("HEAD"), require = 0, remap = false)
    private void caesar$autoPriceStop(CallbackInfo ci) {
        SniperAutoPrice.stop((ClientModule) (Object) this);
    }
}
