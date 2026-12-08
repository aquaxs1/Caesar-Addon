package net.caesar.addon.classic.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.addon.classic.modules.RealisticWaterModule;
import net.minecraft.class_1959;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Realistic Water: a style's colour as the biome water colour (Sodium, cauldrons). Optional (require = 0). */
@Mixin(value = class_1959.class, remap = false)
public abstract class RealisticWaterBiomeMixin {
    @ModifyReturnValue(method = "method_8687", at = @At("RETURN"), require = 0, remap = false)
    private int caesar$styleWater(int rgb) {
        return RealisticWaterModule.biomeWater(rgb);
    }
}
