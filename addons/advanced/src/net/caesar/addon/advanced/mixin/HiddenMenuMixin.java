package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.HiddenMenus;
import net.minecraft.class_310;
import net.minecraft.class_437;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Background AH look-ups: while a Caesar macro reads a server menu in the background, the menu's screen is not shown
 * (its slots still fill in, so the macro can read and click it) and you keep playing. Optional (require = 0).
 */
@Mixin(value = class_310.class, remap = false)
public abstract class HiddenMenuMixin {
    @Inject(method = "method_1507", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$hiddenMenu(class_437 screen, CallbackInfo ci) {
        if (HiddenMenus.onSetScreen((class_310) (Object) this, screen)) {
            ci.cancel();
        }
    }
}
