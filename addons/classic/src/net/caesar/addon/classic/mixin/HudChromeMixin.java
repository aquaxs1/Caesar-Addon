package net.caesar.addon.classic.mixin;

import net.anubis.client.config.Surface;
import net.caesar.addon.classic.panels.PanelStyles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "net.anubis.client.gui.HudChrome", remap = false)
public abstract class HudChromeMixin {
    @ModifyVariable(method = "needsTextGuard", at = @At("HEAD"), argsOnly = true, remap = false)
    private static Surface caesar$hudSource(Surface surface) {
        return PanelStyles.hudSource(surface);
    }
}
