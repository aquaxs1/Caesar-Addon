package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.PerformanceModeModule;
import net.minecraft.class_9919;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Performance Mode: lower frame-rate cap while the game is in the background or in a menu without a world. */
@Mixin(class_9919.class)
public abstract class PerformanceModeMixin {
    @Inject(method = "method_61937", at = @At("RETURN"), cancellable = true, require = 0)
    private void caesar$limit(CallbackInfoReturnable<Integer> cir) {
        int fps = PerformanceModeModule.limit(cir.getReturnValueI());
        if (fps != cir.getReturnValueI()) {
            cir.setReturnValue(fps);
        }
    }
}
