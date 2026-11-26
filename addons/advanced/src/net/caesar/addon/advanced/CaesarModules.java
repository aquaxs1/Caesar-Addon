package net.caesar.addon.advanced;

import net.anubis.client.module.ModuleRegistry;
import net.caesar.addon.advanced.modules.ActivityTrackerModule;
import net.caesar.addon.advanced.modules.BaseFinderModule;
import net.caesar.addon.advanced.modules.AhPriceHistoryModule;
import net.caesar.addon.advanced.modules.DeathPointModule;
import net.caesar.addon.advanced.modules.LogoutSpotsModule;
import net.caesar.addon.advanced.modules.PayModule;
import net.caesar.addon.advanced.modules.FakeStatsCommands;
import net.caesar.addon.advanced.modules.ShulkerPreviewModule;
import net.caesar.addon.advanced.modules.DiscordLinkModule;

/** Registers the modules this addon adds. */
final class CaesarModules {
    static final String CAESAR_DISCORD = "https://discord.gg/ujCQB8NZRT";
    static final String ORIGINAL_DISCORD = "https://discord.gg/anubis";

    private CaesarModules() {
    }

    static void register() {
        ModuleRegistry.add(new ActivityTrackerModule());
        ModuleRegistry.add(new BaseFinderModule());
        ModuleRegistry.add(new ShulkerPreviewModule());
        ModuleRegistry.add(new AhPriceHistoryModule());
        ModuleRegistry.add(new LogoutSpotsModule());
        ModuleRegistry.add(new DeathPointModule());
        ModuleRegistry.add(new PayModule());
        FakeStatsCommands.install();
        ModuleRegistry.add(new DiscordLinkModule("caesar-discord", "Caesar Discord", "Opens the Caesar Discord invite.", CAESAR_DISCORD));
        ModuleRegistry.add(new DiscordLinkModule("anubis-discord", "Anubis Discord", "Opens the Anubis Discord invite.", ORIGINAL_DISCORD));
    }
}
