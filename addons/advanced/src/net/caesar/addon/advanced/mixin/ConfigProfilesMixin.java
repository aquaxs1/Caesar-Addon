package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.anubis.client.config.ConfigProfiles;
import net.caesar.addon.advanced.modules.AutosaveConfigModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets the profile "name's Autosave Config" through the name check (apostrophe, up to 34 letters), and repairs "load on
 * join": the format key was renamed for Caesar, but the switch that reads it still looks for the hash of the old name, so
 * every profile counted as broken and was never loaded on joining its server.
 */
@Mixin(value = ConfigProfiles.class, remap = false)
public abstract class ConfigProfilesMixin {
    @Inject(method = "isValidName", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void caesar$autosaveName(String name, CallbackInfoReturnable<Boolean> cir) {
        if (AutosaveConfigModule.isAutosaveName(name)) {
            cir.setReturnValue(true);
        }
    }

    @WrapOperation(method = "readHeader", at = @At(value = "INVOKE", target = "Ljava/lang/String;hashCode()I"), require = 0, remap = false)
    private static int caesar$formatKey(String key, Operation<Integer> original) {
        return key.equals("caesar" + "Profile") ? ("anu" + "bisProfile").hashCode() : original.call(key);
    }
}
