package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.TitleScreens;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Title Screen module: draws the chosen title screen instead of the client's picture menu (DuskMenu). */
@Pseudo
@Mixin(targets = "net/anubis/client/gui/mainmenu/DuskMenu", remap = false)
public abstract class TitleScreenMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private static void caesar$titleScreen(@Coerce Object ctx, CallbackInfo ci) {
        try {
            if (TitleScreens.render((net.anubis.client.gui.mainmenu.MenuContext) ctx)) {
                ci.cancel();
            }
        } catch (Throwable e) {
            // fall back to the client's own menu
        }
    }
}
