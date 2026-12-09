package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.FakeRolesModule;
import net.minecraft.class_2561;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PlayerListEntry.getDisplayName: the Fake Roles badge on your own tab list line. Optional (require = 0). */
@Mixin(value = class_640.class, remap = false)
public abstract class FakeRolesTabMixin {
    @Inject(method = "method_2971", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void caesar$badge(CallbackInfoReturnable<class_2561> cir) {
        String own = FakeRolesModule.ownName();
        if (own == null) {
            return;
        }
        class_640 self = (class_640) (Object) this;
        if (self.method_2966() == null || !own.equals(self.method_2966().name())) {
            return;
        }
        class_2561 base = cir.getReturnValue() != null ? cir.getReturnValue() : class_2561.method_43470(own);
        cir.setReturnValue(FakeRolesModule.decorate(base));
    }
}
