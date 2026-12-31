package net.caesar.addon.advanced.mixin;

import net.anubis.client.module.impl.misc.StaffListModule;
import net.anubis.client.util.staff.StaffMatcher;
import net.caesar.addon.advanced.modules.OwnStaff;
import net.minecraft.class_640;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Staff List: names of your own (OwnStaff). */
@Mixin(value = StaffListModule.class, remap = false)
public abstract class StaffListMixin {
    /** Below every rank the client knows. */
    private static final int LAST = 1000;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0, remap = false)
    private void caesar$ownNames(CallbackInfo ci) {
        OwnStaff.attach((StaffListModule) (Object) this);
    }

    @Inject(method = "isStaffName", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void caesar$isOwn(String name, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && OwnStaff.has(name)) {
            cir.setReturnValue(true);
        }
    }

    /** Without a rank in the tab list a name of your own is plain "Staff", as the built-in ones are. */
    @Inject(method = "rank", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void caesar$plainRank(class_640 info, java.util.UUID id, String name, CallbackInfoReturnable<StaffMatcher.Match> cir) {
        if (cir.getReturnValue() == null) {
            cir.setReturnValue(new StaffMatcher.Match("Staff", LAST));
        }
    }
}
