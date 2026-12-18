package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.CaesarCapeLayer;
import net.caesar.addon.advanced.modules.CapesModule;
import net.minecraft.class_10055;
import net.minecraft.class_11659;
import net.minecraft.class_4587;
import net.minecraft.class_972;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Capes: the vanilla cape layer skips your own player while the Caesar cape layer draws there (no double cape). */
@Mixin(class_972.class)
public abstract class CapeLayerMixin {
    @Inject(method = "method_4177(Lnet/minecraft/class_4587;Lnet/minecraft/class_11659;ILnet/minecraft/class_10055;FF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$ownCape(class_4587 matrices, class_11659 queue, int light, class_10055 state, float a, float b, CallbackInfo ci) {
        if (!((Object) this instanceof CaesarCapeLayer) && CapesModule.capeFor(state) != null) {
            ci.cancel();
        }
    }
}
