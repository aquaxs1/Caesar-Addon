/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_425;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_425.class})
public interface AccessorLoadingOverlay {
    @Accessor(value="field_17770")
    public float caesar$getProgress();

    @Accessor(value="field_17771")
    public long caesar$getFadeOutStart();

    @Accessor(value="field_18220")
    public long caesar$getFadeInStart();

    @Accessor(value="field_18219")
    public boolean caesar$isFadeIn();
}
