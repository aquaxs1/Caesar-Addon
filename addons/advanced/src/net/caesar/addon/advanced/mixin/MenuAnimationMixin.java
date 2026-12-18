package net.caesar.addon.advanced.mixin;

import imgui.ImGui;
import net.anubis.client.gui.ClickGuiRenderer;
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
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "endCard", at = @At("HEAD"), require = 0)
    private void caesar$animateCardEnd(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        MenuAnimationModule.endWindow();
    }
}
