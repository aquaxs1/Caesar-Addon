/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.util.text.TranslationGuard;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2561;
import net.minecraft.class_2625;
import net.minecraft.class_7743;
import net.minecraft.class_8242;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_7743.class})
public abstract class MixinTranslationGuardSignEditScreen {
    @Shadow
    private class_8242 field_43362;
    @Shadow
    @Final
    private String[] field_40425;

    @Inject(method={"<init>(Lnet/minecraft/class_2625;ZZLnet/minecraft/class_2561;)V"}, at={@At(value="TAIL")})
    private void caesar$guardMessages(class_2625 sign, boolean front, boolean filtered, class_2561 title, CallbackInfo ci) {
        for (int line = 0; line < this.field_40425.length; ++line) {
            this.field_40425[line] = TranslationGuard.plain(this.field_43362.method_49859(line, filtered));
        }
    }
}
