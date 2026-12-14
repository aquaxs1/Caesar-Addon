package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import net.anubis.client.gui.GuiPalette;

/** The Performance Mode switch on the title screen: a small pill in the top-left corner. */
public final class PerformanceTitleButton {
    private static float knob = -1.0f;

    private PerformanceTitleButton() {
    }

    public static void render() {
        PerformanceModeModule m = PerformanceModeModule.instance();
        if (m == null || !PerformanceModeModule.showTitleButton()) {
            return;
        }
        float u = Math.max(0.75f, ImGui.getIO().getDisplaySizeY() / 720.0f);
        String label = "Performance Mode";
        float fs = ImGui.getFontSize();
        float sw = 34 * u, sh = 18 * u, pad = 12 * u;
        float w = pad + ImGui.calcTextSizeX(label) + 10 * u + sw + pad, h = Math.max(fs, sh) + 14 * u;
        float x = 16 * u, y = 16 * u;
        float mx = ImGui.getIO().getMousePosX(), my = ImGui.getIO().getMousePosY();
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        if (hover && ImGui.isMouseClicked(0)) {
            m.toggle();
        }
        boolean on = m.isEnabled();
        float target = on ? 1.0f : 0.0f;
        if (knob < 0) {
            knob = target;
        }
        knob += (target - knob) * Math.min(1.0f, ImGui.getIO().getDeltaTime() * 14.0f);
        ImDrawList dl = ImGui.getForegroundDrawList();
        dl.addRectFilled(x, y, x + w, y + h, hover ? 0xE0241C1C : 0xC8140F10, h / 2);
        dl.addRect(x, y, x + w, y + h, hover ? 0x60FFFFFF : 0x30FFFFFF, h / 2);
        dl.addText(x + pad, y + (h - fs) / 2, 0xFFF2F0F0, label);
        float tx = x + w - pad - sw, ty = y + (h - sh) / 2;
        int track = GuiStyles.lerp(0xFF4A4244, GuiPalette.accent() | 0xFF000000, knob);
        dl.addRectFilled(tx, ty, tx + sw, ty + sh, track, sh / 2);
        dl.addCircleFilled(tx + sh / 2 + (sw - sh) * knob, ty + sh / 2, sh / 2 - 3 * u, 0xFFFFFFFF, 20);
        if (hover) {
            ImGui.setTooltip(on ? "On: lower FPS in the background and in menus, client optimizations, memory clean-up.\nSettings: Caesar Client > Performance Mode" : "Off: click to turn on Performance Mode.");
        }
    }
}
