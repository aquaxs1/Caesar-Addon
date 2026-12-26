package net.caesar.addon.advanced.mixin;

import imgui.ImGui;
import net.anubis.client.gui.ClickGuiRenderer;
import net.caesar.addon.advanced.modules.GlassLook;
import net.caesar.addon.advanced.modules.MenuAnimationModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Menu Animations: moves each category panel along its opening path while the Click GUI opens, and lets every
 * settings card (module settings, the Settings page) fly in the same way.
 */
@Mixin(ClickGuiRenderer.class)
public abstract class MenuAnimationMixin {
    private String caesar$panelId;

    @org.spongepowered.asm.mixin.injection.Inject(method = "beginPanel", at = @At("HEAD"), require = 0)
    private void caesar$rememberPanel(String id, float alpha, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        this.caesar$panelId = id;
    }

    @Redirect(method = "beginPanel", at = @At(value = "INVOKE", target = "Limgui/ImGui;setNextWindowPos(FFI)V", remap = false), require = 0)
    private void caesar$animatePanel(float x, float y, int cond) {
        float[] at = MenuAnimationModule.place(this, this.caesar$panelId, x, y);
        if (at == null) {
            ImGui.setNextWindowPos(x, y, cond);
        } else {
            ImGui.setNextWindowPos(at[0], at[1], 1);
        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "beginCard(Ljava/lang/String;FFF)[F", at = @At("RETURN"), require = 0)
    private void caesar$animateCard(String title, float a, float b, float c, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<float[]> cir) {
        MenuAnimationModule.beginWindow(MenuAnimationModule.offset("card:" + title, 0), ImGui.getWindowPosX(), ImGui.getWindowPosY(),
            ImGui.getWindowWidth(), ImGui.getWindowHeight(), true);
        GlassLook.finishWindow(ImGui.getStyle().getWindowRounding());
    }

    /** The card's soft shadow is drawn on the background list, outside the card's own window: it moves along here. */
    @Redirect(method = "beginCard(Ljava/lang/String;FFF)[F", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/ClickGuiRenderer;drawShadow(FFFFFI)V"), require = 0)
    private void caesar$moveShadow(float x, float y, float w, float h, float rounding, int layers, String title, float a, float b, float c) {
        if (GlassLook.card(rounding)) {
            return; // a pane of glass has its own shadow and moves with the card
        }
        float[] o = MenuAnimationModule.offset("card:" + title, 0);
        ClickGuiRenderer.drawShadow(o == null ? x : x + o[0], o == null ? y : y + o[1], w, h, rounding, layers);
    }

    /** The side windows of the tabs Theme and HUD are panes as well. */
    @Redirect(method = {"renderInspector", "renderHudInspector"}, at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/ClickGuiRenderer;drawShadow(FFFFFI)V"), require = 0)
    private void caesar$glassInspector(float x, float y, float w, float h, float rounding, int layers) {
        if (!GlassLook.card(rounding)) {
            ClickGuiRenderer.drawShadow(x, y, w, h, rounding, layers);
            GlassLook.finishWindow(rounding);
        }
    }

    /** Glass Look: see-through card and panel backgrounds (the first colour both push is the window background). */
    @org.spongepowered.asm.mixin.injection.ModifyArg(method = {"beginCard(Ljava/lang/String;FFF)[F", "beginPanel", "renderInspector", "renderHudInspector"},
        at = @At(value = "INVOKE", target = "Limgui/ImGui;pushStyleColor(II)V", ordinal = 0, remap = false), index = 1, require = 0)
    private int caesar$glassBackground(int color) {
        return GlassLook.fill(color);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "beginPanel", at = @At("RETURN"), require = 0)
    private void caesar$glassPanel(String id, float alpha, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            GlassLook.finishWindow(ImGui.getStyle().getWindowRounding());
        }
        MenuAnimationModule.beginPanel(id);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "endPanel", at = @At("HEAD"), require = 0)
    private static void caesar$endPanel(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        MenuAnimationModule.endPanel();
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "endCard", at = @At("HEAD"), require = 0)
    private void caesar$animateCardEnd(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        MenuAnimationModule.endWindow();
    }

    /**
     * Lists and columns inside a card (Configs, Friends, module settings, ...) are child windows with their own draw
     * list, so they have to be moved along with the card.
     */
    @Redirect(method = "*", at = @At(value = "INVOKE", target = "Limgui/ImGui;beginChild(Ljava/lang/String;FFZI)Z", remap = false), require = 0)
    private boolean caesar$beginChild(String id, float w, float h, boolean border, int flags) {
        boolean open = ImGui.beginChild(id, w, h, border, flags);
        MenuAnimationModule.beginChildWindow();
        return open;
    }

    @Redirect(method = "*", at = @At(value = "INVOKE", target = "Limgui/ImGui;endChild()V", remap = false), require = 0)
    private void caesar$endChild() {
        MenuAnimationModule.endWindow();
        ImGui.endChild();
    }
}
