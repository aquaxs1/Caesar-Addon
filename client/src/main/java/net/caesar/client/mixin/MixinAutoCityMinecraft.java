/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.combat.AutoCityModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_310.class})
public abstract class MixinAutoCityMinecraft {
    @Inject(method={"method_1590"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$autoCityContinueAttack(boolean down, CallbackInfo ci) {
        if (AutoCityModule.mining()) {
            ci.cancel();
        }
    }
}
