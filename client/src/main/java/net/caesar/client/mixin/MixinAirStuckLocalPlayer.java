/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.misc.automation.AirStuckModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_746.class})
public abstract class MixinAirStuckLocalPlayer {
    @Inject(method={"method_6007"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$airStuck(CallbackInfo ci) {
        if (AirStuckModule.active != null) {
            ci.cancel();
        }
    }
}
