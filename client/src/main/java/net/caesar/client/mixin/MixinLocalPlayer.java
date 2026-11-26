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
import net.caesar.client.event.impl.PlayerMoveEvent;
import net.caesar.client.module.impl.misc.client.FreecamModule;
import net.caesar.client.util.pvp.ServerRotation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1313;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_746.class})
public abstract class MixinLocalPlayer {
    @WrapMethod(method={"method_5784"})
    private void caesar$onMove(class_1313 type, class_243 movement, Operation<Void> original) {
        if (!PlayerMoveEvent.TYPE.hasListeners()) {
            original.call(new Object[]{type, movement});
            return;
        }
        PlayerMoveEvent.move(movement, changed -> original.call(new Object[]{type, changed}));
    }

    @Inject(method={"method_5773"}, at={@At(value="HEAD")})
    private void caesar$walkServerRotation(CallbackInfo ci) {
        class_746 self = (class_746)((Object)this);
        if (class_310.method_1551().field_1724 == self) {
            ServerRotation.applyForMovement(self);
        }
    }

    @Inject(method={"method_5773"}, at={@At(value="RETURN")})
    private void caesar$finishServerRotation(CallbackInfo ci) {
        ServerRotation.finishTick((class_746)((Object)this));
    }

    @Inject(method={"method_6007"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_744;method_3129()V", shift=At.Shift.AFTER)})
    private void caesar$freecamAfterInput(CallbackInfo ci) {
        class_746 self = (class_746)((Object)this);
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == self) {
            FreecamModule.drive(mc);
        }
    }

    @Inject(method={"method_3136"}, at={@At(value="HEAD")})
    private void caesar$freecamBeforeSend(CallbackInfo ci) {
        class_746 self = (class_746)((Object)this);
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == self) {
            FreecamModule.drive(mc);
        }
    }

    @Inject(method={"method_3136"}, at={@At(value="RETURN")})
    private void caesar$swapOutServerRotation(CallbackInfo ci) {
        class_746 self = (class_746)((Object)this);
        if (class_310.method_1551().field_1724 == self) {
            ServerRotation.afterSend(self);
        }
    }
}
