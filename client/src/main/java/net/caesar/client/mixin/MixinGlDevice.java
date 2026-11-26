/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10874;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_10874.class})
public class MixinGlDevice {
    @Redirect(method={"method_68813"}, at=@At(value="FIELD", target="Lnet/minecraft/class_10865;field_58039:Z", opcode=178))
    private static boolean caesar$blockDsaForAmd() {
        String renderer = GL11.glGetString(7937);
        return renderer == null || !renderer.contains("AMD");
    }
}
