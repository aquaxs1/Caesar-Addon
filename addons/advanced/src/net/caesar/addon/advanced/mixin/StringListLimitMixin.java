package net.caesar.addon.advanced.mixin;

import net.anubis.client.module.setting.StringListSetting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lists (like the Auction Flipper's Items) are no longer capped at 64 entries. Optional (require = 0). */
@Mixin(value = StringListSetting.class, remap = false)
public abstract class StringListLimitMixin {
    @ModifyConstant(method = {"canAdd", "deserializeValue"}, constant = @Constant(intValue = 64), require = 0, remap = false)
    private int caesar$noListLimit(int limit) {
        return 4096;
    }
}
