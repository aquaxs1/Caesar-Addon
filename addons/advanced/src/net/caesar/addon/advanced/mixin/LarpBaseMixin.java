package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.addon.advanced.modules.LarpBaseModule;
import net.minecraft.class_1922;
import net.minecraft.class_2338;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_3726;
import net.minecraft.class_4970;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Larp Base: blocks that only exist in your copy of the world keep the collision of the real block. */
@Mixin(class_4970.class_4971.class)
public abstract class LarpBaseMixin {
    @ModifyReturnValue(method = "method_26194(Lnet/minecraft/class_1922;Lnet/minecraft/class_2338;Lnet/minecraft/class_3726;)Lnet/minecraft/class_265;",
        at = @At("RETURN"), require = 0)
    private class_265 caesar$realCollision(class_265 shape, class_1922 world, class_2338 pos, class_3726 context) {
        if (!LarpBaseModule.active || pos == null) {
            return shape;
        }
        class_2680 real = LarpBaseModule.original(pos.method_10063());
        if (real == null || real == (Object) this) {
            return shape;
        }
        return real.method_26194(world, pos, context);
    }
}
