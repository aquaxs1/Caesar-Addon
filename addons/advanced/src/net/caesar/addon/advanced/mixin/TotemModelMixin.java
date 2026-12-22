package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caesar.addon.advanced.modules.CustomTotemsModule;
import net.caesar.addon.advanced.modules.SwordSkinsModule;
import net.minecraft.class_10442;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_9331;
import net.minecraft.class_9334;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Custom Totems: hands the item model manager another model id for the totem of undying; Sword Skins does the same for swords. */
@Mixin(class_10442.class)
public abstract class TotemModelMixin {
    @WrapOperation(method = "method_65596", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1799;method_58694(Lnet/minecraft/class_9331;)Ljava/lang/Object;"), require = 0)
    private Object caesar$totemStyle(class_1799 stack, class_9331<?> type, Operation<Object> original) {
        Object value = original.call(stack, type);
        return type == class_9334.field_54199 && value instanceof class_2960 model ? SwordSkinsModule.model(CustomTotemsModule.model(stack, model)) : value;
    }
}
