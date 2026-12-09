package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.ReachModule;
import net.minecraft.class_1657;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PlayerEntity.getEntityInteractionRange: the Reach module can raise it, for the local player only. Optional (require = 0). */
@Mixin(value = class_1657.class, remap = false)
public abstract class ReachMixin {
    @Inject(method = "method_55755", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void caesar$reach(CallbackInfoReturnable<Double> cir) {
        if ((Object) this != class_310.method_1551().field_1724) {
            return;
        }
        double vanilla = cir.getReturnValueD();
        double raised = ReachModule.entityRange(vanilla);
        if (raised > vanilla) {
            cir.setReturnValue(raised);
        }
    }
}
