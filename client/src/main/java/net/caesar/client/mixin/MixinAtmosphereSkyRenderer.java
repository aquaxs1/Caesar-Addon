/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.world.AtmosphereModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_12076;
import net.minecraft.class_12131;
import net.minecraft.class_2874;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_638;
import net.minecraft.class_9975;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_9975.class})
public abstract class MixinAtmosphereSkyRenderer {
    @Inject(method={"method_74926"}, at={@At(value="TAIL")})
    private void caesar$readSky(class_638 level, float partialTick, class_4184 camera, class_12076 state, CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null && state.field_64464 == class_2874.class_12326.field_64386) {
            atmosphere.extract(level, partialTick, state);
        }
    }

    @Inject(method={"method_62302"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$dome(int color, CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null && atmosphere.skyDisc()) {
            ci.cancel();
        }
    }

    @Inject(method={"method_62302"}, at={@At(value="TAIL")})
    private void caesar$afterDome(int color, CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null) {
            atmosphere.afterSkyDisc();
        }
    }

    @Inject(method={"method_62306"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$noSunriseFan(class_4587 pose, float sunAngle, int color, CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null && atmosphere.replacesSunrise()) {
            ci.cancel();
        }
    }

    @Inject(method={"method_62310"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$stars(float starBrightness, class_4587 pose, CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null && atmosphere.stars(pose)) {
            ci.cancel();
        }
    }

    @Inject(method={"method_62307"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_9975;method_62304(Lnet/minecraft/class_12131;FLnet/minecraft/class_4587;)V")})
    private void caesar$beforeMoon(class_4587 pose, float sunAngle, float moonAngle, float starAngle, class_12131 moonPhase, float rainBrightness, float starBrightness, CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null) {
            atmosphere.beforeMoon(pose);
        }
    }

    @Inject(method={"method_62307"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_9975;method_62304(Lnet/minecraft/class_12131;FLnet/minecraft/class_4587;)V", shift=At.Shift.AFTER)})
    private void caesar$afterMoon(class_4587 pose, float sunAngle, float moonAngle, float starAngle, class_12131 moonPhase, float rainBrightness, float starBrightness, CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null) {
            atmosphere.afterMoon(pose);
        }
    }

    @Inject(method={"method_62307"}, at={@At(value="TAIL")})
    private void caesar$afterCelestials(class_4587 pose, float sunAngle, float moonAngle, float starAngle, class_12131 moonPhase, float rainBrightness, float starBrightness, CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null) {
            atmosphere.afterCelestials();
        }
    }

    @Inject(method={"method_62312"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$endSky(CallbackInfo ci) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        if (atmosphere != null && atmosphere.endSky()) {
            ci.cancel();
        }
    }
}
