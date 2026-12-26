package net.caesar.addon.advanced.mixin;

import net.anubis.client.gui.ClickGuiRenderer;
import net.anubis.client.module.ClientModule;
import imgui.ImDrawList;
import net.caesar.addon.advanced.modules.GuiStyles;
import net.caesar.addon.advanced.modules.LiquidWidgets;
import net.caesar.addon.advanced.modules.SettingOrder;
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

    /** Transparent Clarity: the menu's dark layer over the world is drawn much lighter. */
    @org.spongepowered.asm.mixin.injection.Redirect(method = "render", at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRectFilled(FFFFI)V", ordinal = 0), require = 0)
    private void caesar$lightDim(ImDrawList dl, float x1, float y1, float x2, float y2, int color) {
        dl.addRectFilled(x1, y1, x2, y2, GuiStyles.clearWorld() ? Math.round((color >>> 24) * 0.3f) << 24 | color & 0xFFFFFF : color);
    }

    /** Smooth Sober has the dock's tabs at the top of its panel, Liquid Glass draws its own dock. */
    @Inject(method = "renderDock", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$hideDock(float delta, float alpha, CallbackInfo ci) {
        if (GuiStyles.dock(this, alpha)) {
            ci.cancel();
        }
    }

    /** "Show in HUD" and "Toggle Message" come last in the module card. */
    @org.spongepowered.asm.mixin.injection.Redirect(method = "renderModuleCard(Lnet/anubis/client/module/ClientModule;FFFZZ)V",
        at = @At(value = "INVOKE", target = "Lnet/anubis/client/module/ClientModule;settings()Ljava/util/List;"), require = 0)
    private java.util.List<net.anubis.client.module.setting.Setting> caesar$cardOrder(ClientModule module) {
        return SettingOrder.card(module.settings());
    }

    @Inject(method = "renderModuleCard(Lnet/anubis/client/module/ClientModule;FFFZZ)V",
        at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/ClickGuiRenderer;applySmoothScroll(Ljava/lang/String;F)V"), require = 0)
    private void caesar$cardFooter(ClientModule module, float delta, float alpha, float view, boolean preview, boolean back, CallbackInfo ci) {
        SettingOrder.cardFooter(this, module);
    }

    /** The client's colour windows in the look of the soft menu styles. */
    @Inject(method = {"renderColorPickerWindow", "renderItemColorPaletteWindow"}, at = @At("HEAD"), require = 0)
    private void caesar$dressColors(CallbackInfo ci) {
        net.caesar.addon.advanced.modules.SoftSkin.dress();
    }

    @Inject(method = {"renderColorPickerWindow", "renderItemColorPaletteWindow"}, at = @At("RETURN"), require = 0)
    private void caesar$undressColors(CallbackInfo ci) {
        net.caesar.addon.advanced.modules.SoftSkin.undress();
    }

    /** Same order where a tab lists the settings of a module (HUD, Settings). */
    @ModifyVariable(method = "settingRows", at = @At("HEAD"), argsOnly = true, require = 0)
    private net.anubis.client.module.setting.Setting[] caesar$rowOrder(net.anubis.client.module.setting.Setting[] rows) {
        return SettingOrder.last(java.util.Arrays.asList(rows)).toArray(new net.anubis.client.module.setting.Setting[0]);
    }

    // ---- Liquid Glass: the client's cards in the look of the glass window ----

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "applyTheme", at = @At(value = "INVOKE", target = "Limgui/ImGui;pushStyleColor(II)V"), require = 0)
    private static void caesar$glassColors(int name, int color, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        original.call(name, LiquidWidgets.style(name, color));
    }

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "*", at = {
        @At(value = "INVOKE", target = "Lnet/anubis/client/imgui/ImGuiManager;moduleFont()Limgui/ImFont;"),
        @At(value = "INVOKE", target = "Lnet/anubis/client/imgui/ImGuiManager;smallFont()Limgui/ImFont;")}, require = 0)
    private static imgui.ImFont caesar$glassFont(net.anubis.client.imgui.ImGuiManager manager, com.llamalad7.mixinextras.injector.wrapoperation.Operation<imgui.ImFont> original) {
        return LiquidWidgets.font(original.call(manager));
    }

    @Inject(method = {"drawCaesarTitle", "drawAnubisTitle", "drawPlainCardTitle"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void caesar$glassTitle(String text, float x, float cy, boolean guard, CallbackInfo ci) {
        if (LiquidWidgets.on()) {
            LiquidWidgets.title(text, x, cy);
            ci.cancel();
        }
    }

    @Inject(method = {"drawCaesarFrame", "drawAnubisFrame"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void caesar$glassFrame(ImDrawList dl, float x, float y, float w, float h, float rounding, float rule, boolean band, CallbackInfo ci) {
        if (LiquidWidgets.on()) {
            LiquidWidgets.rule(dl, x, rule, w);
            ci.cancel();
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
