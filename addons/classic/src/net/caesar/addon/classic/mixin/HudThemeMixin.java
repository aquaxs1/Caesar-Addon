package net.caesar.addon.classic.mixin;

import com.google.gson.JsonObject;
import net.anubis.client.config.HudTheme;
import net.caesar.addon.classic.codes.CaesarCodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HudTheme.class, remap = false)
public abstract class HudThemeMixin {
    /** Caesar HUD theme codes (CT1:) are converted to Anubis JSON first. */
    @Inject(method = "importString", at = @At("HEAD"), cancellable = true, remap = false)
    private void caesar$import(String text, CallbackInfoReturnable<Boolean> cir) {
        if (!CaesarCodes.holdsTheme(text)) {
            return;
        }
        JsonObject root = CaesarCodes.decodeTheme(text);
        cir.setReturnValue(root != null && ((HudTheme) (Object) this).importString(root.toString()));
    }
}
