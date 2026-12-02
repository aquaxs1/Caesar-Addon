package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_310;

/** A highlight that glides between hotbar slots when you switch items, instead of jumping. */
public final class SmoothHotbarModule extends ClientModule implements HudOverlayProvider {
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFF0CB78));
    private final NumberSetting speed = this.addSetting("speed", new NumberSetting("Speed", 0.3f, 0.05f, 1.0f).step(0.05f));
    private final NumberSetting opacity = this.addSetting("opacity", new NumberSetting("Fill Opacity", 0.25f, 0.0f, 0.8f).step(0.05f));

    private float pos = -1.0f;
    private long last;

    public SmoothHotbarModule() {
        super("smooth-hotbar", "Smooth Hotbar", "A highlight glides between hotbar slots when you switch items.", ModuleCategory.VISUALS);
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && mc.field_1724 != null && !mc.field_1690.field_1842 && !mc.field_1724.method_7325();
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        class_310 mc = class_310.method_1551();
        int slot = mc.field_1724.method_31548().method_67532();
        long now = System.nanoTime();
        float dt = this.last == 0 ? 0.016f : Math.min(0.1f, (now - this.last) / 1.0e9f);
        this.last = now;
        if (this.pos < 0) {
            this.pos = slot;
        }
        float k = 1.0f - (float) Math.pow(1.0f - this.speed.get(), dt * 60.0f);
        this.pos += (slot - this.pos) * k;
        if (Math.abs(slot - this.pos) < 0.001f) {
            this.pos = slot;
        }
        float s = screenW / mc.method_22683().method_4486();
        float left = screenW / 2.0f - 91.0f * s;
        float x = left + (this.pos * 20.0f + 1.0f) * s, y = screenH - 21.0f * s;
        float w = 20.0f * s;
        int rgb = this.color.rgb();
        dl.addRectFilled(x, y, x + w, y + w, abgr(rgb, this.opacity.get()), 2.0f * s);
        dl.addRect(x, y, x + w, y + w, abgr(rgb, 0.95f), 2.0f * s, 0, Math.max(1.0f, s));
    }

    private static int abgr(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(255 * alpha)));
        return a << 24 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16) & 0xFF;
    }
}
