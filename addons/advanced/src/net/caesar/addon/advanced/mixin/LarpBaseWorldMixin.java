package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.LarpBaseModule;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_638;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Larp Base: a block update from the server inside the base becomes the new "real" block; the base block stays. */
@Mixin(class_638.class)
public abstract class LarpBaseWorldMixin {
    @Inject(method = "method_41928", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$keepBase(class_2338 pos, class_2680 state, int flags, CallbackInfo ci) {
        if (LarpBaseModule.active && LarpBaseModule.serverBlock((class_638) (Object) this, pos, state)) {
            ci.cancel();
        }
    }
}
