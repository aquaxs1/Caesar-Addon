package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.PlayerAttackEntityEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_310;

/** A short X around the crosshair when a hit lands, red when the hit killed. */
public final class HitMarkerModule extends ClientModule implements HudOverlayProvider {
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFFFFFFF));
    private final ColorSetting killColor = this.addSetting("kill-color", new ColorSetting("Kill Color", 0xFFE05050));
    private final NumberSetting size = this.addSetting("size", new NumberSetting("Size", 1.0f, 0.5f, 3.0f).step(0.1f));
    private final NumberSetting duration = this.addSetting("duration", new NumberSetting("Duration (ms)", 350.0f, 100.0f, 1500.0f).step(50.0f));
    private final BooleanSetting onlyLiving = this.addSetting("only-living", new BooleanSetting("Only Living", true));

    private long hitAt;
    private long killAt;
    private class_1297 target;

    public HitMarkerModule() {
        super("hit-marker", "Hit Marker", "Shows an X at the crosshair when your hit lands, red on a kill.", ModuleCategory.VISUALS);
    }

    @EventHandler
    public void onAttack(PlayerAttackEntityEvent event) {
        if (event.target == null || this.onlyLiving.get() && !(event.target instanceof class_1309)) {
            return;
        }
        this.target = event.target;
        this.hitAt = System.currentTimeMillis();
    }

    @Override
    public boolean isHudOverlayEnabled() {
        if (!this.isEnabled() || class_310.method_1551().field_1755 != null) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (this.target instanceof class_1309 living && now - this.hitAt < 1000 && this.killAt < this.hitAt && (living.method_29504() || !living.method_5805())) {
            this.killAt = now;
        }
        return now - Math.max(this.hitAt, this.killAt) < this.duration.get();
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        long now = System.currentTimeMillis();
        boolean kill = this.killAt >= this.hitAt && now - this.killAt < this.duration.get();
        long since = now - (kill ? this.killAt : this.hitAt);
        float t = Math.min(1.0f, since / this.duration.get());
        float alpha = 1.0f - t * t;
        float unit = screenH / 540.0f * this.size.get();
        float gap = (kill ? 4.5f : 3.5f) * unit, len = (kill ? 7.5f : 5.5f) * unit, thick = Math.max(1.0f, 1.4f * unit);
        float cx = screenW / 2.0f, cy = screenH / 2.0f;
        int argb = kill ? this.killColor.argb() : this.color.argb();
        int a = Math.round(((argb >>> 24) & 0xFF) * alpha);
        int abgr = a << 24 | (argb & 0xFF) << 16 | (argb & 0xFF00) | (argb >> 16) & 0xFF;
        int shadow = Math.round(a * 0.55f) << 24;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                float x1 = cx + sx * gap, y1 = cy + sy * gap, x2 = cx + sx * (gap + len), y2 = cy + sy * (gap + len);
                dl.addLine(x1 + 1, y1 + 1, x2 + 1, y2 + 1, shadow, thick);
                dl.addLine(x1, y1, x2, y2, abgr, thick);
            }
        }
    }
}
