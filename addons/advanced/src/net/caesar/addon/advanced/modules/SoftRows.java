package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import java.util.List;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.Setting;

/**
 * The settings of a module as soft rows (switches, thin sliders with a round knob, pills), after the settings pane of
 * SoberClient by Violet (GPL-3.0). Colours, text, lists and keys keep the client's own rows. Everything is placed
 * inside the current child window; z is the size of one unit in pixels.
 */
final class SoftRows {
    private static final int LABEL = 0xFFFFFFFF, MUTED = 0x99EBEBF5, SOFT = 0x1FFFFFFF, SOFT_HOVER = 0x34FFFFFF, EDGE = 0x24FFFFFF;

    private SoftRows() {
    }

    /** Draws all rows from local (x, y) with width w and returns the local y below them. */
    static float draw(Object renderer, ClientModule m, float x, float y, float w, float z, float a, boolean input) {
        GuiCalls g = new GuiCalls(renderer);
        ImGui.pushID("soft_" + m.id());
        boolean any = false;
        for (Setting s : m.settings()) {
            if (!s.isVisible() || m.isAction() && s == m.showInHud()) {
                continue;
            }
            any = true;
            ImGui.pushID(s.id());
            if (s instanceof BooleanSetting b) {
                y = bool(b, x, y, w, z, a, input);
            } else if (s instanceof NumberSetting n) {
                y = number(n, x, y, w, z, a, input);
            } else if (s instanceof ModeSetting mode) {
                y = mode(mode, x, y, w, z, a, input);
                ImGui.setCursorPos(x, y);
                SettingPreviews.after(renderer, m, s, x, w);
                y = Math.max(y, ImGui.getCursorPosY());
            } else if (s instanceof ActionSetting act) {
                y = action(act, x, y, w, z, a, input);
            } else {
                ImGui.setCursorPos(x, y);
                g.renderSetting(m, s, x, w);
                y = Math.max(y, ImGui.getCursorPosY());
            }
            ImGui.popID();
        }
        if (!any) {
            text("This module has no settings.", false, x, y + 13 * z, 6.6f * z, MUTED, a);
            y += 22 * z;
        }
        y = key(g, m, x, y, w, z, a, input);
        if (m.inConfigs()) {
            ImGui.setCursorPos(x, y);
            g.configActions(m, x, w);
            y = ImGui.getCursorPosY();
        }
        ImGui.popID();
        return y;
    }

    /** Key and Hold/Toggle. The client's own row does the listening; it is drawn too, but clipped away. */
    private static float key(GuiCalls g, ClientModule m, float x, float y, float w, float z, float a, boolean input) {
        float h = 22 * z;
        boolean listening = g.listening(m);
        if (listening) {
            ImGui.setCursorPos(x, y);
            ImGui.pushClipRect(0, 0, 1, 1, false);
            g.keybindRow(m, x, w);
            ImGui.popClipRect();
        }
        text("Key", false, x, y + 13.6f * z, 7.0f * z, LABEL, a);
        String label = listening ? "Press a key..." : m.keybind() == -1 ? "None" : g.keyName(m.keybind());
        float right = x + w;
        float pw = Math.max(40 * z, SoftUi.width(label, true, 6.6f * z) + 16 * z);
        if (pill("##softkey", label, right - pw, y + 2.5f * z, pw, z, a, listening, input)) {
            SoftUi.click();
            if (listening) {
                m.setKeybind(-1);
                g.listenForKey(null);
            } else {
                g.listenForKey(m);
            }
        }
        if (!m.isAction()) {
            String hold = m.isHoldMode() ? "Hold" : "Toggle";
            float hw = SoftUi.width("Toggle", true, 6.6f * z) + 16 * z;
            if (pill("##softhold", hold, right - pw - hw - 5 * z, y + 2.5f * z, hw, z, a, false, input)) {
                SoftUi.click();
                m.setHoldMode(!m.isHoldMode());
            }
        }
        return y + h;
    }

    private static boolean pill(String id, String label, float x, float y, float w, float z, float a, boolean lit, boolean input) {
        ImGui.setCursorPos(x, y);
        boolean hit = ImGui.invisibleButton(id, w, 17 * z) && input;
        float hv = SoftUi.anim("sp" + ImGui.getItemID(), ImGui.isItemHovered() && input, 14), on = SoftUi.anim("spo" + ImGui.getItemID(), lit, 14);
        ImDrawList dl = ImGui.getWindowDrawList();
        SoftUi.rect(dl, sx(x), sy(y), w, 17 * z, 6 * z, SoftUi.fade(GuiStyles.lerp(GuiStyles.lerp(SOFT, SOFT_HOVER, hv), SoftUi.accent(), on), a));
        SoftUi.outline(dl, sx(x), sy(y), w, 17 * z, 6 * z, SoftUi.fade(EDGE, a), 1);
        text(label, true, x + (w - SoftUi.width(label, true, 6.6f * z)) / 2, y + 10.9f * z, 6.6f * z, LABEL, a);
        return hit;
    }

    private static float sx(float x) {
        return ImGui.getWindowPosX() + x - ImGui.getScrollX();
    }

    private static float sy(float y) {
        return ImGui.getWindowPosY() + y - ImGui.getScrollY();
    }

    private static void text(String s, boolean bold, float x, float y, float em, int c, float a) {
        SoftUi.text(ImGui.getWindowDrawList(), s, bold, sx(x), sy(y), em, SoftUi.fade(c, a));
    }

    private static boolean row(float x, float y, float w, float h, float z, float a, boolean input) {
        ImGui.setCursorPos(x - 4 * z, y);
        boolean hit = ImGui.invisibleButton("##row", w + 8 * z, h) && input;
        boolean over = ImGui.isItemHovered() && input;
        float hv = SoftUi.anim("sr" + ImGui.getItemID(), over, 12);
        SoftUi.rect(ImGui.getWindowDrawList(), sx(x - 4 * z), sy(y) + z, w + 8 * z, h - 2 * z, 7 * z, SoftUi.fade(0x15FFFFFF, hv * a));
        if (over) {
            SoftUi.hover("sr" + ImGui.getItemID());
        }
        return hit;
    }

    private static float bool(BooleanSetting b, float x, float y, float w, float z, float a, boolean input) {
        float h = 22 * z;
        if (row(x, y, w, h, z, a, input)) {
            b.set(!b.get());
            SoftUi.toggled(b.get());
        }
        text(SoftUi.fit(b.name(), false, 7.0f * z, w - 34 * z), false, x, y + 13.6f * z, 7.0f * z, LABEL, a);
        float on = SoftUi.anim("sb" + ImGui.getID("on"), b.get(), 15);
        SoftUi.toggle(ImGui.getWindowDrawList(), sx(x + w) - 24 * z, sy(y) + 4 * z, 24 * z, 14 * z, on, SoftUi.accent(), a);
        return y + h;
    }

    private static float number(NumberSetting n, float x, float y, float w, float z, float a, boolean input) {
        float h = 30 * z;
        row(x, y, w, h, z, a, input);
        float range = Math.max(1e-6f, n.max() - n.min());
        if (ImGui.isItemActive() && input) {
            float t = Math.max(0, Math.min(1, (ImGui.getMousePosX() - sx(x)) / w));
            float v = n.snap(n.min() + range * t);
            if (v != n.get()) {
                n.set(v);
                SoftUi.sound("glass_type", 0.9f + 0.3f * t, 0.16f);
            }
        }
        String shown = n.formatted();
        float vw = SoftUi.width(shown, true, 6.6f * z);
        text(SoftUi.fit(n.name(), false, 7.0f * z, w - vw - 10 * z), false, x, y + 11.6f * z, 7.0f * z, LABEL, a);
        text(shown, true, x + w - vw, y + 11.6f * z, 6.6f * z, GuiStyles.lerp(SoftUi.accent(), 0xFFFFFFFF, 0.45f), a);
        float t = SoftUi.value("sn" + ImGui.getID("v"), (n.get() - n.min()) / range, 20);
        ImDrawList dl = ImGui.getWindowDrawList();
        float bx = sx(x), by = sy(y) + 19 * z;
        SoftUi.rect(dl, bx, by, w, 3 * z, 1.5f * z, SoftUi.fade(0x33FFFFFF, a));
        SoftUi.rect(dl, bx, by, Math.max(3 * z, w * t), 3 * z, 1.5f * z, SoftUi.fade(SoftUi.accent(), a));
        SoftUi.dot(dl, bx + w * t, by + 1.5f * z, 9 * z, SoftUi.fade(SoftUi.accent(), 0.35f * a));
        SoftUi.rect(dl, bx + w * t - 4 * z, by - 2.5f * z, 8 * z, 8 * z, 4 * z, SoftUi.fade(0xFFFFFFFF, a));
        return y + h;
    }

    private static float mode(ModeSetting m, float x, float y, float w, float z, float a, boolean input) {
        float h = 22 * z;
        boolean clicked = row(x, y, w, h, z, a, input), over = ImGui.isItemHovered() && input;
        if (clicked) {
            SoftUi.click();
            if (m.modes().size() <= 3) {
                m.next();
            } else {
                ImGui.openPopup("##modes");
            }
        }
        if (over && ImGui.isItemClicked(1)) {
            List<String> l = m.modes();
            m.set(l.get(Math.floorMod(l.indexOf(m.get()) - 1, l.size())));
            SoftUi.click();
        }
        float pw = Math.min(w * 0.55f, SoftUi.width(m.get(), true, 6.6f * z) + 22 * z);
        text(SoftUi.fit(m.name(), false, 7.0f * z, w - pw - 8 * z), false, x, y + 13.6f * z, 7.0f * z, LABEL, a);
        ImDrawList dl = ImGui.getWindowDrawList();
        float hv = SoftUi.anim("sm" + ImGui.getID("p"), over, 14), px = sx(x + w) - pw, py = sy(y) + 2.5f * z;
        SoftUi.rect(dl, px, py, pw, 17 * z, 6 * z, SoftUi.fade(GuiStyles.lerp(SOFT, SOFT_HOVER, hv), a));
        SoftUi.outline(dl, px, py, pw, 17 * z, 6 * z, SoftUi.fade(EDGE, a), 1);
        text(SoftUi.fit(m.get(), true, 6.6f * z, pw - 18 * z), true, x + w - pw + 6 * z, y + 13.4f * z, 6.6f * z, LABEL, a);
        float cx = px + pw - 8 * z, cy = py + 8.5f * z;
        int c = SoftUi.abgr(SoftUi.fade(MUTED, a));
        dl.addLine(cx - 2.6f * z, cy - 1.3f * z, cx, cy + 1.3f * z, c, 1.2f * z);
        dl.addLine(cx, cy + 1.3f * z, cx + 2.6f * z, cy - 1.3f * z, c, 1.2f * z);
        popup(m, px, py + 19 * z, Math.max(pw, 96 * z), z);
        return y + h;
    }

    private static void popup(ModeSetting m, float x, float y, float w, float z) {
        if (!ImGui.isPopupOpen("##modes")) {
            return;
        }
        float ih = 16 * z, full = m.modes().size() * ih + 8 * z, h = Math.min(full, 150 * z), sh = ImGui.getIO().getDisplaySizeY();
        ImGui.setNextWindowPos(Math.min(x, ImGui.getIO().getDisplaySizeX() - w - 4 * z), y + h > sh - 4 * z ? Math.max(4 * z, y - h - 21 * z) : y);
        ImGui.setNextWindowSize(w, h);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 4 * z, 4 * z);
        ImGui.pushStyleVar(ImGuiStyleVar.PopupRounding, 8 * z);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 0, 0);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarSize, 3 * z);
        ImGui.pushStyleColor(ImGuiCol.PopupBg, 0xF21C1816);
        ImGui.pushStyleColor(ImGuiCol.Border, 0x30FFFFFF);
        if (ImGui.beginPopup("##modes")) {
            ImDrawList dl = ImGui.getWindowDrawList();
            for (String s : m.modes()) {
                float ix = ImGui.getCursorScreenPosX(), iy = ImGui.getCursorScreenPosY(), iw = ImGui.getContentRegionAvailX();
                if (ImGui.invisibleButton("##" + s, Math.max(1, iw), ih)) {
                    m.set(s);
                    SoftUi.select();
                    ImGui.closeCurrentPopup();
                }
                boolean sel = m.is(s);
                SoftUi.rect(dl, ix, iy, iw, ih - z, 5 * z, sel ? SoftUi.fade(SoftUi.accent(), 0.8f) : ImGui.isItemHovered() ? 0x24FFFFFF : 0);
                SoftUi.text(dl, SoftUi.fit(s, sel, 6.6f * z, iw - 10 * z), sel, ix + 6 * z, iy + 10.4f * z, 6.6f * z, 0xFFFFFFFF);
            }
            ImGui.endPopup();
        }
        ImGui.popStyleColor(2);
        ImGui.popStyleVar(4);
    }

    private static float action(ActionSetting s, float x, float y, float w, float z, float a, boolean input) {
        float h = 22 * z;
        ImGui.setCursorPos(x, y + 2 * z);
        if (ImGui.invisibleButton("##act", w, 18 * z) && input) {
            SoftUi.click();
            s.run();
        }
        float hv = SoftUi.anim("sa" + ImGui.getID("b"), ImGui.isItemHovered() && input, 12), tw = SoftUi.width(s.name(), true, 6.8f * z);
        ImDrawList dl = ImGui.getWindowDrawList();
        SoftUi.rect(dl, sx(x), sy(y) + 2 * z, w, 18 * z, 9 * z, SoftUi.fade(GuiStyles.lerp(SOFT, SoftUi.accent(), hv * 0.7f), a));
        SoftUi.rim(dl, sx(x), sy(y) + 2 * z, w, 18 * z, 9 * z, a, 1);
        text(s.name(), true, x + (w - tw) / 2, y + 13.4f * z, 6.8f * z, LABEL, a);
        return y + h + 2 * z;
    }
}
