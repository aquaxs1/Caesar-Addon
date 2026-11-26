/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.character.CharacterLighting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_308;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_308.class})
public abstract class MixinCharacterLighting {
    @Inject(method={"method_71034"}, at={@At(value="HEAD")})
    private void caesar$trackCharacterLighting(class_308.class_11274 entry, CallbackInfo ci) {
        CharacterLighting.setup(entry);
    }
}
