package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.caesar.addon.advanced.modules.JellyBlocksModule;
import net.minecraft.class_2338;
import net.minecraft.class_2464;
import net.minecraft.class_2680;
import net.minecraft.class_9810;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Leaves a block that Jelly Blocks is animating out of its chunk mesh while the wobbling copy is shown.
 * Hooks the render type check of the section compiler: Fabric's Indigo renderer redirects that same call to draw the
 * block itself, so answering "invisible" here skips the block both with and without Indigo.
 */
@Mixin(class_9810.class)
public abstract class JellyHideMixin {
    @WrapOperation(method = "method_60904", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/class_2680;method_26217()Lnet/minecraft/class_2464;"), require = 0)
    private class_2464 caesar$hideJelly(class_2680 state, Operation<class_2464> original, @Local(ordinal = 2) class_2338 pos) {
        if (JellyBlocksModule.hidden(pos)) {
            return class_2464.field_11455;
        }
        return original.call(state);
    }
}
