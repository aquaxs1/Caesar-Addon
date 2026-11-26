package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.minecraft.class_156;

/** Click-to-open Discord invite, shown in the Anubis Client panel. */
public final class DiscordLinkModule extends ClientModule {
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
}
