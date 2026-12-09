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
import net.caesar.addon.advanced.modules.KillEffectModule;
import net.caesar.addon.advanced.modules.HitBubblesModule;
import net.caesar.addon.advanced.modules.SonarModule;
import net.caesar.addon.advanced.modules.ChamsModule;
import net.caesar.addon.advanced.modules.KeystrokesModule;
import net.caesar.addon.advanced.modules.SmoothHotbarModule;
import net.caesar.addon.advanced.modules.PetModule;
import net.caesar.addon.advanced.modules.SatelliteModule;
import net.caesar.addon.advanced.modules.AmbientParticlesModule;
import net.caesar.addon.advanced.modules.FireworkEspModule;
import net.caesar.addon.advanced.modules.AfkSellModule;
import net.caesar.addon.advanced.modules.CaesarPanelModule;
import net.caesar.addon.advanced.modules.AutoOrderFillModule;
import net.caesar.addon.advanced.modules.AfkGuardModule;
import net.caesar.addon.advanced.modules.EarningsModule;
import net.caesar.addon.advanced.modules.BoneDropperModule;
import net.caesar.addon.advanced.modules.QuickHomeModule;
import net.caesar.addon.advanced.modules.RtpHuntModule;
import net.caesar.addon.advanced.modules.AhWatchlistModule;
import net.caesar.addon.advanced.modules.AuctionFlipperModule;
import net.caesar.addon.advanced.modules.RealisticWaterModule;
import net.caesar.addon.advanced.modules.CustomSkyModule;
import net.caesar.addon.advanced.modules.BlinkModule;
import net.caesar.addon.advanced.modules.BackTrackModule;
import net.caesar.addon.advanced.modules.SilentAimModule;
import net.caesar.addon.advanced.modules.ReachModule;
import net.caesar.addon.advanced.modules.GrimGlideModule;
import net.caesar.addon.advanced.modules.ModHiderModule;
import net.caesar.addon.advanced.modules.HideStreamModule;
import net.caesar.addon.advanced.modules.AntiEspBypassModule;
import net.caesar.addon.advanced.modules.FakeRolesModule;
import net.caesar.addon.advanced.modules.AutoCartModule;
import net.caesar.addon.advanced.modules.NetheriteSeedFinderModule;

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
        ModuleRegistry.add(new KillEffectModule());
        ModuleRegistry.add(new HitBubblesModule());
        ModuleRegistry.add(new SonarModule());
        ModuleRegistry.add(new ChamsModule());
        ModuleRegistry.add(new KeystrokesModule());
        ModuleRegistry.add(new SmoothHotbarModule());
        ModuleRegistry.add(new PetModule());
        ModuleRegistry.add(new SatelliteModule());
        ModuleRegistry.add(new AmbientParticlesModule());
        ModuleRegistry.add(new FireworkEspModule());
        ModuleRegistry.add(new AfkSellModule());
        ModuleRegistry.add(new CaesarPanelModule());
        ModuleRegistry.add(new AutoOrderFillModule());
        ModuleRegistry.add(new AfkGuardModule());
        ModuleRegistry.add(new EarningsModule());
        ModuleRegistry.add(new BoneDropperModule());
        ModuleRegistry.add(new QuickHomeModule());
        ModuleRegistry.add(new RtpHuntModule());
        ModuleRegistry.add(new AhWatchlistModule());
        ModuleRegistry.add(new AuctionFlipperModule());
        ModuleRegistry.add(new RealisticWaterModule());
        ModuleRegistry.add(new CustomSkyModule());
        ModuleRegistry.add(new BlinkModule());
        ModuleRegistry.add(new BackTrackModule());
        ModuleRegistry.add(new SilentAimModule());
        ModuleRegistry.add(new ReachModule());
        ModuleRegistry.add(new GrimGlideModule());
        ModuleRegistry.add(new ModHiderModule());
        ModuleRegistry.add(new HideStreamModule());
        ModuleRegistry.add(new AntiEspBypassModule());
        ModuleRegistry.add(new FakeRolesModule());
        ModuleRegistry.add(new AutoCartModule());
        ModuleRegistry.add(new NetheriteSeedFinderModule());
        FakeStatsCommands.install();
        FlagReasons.install();
        ModuleRegistry.add(new DiscordLinkModule("caesar-discord", "Caesar Discord", "Opens the Caesar Discord invite.", CAESAR_DISCORD));
    }
}
