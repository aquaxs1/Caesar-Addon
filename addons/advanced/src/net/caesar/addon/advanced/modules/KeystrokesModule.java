package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import java.util.ArrayDeque;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_315;

/** W A S D, jump and mouse buttons on screen, lit while held, with clicks per second. */
public final class KeystrokesModule extends ClientModule implements HudOverlayProvider {
    private final NumberSetting x = this.addSetting("x", new NumberSetting("X", 0.02f, 0.0f, 1.0f).step(0.005f));
    private final NumberSetting y = this.addSetting("y", new NumberSetting("Y", 0.62f, 0.0f, 1.0f).step(0.005f));
    private final NumberSetting scale = this.addSetting("scale", new NumberSetting("Scale", 1.0f, 0.5f, 2.5f).step(0.05f));
    private final ColorSetting accent = this.addSetting("accent", new ColorSetting("Pressed Color", 0xFFF0CB78));
    private final BooleanSetting mouse = this.addSetting("mouse", new BooleanSetting("Mouse Buttons", true));
    private final BooleanSetting cps = this.addSetting("cps", new BooleanSetting("CPS", true));
    private final BooleanSetting space = this.addSetting("space", new BooleanSetting("Space Bar", true));

    private final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private boolean wasLeft, wasRight;
    private final float[] glow = new float[8];

    public KeystrokesModule() {
        super("keystrokes", "Keystrokes", "Shows W A S D, jump and mouse buttons while you press them, with CPS.", ModuleCategory.VISUALS);
        this.cps.visibleWhen(this.mouse::get);
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && mc.field_1724 != null && !mc.field_1690.field_1842;
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        class_315 o = class_310.method_1551().field_1690;
        long now = System.currentTimeMillis();
        boolean l = o.field_1886.method_1434(), r = o.field_1904.method_1434();
        if (l && !this.wasLeft) this.left.addLast(now);
        if (r && !this.wasRight) this.right.addLast(now);
        this.wasLeft = l;
        this.wasRight = r;
        while (!this.left.isEmpty() && now - this.left.peekFirst() > 1000L) this.left.pollFirst();
        while (!this.right.isEmpty() && now - this.right.peekFirst() > 1000L) this.right.pollFirst();

        float u = screenH / 540.0f * this.scale.get();
        float k = 22.0f * u, gap = 2.0f * u;
        float ox = this.x.get() * (screenW - 3 * k - 2 * gap), oy = this.y.get() * screenH;
        key(dl, 0, ox + k + gap, oy, k, k, "W", o.field_1894);
        key(dl, 1, ox, oy + k + gap, k, k, "A", o.field_1913);
        key(dl, 2, ox + k + gap, oy + k + gap, k, k, "S", o.field_1881);
        key(dl, 3, ox + 2 * (k + gap), oy + k + gap, k, k, "D", o.field_1849);
        float row = oy + 2 * (k + gap);
        float wide = 3 * k + 2 * gap;
        if (this.mouse.get()) {
            float half = (wide - gap) / 2;
            String lt = this.cps.get() ? "LMB " + this.left.size() : "LMB", rt = this.cps.get() ? "RMB " + this.right.size() : "RMB";
            key(dl, 4, ox, row, half, k, lt, o.field_1886);
            key(dl, 5, ox + half + gap, row, half, k, rt, o.field_1904);
            row += k + gap;
        }
        if (this.space.get()) {
            key(dl, 6, ox, row, wide, k * 0.6f, "SPACE", o.field_1903);
        }
    }

    private void key(ImDrawList dl, int i, float x, float y, float w, float h, String label, class_304 bind) {
        boolean down = bind.method_1434();
        this.glow[i] += ((down ? 1.0f : 0.0f) - this.glow[i]) * 0.35f;
        float g = this.glow[i];
        int acc = this.accent.rgb();
        float rr = 4.0f * h / 22.0f;
        dl.addRectFilled(x, y, x + w, y + h, abgr(0x101014, 0.55f), rr);
        if (g > 0.02f) {
            dl.addRectFilled(x, y, x + w, y + h, abgr(acc, 0.75f * g), rr);
        }
        dl.addRect(x, y, x + w, y + h, abgr(g > 0.5f ? acc : 0xFFFFFF, 0.25f + 0.5f * g), rr);
        float tw = ImGui.calcTextSizeX(label);
        int text = g > 0.5f ? abgr(0x101014, 1.0f) : abgr(0xF4F0E9, 1.0f);
        dl.addText(x + (w - tw) / 2, y + (h - ImGui.getFontSize()) / 2, text, label);
    }

    private static int abgr(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(255 * alpha)));
        return a << 24 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16) & 0xFF;
    }
}
