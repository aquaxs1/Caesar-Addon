package net.caesar.addon.classic;

import net.anubis.client.module.ModuleRegistry;
import net.caesar.addon.classic.modules.ActivityTrackerModule;
import net.caesar.addon.classic.modules.BaseFinderModule;
import net.caesar.addon.classic.modules.FlagReasons;
import net.caesar.addon.classic.modules.AhPriceHistoryModule;
import net.caesar.addon.classic.modules.DeathPointModule;
import net.caesar.addon.classic.modules.LogoutSpotsModule;
import net.caesar.addon.classic.modules.PayModule;
import net.caesar.addon.classic.modules.FakeStatsCommands;
import net.caesar.addon.classic.modules.ShulkerPreviewModule;
import net.caesar.addon.classic.modules.DiscordLinkModule;
import net.caesar.addon.classic.modules.DiscordAlertsModule;
import net.caesar.addon.classic.modules.NewChunksModule;
import net.caesar.addon.classic.modules.BaseOutlineModule;
import net.caesar.addon.classic.modules.HitMarkerModule;
import net.caesar.addon.classic.modules.TrailsModule;
import net.caesar.addon.classic.modules.PlayerArrowsModule;
import net.caesar.addon.classic.modules.LootTrackerModule;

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
