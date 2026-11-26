/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.gui.mainmenu.ForumBackdrop;
import net.caesar.client.gui.screen.CaesarTitleScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_332;
import net.minecraft.class_437;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_437.class})
public abstract class MixinForumBackdropScreen {
    @Shadow
    public int field_22789;
    @Shadow
    public int field_22790;

    @Inject(method={"method_57728"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$duskBackdrop(class_332 graphics, float partialTick, CallbackInfo ci) {
        if (!CaesarTitleScreen.enabled()) {
            return;
        }
        ci.cancel();
        ForumBackdrop.draw(graphics, this.field_22789, this.field_22790);
        graphics.method_71048();
    }
}
