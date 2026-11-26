/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_368;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(value=EnvType.CLIENT)
@Mixin(targets={"net/minecraft/class_374$class_375"})
public interface AccessorHudToastInstance {
    @Accessor(value="field_2241")
    public class_368 caesar$hudToast();

    @Accessor(value="field_52787")
    public int caesar$hudFirstSlot();

    @Accessor(value="field_2244")
    public class_368.class_369 caesar$hudVisibility();

    @Accessor(value="field_52789")
    public float caesar$hudVisiblePortion();
}
