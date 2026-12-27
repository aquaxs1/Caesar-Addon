package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.AttackHold;
import net.minecraft.class_239;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Auto Tunnel Runner and RTP Base Hunt hold the attack button while they dig. */
@Mixin(class_310.class)
public abstract class AttackHoldMixin {
    @Shadow
    public class_239 field_1765;

    @ModifyVariable(method = "method_1590", at = @At("HEAD"), argsOnly = true)
    private boolean caesar$holdAttack(boolean down) {
        return AttackHold.down(this.field_1765) || down;
    }
}
