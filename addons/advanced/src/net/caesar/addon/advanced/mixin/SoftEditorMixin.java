package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import imgui.ImDrawList;
import imgui.ImFont;
import imgui.type.ImString;
import net.anubis.client.imgui.ImGuiManager;
import net.caesar.addon.advanced.modules.SoftSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** The client's item, enchantment and block lists in the look of the soft menu styles (SoftSkin). */
@Pseudo
@Mixin(targets = {"net.anubis.client.gui.ItemPickerEditor", "net.anubis.client.gui.BlockListEditor"}, remap = false)
public abstract class SoftEditorMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/anubis/client/imgui/ImGuiManager;moduleFont()Limgui/ImFont;"), require = 0, remap = false)
    private static ImFont caesar$font(ImGuiManager manager, Operation<ImFont> original) {
        return SoftSkin.font(original.call(manager), false);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/anubis/client/imgui/ImGuiManager;smallFont()Limgui/ImFont;"), require = 0, remap = false)
    private static ImFont caesar$smallFont(ImGuiManager manager, Operation<ImFont> original) {
        return SoftSkin.font(original.call(manager), true);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRectFilled(FFFFIF)V"), require = 0, remap = false)
    private static void caesar$box(ImDrawList dl, float x1, float y1, float x2, float y2, int color, float rounding, Operation<Void> original) {
        if (!SoftSkin.window(dl, x1, y1, x2, y2, color, rounding)) {
            original.call(dl, x1, y1, x2, y2, SoftSkin.fill(color), rounding);
        }
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Limgui/ImGui;inputTextWithHint(Ljava/lang/String;Ljava/lang/String;Limgui/type/ImString;)Z"), require = 0, remap = false)
    private static boolean caesar$search(String id, String hint, ImString text, Operation<Boolean> original) {
        if (!SoftSkin.on()) {
            return original.call(id, hint, text);
        }
        SoftSkin.pushInput();
        try {
            return original.call(id, hint, text);
        } finally {
            SoftSkin.popInput();
        }
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/CaesarWidgets;chipButton(Ljava/lang/String;Ljava/lang/String;FFZ)Z"), require = 0, remap = false)
    private static boolean caesar$button(String id, String label, float w, float h, boolean lit, Operation<Boolean> original) {
        return SoftSkin.on() ? SoftSkin.button(id, label, w, h, lit) : original.call(id, label, w, h, lit);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/ClickGuiRenderer;drawCardTitle(Ljava/lang/String;FF)V"), require = 0, remap = false)
    private static void caesar$title(String text, float x, float cy, Operation<Void> original) {
        if (SoftSkin.on()) {
            SoftSkin.title(text, x, cy);
        } else {
            original.call(text, x, cy);
        }
    }
}
