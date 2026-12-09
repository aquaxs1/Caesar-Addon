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
import net.caesar.addon.classic.modules.KillEffectModule;
import net.caesar.addon.classic.modules.HitBubblesModule;
import net.caesar.addon.classic.modules.SonarModule;
import net.caesar.addon.classic.modules.ChamsModule;
import net.caesar.addon.classic.modules.KeystrokesModule;
import net.caesar.addon.classic.modules.SmoothHotbarModule;
import net.caesar.addon.classic.modules.PetModule;
import net.caesar.addon.classic.modules.SatelliteModule;
import net.caesar.addon.classic.modules.AmbientParticlesModule;
import net.caesar.addon.classic.modules.FireworkEspModule;
import net.caesar.addon.classic.modules.AfkSellModule;
import net.caesar.addon.classic.modules.CaesarPanelModule;
import net.caesar.addon.classic.modules.AutoOrderFillModule;
import net.caesar.addon.classic.modules.AfkGuardModule;
import net.caesar.addon.classic.modules.EarningsModule;
import net.caesar.addon.classic.modules.BoneDropperModule;
import net.caesar.addon.classic.modules.QuickHomeModule;
import net.caesar.addon.classic.modules.RtpHuntModule;
import net.caesar.addon.classic.modules.AhWatchlistModule;
import net.caesar.addon.classic.modules.AuctionFlipperModule;
import net.caesar.addon.classic.modules.RealisticWaterModule;
import net.caesar.addon.classic.modules.CustomSkyModule;
import net.caesar.addon.classic.modules.BlinkModule;
import net.caesar.addon.classic.modules.BackTrackModule;
import net.caesar.addon.classic.modules.SilentAimModule;
import net.caesar.addon.classic.modules.ReachModule;
import net.caesar.addon.classic.modules.GrimGlideModule;
import net.caesar.addon.classic.modules.ModHiderModule;
import net.caesar.addon.classic.modules.HideStreamModule;
import net.caesar.addon.classic.modules.AntiEspBypassModule;
import net.caesar.addon.classic.modules.FakeRolesModule;
import net.caesar.addon.classic.modules.AutoCartModule;
import net.caesar.addon.classic.modules.NetheriteSeedFinderModule;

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
