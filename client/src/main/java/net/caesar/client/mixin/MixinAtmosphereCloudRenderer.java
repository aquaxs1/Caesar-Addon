/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.world.AtmosphereModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_9955;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_9955.class})
public abstract class MixinAtmosphereCloudRenderer {
    @ModifyVariable(method={"method_62168"}, at=@At(value="HEAD"), argsOnly=true, ordinal=0)
    private int caesar$cloudColour(int color) {
        AtmosphereModule atmosphere = AtmosphereModule.get();
        return atmosphere != null ? atmosphere.clouds(color) : color;
    }
}
