package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.GuiStyles;
import net.minecraft.class_757;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Transparent Clarity: the world behind the menu stays sharp instead of getting the game's menu blur. */
@Mixin(class_757.class)
public abstract class ClearWorldMixin {
    @Inject(method = "method_57796", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$clearWorld(CallbackInfo ci) {
        if (GuiStyles.clearWorld()) {
            ci.cancel();
        }
    }
}
