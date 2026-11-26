/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2828;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_2828.class})
public interface AccessorServerboundMovePlayerPacket {
    @Mutable
    @Accessor(value="field_12886")
    public void caesar$setY(double var1);

    @Mutable
    @Accessor(value="field_29179")
    public void caesar$setOnGround(boolean var1);
}
