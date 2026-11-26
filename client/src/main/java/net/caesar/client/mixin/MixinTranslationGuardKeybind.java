/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyReturnValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.client.util.text.TranslationGuard;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2561;
import net.minecraft.class_2572;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_2572.class})
public abstract class MixinTranslationGuardKeybind {
    @Shadow
    @Final
    private String field_11767;

    @ModifyReturnValue(method={"method_27691"}, at={@At(value="RETURN")})
    private class_2561 caesar$guardKeybind(class_2561 original) {
        return TranslationGuard.active() ? TranslationGuard.keybind(this.field_11767) : original;
    }
}
