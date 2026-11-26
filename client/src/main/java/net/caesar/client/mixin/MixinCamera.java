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
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.misc.client.FreecamModule;
import net.caesar.client.module.impl.render.view.FreelookModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_4184;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_4184.class})
public abstract class MixinCamera {
    @Shadow
    protected abstract void method_19325(float var1, float var2);

    @Shadow
    protected abstract void method_19327(double var1, double var3, double var5);

    @WrapOperation(method={"method_19321"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_4184;method_19325(FF)V")})
    private void caesar$freelookRotation(class_4184 camera, float yRot, float xRot, Operation<Void> original) {
        FreelookModule freelook = ModuleRegistry.get(FreelookModule.class);
        if (FreecamModule.active == null && freelook != null && freelook.isEnabled()) {
            original.call(new Object[]{camera, Float.valueOf(freelook.cameraYaw()), Float.valueOf(freelook.cameraPitch())});
        } else {
            original.call(new Object[]{camera, Float.valueOf(yRot), Float.valueOf(xRot)});
        }
    }

    @WrapOperation(method={"method_19321"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_4184;method_19318(F)F")})
    private float caesar$freelookThroughBlocks(class_4184 camera, float distance, Operation<Float> original) {
        if (FreelookModule.throughBlocks()) {
            return distance;
        }
        return ((Float)original.call(new Object[]{camera, Float.valueOf(distance)})).floatValue();
    }

    @Inject(method={"method_19321"}, at={@At(value="RETURN")})
    private void caesar$freecamCamera(class_1937 level, class_1297 entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        FreecamModule freecam = FreecamModule.active;
        if (freecam == null) {
            return;
        }
        this.method_19327(freecam.getX(partialTick), freecam.getY(partialTick), freecam.getZ(partialTick));
        this.method_19325(freecam.getYaw(), freecam.getPitch());
    }
}
