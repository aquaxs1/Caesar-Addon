package net.caesar.addon.advanced.mixin;

import imgui.ImDrawList;
import net.caesar.addon.advanced.modules.PerformanceTitleButton;
import net.caesar.addon.advanced.modules.TitleLiquid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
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

    @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRectFilled(FFFFIFI)V"), require = 0)
    private static void caesar$pane(ImDrawList dl, float x1, float y1, float x2, float y2, int col, float r, int corners) {
        if (!TitleLiquid.edge(dl, x1, y1, x2, y2, col)) {
            dl.addRectFilled(x1, y1, x2, y2, col, r, corners);
        }
    }

    @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRect(FFFFIFIF)V"), require = 0)
    private static void caesar$rim(ImDrawList dl, float x1, float y1, float x2, float y2, int col, float r, int corners, float line) {
        if (!TitleLiquid.on()) {
            dl.addRect(x1, y1, x2, y2, col, r, corners, line);
        }
    }

    @Inject(method = "draw", at = @At("TAIL"), require = 0)
    private static void caesar$performance(@Coerce Object ctx, CallbackInfo ci) {
        PerformanceTitleButton.dock(ctx, open, GROUPS);
    }
}
