/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.world.NoRenderModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_11973;
import net.minecraft.class_1297;
import net.minecraft.class_898;
import net.minecraft.class_8984;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_8984.class})
public abstract class MixinTrialSpawnerRenderer {
    @Inject(method={"method_74396"}, at={@At(value="HEAD")}, cancellable=true)
    private static void caesar$cancelSpawnerMobExtract(class_11973 state, float partialTick, class_1297 displayEntity, class_898 dispatcher, double x, double y, CallbackInfo ci) {
        if (NoRenderModule.hideSpawnerMob()) {
            ci.cancel();
        }
    }
}
