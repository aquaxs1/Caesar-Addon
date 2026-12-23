package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.anubis.client.module.impl.misc.NoInvLeakModule;
import net.caesar.addon.advanced.modules.HeldItemLeak;
import net.minecraft.class_10017;
import net.minecraft.class_1297;
import net.minecraft.class_898;
import org.spongepowered.asm.mixin.Mixin;

/** No Inv Leak, third person: the own body is drawn without held items and armour (the client's switch for the inventory model). */
@Mixin(value = class_898.class)
public abstract class NoInvLeakBodyMixin {
    @WrapMethod(method = "method_72977", require = 0, remap = false)
    private class_10017 caesar$bareBody(class_1297 entity, float partial, Operation<class_10017> original) {
        if (!HeldItemLeak.bareBody(entity)) {
            return original.call(entity, partial);
        }
        NoInvLeakModule.bareModel(true);
        try {
            return original.call(entity, partial);
        } finally {
            NoInvLeakModule.bareModel(false);
        }
    }
}
