package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.caesar.addon.advanced.modules.RealisticWaterModule;
import net.minecraft.class_1920;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3610;
import net.minecraft.class_4588;
import net.minecraft.class_775;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Realistic Water: depth-shaded tint and see-through shallows in the vanilla fluid renderer. Optional (require = 0). */
@Mixin(value = class_775.class, remap = false)
public abstract class RealisticWaterRendererMixin {
    @Inject(method = "method_3347", at = @At("HEAD"), require = 0, remap = false)
    private void caesar$waterBegin(class_1920 world, class_2338 pos, class_4588 consumer, class_2680 block, class_3610 fluid, CallbackInfo ci) {
        RealisticWaterModule.beginFluid();
    }

    @ModifyExpressionValue(method = "method_3347", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1163;method_4961(Lnet/minecraft/class_1920;Lnet/minecraft/class_2338;)I", remap = false), require = 0, remap = false)
    private int caesar$waterTint(int rgb, @Local(argsOnly = true) class_1920 world, @Local(argsOnly = true) class_2338 pos, @Local(argsOnly = true) class_3610 fluid) {
        return RealisticWaterModule.tint(world, pos, fluid, rgb);
    }

    @ModifyArg(method = "method_23072", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4588;method_22915(FFFF)Lnet/minecraft/class_4588;", remap = false), index = 3, require = 0, remap = false)
    private float caesar$waterAlpha(float alpha) {
        return alpha * RealisticWaterModule.alpha();
    }
}
