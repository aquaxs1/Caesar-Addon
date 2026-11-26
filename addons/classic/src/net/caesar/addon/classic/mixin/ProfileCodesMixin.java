package net.caesar.addon.classic.mixin;

import com.google.gson.JsonObject;
import net.anubis.client.config.ProfileException;
import net.caesar.addon.classic.codes.CaesarCodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the Config tab and module paste read Caesar Client share codes too. */
@Mixin(targets = "net.anubis.client.config.ProfileCodes", remap = false)
public abstract class ProfileCodesMixin {
    @Inject(method = "decode(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lcom/google/gson/JsonObject;", at = @At("HEAD"), cancellable = true, remap = false)
    private static void caesar$decode(String text, String prefix, String missing, CallbackInfoReturnable<JsonObject> cir) throws ProfileException {
        if (text == null || !CaesarCodes.holds(text, prefix) || ProfileCodesMixin.caesar$holdsAnubis(text, prefix)) {
            return;
        }
        try {
            cir.setReturnValue(CaesarCodes.decode(text, prefix));
        } catch (IllegalArgumentException e) {
            throw new ProfileException(e.getMessage());
        }
    }

    private static boolean caesar$holdsAnubis(String text, String prefix) {
        return text.contains(prefix);
    }
}
