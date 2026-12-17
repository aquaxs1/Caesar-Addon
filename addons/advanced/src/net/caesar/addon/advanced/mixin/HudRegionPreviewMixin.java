package net.caesar.addon.advanced.mixin;

import net.anubis.client.gui.HudLayoutStore;
import net.anubis.client.gui.HudRenderer;
import net.anubis.client.gui.RegionMapRenderer;
import net.anubis.client.module.impl.client.RegionMapModule;
import imgui.ImDrawList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * HUD editor: the region map was drawn as a faint preview even with the Region Map module switched off, and because it
 * sits on top of the other elements, parts of it showed up behind the target card and other HUD cards. The preview is
 * now only drawn while the Region Map module is on.
 */
@Pseudo
@Mixin(value = HudRenderer.class, remap = false)
public abstract class HudRegionPreviewMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/RegionMapRenderer;render(Limgui/ImDrawList;Lnet/anubis/client/module/impl/client/RegionMapModule;Lnet/anubis/client/gui/HudLayoutStore$HudElementState;F)V"), require = 0)
    private void caesar$regionPreview(ImDrawList dl, RegionMapModule module, HudLayoutStore.HudElementState state, float alpha) {
        if (module != null && module.isEnabled()) {
            RegionMapRenderer.render(dl, module, state, alpha);
        }
    }
}
