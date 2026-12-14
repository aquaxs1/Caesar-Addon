package net.caesar.addon.advanced.mixin;

import net.anubis.client.gui.ClickGuiRenderer;
import net.anubis.client.module.ClientModule;
import net.caesar.addon.advanced.modules.GuiStyles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GUI Style: swaps the floating category panels for the Window, Sidebar or Compact look. */
@Mixin(value = ClickGuiRenderer.class, remap = false)
public abstract class GuiStyleMixin {
    @Shadow
    private ClientModule settingsModule;

    @Inject(method = "renderModulePanels", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$guiStyle(float delta, float alpha, CallbackInfo ci) {
        GuiStyles.renderer(ClickGuiRenderer.class);
        if (GuiStyles.panels(this, alpha)) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/ClickGuiRenderer;renderDock(FF)V"), require = 0)
    private void caesar$behindCard(CallbackInfo ci) {
        if (this.settingsModule != null) {
            GuiStyles.renderer(ClickGuiRenderer.class);
            GuiStyles.behindCard(this, this.settingsModule);
        }
    }
}
