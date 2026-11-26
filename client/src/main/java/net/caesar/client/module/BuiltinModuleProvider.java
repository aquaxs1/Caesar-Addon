/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module;

import java.util.List;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleProvider;
import net.caesar.client.module.impl.client.HotkeysModule;
import net.caesar.client.module.impl.client.HudModule;
import net.caesar.client.module.impl.client.PerformanceModule;
import net.caesar.client.module.impl.client.RadarModule;
import net.caesar.client.module.impl.client.RegionMapModule;
import net.caesar.client.module.impl.client.SpotifyHudModule;
import net.caesar.client.module.impl.combat.AimAssistModule;
import net.caesar.client.module.impl.combat.AnchorAuraModule;
import net.caesar.client.module.impl.combat.AutoCityModule;
import net.caesar.client.module.impl.combat.AutoInvTotemModule;
import net.caesar.client.module.impl.combat.AutoTotemModule;
import net.caesar.client.module.impl.combat.CrystalAuraModule;
import net.caesar.client.module.impl.combat.CrystalMacroModule;
import net.caesar.client.module.impl.combat.CrystalOptimizerModule;
import net.caesar.client.module.impl.combat.FastXpModule;
import net.caesar.client.module.impl.combat.FriendGuardModule;
import net.caesar.client.module.impl.combat.HoverTotemModule;
import net.caesar.client.module.impl.combat.JumpResetModule;
import net.caesar.client.module.impl.combat.KeyThrowModule;
import net.caesar.client.module.impl.combat.KillAuraModule;
import net.caesar.client.module.impl.combat.MaceModule;
import net.caesar.client.module.impl.combat.ShieldBreakerModule;
import net.caesar.client.module.impl.combat.SingleAnchorMacroModule;
import net.caesar.client.module.impl.combat.SpearLungeModule;
import net.caesar.client.module.impl.combat.TriggerbotModule;
import net.caesar.client.module.impl.combat.WTapRecodeModule;
import net.caesar.client.module.impl.donutmacros.AhSellModule;
import net.caesar.client.module.impl.donutmacros.AhSniperModule;
import net.caesar.client.module.impl.donutmacros.AutoSellModule;
import net.caesar.client.module.impl.donutmacros.AutoTpaHereModule;
import net.caesar.client.module.impl.donutmacros.OrderAhSellerModule;
import net.caesar.client.module.impl.donutmacros.OrderDropperModule;
import net.caesar.client.module.impl.donutmacros.PanicPayModule;
import net.caesar.client.module.impl.donutmacros.TpMacroModule;
import net.caesar.client.module.impl.misc.automation.AirStuckModule;
import net.caesar.client.module.impl.misc.automation.AntiTrapModule;
import net.caesar.client.module.impl.misc.automation.AutoClickerModule;
import net.caesar.client.module.impl.misc.automation.AutoEatModule;
import net.caesar.client.module.impl.misc.automation.AutoReconnectModule;
import net.caesar.client.module.impl.misc.automation.AutoRelogModule;
import net.caesar.client.module.impl.misc.automation.AutoReplenishModule;
import net.caesar.client.module.impl.misc.automation.ChatMacroModule;
import net.caesar.client.module.impl.misc.automation.FastUseModule;
import net.caesar.client.module.impl.misc.automation.LegitAutoToolModule;
import net.caesar.client.module.impl.misc.automation.SlowSwingModule;
import net.caesar.client.module.impl.misc.automation.SpamModule;
import net.caesar.client.module.impl.misc.automation.SpeedMineModule;
import net.caesar.client.module.impl.misc.automation.TridentUtilModule;
import net.caesar.client.module.impl.misc.client.BlockNotifierModule;
import net.caesar.client.module.impl.misc.client.CoordSnapperModule;
import net.caesar.client.module.impl.misc.client.DiscordPresenceModule;
import net.caesar.client.module.impl.misc.client.FreecamModule;
import net.caesar.client.module.impl.misc.client.NameProtectModule;
import net.caesar.client.module.impl.misc.client.NoInvLeakModule;
import net.caesar.client.module.impl.misc.client.PlayerDetectionModule;
import net.caesar.client.module.impl.misc.client.RenderDistanceToggleModule;
import net.caesar.client.module.impl.misc.client.SkinChangeModule;
import net.caesar.client.module.impl.misc.client.WeatherNotifierModule;
import net.caesar.client.module.impl.misc.donut.AmethystBypassModule;
import net.caesar.client.module.impl.misc.donut.AntiVanishModule;
import net.caesar.client.module.impl.misc.donut.DonutNoFallModule;
import net.caesar.client.module.impl.misc.donut.FakeStats;
import net.caesar.client.module.impl.misc.donut.HomeMetaModule;
import net.caesar.client.module.impl.misc.donut.NetheriteFinderModule;
import net.caesar.client.module.impl.misc.donut.PlayerBypass2Module;
import net.caesar.client.module.impl.misc.donut.PlayerBypassModule;
import net.caesar.client.module.impl.misc.donut.QuantumModule;
import net.caesar.client.module.impl.misc.donut.SpawnerProtectModule;
import net.caesar.client.module.impl.misc.donut.StaffListModule;
import net.caesar.client.module.impl.movement.AutoJumpModule;
import net.caesar.client.module.impl.movement.AutoWalkModule;
import net.caesar.client.module.impl.movement.BoatFlyModule;
import net.caesar.client.module.impl.movement.BoatNoclipModule;
import net.caesar.client.module.impl.movement.ClickTpModule;
import net.caesar.client.module.impl.movement.ElytraFlyModule;
import net.caesar.client.module.impl.movement.ElytraSwapModule;
import net.caesar.client.module.impl.movement.EntityControlModule;
import net.caesar.client.module.impl.movement.EntitySpeedModule;
import net.caesar.client.module.impl.movement.FlyModule;
import net.caesar.client.module.impl.movement.JesusModule;
import net.caesar.client.module.impl.movement.NoJumpDelayModule;
import net.caesar.client.module.impl.movement.SneakModule;
import net.caesar.client.module.impl.movement.SpeedModule;
import net.caesar.client.module.impl.movement.SpiderModule;
import net.caesar.client.module.impl.movement.SprintModule;
import net.caesar.client.module.impl.movement.TridentBoostModule;
import net.caesar.client.module.impl.render.character.CharacterModule;
import net.caesar.client.module.impl.render.cosmetic.LaurelCrownModule;
import net.caesar.client.module.impl.render.esp.BlockEntityDebugModule;
import net.caesar.client.module.impl.render.esp.BlockEspModule;
import net.caesar.client.module.impl.render.esp.ChunkScannerModule;
import net.caesar.client.module.impl.render.esp.EspModule;
import net.caesar.client.module.impl.render.esp.HoleEspModule;
import net.caesar.client.module.impl.render.esp.ItemEspModule;
import net.caesar.client.module.impl.render.esp.LightEspModule;
import net.caesar.client.module.impl.render.esp.NametagsModule;
import net.caesar.client.module.impl.render.esp.PrimeChunkFinderModule;
import net.caesar.client.module.impl.render.esp.ShaderEspModule;
import net.caesar.client.module.impl.render.esp.SpawnerNametagsModule;
import net.caesar.client.module.impl.render.esp.SpawnerNotifierModule;
import net.caesar.client.module.impl.render.esp.StorageEspModule;
import net.caesar.client.module.impl.render.esp.SusChunkFinderModule;
import net.caesar.client.module.impl.render.esp.TargetEspModule;
import net.caesar.client.module.impl.render.esp.TracersModule;
import net.caesar.client.module.impl.render.esp.XrayModule;
import net.caesar.client.module.impl.render.hand.CustomGlintModule;
import net.caesar.client.module.impl.render.hand.HandAuraModule;
import net.caesar.client.module.impl.render.hand.HandModelModule;
import net.caesar.client.module.impl.render.hand.HandsModule;
import net.caesar.client.module.impl.render.hand.SwingAnimationModule;
import net.caesar.client.module.impl.render.hand.WeaponInspectModule;
import net.caesar.client.module.impl.render.view.CustomCrosshairModule;
import net.caesar.client.module.impl.render.view.CustomFovModule;
import net.caesar.client.module.impl.render.view.FreelookModule;
import net.caesar.client.module.impl.render.view.ZoomModule;
import net.caesar.client.module.impl.render.world.AtmosphereModule;
import net.caesar.client.module.impl.render.world.BlockOverlayModule;
import net.caesar.client.module.impl.render.world.ColorGradingModule;
import net.caesar.client.module.impl.render.world.FloatingRelicsModule;
import net.caesar.client.module.impl.render.world.FullbrightModule;
import net.caesar.client.module.impl.render.world.HitParticlesModule;
import net.caesar.client.module.impl.render.world.JumpCirclesModule;
import net.caesar.client.module.impl.render.world.LowHealthWarningModule;
import net.caesar.client.module.impl.render.world.MotionBlurModule;
import net.caesar.client.module.impl.render.world.NoRenderModule;
import net.caesar.client.module.impl.render.world.PearlTrajectoryModule;
import net.caesar.client.module.impl.render.world.RelicParticlesModule;
import net.caesar.client.module.impl.render.world.TimeChangerModule;
import net.caesar.client.module.impl.render.world.TotemSpiritModule;
import net.caesar.client.module.impl.render.world.TrajectoriesModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class BuiltinModuleProvider
implements ModuleProvider {
    @Override
    public String id() {
        return "builtin";
    }

    @Override
    public List<ClientModule> createModules() {
        return List.of(new AimAssistModule(), new SingleAnchorMacroModule(), new AnchorAuraModule(), new CrystalMacroModule(), new CrystalAuraModule(), new AutoCityModule(), new TriggerbotModule(), new KillAuraModule(), new ShieldBreakerModule(), new MaceModule(), new HoverTotemModule(), new FastXpModule(), new AutoTotemModule(), new AutoInvTotemModule(), new WTapRecodeModule(), new CrystalOptimizerModule(), new FriendGuardModule(), new SpearLungeModule(), new JumpResetModule(), new KeyThrowModule(), new LegitAutoToolModule(), new AutoClickerModule(), new FastUseModule(), new AutoEatModule(), new AutoReplenishModule(), new AutoReconnectModule(), new AntiVanishModule(), new PlayerDetectionModule(), new AutoRelogModule(), new AntiTrapModule(), new AirStuckModule(), new SpawnerProtectModule(), new StaffListModule(), new PlayerBypassModule(), new PlayerBypass2Module(), new NetheriteFinderModule(), new RenderDistanceToggleModule(), new HomeMetaModule(), new TridentUtilModule(), new QuantumModule(), new DonutNoFallModule(), new SpeedMineModule(), new AmethystBypassModule(), new FreecamModule(), new SpamModule(), new CoordSnapperModule(), new ChatMacroModule(), new NameProtectModule(), new NoInvLeakModule(), new FakeStats(), new WeatherNotifierModule(), new BlockNotifierModule(), new FlyModule(), new AutoWalkModule(), new AutoJumpModule(), new ClickTpModule(), new BoatFlyModule(), new BoatNoclipModule(), new ElytraFlyModule(), new ElytraSwapModule(), new EntityControlModule(), new EntitySpeedModule(), new JesusModule(), new SneakModule(), new SpeedModule(), new SpiderModule(), new SprintModule(), new NoJumpDelayModule(), new TridentBoostModule(), new SlowSwingModule(), new SwingAnimationModule(), new WeaponInspectModule(), new HandModelModule(), new HandsModule(), new HandAuraModule(), new SkinChangeModule(), new SpawnerNotifierModule(), new SusChunkFinderModule(), new ChunkScannerModule(), new PrimeChunkFinderModule(), new BlockEntityDebugModule(), new LightEspModule(), new FullbrightModule(), new EspModule(), new ShaderEspModule(), new NametagsModule(), new SpawnerNametagsModule(), new BlockEspModule(), new BlockOverlayModule(), new StorageEspModule(), new FreelookModule(), new HoleEspModule(), new PearlTrajectoryModule(), new TrajectoriesModule(), new ItemEspModule(), new XrayModule(), new NoRenderModule(), new CustomFovModule(), new ZoomModule(), new CustomCrosshairModule(), new CustomGlintModule(), new HitParticlesModule(), new TargetEspModule(), new TotemSpiritModule(), new RelicParticlesModule(), new MotionBlurModule(), new AtmosphereModule(), new ColorGradingModule(), new JumpCirclesModule(), new LaurelCrownModule(), new CharacterModule(), new FloatingRelicsModule(), new TimeChangerModule(), new LowHealthWarningModule(), new HudModule(), new SpotifyHudModule(), new RegionMapModule(), new RadarModule(), new HotkeysModule(), new TracersModule(), new PerformanceModule(), new DiscordPresenceModule(), new AutoTpaHereModule(), new OrderAhSellerModule(), new AhSellModule(), new AutoSellModule(), new TpMacroModule(), new OrderDropperModule(), new PanicPayModule(), new AhSniperModule());
    }
}
