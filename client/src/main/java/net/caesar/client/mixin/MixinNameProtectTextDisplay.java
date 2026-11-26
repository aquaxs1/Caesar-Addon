/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyExpressionValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.caesar.client.module.impl.misc.client.NameProtectModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2561;
import net.minecraft.class_8113;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_8113.class_8123.class})
public abstract class MixinNameProtectTextDisplay {
    @Unique
    private int caesar$nameProtectGeneration;

    @ModifyExpressionValue(method={"method_48905"}, at={@At(value="FIELD", opcode=180, ordinal=0, target="Lnet/minecraft/class_8113$class_8123;field_42442:Lnet/minecraft/class_8113$class_8123$class_8125;")})
    private class_8113.class_8123.class_8125 caesar$nameProtectRefresh(class_8113.class_8123.class_8125 cached) {
        int generation = NameProtectModule.generation();
        if (generation == this.caesar$nameProtectGeneration) {
            return cached;
        }
        this.caesar$nameProtectGeneration = generation;
        return null;
    }

    @ModifyExpressionValue(method={"method_48905"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_8113$class_8123$class_8230;comp_1334()Lnet/minecraft/class_2561;")})
    private class_2561 caesar$nameProtectText(class_2561 text) {
        return NameProtectModule.protect(text);
    }
}
