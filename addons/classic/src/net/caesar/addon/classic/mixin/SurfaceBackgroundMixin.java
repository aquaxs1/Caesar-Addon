package net.caesar.addon.classic.mixin;

import net.anubis.client.config.Surface;
import net.anubis.client.gui.SurfaceBackground;
import net.caesar.addon.classic.panels.PanelStyles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** HUD elements without their own background take the panels' background image. */
@Mixin(value = SurfaceBackground.class, remap = false)
public abstract class SurfaceBackgroundMixin {
    @ModifyVariable(method = {"draw(Limgui/ImDrawList;Lnet/anubis/client/config/Surface;FFFFFF)V", "drawDisc", "drawPart"}, at = @At("HEAD"), argsOnly = true, remap = false)
    private static Surface caesar$hudSource(Surface surface) {
        return PanelStyles.hudSource(surface);
    }
}
