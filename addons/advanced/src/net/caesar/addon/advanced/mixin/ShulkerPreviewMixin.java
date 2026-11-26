package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.ShulkerPreviewModule;
import net.minecraft.class_1735;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_465;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = class_465.class, remap = false)
public abstract class ShulkerPreviewMixin {
    @Shadow(remap = false)
    protected class_1735 field_2787;

    @Inject(method = "method_2380", at = @At("HEAD"), cancellable = true, remap = false)
    private void caesar$shulkerPreview(class_332 graphics, int mouseX, int mouseY, CallbackInfo ci) {
        class_1735 slot = this.field_2787;
        if (slot == null || !slot.method_7681()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 != null && !mc.field_1724.field_7512.method_34255().method_7960()) {
            return;
        }
        if (ShulkerPreviewModule.draw(graphics, slot.method_7677(), mouseX, mouseY)) {
            ci.cancel();
        }
    }
}
