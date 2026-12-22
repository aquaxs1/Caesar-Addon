package net.caesar.addon.advanced.mixin;

import net.anubis.client.imgui.ImGuiManager;
import net.caesar.addon.advanced.modules.SoftFonts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the Inter font of the soft menu styles to the menu's font atlas right before it is built. */
@Mixin(value = ImGuiManager.class, remap = false)
public abstract class SoftFontMixin {
    @Inject(method = "buildFonts", at = @At(value = "INVOKE", target = "Limgui/ImFontAtlas;build()Z"), require = 0)
    private void caesar$softFonts(CallbackInfoReturnable<Boolean> cir) {
        SoftFonts.load();
    }
}
