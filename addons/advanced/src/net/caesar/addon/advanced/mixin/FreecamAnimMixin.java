package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.FreecamAnim;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_4184;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Freecam fly-out / fly-back animation. Runs at the end of Camera.setup after the client's own Freecam callback
 * (higher priority = applied later = runs later), so it sees the camera Freecam placed and can move it.
 */
@Mixin(value = class_4184.class, priority = 1500)
public abstract class FreecamAnimMixin {
    @Shadow private class_243 field_18712;
    @Shadow private boolean field_18719;

    @Shadow protected abstract void method_19327(double x, double y, double z);

    @Shadow protected abstract void method_19325(float yaw, float pitch);

    @Shadow public abstract float method_19329();

    @Shadow public abstract float method_19330();

    @Inject(method = "method_19321", at = @At("RETURN"), require = 0)
    private void caesar$freecamFly(class_1937 level, class_1297 entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        class_243 pos = this.field_18712;
        if (pos == null) {
            return;
        }
        double[] out = FreecamAnim.after(entity, pos.field_1352, pos.field_1351, pos.field_1350, this.method_19330(), this.method_19329());
        if (out == null) {
            return;
        }
        this.method_19325((float) out[3], (float) out[4]);
        this.method_19327(out[0], out[1], out[2]);
        if (FreecamAnim.flyingBack()) {
            // draw the player while the camera flies back into the head, even when the view is first person
            double dx = out[0] - pos.field_1352, dy = out[1] - pos.field_1351, dz = out[2] - pos.field_1350;
            if (dx * dx + dy * dy + dz * dz > 0.36) {
                this.field_18719 = true;
            }
        }
    }
}
