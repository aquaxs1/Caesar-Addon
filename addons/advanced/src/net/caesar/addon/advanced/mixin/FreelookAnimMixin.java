package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caesar.addon.advanced.modules.FreelookAnim;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_4184;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freelook Animations: camera distance and the turn back to the player's view while gliding back. */
@Mixin(class_4184.class)
public abstract class FreelookAnimMixin {
    @Inject(method = "method_19321", at = @At("HEAD"), require = 0)
    private void caesar$freelookFrame(class_1937 level, class_1297 entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        FreelookAnim.frame(entity);
    }

    /**
     * The third-person offset is the argument of moveBy(-distance, 0, 0). Caesar's Freelook wraps the clip call itself
     * (through blocks) and never calls further wrappers, so the animated distance is set here, at the move.
     */
    @ModifyArg(method = "method_19321", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4184;method_19324(FFF)V"), index = 0, require = 0)
    private float caesar$freelookDistance(float x) {
        return FreelookAnim.offset(x);
    }

    @WrapOperation(method = "method_19321", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_4184;method_19325(FF)V"), require = 0)
    private void caesar$freelookTurnBack(class_4184 camera, float yaw, float pitch, Operation<Void> original) {
        if (FreelookAnim.exiting()) {
            original.call(camera, FreelookAnim.yaw(yaw), FreelookAnim.pitch(pitch));
        } else {
            original.call(camera, yaw, pitch);
        }
    }
}
