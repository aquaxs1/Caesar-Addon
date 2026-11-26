/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.client;

import imgui.ImDrawList;
import imgui.ImFont;
import java.util.Locale;
import net.caesar.client.esp.ChunkScanner;
import net.caesar.client.event.impl.Render3DEvent;
import net.caesar.client.gui.clickgui.CaesarWidgets;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.HudOverlayProvider;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.util.perf.MobilePerformance;
import net.caesar.client.util.perf.PerformanceBudget;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_310;

@Environment(value=EnvType.CLIENT)
public final class PerformanceModule
extends ClientModule
implements HudOverlayProvider {
    private static volatile boolean optimizing;
    private static volatile boolean mobileEffectsOptimizing;
    private final BooleanSetting optimize = this.addSetting("optimize-client", new BooleanSetting("Optimize Client", true));
    private final BooleanSetting mobileEffects = this.addSetting("mobile-effects", new BooleanSetting("Optimize Mobile Effects", true));
    private final BooleanSetting showStats = this.addSetting("show-stats", new BooleanSetting("Show Stats", true));
    private final BooleanSetting frustumCulling = this.addSetting("frustum-culling", new BooleanSetting("Frustum Culling", true));
    private final NumberSetting scanBudget = this.addSetting("scan-budget-ms", new NumberSetting("Scan Budget ms", 2.0f, 0.5f, 8.0f).step(0.5f));
    private long smoothedNanos;
    private long nextStatsUpdate;
    private String statsText = "";

    public PerformanceModule() {
        super("performance", "Performance", "Reduces background work and image memory while keeping effects and features. Disable to compare FPS.", ModuleCategory.CLIENT);
        this.optimize.onChange(this::updateOptimizationState);
        this.mobileEffects.onChange(this::updateOptimizationState);
        this.mobileEffects.visibleWhen(() -> MobilePerformance.isAndroid() && this.optimize.get());
    }

    public static boolean optimizationsEnabled() {
        return optimizing;
    }

    public static boolean mobileEffectsEnabled() {
        return mobileEffectsOptimizing;
    }

    @Override
    public boolean enabledByDefault() {
        return MobilePerformance.isAndroid();
    }

    @Override
    protected void onEnable() {
        this.updateOptimizationState();
        this.nextStatsUpdate = 0L;
    }

    @Override
    protected void onDisable() {
        optimizing = false;
        mobileEffectsOptimizing = false;
    }

    private void updateOptimizationState() {
        optimizing = this.isEnabled() && this.optimize.get();
        mobileEffectsOptimizing = optimizing && this.mobileEffects.get();
        this.nextStatsUpdate = 0L;
    }

    public static boolean frustumCulling() {
        PerformanceModule module = ModuleRegistry.get(PerformanceModule.class);
        return module == null || module.frustumCulling.get();
    }

    public static long scanBudgetNanos() {
        PerformanceModule module = ModuleRegistry.get(PerformanceModule.class);
        return module == null ? 2000000L : (long)(module.scanBudget.get() * 1000000.0f);
    }

    @Override
    public boolean isHudOverlayEnabled() {
        return this.isEnabled() && this.showStats.get();
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        this.smoothedNanos += (Render3DEvent.lastDurationNanos() - this.smoothedNanos) / 8L;
        long now = System.nanoTime();
        if (now >= this.nextStatsUpdate) {
            String scans = PerformanceModule.optimizationsEnabled() ? String.format(Locale.ROOT, "  \u00b7  scans %.2f ms", (double)PerformanceBudget.lastTickNanos() / 1000000.0) : "";
            Object[] objectArray = new Object[5];
            objectArray[0] = PerformanceModule.optimizationsEnabled() ? (MobilePerformance.active() ? "Mobile Optimized" : "Optimized") : "Standard";
            objectArray[1] = class_310.method_1551().method_47599();
            objectArray[2] = (double)this.smoothedNanos / 1000000.0;
            objectArray[3] = scans;
            objectArray[4] = ChunkScanner.pending();
            this.statsText = String.format(Locale.ROOT, "%s  \u00b7  %d FPS  \u00b7  3D CPU %.2f ms%s  \u00b7  queue %d", objectArray);
            this.nextStatsUpdate = now + 250000000L;
        }
        String text = this.statsText;
        ImFont font = ImGuiManager.getInstance().hudLabelFont();
        float x = screenW - CaesarWidgets.textWidth(font, text) - 8.0f;
        float y = screenH - CaesarWidgets.lineHeight(font) - 6.0f;
        CaesarWidgets.text(dl, font, x + 1.0f, y + 1.0f, -1610612736, text);
        CaesarWidgets.text(dl, font, x, y, -3618616, text);
    }
}
