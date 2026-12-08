package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import imgui.ImFont;
import imgui.ImGui;
import net.caesar.addon.advanced.modules.ItemPickerAll;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** "All" chip next to "Clear" in the Select Items window: adds every item shown on the left. Optional (require = 0). */
@Pseudo
@Mixin(targets = {"net.caesar.client.gui.ItemPickerEditor", "net.anubis" + ".client.gui.ItemPickerEditor"}, remap = false)
public abstract class ItemPickerAllMixin {
    @WrapOperation(method = "renderPicker", at = @At(value = "INVOKE",
        target = "Lnet/caesar/client/gui/ItemPickerEditor;chip(Ljava/lang/String;Ljava/lang/String;ZFFLimgui/ImFont;Ljava/lang/String;)Z"), require = 0, remap = false)
    private boolean caesar$allChip(String id, String label, boolean disabled, float right, float cy, ImFont small, String tooltip, Operation<Boolean> original) {
        boolean clicked = original.call(id, label, disabled, right, cy, small, tooltip);
        if ("##clear_items".equals(id)) {
            float left = ImGui.getItemRectMinX();
            float gap = (ImGui.getItemRectMaxY() - ImGui.getItemRectMinY()) * 0.3f;
            if (original.call("##all_items", "All", false, left - gap, cy, small, "Adds every item on the left (only the ones that match the search, if you typed one)")) {
                ItemPickerAll.add(this);
            }
        }
        return clicked;
    }
}
