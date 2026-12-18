package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caesar.addon.advanced.modules.LiquidGlassModule;
import net.minecraft.class_1058;
import net.minecraft.class_10042;
import net.minecraft.class_11659;
import net.minecraft.class_11683;
import net.minecraft.class_12249;
import net.minecraft.class_1921;
import net.minecraft.class_3879;
import net.minecraft.class_4587;
import net.minecraft.class_922;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Liquid Glass: draws your own player see-through and tinted, then once more with the moving glint on top. */
@Mixin(class_922.class)
public abstract class LiquidGlassMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @WrapOperation(method = "method_4054", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_11659;method_73490(Lnet/minecraft/class_3879;Ljava/lang/Object;Lnet/minecraft/class_4587;Lnet/minecraft/class_1921;IIILnet/minecraft/class_1058;ILnet/minecraft/class_11683$class_11792;)V"), require = 0)
    private void caesar$liquidGlass(class_11659 queue, class_3879 model, Object state, class_4587 pose, class_1921 type, int light, int overlay,
                                    int color, class_1058 sprite, int outline, class_11683.class_11792 crumbling, Operation<Void> original) {
        if (!LiquidGlassModule.applies(state)) {
            original.call(queue, model, state, pose, type, light, overlay, color, sprite, outline, crumbling);
            return;
        }
        class_1921 glass;
        try {
            glass = class_12249.method_76000(((class_922) (Object) this).method_3885((class_10042) state));
        } catch (Throwable t) {
            glass = type;
        }
        original.call(queue, model, state, pose, glass, light, overlay, LiquidGlassModule.color(color), sprite, outline, crumbling);
        if (LiquidGlassModule.shine()) {
            original.call(queue, model, state, pose, class_12249.method_75997(), light, overlay, 0xFFFFFFFF, sprite, 0, null);
        }
    }
}
