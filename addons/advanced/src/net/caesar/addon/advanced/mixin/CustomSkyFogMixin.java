package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.CustomSkyModule;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_4184;
import net.minecraft.class_5636;
import net.minecraft.class_638;
import net.minecraft.class_758;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Custom Sky: the fog colour follows the picture sky's horizon, so far land blends into it. Optional (require = 0). */
@Mixin(value = class_758.class, remap = false)
public abstract class CustomSkyFogMixin {
    @Inject(method = "method_62185", at = @At("RETURN"), require = 0, remap = false)
    private void caesar$customSkyFog(class_4184 camera, float partialTick, class_638 level, int renderDistance, float darkness, CallbackInfoReturnable<Vector4f> cir) {
        if (camera.method_19334() != class_5636.field_27888 || darkness > 0.0f) {
            return;
        }
        class_1297 entity = camera.method_19331();
        if (entity instanceof class_1309 living && (living.method_6059(class_1294.field_5919) || living.method_6059(class_1294.field_38092))) {
            return;
        }
        CustomSkyModule.fog(camera, level, cir.getReturnValue());
    }
}
