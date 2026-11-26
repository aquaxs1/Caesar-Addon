/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.character.CharacterLayer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10055;
import net.minecraft.class_1306;
import net.minecraft.class_4587;
import net.minecraft.class_591;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_591.class})
public abstract class MixinCharacterPlayerModel {
    @Inject(method={"method_72859"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$characterHand(class_10055 state, class_1306 arm, class_4587 poseStack, CallbackInfo ci) {
        if (CharacterLayer.translateToHand((class_591)((Object)this), state, arm, poseStack)) {
            ci.cancel();
        }
    }
}
