package net.caesar.addon.advanced.mixin;

import net.anubis.client.gui.ClickGuiRenderer;
import net.anubis.client.module.ClientModule;
import imgui.ImDrawList;
import net.caesar.addon.advanced.modules.GuiStyles;
import net.caesar.addon.advanced.modules.SettingsTab;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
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
        SettingsTab.frame(this);
        if (this.settingsModule != null) {
            GuiStyles.renderer(ClickGuiRenderer.class);
            GuiStyles.behindCard(this, this.settingsModule);
        }
    }

    /** Icons for the tabs the build adds to the dock (a gear for Settings, a globe for Browser). */
    @Inject(method = "drawDockIcon", at = @At("HEAD"), cancellable = true, require = 0)
    private static void caesar$dockIcon(ImDrawList dl, @Coerce Object tab, float cx, float cy, float r, int color, int accent, CallbackInfo ci) {
        if (GuiStyles.dockIcon(dl, ((Enum<?>) tab).name(), cx, cy, r, color, accent)) {
            ci.cancel();
        }
    }

    /** The Settings tab is a wide page, not a module card: its card is widened while SettingsTab draws it. */
    @ModifyVariable(method = "beginCard(Ljava/lang/String;FFF)[F", at = @At(value = "STORE", ordinal = 0), index = 8, require = 0)
    private float caesar$wideCard(float width) {
        return SettingsTab.cardWidth(width);
    }
}
