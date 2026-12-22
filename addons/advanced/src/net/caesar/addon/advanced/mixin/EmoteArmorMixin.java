package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.EmotesModule;
import net.minecraft.class_10034;
import net.minecraft.class_10055;
import net.minecraft.class_572;
import net.minecraft.class_591;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emotes: armour, wings and cape have their own models; they take the same pose as the player under them. */
@Mixin(class_572.class)
public abstract class EmoteArmorMixin {
    @Inject(method = "method_17087(Lnet/minecraft/class_10034;)V", at = @At("TAIL"), require = 0)
    private void caesar$emoteArmor(class_10034 state, CallbackInfo ci) {
        if (state instanceof class_10055 player && !((Object) this instanceof class_591)) {
            EmotesModule.pose((class_572<?>) (Object) this, player);
        }
    }
}
