/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.misc.client.FreecamModule;
import net.caesar.client.module.impl.render.esp.XrayModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2338;
import net.minecraft.class_852;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_852.class})
public abstract class MixinVisGraph {
    @Inject(method={"method_3682"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$noOcclusion(class_2338 pos, CallbackInfo ci) {
        if (XrayModule.active != null || FreecamModule.active != null) {
            ci.cancel();
        }
    }
}
