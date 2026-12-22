package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.EmotesModule;
import net.minecraft.class_1007;
import net.minecraft.class_10055;
import net.minecraft.class_4587;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emotes that move the whole body (flips, sitting, push-ups). */
@Mixin(class_1007.class)
public abstract class EmoteBodyMixin {
    @Inject(method = "method_4212(Lnet/minecraft/class_10055;Lnet/minecraft/class_4587;FF)V", at = @At("TAIL"), require = 0)
    private void caesar$emoteBody(class_10055 state, class_4587 pose, float bodyRot, float scale, CallbackInfo ci) {
        EmotesModule.body(state, pose);
    }
}
