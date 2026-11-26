/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.world.NoRenderModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10017;
import net.minecraft.class_1297;
import net.minecraft.class_761;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_761.class})
public abstract class MixinNoRenderEntityFire {
    @Inject(method={"method_72914"}, at={@At(value="RETURN")})
    private void caesar$hideEntityFire(class_1297 entity, float partialTick, CallbackInfoReturnable<class_10017> cir) {
        class_10017 state = cir.getReturnValue();
        if (state != null && NoRenderModule.hideEntityFire()) {
            state.field_53335 = false;
        }
    }
}
