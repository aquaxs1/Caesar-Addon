package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import imgui.ImDrawList;
import net.caesar.addon.advanced.modules.HudGlass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Glass Widgets: the background of every HUD card is a pane of glass (HudGlass). */
@Pseudo
@Mixin(targets = "net.anubis.client.gui.HudChrome", remap = false)
public abstract class HudGlassMixin {
    @WrapOperation(method = "card", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/HudChrome;shadow(Limgui/ImDrawList;FFFFFFF)V"), require = 0, remap = false)
    private static void caesar$shadow(ImDrawList dl, float x, float y, float w, float h, float r, float alpha, float u, Operation<Void> original) {
        if (!HudGlass.on()) {
            original.call(dl, x, y, w, h, r, alpha, u);
        }
    }

    @WrapOperation(method = "card", at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRectFilled(FFFFIF)V"), require = 0, remap = false)
    private static void caesar$pane(ImDrawList dl, float x1, float y1, float x2, float y2, int color, float r, Operation<Void> original,
                                    @Local(argsOnly = true, ordinal = 5) float alpha, @Local(argsOnly = true, ordinal = 6) float u, @Local(argsOnly = true) boolean shadow) {
        if (HudGlass.on()) {
            HudGlass.card(dl, x1, y1, x2 - x1, y2 - y1, r, color, alpha, shadow, u);
        } else {
            original.call(dl, x1, y1, x2, y2, color, r);
        }
    }

    @WrapOperation(method = "card", at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRect(FFFFIFIF)V"), require = 0, remap = false)
    private static void caesar$border(ImDrawList dl, float x1, float y1, float x2, float y2, int color, float r, int flags, float line, Operation<Void> original) {
        if (!HudGlass.on()) {
            original.call(dl, x1, y1, x2, y2, color, r, flags, line);
        }
    }

    @WrapOperation(method = "card", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/HudChrome;goldRule(Limgui/ImDrawList;FFFFFF)V"), require = 0, remap = false)
    private static void caesar$rule(ImDrawList dl, float x, float y, float w, float r, float alpha, float u, Operation<Void> original) {
        if (!HudGlass.on()) {
            original.call(dl, x, y, w, r, alpha, u);
        }
    }
}
