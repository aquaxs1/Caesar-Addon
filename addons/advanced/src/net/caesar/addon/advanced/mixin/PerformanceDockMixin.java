package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.PerformanceTitleButton;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Performance Mode button at the bottom of the title screen's right-hand edge dock. */
@Pseudo
@Mixin(targets = "net/anubis/client/gui/mainmenu/EdgeDock", remap = false)
public abstract class PerformanceDockMixin {
    @Shadow
    private static float open;

    @Shadow
    @Final
    private static java.util.List GROUPS;

    @ModifyConstant(method = "draw", constant = @Constant(floatValue = 48.0F), require = 0)
    private static float caesar$room(float pad) {
        return pad + PerformanceTitleButton.dockRoom();
    }

    @Inject(method = "draw", at = @At("TAIL"), require = 0)
    private static void caesar$performance(@Coerce Object ctx, CallbackInfo ci) {
        PerformanceTitleButton.dock(ctx, open, GROUPS);
    }
}
