package net.caesar.addon.advanced.mixin;

import net.anubis.client.module.impl.render.character.CharacterModule;
import net.caesar.addon.advanced.modules.CapesModule;
import net.minecraft.class_10017;
import net.minecraft.class_3887;
import net.minecraft.class_972;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Capes: the 3D Character no longer hides the Caesar cape. */
@org.spongepowered.asm.mixin.Pseudo
@Mixin(value = CharacterModule.class, remap = false)
public abstract class CapeOnCharacterMixin {
    @Inject(method = "hidesLayer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void caesar$keepCape(class_3887<?, ?> layer, class_10017 state, CallbackInfoReturnable<Boolean> cir) {
        if (layer instanceof class_972 && CapesModule.showsOnCharacter()) {
            cir.setReturnValue(false);
        }
    }
}
