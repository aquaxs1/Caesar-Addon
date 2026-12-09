package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.FakeRolesModule;
import net.minecraft.class_1657;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PlayerEntity.getDisplayName: the Fake Roles badge in front of the local player's name. Optional (require = 0). */
@Mixin(value = class_1657.class, remap = false)
public abstract class FakeRolesNameMixin {
    @Inject(method = "method_5476", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void caesar$badge(CallbackInfoReturnable<class_2561> cir) {
        if (FakeRolesModule.active() && (Object) this == class_310.method_1551().field_1724 && cir.getReturnValue() != null) {
            cir.setReturnValue(FakeRolesModule.decorate(cir.getReturnValue()));
        }
    }
}
