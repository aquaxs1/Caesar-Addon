package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiStyleVar;
import imgui.type.ImString;
import java.util.List;
import java.util.Locale;

/**
 * The client's own controls (switch, slider, button, tab bar, drop-down list, card title) as liquid glass while the menu
 * style "Liquid Glass" is on, so that the tabs HUD, Theme, Settings, Config and Friends match the module window. Clicks
 * and results are those of the client's controls, only the drawing differs (LiquidWidgetsMixin, GuiStyleMixin).
 */
public final class LiquidWidgets {
    private static final int TEXT = 0xFFFFFFFF, MUTED = 0x99EBEBF5;
    private static final int[][] COLORS = {{ImGuiCol.FrameBg, 0x1CFFFFFF}, {ImGuiCol.FrameBgHovered, 0x2AFFFFFF}, {ImGuiCol.FrameBgActive, 0x34FFFFFF},
        {ImGuiCol.Border, 0x2EFFFFFF}, {ImGuiCol.ScrollbarBg, 0}, {ImGuiCol.ScrollbarGrab, 0x40FFFFFF}, {ImGuiCol.ScrollbarGrabHovered, 0x66FFFFFF},
        {ImGuiCol.ScrollbarGrabActive, 0x80FFFFFF}, {ImGuiCol.PopupBg, 0xF21C1816}, {ImGuiCol.Button, 0x1CFFFFFF}, {ImGuiCol.ButtonHovered, 0x34FFFFFF}};

    private static float from, to, knob, middle;

    private LiquidWidgets() {
    }

    public static boolean on() {
        return GuiStyleModule.liquid();
    }

    private static float alpha() {
        return ImGui.getStyle().getAlpha();
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** ImGui's own fields and scroll bars in light glass colours: the colour the client pushes for them, or ours. */
    public static int style(int name, int color) {
        if (on()) {
            for (int[] c : COLORS) {
                if (c[0] == name) {
                    return c[1];
                }
            }
        }
        return color;
    }

    /** The client's two greys for boxes (0x2A2E36, brighter under the mouse 0x343945, ABGR here) and everything between them as clear white. */
    public static int box(int color) {
        int b = color >> 16 & 0xFF, g = color >> 8 & 0xFF, r = color & 0xFF;
        if (b < 0x36 || b > 0x45 || g < 0x2E || g > 0x39 || r < 0x2A || r > 0x34 || !on()) {
            return color;
        }
        return Math.round((color >>> 24) * (0.11f + 0.1f * (b - 0x36) / 15)) << 24 | 0xFFFFFF;
    }

    /** Inter in the size of the client's font. */
    public static ImFont font(ImFont own) {
        return on() && own != null ? SoftUi.font(false, Math.round(own.getFontSize())) : own;
    }

    private static float em() {
        return ImGui.getFont().getFontSize() / SoftUi.LINE;
    }

    // ---- card ----

    /** Title of a card; x and cy are inside the window. */
    public static void title(String s, float x, float cy) {
        float em = em() * 1.62f;
        String t = s.isEmpty() ? s : s.charAt(0) + s.substring(1);
        SoftUi.text(ImGui.getWindowDrawList(), t, true, ImGui.getWindowPosX() + x, ImGui.getWindowPosY() + cy + em * 0.36f, em, SoftUi.fade(TEXT, alpha()));
    }

    /** Thin line under the title, faint at both ends. */
    public static void rule(ImDrawList dl, float x, float y, float w) {
        float in = 18 * em() / 13, y1 = (float) Math.floor(y), y2 = y1 + Math.max(1, Math.round(Glass.unit()));
        int on = SoftUi.abgr(SoftUi.fade(0x2EFFFFFF, alpha())), off = 0x00FFFFFF;
        dl.addRectFilledMultiColor(x + in, y1, x + w * 0.5f, y2, off, on, on, off);
        dl.addRectFilledMultiColor(x + w * 0.5f, y1, x + w - in, y2, on, off, off, on);
    }

    // ---- switch ----

    public static void toggle(ImDrawList dl, float x, float y, float w, float h, float t) {
        LiquidPanel.toggle(dl, x, y, w, h, t, 28 * t * (1 - t), SoftUi.accent(), alpha());
    }

    // ---- slider: the client's method runs, its boxes and circles are caught and drawn as gel at the end ----

    public static void track(float x1, float y1, float x2, float y2) {
        from = x1;
        to = x2;
        middle = (y1 + y2) / 2;
    }

    public static void knob(float x) {
        knob = x;
    }

    public static void slider() {
        float w = Math.max(1, to - from);
        SoftRows.slider(ImGui.getWindowDrawList(), "lw" + ImGui.getItemID(), from, middle, w, Math.max(0, Math.min(1, (knob - from) / w)), ImGui.isItemActive(), em() / 6.7f, alpha());
    }

    // ---- buttons ----

    public static boolean button(String id, String label, float w, float h, boolean lit) {
        float x = ImGui.getCursorScreenPosX(), y = ImGui.getCursorScreenPosY(), em = Math.min(em(), h * 0.5f);
        boolean hit = ImGui.invisibleButton(id, w, h), over = ImGui.isItemHovered();
        String key = "lw" + ImGui.getItemID();
        float hv = Spring.to(key + "h", over, 0.26f, 0.75f), on = Spring.to(key + "o", lit, 0.3f, 1), dip = Spring.to(key + "d", ImGui.isItemActive(), 0.2f, 0.6f);
        ImDrawList dl = ImGui.getWindowDrawList();
        int start = dl.getVtxCurrentIdx();
        SoftRows.liquidBox(dl, x, y, w, h, h / 2, Math.max(0, Math.min(1, hv)), on, alpha());
        String s = SoftUi.fit(label, on > 0.5f, em, w - h * 0.4f);
        SoftUi.text(dl, s, on > 0.5f, x + (w - SoftUi.width(s, on > 0.5f, em)) / 2, y + h / 2 + em * 0.36f, em, SoftUi.fade(TEXT, alpha()));
        SoftUi.zoom(dl, start, x + w / 2, y + h / 2, 1 + (0.02f * hv - 0.05f * dip) * Math.min(1, 90 / Math.max(1, w)));
        if (over) {
            SoftUi.hover(key);
        }
        if (hit) {
            SoftUi.click();
        }
        return hit;
    }

    /** Round button without a sign; the client draws that on top. */
    public static boolean round(String id, float size) {
        float x = ImGui.getCursorScreenPosX(), y = ImGui.getCursorScreenPosY();
        boolean hit = ImGui.invisibleButton(id, size, size);
        float hv = Spring.to("lw" + ImGui.getItemID(), ImGui.isItemHovered(), 0.26f, 0.75f);
        SoftRows.liquidBox(ImGui.getWindowDrawList(), x, y, size, size, size / 2, Math.max(0, Math.min(1, hv)), 0, alpha());
        if (hit) {
            SoftUi.click();
        }
        return hit;
    }

    /** Bar of tabs with one liquid pill; returns the clicked tab or -1. */
    public static int tabs(String id, String[] names, int at, float w, float h) {
        float cx = ImGui.getCursorPosX(), cy = ImGui.getCursorPosY(), x = ImGui.getCursorScreenPosX(), y = ImGui.getCursorScreenPosY();
        float pad = Math.max(2, h * 0.09f), each = (w - pad * 2) / Math.max(1, names.length), em = Math.min(em(), h * 0.46f), a = alpha();
        ImDrawList dl = ImGui.getWindowDrawList();
        String key = "lw" + ImGui.getID(id);
        Glass.tile(dl, x, y, w, h, h / 2).tint(0x18FFFFFF, 0x0FFFFFFF).edge(0x20FFFFFF).alpha(a).draw();
        Spring left = Spring.of(key + "l", at), right = Spring.of(key + "r", at + 1);
        float[] pill = LiquidPanel.stretch(left, right, at, at + 1); // in tabs, so that a new width does not move it
        float px = x + pad + Math.max(-0.02f, pill[0]) * each, pw = (Math.min(names.length + 0.02f, pill[1]) - Math.max(-0.02f, pill[0])) * each;
        float flat = Math.min(h * 0.1f, Math.max(0, pw - each) * 0.02f);
        Glass.gel(dl, px, y + pad + flat, pw, h - pad * 2 - flat * 2, (h - pad * 2) / 2 - flat, 0x42FFFFFF, 0x28FFFFFF).alpha(a).draw();
        int hit = -1;
        for (int i = 0; i < names.length; i++) {
            ImGui.setCursorPos(cx + pad + i * each, cy + pad);
            if (ImGui.invisibleButton(id + i, each, h - pad * 2)) {
                hit = i;
                if (i != at) {
                    SoftUi.select();
                }
            }
            float lit = Math.max(Spring.to(key + "o" + i, i == at, 0.3f, 1), Spring.to(key + "h" + i, ImGui.isItemHovered(), 0.25f, 1) * 0.7f);
            String s = SoftUi.fit(names[i], i == at, em, each - 6);
            SoftUi.text(dl, s, i == at, x + pad + i * each + (each - SoftUi.width(s, i == at, em)) / 2, y + h / 2 + em * 0.36f, em, SoftUi.fade(GuiStyles.lerp(0xA8FFFFFF, TEXT, lit), a));
        }
        return hit;
    }

    // ---- drop-down ----

    /** Box that opens a list; returns the clicked entry or -1. value is the chosen entry, shown the text in the box. */
    public static int list(String id, String value, String shown, List<String> options, float w, float h, ImString search) {
        String popup = id + "_popup";
        float x = ImGui.getCursorScreenPosX(), y = ImGui.getCursorScreenPosY(), em = Math.min(em(), h * 0.46f), z = em / 6.6f, a = alpha();
        if (ImGui.invisibleButton(id, w, h)) {
            ImGui.openPopup(popup);
            SoftUi.click();
            if (search != null) {
                search.set("");
            }
        }
        boolean open = ImGui.isPopupOpen(popup), over = ImGui.isItemHovered();
        String key = "lw" + ImGui.getItemID();
        float hv = Spring.to(key + "h", over || open, 0.26f, 0.8f), turn = Spring.to(key + "t", open, 0.34f, 0.66f), pad = Math.min(h * 0.5f, 7.5f * z);
        ImDrawList dl = ImGui.getWindowDrawList();
        SoftRows.liquidBox(dl, x, y, w, h, h / 2, Math.max(0, Math.min(1, hv)), 0, a);
        SoftUi.text(dl, SoftUi.fit(shown, false, em, w - pad * 2 - 10 * z), false, x + pad, y + h / 2 + em * 0.36f, em, SoftUi.fade(value.isEmpty() ? MUTED : TEXT, a));
        chevron(dl, x + w - pad - 2 * z, y + h / 2, 2.7f * z, turn, SoftUi.abgr(SoftUi.fade(0xC8FFFFFF, a)), 1.2f * z);
        return open ? entries(popup, value, options, x, y, w, h, z, search) : -1;
    }

    private static void chevron(ImDrawList dl, float x, float y, float r, float turn, int color, float line) {
        float d = r * 0.5f * (1 - 2 * turn);
        dl.addLine(x - r, y - d, x, y + d, color, line);
        dl.addLine(x, y + d, x + r, y - d, color, line);
    }

    private static int entries(String popup, String value, List<String> options, float x, float y, float w, float h, float z, ImString search) {
        String q = search == null ? "" : search.get().trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (String s : options) {
            count += s.toLowerCase(Locale.ROOT).contains(q) ? 1 : 0;
        }
        float sh = ImGui.getIO().getDisplaySizeY(), top = search == null ? 0 : 22 * z, full = Math.max(1, count) * 16 * z + 8 * z + top, ph = Math.min(full, 200 * z), pw = Math.max(w, 80 * z);
        boolean above = y + h + 3 * z + ph > sh - 4 * z && y > sh - y - h;
        ph = Math.min(ph, (above ? y : sh - y - h) - 8 * z);
        ImGui.setNextWindowPos(Math.min(x, ImGui.getIO().getDisplaySizeX() - pw - 4 * z), above ? y - ph - 3 * z : y + h + 3 * z);
        ImGui.setNextWindowSize(pw, ph);
        int hit = -1;
        if (SoftRows.liquidPopup(popup, z, full <= ph + 1)) {
            boolean enter = false;
            if (search != null) {
                if (ImGui.isWindowAppearing()) {
                    ImGui.setKeyboardFocusHere();
                }
                SoftUi.input("##search", search, "Search...", 4 * z, 4 * z, pw - 8 * z, 18 * z, z, 1, true);
                enter = ImGui.isItemDeactivated() && (ImGui.isKeyPressed(ImGuiKey.Enter, false) || ImGui.isKeyPressed(ImGuiKey.KeypadEnter, false));
                ImGui.setCursorPos(4 * z, 4 * z + top);
            }
            for (int i = 0; i < options.size(); i++) {
                String s = options.get(i);
                if (s.toLowerCase(Locale.ROOT).contains(q) && (SoftRows.entry(s, s.equals(value), z) || enter && hit < 0)) {
                    hit = i;
                }
            }
            if (count == 0) {
                SoftUi.text(ImGui.getWindowDrawList(), options.isEmpty() ? "Nothing to pick yet" : "No matches", false, ImGui.getCursorScreenPosX() + 6 * z, ImGui.getCursorScreenPosY() + 10.4f * z,
                    6.6f * z, MUTED);
                ImGui.dummy(1, 16 * z);
            }
            if (hit >= 0) {
                SoftUi.select();
                ImGui.closeCurrentPopup();
            }
            SoftRows.endPopup();
        }
        SoftRows.endPopupStyle();
        return hit;
    }
}
