package net.caesar.addon.advanced.mixin;

import java.util.Map;
import java.util.function.Consumer;
import net.caesar.addon.advanced.modules.LarpBaseModule;
import net.minecraft.class_2540;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_631;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Larp Base: when a chunk arrives, its base blocks go in right away, so the real blocks never flash up. */
@Mixin(class_631.class)
public abstract class LarpBaseChunkMixin {
    @Inject(method = "method_16020", at = @At("RETURN"), require = 0)
    private void caesar$chunkArrived(int x, int z, class_2540 buf, Map<?, ?> heightmaps, Consumer<?> blockEntities, CallbackInfoReturnable<class_2818> cir) {
        if (LarpBaseModule.active) {
            LarpBaseModule.chunkLoaded(class_310.method_1551().field_1687, x, z);
        }
    }
}
