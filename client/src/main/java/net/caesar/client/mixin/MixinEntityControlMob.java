/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyReturnValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.client.module.impl.movement.EntityControlModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1308;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_1308.class})
public abstract class MixinEntityControlMob {
    @ModifyReturnValue(method={"method_66672"}, at={@At(value="RETURN")})
    private boolean caesar$entityControlSpoofSaddle(boolean original) {
        return original || EntityControlModule.spoofSaddle();
    }
}
