package net.caesar.addon.advanced.mixin;

import net.minecraft.class_2680;
import net.minecraft.class_8113;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Sets the block of a client-side block display (Jelly Blocks). */
@Mixin(class_8113.class_8115.class)
public interface BlockDisplayInvoker {
    @Invoker("method_48883")
    void caesar$setBlockState(class_2680 state);
}
