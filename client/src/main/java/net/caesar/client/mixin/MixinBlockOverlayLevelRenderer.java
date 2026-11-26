/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.render.world.BlockOverlayModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_761;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_761.class})
public abstract class MixinBlockOverlayLevelRenderer {
    @Inject(method={"method_62210"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$hideVanillaOutline(CallbackInfo ci) {
        BlockOverlayModule module = ModuleRegistry.get(BlockOverlayModule.class);
        if (module != null && module.isEnabled()) {
            ci.cancel();
        }
    }
}
