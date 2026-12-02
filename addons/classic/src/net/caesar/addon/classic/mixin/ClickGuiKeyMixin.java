package net.caesar.addon.classic.mixin;

import net.anubis.client.gui.ClickGuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keybind listener: Backspace/Delete clear a bind like Esc, and the left mouse button is no longer captured as a bind. */
@Mixin(value = ClickGuiRenderer.class, remap = false)
public abstract class ClickGuiKeyMixin {
    @Inject(method = "scanPressedKey", at = @At("RETURN"), cancellable = true, require = 0)
    private static void caesar$filterKey(CallbackInfoReturnable<Integer> cir) {
        int key = cir.getReturnValueI();
        if (key == 259 || key == 261) {
            cir.setReturnValue(256);
        } else if (key == 1000) {
            cir.setReturnValue(-1);
        }
    }
}
