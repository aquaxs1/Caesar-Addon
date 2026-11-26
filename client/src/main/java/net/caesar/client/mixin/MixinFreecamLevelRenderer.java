/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caesar.client.module.impl.misc.client.FreecamModule;
import net.caesar.client.module.impl.render.view.FreelookModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2338;
import net.minecraft.class_4184;
import net.minecraft.class_4604;
import net.minecraft.class_761;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_761.class})
public abstract class MixinFreecamLevelRenderer {
    @Inject(method={"method_40050"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$freecamEntitiesReady(class_2338 pos, CallbackInfoReturnable<Boolean> cir) {
        if (FreecamModule.active != null) {
            cir.setReturnValue(true);
        }
    }

    @WrapOperation(method={"method_22710"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_761;method_74752(Lnet/minecraft/class_4184;Lnet/minecraft/class_4604;Z)V")})
    private void caesar$freelookCullInsideBlocks(class_761 renderer, class_4184 camera, class_4604 frustum, boolean spectator, Operation<Void> original) {
        original.call(new Object[]{renderer, camera, frustum, spectator || camera.method_19333() && FreelookModule.throughBlocks()});
    }
}
