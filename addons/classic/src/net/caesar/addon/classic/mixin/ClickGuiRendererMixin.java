package net.caesar.addon.classic.mixin;

import imgui.ImGui;
import java.nio.file.Path;
import java.util.List;
import net.anubis.client.config.Surface;
import net.anubis.client.config.ThemeStore;
import net.anubis.client.gui.AnubisWidgets;
import net.anubis.client.gui.ClickGuiRenderer;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.impl.render.character.CharacterModule;
import net.anubis.client.module.setting.Setting;
import net.caesar.addon.classic.panels.PanelStyles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClickGuiRenderer.class, remap = false)
public abstract class ClickGuiRendererMixin {
    @Unique
    private static ModuleCategory caesar$category;

    @Shadow
    private void settingRows(float pad, float contentW, Setting... settings) {
        throw new AssertionError();
    }

    @Shadow
    private void sectionLabel(String text, float pad) {
        throw new AssertionError();
    }

    @Shadow
    private void renderSurfaceOptions(Surface surface, float pad, float contentW) {
        throw new AssertionError();
    }

    /** Dropping a .glb/.vrm file anywhere on the ClickGUI adds it as a 3D character. */
    @Inject(method = "onFilesDropped", at = @At("HEAD"), cancellable = true, remap = false)
    private void caesar$dropCharacter(List<Path> paths, CallbackInfo ci) {
        if (paths != null && !paths.isEmpty() && CharacterModule.importDropped(paths)) {
            ci.cancel();
        }
    }

    @Inject(method = "drawPanelChrome", at = @At("HEAD"), remap = false)
    private void caesar$rememberCategory(String title, ModuleCategory category, CallbackInfo ci) {
        caesar$category = category;
    }

    /** Each category panel draws with its own style when it has one. */
    @ModifyArg(method = "drawPanelChrome", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/SurfaceBackground;draw(Limgui/ImDrawList;Lnet/anubis/client/config/Surface;FFFFF)V"), index = 1, remap = false)
    private Surface caesar$panelSurface(Surface surface) {
        return PanelStyles.get().surfaceFor(caesar$category, surface);
    }

    /** In the theme editor, the Panels page gets a picker for one panel and its "Own style" switch. */
    @Inject(method = "renderSurfaceOptions", at = @At("HEAD"), cancellable = true, remap = false)
    private void caesar$panelOptions(Surface surface, float pad, float contentW, CallbackInfo ci) {
        if (surface != ThemeStore.get().panels) {
            return;
        }
        PanelStyles styles = PanelStyles.get();
        styles.tick();
        this.sectionLabel("Panel", pad);
        this.settingRows(pad, contentW, styles.selector);
        PanelStyles.Style style = styles.selected();
        if (style == null) {
            return;
        }
        this.settingRows(pad, contentW, style.own);
        if (!style.own.get()) {
            ClickGuiRenderer.mutedParagraph(style.label + " uses the All panels style. Turn on Own style to give it its own fill and background image.", pad, ImGui.getCursorPosY() + AnubisWidgets.s(12.0f), pad + contentW);
        } else {
            this.renderSurfaceOptions(style.surface, pad, contentW);
        }
        ci.cancel();
    }
}
