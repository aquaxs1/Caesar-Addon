package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.minecraft.class_156;

/**
 * Click-to-open Discord invite, shown in the Anubis Client panel. Also hosts the card of the "Show Reasons"
 * option ({@link FlagReasons}), since the HUD only draws overlays that belong to a registered module.
 */
public final class DiscordLinkModule extends ClientModule implements HudOverlayProvider {
    private final String url;

    public DiscordLinkModule(String id, String name, String description, String url) {
        super(id, name, description, ModuleCategory.CLIENT);
        this.url = url;
    }

    @Override
    public boolean isAction() {
        return true;
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    public void onClick() {
        class_156.method_668().method_670(this.url);
    }

    @Override
    public boolean isHudOverlayEnabled() {
        return FlagReasons.overlayEnabled();
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        FlagReasons.renderOverlay(dl, screenW, screenH);
    }
}
