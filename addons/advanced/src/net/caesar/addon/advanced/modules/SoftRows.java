package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.ItemColorListSetting;
import net.anubis.client.module.setting.KeySetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.Setting;
import net.anubis.client.module.setting.StringListSetting;
import net.anubis.client.module.setting.StringSetting;

/**
 * The settings of a module as soft rows (switches, thin sliders with a round knob, pills), after the settings pane of
 * SoberClient by Violet (GPL-3.0). Lists of items, enchantments and blocks are the client's, drawn in the same look by
 * SoftSkin. Everything is placed inside the current child window; z is the size of one unit in pixels.
 * In the style Liquid Glass the same rows are made of glass tiles and gel (Glass).
 */
final class SoftRows {
    private static final int LABEL = 0xFFFFFFFF, MUTED = 0x99EBEBF5, SOFT = 0x1FFFFFFF, SOFT_HOVER = 0x34FFFFFF, EDGE = 0x24FFFFFF;

    private static boolean glass;
    private static float meltTop, meltBottom, melt;

    private SoftRows() {
    }

    /** Rows get fainter toward the ends of the list between these screen heights; 0 for a hard edge. */
    static void melt(float top, float bottom, float length) {
        meltTop = top;
        meltBottom = bottom;
        melt = length;
    }

    private static float melted(float a, float y, float z) {
        return melted(a, y, 22 * z, z);
    }

    /** Same for a list of height h: it stays until its last line is at the edge. */
    private static float melted(float a, float y, float h, float z) {
        if (melt <= 0) {
            return a;
        }
        float first = sy(y) + 11 * z, last = first + Math.max(0, h - 22 * z);
        float t = Math.max(0, Math.min(1, Math.min(last - meltTop, meltBottom - first) / melt + 0.25f));
        return a * t * t * (3 - 2 * t);
    }

    private static final Map<Integer, Float> LIST_HEIGHTS = new HashMap<>();

    /** Draws all rows from local (x, y) with width w and returns the local y below them. */
    static float draw(Object renderer, ClientModule m, float x, float y, float w, float z, float alpha, boolean input) {
        float a = alpha;
        GuiCalls g = new GuiCalls(renderer);
        SoftUi.unit = z;
        glass = GuiStyleModule.liquid();
        ImGui.pushID("soft_" + m.id());
        float top = y;
        y = rows(renderer, g, m, SettingOrder.own(m.settings()), x, y, w, z, a, input);
        List<Setting> footer = SettingOrder.footer(m);
        a = melt > 0 ? melted(alpha, y, z) : alpha;
        if (y == top && footer.isEmpty()) {
            text("This module has no settings.", false, x, y + 13 * z, 6.6f * z, MUTED, a);
            y += 22 * z;
        }
        y = key(g, m, x, y, w, z, a, input);
        if (m.inConfigs()) {
            y = config(g, m, x, y, w, z, melted(alpha, y, z), input);
        }
        y = rows(renderer, g, m, footer, x, y, w, z, alpha, input);
        ImGui.popID();
        return y;
    }

    private static float rows(Object renderer, GuiCalls g, ClientModule m, List<Setting> list, float x, float y, float w, float z, float alpha, boolean input) {
        for (Setting s : list) {
            if (!s.isVisible()) {
                continue;
            }
            ImGui.pushID(s.id());
            float top = y, a = melted(alpha, y, z);
            boolean own = true;
            if (s instanceof BooleanSetting b) {
                y = bool(b, x, y, w, z, a, input);
            } else if (s instanceof NumberSetting n) {
                y = number(n, x, y, w, z, a, input);
            } else if (s instanceof ModeSetting mode) {
                y = mode(mode, x, y, w, z, a, input);
                own = false; // a right click steps back here
                if (m instanceof CustomSkyModule sky && s == sky.skyType()) {
                    ImGui.pushID("atmosphere");
                    y = rows(renderer, g, CustomSkyModule.atmosphereModule(), sky.atmosphereSettings(), x, y, w, z, alpha, input);
                    ImGui.popID();
                } else {
                    ImGui.setCursorPos(x, y);
                    SettingPreviews.after(renderer, m, s, x, w);
                    y = Math.max(y, ImGui.getCursorPosY());
                }
            } else if (s instanceof ActionSetting act) {
                y = action(act, x, y, w, z, a, input);
                own = false;
            } else if (s instanceof ColorSetting c) {
                y = color(c, x, y, w, z, a, input);
            } else if (s instanceof KeySetting k) {
                y = keySetting(g, m, k, x, y, w, z, a, input);
            } else if (s instanceof StringSetting t && t.presets().isEmpty() && !t.isItemPicker() && t.enchantItem() == null) {
                text(SoftUi.fit(t.name(), false, 7.0f * z, w), false, x, y + 12 * z, 7.0f * z, LABEL, a);
                if (SoftUi.input("##str", t.getImString(), t.hint(), x, y + 17 * z, w, 18 * z, z, a, input)) {
                    t.notifyChanged();
                }
                y += 40 * z;
            } else if (s instanceof StringListSetting l && !l.isItemPicker()) {
                y = strings(l, x, y, w, z, alpha, input);
            } else if (s instanceof ItemColorListSetting l) {
                long on = l.entries().stream().filter(e -> e.enabled().get()).count();
                text(SoftUi.fit(l.name(), false, 7.0f * z, w - 70 * z), false, x, y + 13.6f * z, 7.0f * z, LABEL, a);
                String edit = "Edit (" + on + ")";
                float pw = SoftUi.width(edit, true, 6.6f * z) + 18 * z;
                if (pill("##edit", edit, x + w - pw, y + 2.5f * z, pw, z, a, false, input)) {
                    SoftUi.click();
                    g.editItemColors(l);
                }
                y += 22 * z;
            } else {
                // items, enchantments and blocks: the client's lists in the soft look (SoftEditorMixin)
                int id = ImGui.getID("##list");
                y = SoftSkin.row(g, m, s, x, y, w, z, melted(alpha, y, LIST_HEIGHTS.getOrDefault(id, 0.0f), z));
                LIST_HEIGHTS.put(id, y - top);
                own = false;
            }
            if (own) {
                reset(s, x, top, w, y - top, z, input);
            }
            ImGui.popID();
        }
        return y;
    }

    /** Right click on a row: back to the default value. */
    private static void reset(Setting s, float x, float y, float w, float h, float z, boolean input) {
        if (input && ImGui.isMouseClicked(1) && ImGui.isWindowHovered() && ImGui.isMouseHoveringRect(sx(x) - 4 * z, sy(y), sx(x + w) + 4 * z, sy(y + h)) && !s.isDefault()) {
            ImGui.openPopup("##reset");
        }
        if (!ImGui.isPopupOpen("##reset")) {
            return;
        }
        float pw = SoftUi.width("Reset to default", false, 6.6f * z) + 24 * z;
        ImGui.setNextWindowSize(pw, 24 * z);
        if (beginPopup("##reset", z)) {
            if (entry("Reset to default", false, z)) {
                s.resetToDefault();
                SoftUi.select();
                ImGui.closeCurrentPopup();
            }
            endPopup();
        }
        endPopupStyle();
    }

    private static final Spring POPUP = new Spring(0);
    private static int popupFrame = -10;

    /** Popup of glass for lists outside the soft rows (LiquidWidgets); endPopup() when true, endPopupStyle() always. */
    static boolean liquidPopup(String id, float z, boolean fits) {
        glass = true;
        return beginPopup(id, z, fits ? imgui.flag.ImGuiWindowFlags.NoScrollbar | imgui.flag.ImGuiWindowFlags.NoScrollWithMouse : 0);
    }

    private static boolean beginPopup(String id, float z) {
        return beginPopup(id, z, "##modes".equals(id) ? 0 : imgui.flag.ImGuiWindowFlags.NoScrollbar | imgui.flag.ImGuiWindowFlags.NoScrollWithMouse);
    }

    private static boolean beginPopup(String id, float z, int flags) {
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 4 * z, 4 * z);
        ImGui.pushStyleVar(ImGuiStyleVar.PopupRounding, (glass ? 11 : 8) * z);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 0, 0);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarSize, 3 * z);
        ImGui.pushStyleColor(ImGuiCol.PopupBg, glass ? 0 : 0xF21C1816);
        ImGui.pushStyleColor(ImGuiCol.Border, glass ? 0 : 0x30FFFFFF);
        boolean open = ImGui.beginPopup(id, flags);
        if (open && glass) {
            int frame = ImGui.getFrameCount();
            if (frame - popupFrame > 2 || frame < popupFrame) {
                POPUP.jump(0);
            }
            popupFrame = frame;
            POPUP.once(1, 0.3f, 0.72f);
            ImDrawList dl = ImGui.getWindowDrawList();
            dl.pushClipRectFullScreen();
            Glass.pane(dl, ImGui.getWindowPosX(), ImGui.getWindowPosY(), ImGui.getWindowWidth(), ImGui.getWindowHeight(), 11 * z).tint(LiquidPanel.smoke(0xB4161820), LiquidPanel.smoke(0xC20C0D13))
                .lens(9 * z, 18 * z * GuiStyleModule.bend()).shadow(13 * z, 0.5f, 4 * z).alpha(POPUP.at * 1.6f).draw();
            dl.popClipRect();
        }
        return open;
    }

    /** Ends a popup; glass ones grow out of their upper edge when they open. */
    static void endPopup() {
        if (glass) {
            SoftUi.zoom(ImGui.getWindowDrawList(), ImGui.getWindowPosX() + ImGui.getWindowWidth() / 2, ImGui.getWindowPosY(), 0.88f + 0.12f * POPUP.at);
        }
        ImGui.endPopup();
    }

    static void endPopupStyle() {
        ImGui.popStyleColor(2);
        ImGui.popStyleVar(4);
    }

    static boolean entry(String s, boolean sel, float z) {
        float ih = 16 * z, ix = ImGui.getCursorScreenPosX(), iy = ImGui.getCursorScreenPosY(), iw = ImGui.getContentRegionAvailX();
        boolean hit = ImGui.invisibleButton("##" + s, Math.max(1, iw), ih);
        ImDrawList dl = ImGui.getWindowDrawList();
        if (!glass) {
            SoftUi.rect(dl, ix, iy, iw, ih - z, 5 * z, sel ? SoftUi.fade(SoftUi.accent(), 0.8f) : ImGui.isItemHovered() ? 0x24FFFFFF : 0);
        } else if (sel || ImGui.isItemHovered()) {
            box(dl, ix, iy, iw, ih - z, 7 * z, 1, sel ? 1 : 0, 1);
        }
        SoftUi.text(dl, SoftUi.fit(s, sel, 6.6f * z, iw - 10 * z), sel, ix + 6 * z, iy + 10.4f * z, 6.6f * z, 0xFFFFFFFF);
        return hit;
    }

    /** Copy Config, Paste Config and the short answer below them. */
    private static float config(GuiCalls g, ClientModule m, float x, float y, float w, float z, float a, boolean input) {
        if (!g.hasConfigCodes()) {
            ImGui.setCursorPos(x, y);
            g.configActions(m, x, w);
            return ImGui.getCursorPosY();
        }
        float bw = (w - 6 * z) / 2;
        if (pill("##copy", "Copy Config", x, y + 3 * z, bw, z, a, false, input)) {
            SoftUi.click();
            g.copyConfig(m);
        }
        boolean sure = g.confirmingPaste(m);
        if (pill("##paste", sure ? "Confirm paste" : "Paste Config", x + bw + 6 * z, y + 3 * z, bw, z, a, sure, input)) {
            SoftUi.click();
            g.pasteConfig(m);
        }
        String said = g.configMessage(m);
        if (said != null) {
            text(SoftUi.fit(said, false, 6.0f * z, w), false, x, y + 29 * z, 6.0f * z, MUTED, a);
            return y + 35 * z;
        }
        return y + 25 * z;
    }

    private static float keySetting(GuiCalls g, ClientModule m, KeySetting k, float x, float y, float w, float z, float a, boolean input) {
        boolean listening = g.listeningFor(k);
        if (listening) { // the client's own row does the listening; it is clipped away
            ImGui.setCursorPos(x, y);
            ImGui.pushClipRect(0, 0, 1, 1, false);
            g.renderSetting(m, k, x, w);
            ImGui.popClipRect();
        }
        text(SoftUi.fit(k.name(), false, 7.0f * z, w - 60 * z), false, x, y + 13.6f * z, 7.0f * z, LABEL, a);
        String label = listening ? "Press a key..." : k.value() == -1 ? "None" : g.keyName(k.value());
        float pw = Math.max(40 * z, SoftUi.width(label, true, 6.6f * z) + 16 * z);
        if (pill("##softkeyset", label, x + w - pw, y + 2.5f * z, pw, z, a, listening, input)) {
            SoftUi.click();
            if (listening) {
                k.setValue(-1);
                g.listenFor(null);
            } else {
                g.listenFor(k);
            }
        }
        return y + 22 * z;
    }

    private static float strings(StringListSetting l, float x, float y, float w, float z, float alpha, boolean input) {
        float a = melted(alpha, y, z);
        text(SoftUi.fit(l.name(), false, 7.0f * z, w - 50 * z), false, x, y + 13.6f * z, 7.0f * z, LABEL, a);
        if (l.canAdd() && pill("##add", "+ Add", x + w - 38 * z, y + 2.5f * z, 38 * z, z, a, false, input)) {
            SoftUi.click();
            l.add();
        }
        y += 23 * z;
        int gone = -1;
        for (int i = 0; i < l.size(); i++) {
            ImGui.pushID(i);
            a = melted(alpha, y, z);
            if (SoftUi.input("##entry", l.entry(i), null, x, y, w - 22 * z, 17 * z, z, a, input)) {
                l.edited();
            }
            if (pill("##remove", "x", x + w - 18 * z, y, 18 * z, z, a, false, input)) {
                gone = i;
            }
            ImGui.popID();
            y += 21 * z;
        }
        if (gone >= 0) {
            SoftUi.click();
            l.remove(gone);
        }
        return y + 2 * z;
    }

    // ---- colours: a swatch in the row, field, hue and opacity in a small window ----

    private static final float[] HSV = new float[3];
    private static final imgui.type.ImString HEX = new imgui.type.ImString(10);
    private static ColorSetting editing;
    private static int editedArgb;

    private static float color(ColorSetting c, float x, float y, float w, float z, float a, boolean input) {
        boolean hit = row(x, y, w, 22 * z, z, a, input);
        text(SoftUi.fit(c.name(), false, 7.0f * z, w - 80 * z), false, x, y + 13.6f * z, 7.0f * z, LABEL, a);
        int argb = c.argb();
        ImDrawList dl = ImGui.getWindowDrawList();
        String hex = String.format("#%06X", argb & 0xFFFFFF);
        float px = sx(x + w) - 26 * z, py = sy(y) + 4 * z;
        text(hex, false, x + w - 32 * z - SoftUi.width(hex, false, 6.2f * z), y + 13.4f * z, 6.2f * z, MUTED, a);
        SoftUi.rect(dl, px, py, 26 * z, 14 * z, 5 * z, SoftUi.fade(SOFT, a));
        SoftUi.rect(dl, px, py, 26 * z, 14 * z, 5 * z, SoftUi.fade(argb, a));
        SoftUi.outline(dl, px, py, 26 * z, 14 * z, 5 * z, SoftUi.fade(0x50FFFFFF, a), 1);
        if (hit) {
            SoftUi.click();
            editing = null;
            ImGui.openPopup("##color");
        }
        if (ImGui.isPopupOpen("##color")) {
            picker(c, px + 26 * z, py + 17 * z, z);
        }
        return y + 22 * z;
    }

    private static void picker(ColorSetting c, float right, float y, float z) {
        float fw = 122 * z, fh = 74 * z, w = fw + 14 * z, h = fh + 58 * z, sh = ImGui.getIO().getDisplaySizeY();
        ImGui.setNextWindowPos(Math.max(4 * z, right - w), y + h > sh - 4 * z ? Math.max(4 * z, y - h - 20 * z) : y);
        ImGui.setNextWindowSize(w, h);
        if (beginPopup("##color", z)) {
            int argb = c.argb();
            if (editing != c || argb != editedArgb) { // opened, or changed from outside
                java.awt.Color.RGBtoHSB(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, HSV);
                HEX.set(String.format("#%06X", argb & 0xFFFFFF));
                editing = c;
                editedArgb = argb;
            }
            ImDrawList dl = ImGui.getWindowDrawList();
            float x0 = ImGui.getWindowPosX() + 7 * z, y0 = ImGui.getWindowPosY() + 7 * z, alpha = (argb >>> 24) / 255.0f;
            boolean changed = false;
            int hue = java.awt.Color.HSBtoRGB(HSV[0], 1, 1), white = 0xFFFFFFFF, black = 0xFF000000;
            dl.addRectFilledMultiColor(x0, y0, x0 + fw, y0 + fh, white, SoftUi.abgr(hue), SoftUi.abgr(hue), white);
            dl.addRectFilledMultiColor(x0, y0, x0 + fw, y0 + fh, 0, 0, black, black);
            float[] at = drag("##field", x0, y0, fw, fh);
            if (at != null) {
                HSV[1] = at[0];
                HSV[2] = 1 - at[1];
                changed = true;
            }
            knob(dl, x0 + HSV[1] * fw, y0 + (1 - HSV[2]) * fh, z, java.awt.Color.HSBtoRGB(HSV[0], HSV[1], HSV[2]));
            float hy = y0 + fh + 7 * z, ay = hy + 13 * z, bh = 7 * z;
            for (int i = 0; i < 6; i++) {
                int from = SoftUi.abgr(java.awt.Color.HSBtoRGB(i / 6.0f, 1, 1)), to = SoftUi.abgr(java.awt.Color.HSBtoRGB((i + 1) / 6.0f, 1, 1));
                dl.addRectFilledMultiColor(x0 + fw * i / 6, hy, x0 + fw * (i + 1) / 6, hy + bh, from, to, to, from);
            }
            at = drag("##hue", x0, hy, fw, bh);
            if (at != null) {
                HSV[0] = Math.min(0.9999f, at[0]);
                changed = true;
            }
            knob(dl, x0 + HSV[0] * fw, hy + bh / 2, z, hue);
            int solid = SoftUi.abgr(java.awt.Color.HSBtoRGB(HSV[0], HSV[1], HSV[2])), clear = solid & 0xFFFFFF;
            SoftUi.rect(dl, x0, ay, fw, bh, 0, 0x30FFFFFF);
            dl.addRectFilledMultiColor(x0, ay, x0 + fw, ay + bh, clear, solid, solid, clear);
            at = drag("##alpha", x0, ay, fw, bh);
            if (at != null) {
                alpha = at[0];
                changed = true;
            }
            knob(dl, x0 + alpha * fw, ay + bh / 2, z, 0xFFFFFFFF);
            int rgb = java.awt.Color.HSBtoRGB(HSV[0], HSV[1], HSV[2]) & 0xFFFFFF;
            if (SoftUi.input("##hex", HEX, null, 7 * z, ay + 12 * z - ImGui.getWindowPosY(), 62 * z, 16 * z, z, 1, true)) {
                try {
                    String typed = HEX.get().trim().replace("#", "");
                    if (typed.length() == 6) {
                        rgb = Integer.parseInt(typed, 16);
                        java.awt.Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, HSV);
                        editedArgb = Math.round(alpha * 255) << 24 | rgb;
                        c.setArgb(editedArgb);
                        c.notifyChanged();
                    }
                } catch (NumberFormatException ignored) {
                    // not a colour yet
                }
            } else if (changed) {
                editedArgb = Math.round(alpha * 255) << 24 | rgb;
                c.setArgb(editedArgb);
                editedArgb = c.argb();
                c.notifyChanged();
                HEX.set(String.format("#%06X", rgb));
            }
            String percent = Math.round(alpha * 100) + "%";
            SoftUi.text(dl, percent, true, x0 + fw - SoftUi.width(percent, true, 6.6f * z), ay + 22.5f * z, 6.6f * z, MUTED);
            endPopup();
        }
        endPopupStyle();
    }

    /** Position of the mouse inside an area (0 to 1) while it is held there, else null. */
    private static float[] drag(String id, float x, float y, float w, float h) {
        ImGui.setCursorScreenPos(x, y);
        ImGui.invisibleButton(id, w, h);
        return ImGui.isItemActive() ? new float[] {Math.max(0, Math.min(1, (ImGui.getMousePosX() - x) / w)), Math.max(0, Math.min(1, (ImGui.getMousePosY() - y) / h))} : null;
    }

    private static void knob(ImDrawList dl, float x, float y, float z, int argb) {
        SoftUi.rect(dl, x - 4.4f * z, y - 4.4f * z, 8.8f * z, 8.8f * z, 4.4f * z, 0xFFFFFFFF);
        SoftUi.rect(dl, x - 3.2f * z, y - 3.2f * z, 6.4f * z, 6.4f * z, 3.2f * z, argb | 0xFF000000);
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
        box(dl, sx(x), sy(y), w, 17 * z, (glass ? 8.5f : 6) * z, hv, on, a);
        text(label, true, x + (w - SoftUi.width(label, true, 6.6f * z)) / 2, y + 10.9f * z, 6.6f * z, LABEL, a);
        return hit;
    }

    /** Background of a button: brighter under the mouse, accent colour when lit. */
    static void box(ImDrawList dl, float x, float y, float w, float h, float r, float hover, float lit, float a) {
        if (!glass) {
            SoftUi.rect(dl, x, y, w, h, r, SoftUi.fade(GuiStyles.lerp(GuiStyles.lerp(SOFT, SOFT_HOVER, hover), SoftUi.accent(), lit), a));
            SoftUi.outline(dl, x, y, w, h, r, SoftUi.fade(EDGE, a), 1);
            return;
        }
        liquidBox(dl, x, y, w, h, r, hover, lit, a);
    }

    static void liquidBox(ImDrawList dl, float x, float y, float w, float h, float r, float hover, float lit, float a) {
        if (lit < 0.99f) {
            Glass.tile(dl, x, y, w, h, r).tint(GuiStyles.lerp(0x24FFFFFF, 0x40FFFFFF, hover), GuiStyles.lerp(0x17FFFFFF, 0x2CFFFFFF, hover))
                .edge(GuiStyles.lerp(0x2AFFFFFF, 0x4CFFFFFF, hover)).mouse(0.55f).alpha(a * (1 - lit)).draw();
        }
        if (lit > 0.01f) {
            int c = SoftUi.accent();
            Glass.gel(dl, x, y, w, h, r, GuiStyles.lerp(c, 0xFFFFFFFF, 0.12f), GuiStyles.lerp(c, 0xFF000000, 0.12f)).shadow(h * 0.4f, 0.24f, 0).alpha(a * lit).draw();
        }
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
        if (glass) {
            if (hv > 0.01f) {
                Glass.tile(ImGui.getWindowDrawList(), sx(x - 6 * z), sy(y) + 0.5f * z, w + 12 * z, h - z, 9 * z).tint(0x1AFFFFFF, 0x10FFFFFF).edge(0x1CFFFFFF).alpha(hv * a).draw();
            }
        } else {
            SoftUi.rect(ImGui.getWindowDrawList(), sx(x - 4 * z), sy(y) + z, w + 8 * z, h - 2 * z, 7 * z, SoftUi.fade(0x15FFFFFF, hv * a));
        }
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
        if (glass) {
            Spring on = Spring.of("rb" + ImGui.getID("on"), b.get() ? 1 : 0);
            on.once(b.get() ? 1 : 0, 0.34f, 0.72f);
            LiquidPanel.toggle(ImGui.getWindowDrawList(), sx(x + w) - 24.5f * z, sy(y) + 4 * z, 24.5f * z, 14 * z, on.at, on.speed, SoftUi.accent(), a);
            return y + h;
        }
        float on = SoftUi.anim("sb" + ImGui.getID("on"), b.get(), 15);
        SoftUi.toggle(ImGui.getWindowDrawList(), sx(x + w) - 24 * z, sy(y) + 4 * z, 24 * z, 14 * z, on, SoftUi.accent(), a);
        return y + h;
    }

    private static float number(NumberSetting n, float x, float y, float w, float z, float a, boolean input) {
        float h = 30 * z;
        row(x, y, w, h, z, a, input);
        float range = Math.max(1e-6f, n.max() - n.min());
        boolean held = ImGui.isItemActive() && input;
        if (held) {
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
        ImDrawList dl = ImGui.getWindowDrawList();
        float bx = sx(x), by = sy(y) + 19 * z;
        if (glass) {
            slider(dl, "rn" + ImGui.getID("v"), bx, by + 1.5f * z, w, (n.get() - n.min()) / range, held, z, a);
            return y + h;
        }
        float t = SoftUi.value("sn" + ImGui.getID("v"), (n.get() - n.min()) / range, 20);
        SoftUi.rect(dl, bx, by, w, 3 * z, 1.5f * z, SoftUi.fade(0x33FFFFFF, a));
        SoftUi.rect(dl, bx, by, Math.max(3 * z, w * t), 3 * z, 1.5f * z, SoftUi.fade(SoftUi.accent(), a));
        SoftUi.dot(dl, bx + w * t, by + 1.5f * z, 9 * z, SoftUi.fade(SoftUi.accent(), 0.35f * a));
        SoftUi.rect(dl, bx + w * t - 4 * z, by - 2.5f * z, 8 * z, 8 * z, 4 * z, SoftUi.fade(0xFFFFFFFF, a));
        return y + h;
    }

    /** Gel slider; y is its middle. The knob swells while it is held and gets longer when it runs. */
    static void slider(ImDrawList dl, String id, float x, float y, float w, float to, boolean held, float z, float a) {
        Spring s = Spring.of(id, to);
        s.once(to, held ? 0.14f : 0.3f, held ? 1 : 0.78f);
        float grip = Spring.to(id + "h", held, 0.26f, 0.6f), t = Math.max(0, Math.min(1, s.at)), run = Math.min(3, Math.abs(s.speed) * 1.1f);
        float th = 4 * z, kw = (13 + 2.4f * grip + run) * z, kh = (8.6f + 2.2f * grip - run * 0.35f) * z, kx = x + (w - kw) * t;
        int c = SoftUi.accent();
        Glass.tile(dl, x, y - th / 2, w, th, th / 2).tint(0x33FFFFFF, 0x26FFFFFF).edge(0x1CFFFFFF).alpha(a).draw();
        Glass.gel(dl, x, y - th / 2, Math.max(th, kx + kw / 2 - x), th, th / 2, GuiStyles.lerp(c, 0xFFFFFFFF, 0.14f), c).shadow(4 * z, 0.2f + 0.2f * grip, 0).alpha(a).draw();
        Glass.glow(dl, kx, y - kh / 2 + 0.6f * z, kw, kh, kh / 2, 0x66000000, 2.6f * z).alpha(a).draw();
        Glass.gel(dl, kx, y - kh / 2, kw, kh, kh / 2, 0xFFFFFFFF, 0xFFE8EAF0).shine(0.4f).alpha(a).draw();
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
        box(dl, px, py, pw, 17 * z, (glass ? 8.5f : 6) * z, hv, 0, a);
        text(SoftUi.fit(m.get(), true, 6.6f * z, pw - 18 * z), true, x + w - pw + (glass ? 7.5f : 6) * z, y + 13.4f * z, 6.6f * z, LABEL, a);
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
        if (beginPopup("##modes", z)) {
            for (String s : m.modes()) {
                if (entry(s, m.is(s), z)) {
                    m.set(s);
                    SoftUi.select();
                    ImGui.closeCurrentPopup();
                }
            }
            endPopup();
        }
        endPopupStyle();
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
        if (glass) {
            box(dl, sx(x), sy(y) + 2 * z, w, 18 * z, 9 * z, hv, hv * 0.85f, a);
        } else {
            SoftUi.rect(dl, sx(x), sy(y) + 2 * z, w, 18 * z, 9 * z, SoftUi.fade(GuiStyles.lerp(SOFT, SoftUi.accent(), hv * 0.7f), a));
            SoftUi.rim(dl, sx(x), sy(y) + 2 * z, w, 18 * z, 9 * z, a, 1);
        }
        text(s.name(), true, x + (w - tw) / 2, y + 13.4f * z, 6.8f * z, LABEL, a);
        return y + h + 2 * z;
    }
}
