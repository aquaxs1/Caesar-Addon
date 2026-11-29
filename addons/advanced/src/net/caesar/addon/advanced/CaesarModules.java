package net.caesar.addon.advanced;

import net.anubis.client.module.ModuleRegistry;
import net.caesar.addon.advanced.modules.ActivityTrackerModule;
import net.caesar.addon.advanced.modules.BaseFinderModule;
import net.caesar.addon.advanced.modules.FlagReasons;
import net.caesar.addon.advanced.modules.AhPriceHistoryModule;
import net.caesar.addon.advanced.modules.DeathPointModule;
import net.caesar.addon.advanced.modules.LogoutSpotsModule;
import net.caesar.addon.advanced.modules.PayModule;
import net.caesar.addon.advanced.modules.FakeStatsCommands;
import net.caesar.addon.advanced.modules.ShulkerPreviewModule;
import net.caesar.addon.advanced.modules.DiscordLinkModule;
import net.caesar.addon.advanced.modules.DiscordAlertsModule;
import net.caesar.addon.advanced.modules.NewChunksModule;
import net.caesar.addon.advanced.modules.BaseOutlineModule;
import net.caesar.addon.advanced.modules.HitMarkerModule;
import net.caesar.addon.advanced.modules.TrailsModule;
import net.caesar.addon.advanced.modules.PlayerArrowsModule;
import net.caesar.addon.advanced.modules.LootTrackerModule;

/** Registers the modules this addon adds. */
final class CaesarModules {
    static final String CAESAR_DISCORD = "https://discord.gg/Yn2jKvVUc8";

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
        ModuleRegistry.add(new DiscordAlertsModule());
        ModuleRegistry.add(new NewChunksModule());
        ModuleRegistry.add(new BaseOutlineModule());
        ModuleRegistry.add(new HitMarkerModule());
        ModuleRegistry.add(new TrailsModule());
        ModuleRegistry.add(new PlayerArrowsModule());
        ModuleRegistry.add(new LootTrackerModule());
        FakeStatsCommands.install();
        FlagReasons.install();
        ModuleRegistry.add(new DiscordLinkModule("caesar-discord", "Caesar Discord", "Opens the Caesar Discord invite.", CAESAR_DISCORD));
    }
}
