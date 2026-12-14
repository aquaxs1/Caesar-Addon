package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.PerformanceTitleButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Performance Mode switch on the Caesar title screen. */
@Pseudo
@Mixin(targets = "net/anubis/client/gui/MainMenuRenderer", remap = false)
public abstract class PerformanceTitleMixin {
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void caesar$performanceButton(CallbackInfo ci) {
        PerformanceTitleButton.render();
    }
}
