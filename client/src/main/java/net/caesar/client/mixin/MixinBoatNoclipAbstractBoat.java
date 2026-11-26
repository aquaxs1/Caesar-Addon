/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyReturnValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.client.module.impl.movement.BoatNoclipModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10255;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_10255.class})
public abstract class MixinBoatNoclipAbstractBoat {
    @ModifyReturnValue(method={"method_30949"}, at={@At(value="RETURN")})
    private boolean caesar$boatNoclipCollide(boolean original) {
        if (!original || BoatNoclipModule.active == null) {
            return original;
        }
        class_10255 boat = (class_10255)((Object)this);
        return !boat.method_73183().method_8608() || boat.method_5642() != class_310.method_1551().field_1724;
    }
}
