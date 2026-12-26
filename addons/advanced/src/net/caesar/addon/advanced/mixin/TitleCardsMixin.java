package net.caesar.addon.advanced.mixin;

import imgui.ImDrawList;
import imgui.ImFont;
import net.caesar.addon.advanced.modules.TitleLiquid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The client's Discord card on the title screen: a pane of glass with clean letters while the Liquid Glass style is on. */
@Pseudo
@Mixin(targets = "net/anubis/client/gui/mainmenu/CommunityPopup", remap = false)
public abstract class TitleCardsMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRectFilled(FFFFIF)V"), require = 0)
    private void caesar$pane(ImDrawList dl, float x1, float y1, float x2, float y2, int col, float r) {
        if (!TitleLiquid.card(dl, x1, y1, x2, y2, col, r)) {
            dl.addRectFilled(x1, y1, x2, y2, col, r);
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRect(FFFFIFIF)V"), require = 0)
    private void caesar$rim(ImDrawList dl, float x1, float y1, float x2, float y2, int col, float r, int flags, float line) {
        if (!TitleLiquid.on()) {
            dl.addRect(x1, y1, x2, y2, col, r, flags, line);
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/mainmenu/MenuFrame;tagFont()Limgui/ImFont;"), require = 0)
    private ImFont caesar$tag(@Coerce Object frame) {
        return TitleLiquid.font(((net.anubis.client.gui.mainmenu.MenuFrame) frame).tagFont(), false);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/anubis/client/gui/mainmenu/MenuFrame;bodyFont()Limgui/ImFont;"), require = 0)
    private ImFont caesar$body(@Coerce Object frame) {
        return TitleLiquid.font(((net.anubis.client.gui.mainmenu.MenuFrame) frame).bodyFont(), true);
    }
}
