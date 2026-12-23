package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Arrays;
import net.anubis.client.module.impl.misc.noinvleak.StreamOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * No Inv Leak, Stream Only: the hotbar's overlay copied the world behind the slots back from the graphics card 30 times a
 * second, drew every slot again and handed a new picture to Windows each time, and waited for the card on every slot
 * change. The hotbar's slots get a plain dark ground instead, so the overlay is only redrawn when an item or the selected
 * slot changes. Open inventories stand still and keep the real slot picture, which is read once.
 */
@Mixin(value = StreamOverlay.class, remap = false)
public abstract class StreamOverlayMixin {
    @Shadow
    private static boolean backgroundValid;
    @Shadow
    @org.spongepowered.asm.mixin.Final
    private static int[][] background;

    @Shadow
    private static boolean hotbarVisible() {
        throw new AssertionError();
    }

    @WrapOperation(method = "layers", at = @At(value = "INVOKE", target = "Lnet/anubis/client/module/impl/misc/noinvleak/StreamOverlay;hotbarVisible()Z"), require = 0)
    private static boolean caesar$noRefresh(Operation<Boolean> original) {
        return false;
    }

    @WrapOperation(method = "layers", at = @At(value = "INVOKE", target = "Lnet/anubis/client/module/impl/misc/noinvleak/StreamOverlay;synchronousRead(JIZI)V"), require = 0)
    private static void caesar$plainGround(long slots, int scale, boolean wantBackground, int pending, Operation<Void> original) {
        if (wantBackground && hotbarVisible()) {
            Arrays.fill(background, null);
            backgroundValid = true;
            wantBackground = false;
        }
        original.call(slots, scale, wantBackground, pending);
    }

    @ModifyConstant(method = "composeSlots", constant = @Constant(intValue = -7631989), require = 0)
    private static int caesar$groundColor(int color) {
        return hotbarVisible() ? 0xFF2E2E2E : color;
    }

    /** The fading item name was drawn anew for every step of the fade; four steps are enough. */
    @ModifyVariable(method = "itemName", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static int caesar$fadeSteps(int alpha) {
        return Math.min(255, (alpha + 63) / 64 * 64);
    }
}
