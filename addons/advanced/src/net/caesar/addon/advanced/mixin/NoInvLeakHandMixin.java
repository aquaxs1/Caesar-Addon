package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.HeldItemLeak;
import net.minecraft.class_11659;
import net.minecraft.class_1268;
import net.minecraft.class_1799;
import net.minecraft.class_4587;
import net.minecraft.class_742;
import net.minecraft.class_759;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** No Inv Leak, first person: the arm is drawn with the stand-in item. Before the other hand modules look at the item. */
@Mixin(value = class_759.class, priority = 500)
public abstract class NoInvLeakHandMixin {
    @ModifyVariable(method = "method_3228", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
    private class_1799 caesar$heldItem(class_1799 stack, class_742 player, float partial, float pitch, class_1268 hand, float swing, class_1799 same, float equip,
            class_4587 pose, class_11659 out, int light) {
        return HeldItemLeak.firstPerson(stack, hand);
    }
}
