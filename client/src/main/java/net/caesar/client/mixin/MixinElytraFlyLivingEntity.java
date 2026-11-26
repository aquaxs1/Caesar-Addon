/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyReturnValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.client.module.impl.movement.ElytraFlyModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1309;
import net.minecraft.class_310;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_1309.class})
public abstract class MixinElytraFlyLivingEntity {
    @ModifyReturnValue(method={"method_6128"}, at={@At(value="RETURN")})
    private boolean caesar$elytraFlyIsFallFlying(boolean original) {
        ElytraFlyModule module = ElytraFlyModule.active;
        if (module == null) {
            return original;
        }
        class_310 mc = class_310.method_1551();
        class_746 player = mc.field_1724;
        if (this != player || !mc.method_18854()) {
            return original;
        }
        return module.modifyFallFlying(player, original);
    }
}
