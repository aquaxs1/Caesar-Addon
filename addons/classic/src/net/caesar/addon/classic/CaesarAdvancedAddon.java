package net.caesar.addon.classic;

import net.anubis.client.addon.AnubisAddon;

public final class CaesarAdvancedAddon extends AnubisAddon {
    @Override
    public void onInitialize() {
        CaesarModules.register();
    }

    @Override
    public String getPackage() {
        return "net.caesar.addon.classic";
    }

    @Override
    public String getWebsite() {
        return CaesarModules.CAESAR_DISCORD;
    }
}
