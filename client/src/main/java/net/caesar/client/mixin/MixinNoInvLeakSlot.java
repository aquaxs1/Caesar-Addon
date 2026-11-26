/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyReturnValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caesar.client.module.impl.misc.client.NoInvLeakModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_2960;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_1735.class})
public abstract class MixinNoInvLeakSlot {
    @ModifyReturnValue(method={"method_7679"}, at={@At(value="RETURN")})
    private class_2960 caesar$noInvLeakSilhouette(class_2960 icon) {
        class_1735 self = (class_1735)((Object)this);
        return icon != null && NoInvLeakModule.overlaying() && self.field_7871 instanceof class_1661 && self.method_7681() ? null : icon;
    }
}
