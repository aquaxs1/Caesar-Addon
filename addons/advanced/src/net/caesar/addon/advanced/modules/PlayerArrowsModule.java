package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1657;
import net.minecraft.class_310;
import net.minecraft.class_4184;

/**
 * Arrows on a ring around the crosshair pointing at nearby players, so you know where someone is without turning.
 * Red is close, yellow medium, green far.
 */
public final class PlayerArrowsModule extends ClientModule implements HudOverlayProvider {
    private final NumberSetting range = this.addSetting("range", new NumberSetting("Range", 96.0f, 16.0f, 256.0f).step(8.0f));
    private final NumberSetting radius = this.addSetting("radius", new NumberSetting("Ring Radius", 55.0f, 25.0f, 200.0f).step(5.0f));
    private final NumberSetting size = this.addSetting("size", new NumberSetting("Arrow Size", 1.0f, 0.5f, 2.5f).step(0.1f));
    private final BooleanSetting hideInView = this.addSetting("hide-in-view", new BooleanSetting("Hide When In View", true));
    private final NumberSetting viewAngle = this.addSetting("view-angle", new NumberSetting("In View Angle", 35.0f, 10.0f, 80.0f).step(5.0f));
    private final BooleanSetting names = this.addSetting("names", new BooleanSetting("Names", true));

    public PlayerArrowsModule() {
        super("player-arrows", "Player Arrows", "Arrows around the crosshair point at nearby players (red close, green far).", ModuleCategory.VISUALS);
        this.viewAngle.visibleWhen(this.hideInView::get);
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && mc.field_1687 != null && mc.field_1724 != null && mc.field_1755 == null && !mc.field_1690.field_1842;
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        class_310 mc = class_310.method_1551();
        class_4184 camera = mc.field_1773.method_19418();
        if (camera == null) {
            return;
        }
        float yaw = camera.method_19330();
        float unit = screenH / 540.0f;
        float r = this.radius.get() * unit;
        float s = 5.5f * unit * this.size.get();
        float cx = screenW / 2.0f, cy = screenH / 2.0f;
        double max = this.range.get();
        double px = mc.field_1724.method_23317(), pz = mc.field_1724.method_23321();
        for (class_1657 p : mc.field_1687.method_18456()) {
            if (p == mc.field_1724 || p.method_7325()) {
                continue;
            }
            double dx = p.method_23317() - px, dz = p.method_23321() - pz;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > max || dist < 1.0) {
                continue;
            }
            float target = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float delta = wrap(target - yaw);
            if (this.hideInView.get() && Math.abs(delta) < this.viewAngle.get()) {
                continue;
            }
            double th = Math.toRadians(delta);
            float sin = (float) Math.sin(th), cos = (float) Math.cos(th);
            float tipX = cx + sin * (r + s * 1.6f), tipY = cy - cos * (r + s * 1.6f);
            float baseX = cx + sin * r, baseY = cy - cos * r;
            float perpX = cos * s, perpY = sin * s;
            int rgb = dist < 16 ? 0xE05050 : dist < 48 ? 0xF0CB78 : 0x55D27A;
            float alpha = (float) Math.max(0.35, 1.0 - dist / max * 0.6);
            int abgr = abgr(rgb, alpha);
            dl.addTriangleFilled(tipX + 1, tipY + 1, baseX + perpX + 1, baseY + perpY + 1, baseX - perpX + 1, baseY - perpY + 1, Math.round(alpha * 120) << 24);
            dl.addTriangleFilled(tipX, tipY, baseX + perpX, baseY + perpY, baseX - perpX, baseY - perpY, abgr);
            if (this.names.get()) {
                String label = p.method_5477().getString() + " " + Math.round(dist) + "m";
                float tw = ImGui.calcTextSizeX(label);
                float lx = cx + sin * (r + s * 3.2f) - tw / 2.0f, ly = cy - cos * (r + s * 3.2f) - ImGui.getFontSize() / 2.0f;
                dl.addText(lx + 1, ly + 1, Math.round(alpha * 160) << 24, label);
                dl.addText(lx, ly, abgr(0xF4F0E9, alpha), label);
            }
        }
    }

    private static int abgr(int rgb, float alpha) {
        int a = Math.round(255 * alpha);
        return a << 24 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16) & 0xFF;
    }

    private static float wrap(float deg) {
        deg %= 360.0f;
        if (deg >= 180.0f) deg -= 360.0f;
        if (deg < -180.0f) deg += 360.0f;
        return deg;
    }
}
