package net.caesar.addon.advanced.mixin;

import net.minecraft.class_4590;
import net.minecraft.class_8104;
import net.minecraft.class_8113;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Jelly Blocks drives a client-side block display: transform, interpolation and brightness. */
@Mixin(class_8113.class)
public interface DisplayInvoker {
    @Invoker("method_48849")
    void caesar$setTransformation(class_4590 transformation);

    @Invoker("method_52524")
    void caesar$setInterpolationDuration(int ticks);

    @Invoker("method_52525")
    void caesar$setStartInterpolation(int ticks);

    @Invoker("method_48846")
    void caesar$setBrightness(class_8104 brightness);
}
