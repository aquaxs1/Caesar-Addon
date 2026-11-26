/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyExpressionValue
 *  com.llamalad7.mixinextras.injector.ModifyReturnValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.client.module.impl.movement.FlyModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1297;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_1297.class})
public abstract class MixinFlyEntity {
    @ModifyReturnValue(method={"method_5799"}, at={@At(value="RETURN")})
    private boolean caesar$flyIsInWater(boolean original) {
        return original && !this.caesar$flyAffects();
    }

    @ModifyReturnValue(method={"method_5771"}, at={@At(value="RETURN")})
    private boolean caesar$flyIsInLava(boolean original) {
        return original && !this.caesar$flyAffects();
    }

    @ModifyExpressionValue(method={"method_5790"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_1297;method_5869()Z")})
    private boolean caesar$flyIsUnderWater(boolean original) {
        return original && !this.caesar$flyAffects();
    }

    @Unique
    private boolean caesar$flyAffects() {
        return FlyModule.active != null && this == class_310.method_1551().field_1724;
    }
}
