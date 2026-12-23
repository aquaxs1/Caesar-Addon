package net.caesar.addon.advanced.mixin;

import net.anubis.client.module.impl.misc.NoInvLeakModule;
import net.caesar.addon.advanced.modules.HeldItemLeak;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds "Hide Held Item" to No Inv Leak. */
@Mixin(value = NoInvLeakModule.class, remap = false)
public abstract class NoInvLeakSettingMixin {
    @Inject(method = "<init>", at = @At("RETURN"), require = 0, remap = false)
    private void caesar$heldItemSetting(CallbackInfo ci) {
        HeldItemLeak.attach((NoInvLeakModule) (Object) this);
    }
}
