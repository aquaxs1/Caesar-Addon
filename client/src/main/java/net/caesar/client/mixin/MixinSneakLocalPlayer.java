/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyExpressionValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.caesar.client.module.impl.movement.SneakModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10185;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_746.class})
public abstract class MixinSneakLocalPlayer {
    @ModifyExpressionValue(method={"method_5773"}, at={@At(value="FIELD", target="Lnet/minecraft/class_744;field_54155:Lnet/minecraft/class_10185;", opcode=180)}, require=3, allow=3)
    private class_10185 caesar$packetSneak(class_10185 original) {
        SneakModule sneak = SneakModule.active;
        if (sneak == null || original.comp_3164() || !sneak.doPacket()) {
            return original;
        }
        return new class_10185(original.comp_3159(), original.comp_3160(), original.comp_3161(), original.comp_3162(), original.comp_3163(), true, original.comp_3165());
    }
}
