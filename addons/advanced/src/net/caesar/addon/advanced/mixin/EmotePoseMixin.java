package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.EmotesModule;
import net.minecraft.class_10055;
import net.minecraft.class_591;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emotes: bends your own player model after vanilla has posed it. */
@Mixin(class_591.class)
public abstract class EmotePoseMixin {
    @Inject(method = "method_62110", at = @At("TAIL"), require = 0)
    private void caesar$emote(class_10055 state, CallbackInfo ci) {
        EmotesModule.pose((class_591) (Object) this, state);
    }
}
