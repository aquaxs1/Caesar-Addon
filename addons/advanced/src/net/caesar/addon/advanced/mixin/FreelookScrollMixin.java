package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.FreelookAnimModule;
import net.minecraft.class_310;
import net.minecraft.class_312;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freelook Animations: the mouse wheel zooms the Freelook camera instead of scrolling the hotbar. */
@Mixin(class_312.class)
public abstract class FreelookScrollMixin {
    @Inject(method = "method_1598", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$freelookScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1755 == null && mc.field_1724 != null && FreelookAnimModule.scroll(vertical)) {
            ci.cancel();
        }
    }
}
