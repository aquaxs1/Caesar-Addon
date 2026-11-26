/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.gui.screen.WindowIcon;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1041;
import net.minecraft.class_3262;
import net.minecraft.class_8518;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_1041.class})
public abstract class MixinWindow {
    @Shadow
    public abstract long method_4490();

    @Inject(method={"method_4491"}, at={@At(value="TAIL")})
    private void caesar$setIcon(class_3262 resources, class_8518 iconSet, CallbackInfo ci) {
        WindowIcon.apply(this.method_4490());
    }
}
