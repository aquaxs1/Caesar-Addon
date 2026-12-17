package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.TitleBackdrop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Title Screen module: the menus outside a world (Caesar menu, Singleplayer, Multiplayer, Options, ...) show the chosen
 * title screen's scene instead of the client's picture background (DuskBackdrop.draw, called from Screen's panorama
 * background). See TitleBackdrop.
 */
@Pseudo
@Mixin(targets = "net/anubis/client/gui/mainmenu/DuskBackdrop", remap = false)
public abstract class TitleBackdropMixin {
    @Inject(method = "draw", at = @At("HEAD"), cancellable = true, require = 0)
    private static void caesar$titleBackdrop(@Coerce Object graphics, int width, int height, CallbackInfo ci) {
        try {
            if (TitleBackdrop.draw()) {
                ci.cancel();
            }
        } catch (Throwable e) {
            // keep the picture
        }
    }
}
