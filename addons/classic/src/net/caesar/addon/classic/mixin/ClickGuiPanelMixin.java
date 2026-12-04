package net.caesar.addon.classic.mixin;

import java.util.List;
import net.anubis.client.gui.ClickGuiRenderer;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.caesar.addon.classic.PanelView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Caesar Panel for Classic: the Anubis ClickGUI asks PanelView which modules to show. */
@Mixin(value = ClickGuiRenderer.class, remap = false)
public abstract class ClickGuiPanelMixin {
    @Redirect(method = "*", at = @At(value = "INVOKE", target = "Lnet/anubis/client/module/ModuleRegistry;inCategory(Lnet/anubis/client/module/ModuleCategory;)Ljava/util/List;"), require = 0)
    private List<ClientModule> caesar$inCategory(ModuleCategory c) {
        return PanelView.inCategory(c);
    }

    @Redirect(method = "*", at = @At(value = "INVOKE", target = "Lnet/anubis/client/module/ModuleRegistry;revision()I"), require = 0)
    private int caesar$revision() {
        return PanelView.revision();
    }

    @Redirect(method = "searchModules", at = @At(value = "INVOKE", target = "Lnet/anubis/client/module/ModuleRegistry;all()Ljava/util/List;"), require = 0)
    private List<ClientModule> caesar$searchAll() {
        return PanelView.all();
    }

    @Inject(method = "render()V", at = @At("TAIL"), require = 0)
    private void caesar$frame(CallbackInfo ci) {
        PanelView.frame();
    }
}
