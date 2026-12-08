package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.addon.advanced.modules.RealisticWaterModule;
import net.minecraft.class_11403;
import net.minecraft.class_4184;
import net.minecraft.class_638;
import net.minecraft.class_7285;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Realistic Water: longer view and a style-tinted fog underwater. Optional (require = 0). */
@Mixin(value = class_11403.class, remap = false)
public abstract class RealisticWaterFogMixin {
    @Inject(method = "method_42591", at = @At("RETURN"), require = 0, remap = false)
    private void caesar$underwaterView(class_7285 fog, class_4184 camera, class_638 level, float viewDistance, class_9779 tick, CallbackInfo ci) {
        RealisticWaterModule.underwater(fog);
    }

    @ModifyReturnValue(method = "method_71654", at = @At("RETURN"), require = 0, remap = false)
    private int caesar$underwaterColour(int argb) {
        return RealisticWaterModule.underwaterColour(argb);
    }
}
