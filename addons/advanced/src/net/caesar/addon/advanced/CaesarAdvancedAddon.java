package net.caesar.addon.advanced;

import net.anubis.client.addon.AnubisAddon;

public final class CaesarAdvancedAddon extends AnubisAddon {
    @Override
    public void onInitialize() {
        CaesarModules.register();
    }

    @Override
    public String getPackage() {
        return "net.caesar.addon.advanced";
    }

    @Override
    public String getWebsite() {
        return CaesarModules.CAESAR_DISCORD;
    }
}
