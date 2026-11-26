package net.caesar.addon.advanced.mixin;

import java.util.ArrayList;
import java.util.List;
import net.caesar.addon.advanced.modules.AhPriceHistoryModule;
import net.minecraft.class_1657;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1836;
import net.minecraft.class_2561;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = class_1799.class, remap = false)
public abstract class ItemTooltipMixin {
    @Inject(method = "method_7950", at = @At("RETURN"), cancellable = true, remap = false)
    private void caesar$ahPrices(class_1792.class_9635 context, class_1657 player, class_1836 type, CallbackInfoReturnable<List<class_2561>> cir) {
        List<class_2561> extra;
        try {
            extra = AhPriceHistoryModule.tooltip((class_1799) (Object) this);
        } catch (RuntimeException e) {
            return;
        }
        if (extra != null && !extra.isEmpty()) {
            List<class_2561> out = new ArrayList<>(cir.getReturnValue());
            out.addAll(extra);
            cir.setReturnValue(out);
        }
    }
}
