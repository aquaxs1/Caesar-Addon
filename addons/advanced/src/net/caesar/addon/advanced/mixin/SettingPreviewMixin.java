package net.caesar.addon.advanced.mixin;

import net.anubis.client.gui.ClickGuiRenderer;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.Setting;
import net.caesar.addon.advanced.modules.SettingPreviews;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Picture pickers under the style settings of visual modules. */
@Mixin(value = ClickGuiRenderer.class, remap = false)
public abstract class SettingPreviewMixin {
    @Inject(method = "renderSetting", at = @At("RETURN"), require = 0)
    private void caesar$preview(ClientModule module, Setting setting, float x, float w, CallbackInfo ci) {
        SettingPreviews.after(this, module, setting, x, w);
    }
}
