/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.misc.automation.SlowSwingModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1309;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_1309.class})
public abstract class MixinLivingEntity {
    @Inject(method={"method_6028"}, at={@At(value="RETURN")}, cancellable=true)
    private void caesar$modifySwingDuration(CallbackInfoReturnable<Integer> cir) {
        SlowSwingModule module = ModuleRegistry.get(SlowSwingModule.class);
        if (module == null || !module.isEnabled()) {
            return;
        }
        if (this != class_310.method_1551().field_1724) {
            return;
        }
        cir.setReturnValue(module.getModifiedSwingDuration(cir.getReturnValue()));
    }
}
