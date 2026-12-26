package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import java.lang.reflect.Method;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.Setting;

/**
 * Soft look for the client's item, enchantment and block lists and their selection windows, used by the styles Smooth
 * Sober, Transparent Clarity, Spin Wheel and Liquid Glass: Inter font, clear boxes and soft buttons, and windows of
 * glass in the glass menu (called by SoftEditorMixin).
 */
public final class SoftSkin {
    private static final int BOX = 0x362E2A; // the client's grey for boxes and buttons, ABGR without alpha
    private static Method scale;
    private static Method measure;
    private static boolean noScale;

    private SoftSkin() {
    }

    public static boolean on() {
        return GuiStyleModule.soft();
    }

    public static ImFont font(ImFont own, boolean small) {
        if (!on()) {
            return own;
        }
        float local = localScale(-1); // the client multiplies its text size with this
        return SoftUi.uiFont(false, (small ? 5.8f : 6.9f) / (local > 0 ? local : 1));
    }

    /** Grey boxes of the client become clear. */
    public static int fill(int color) {
        return on() && (color & 0xFFFFFF) == BOX ? Math.round((color >>> 24) * 0.2f) << 24 | 0xFFFFFF : color;
    }

    /** Selection windows are panes in the glass menu. True when the box was such a window and is drawn. */
    public static boolean window(ImDrawList dl, float x1, float y1, float x2, float y2, int color, float rounding) {
        float z = SoftUi.unit, w = x2 - x1, h = y2 - y1;
        if (!GuiStyleModule.liquid() || (color & 0xFFFFFF) == BOX || Math.min(w, h) < 160 * z) {
            return false;
        }
        float a = ImGui.getStyle().getAlpha();
        if ((color >>> 24) / 255.0f > 0.5f * a) { // fainter ones are the steps of the client's own shadow
            Glass.pane(dl, x1, y1, w, h, rounding).tint(LiquidPanel.smoke(0xA6161820), LiquidPanel.smoke(0xB80C0D13))
                .lens(12 * z, 26 * z * GuiStyleModule.bend()).shadow(22 * z, 0.5f, 7 * z).alpha(a).draw();
        }
        return true;
    }

    /** Clear text field with rounder corners; popInput() has to follow. */
    public static void pushInput() {
        ImGui.pushStyleColor(ImGuiCol.FrameBg, 0x1FFFFFFF);
        ImGui.pushStyleColor(ImGuiCol.Border, 0x24FFFFFF);
        ImGui.pushStyleVar(ImGuiStyleVar.FrameRounding, 6 * SoftUi.unit);
        ImGui.pushStyleVar(ImGuiStyleVar.FrameBorderSize, 1);
    }

    public static void popInput() {
        ImGui.popStyleVar(2);
        ImGui.popStyleColor(2);
    }

    /** A soft button at the cursor. */
    public static boolean button(String id, String label, float w, float h, boolean lit) {
        float x = ImGui.getCursorScreenPosX(), y = ImGui.getCursorScreenPosY(), a = ImGui.getStyle().getAlpha(), z = h / 17.0f;
        boolean hit = ImGui.invisibleButton(id, w, h), over = ImGui.isItemHovered();
        ImDrawList dl = ImGui.getWindowDrawList();
        int base = GuiStyles.lerp(0x1FFFFFFF, 0x34FFFFFF, SoftUi.anim("skin" + ImGui.getItemID(), over, 14));
        SoftUi.rect(dl, x, y, w, h, h * 0.36f, SoftUi.fade(lit ? SoftUi.accent() : base, a));
        SoftUi.outline(dl, x, y, w, h, h * 0.36f, SoftUi.fade(0x24FFFFFF, a), 1);
        float em = Math.min(6.6f * SoftUi.unit, h * 0.42f);
        SoftUi.text(dl, label, true, x + (w - SoftUi.width(label, true, em)) / 2, y + h / 2 + em * 0.36f, em, SoftUi.fade(0xFFFFFFFF, a));
        if (hit) {
            SoftUi.click();
        }
        return hit;
    }

    /** Title of a selection window; x and cy are inside the window. */
    public static void title(String text, float x, float cy) {
        float em = 9.0f * SoftUi.unit;
        SoftUi.text(ImGui.getWindowDrawList(), text, true, ImGui.getWindowPosX() + x, ImGui.getWindowPosY() + cy + em * 0.36f, em, SoftUi.fade(0xFFFFFFFF, ImGui.getStyle().getAlpha()));
    }

    /** One of the client's list settings at local (x, y), sized like the soft rows; returns the y below it. */
    static float row(GuiCalls g, ClientModule m, Setting s, float x, float y, float w, float z, float a) {
        float before = localScale(-1);
        if (before > 0) {
            float unit = pixels(46);
            if (unit > 0) {
                localScale(before * 24 * z / unit);
            }
        }
        ImGui.pushFont(SoftUi.uiFont(false, 6.9f));
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.Alpha, Math.max(0.01f, a * ImGui.getStyle().getAlpha()));
        try {
            ImGui.setCursorPos(x, y);
            g.renderSetting(m, s, x, w);
            return Math.max(y, ImGui.getCursorPosY());
        } finally {
            ImGui.popStyleVar();
            ImGui.popFont();
            if (before > 0) {
                localScale(before);
            }
        }
    }

    private static boolean dressed;

    /** Dresses the client's plain colour windows; undress() has to follow in the same frame. */
    public static void dress() {
        dressed = on();
        if (!dressed) {
            return;
        }
        ImGui.pushFont(SoftUi.font(false, 14));
        int accent = SoftUi.abgr(SoftUi.accent());
        int[][] colors = {{ImGuiCol.WindowBg, 0xF21C1816}, {ImGuiCol.TitleBg, 0xF21C1816}, {ImGuiCol.TitleBgActive, 0xF21C1816}, {ImGuiCol.Border, 0x30FFFFFF},
            {ImGuiCol.FrameBg, 0x1FFFFFFF}, {ImGuiCol.FrameBgHovered, 0x34FFFFFF}, {ImGuiCol.FrameBgActive, 0x40FFFFFF}, {ImGuiCol.Button, 0x1FFFFFFF},
            {ImGuiCol.ButtonHovered, 0x34FFFFFF}, {ImGuiCol.ButtonActive, accent}, {ImGuiCol.Separator, 0x18FFFFFF}, {ImGuiCol.CheckMark, accent}};
        for (int[] c : colors) {
            ImGui.pushStyleColor(c[0], c[1]);
        }
        ImGui.pushStyleVar(ImGuiStyleVar.WindowRounding, 14);
        ImGui.pushStyleVar(ImGuiStyleVar.FrameRounding, 7);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 14, 12);
    }

    public static void undress() {
        if (dressed) {
            dressed = false;
            ImGui.popStyleVar(3);
            ImGui.popStyleColor(12);
            ImGui.popFont();
        }
    }

    private static Class<?> widgets() throws ClassNotFoundException {
        try {
            return Class.forName("net.anubis.client.gui.CaesarWidgets");
        } catch (ClassNotFoundException e) {
            return Class.forName("net.anubis.client.gui.AnubisWidgets");
        }
    }

    private static float pixels(float units) {
        try {
            if (measure == null) {
                measure = widgets().getMethod("s", float.class);
            }
            return (Float) measure.invoke(null, units);
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }

    /** Sets the client's widget scale, or reads it with a negative value; -1 where the client has none. */
    private static float localScale(float to) {
        if (noScale) {
            return -1;
        }
        try {
            if (to < 0) {
                return (Float) widgets().getMethod("localScale").invoke(null);
            }
            if (scale == null) {
                scale = widgets().getMethod("setLocalScale", float.class);
            }
            scale.invoke(null, to);
            return to;
        } catch (ReflectiveOperationException e) {
            noScale = true;
            return -1;
        }
    }
}
