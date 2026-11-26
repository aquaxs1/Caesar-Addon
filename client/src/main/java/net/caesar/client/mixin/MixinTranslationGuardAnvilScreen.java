/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.caesar.client.util.text.TranslationGuard;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1703;
import net.minecraft.class_1799;
import net.minecraft.class_471;
import org.spongepowered.asm.mixin.Mixin;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_471.class})
public abstract class MixinTranslationGuardAnvilScreen {
    @WrapMethod(method={"method_7635"})
    private void caesar$guardSlot(class_1703 menu, int slot, class_1799 stack, Operation<Void> original) {
        TranslationGuard.run(() -> original.call(new Object[]{menu, slot, stack}));
    }

    @WrapMethod(method={"method_2403"})
    private void caesar$guardName(String name, Operation<Void> original) {
        TranslationGuard.run(() -> original.call(new Object[]{name}));
    }
}
