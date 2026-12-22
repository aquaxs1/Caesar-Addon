package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;

/**
 * Menu style "Transparent Clarity": an almost clear pane, so the world stays visible while the menu is open. Thin
 * light edges, hairlines and shadowed text instead of filled boxes. Categories are a line of words with a sliding
 * underline, settings slide in as a third column. Own design for Caesar.
 */
final class ClarityPanel {
    private static final int SOFT = 0xC8FFFFFF, DIM = 0x99FFFFFF, HAIR = 0x26FFFFFF;
    private static ClientModule selected;
    private static String listKey = "";
    private static long listTime;
    private static float a = 1, z = 1;
    private static boolean input;

    private ClarityPanel() {
    }

    static void draw(Object renderer, float sw, float sh, float alpha) {
        GuiStyles.ownMotion = true;
        float open = SoftUi.opening();
        a = SoftUi.openAlpha(open);
        input = !GuiStyles.passive;
        z = Math.min(sw / 770.0f, sh / 358.0f) * GuiStyleModule.size();
        z = Math.min(z, Math.min((sw - 8) / 620.0f, (sh - 60) / 262.0f));
        float w = 620 * z, h = 262 * z, x = Math.round((sw - w) / 2), y = Math.round(Math.max(8 * z, (sh - h) / 2 - 14 * z)) + (1 - a) * 10 * z;
        if (!GuiStyles.begin("##gs_clarity", x - 2, y - 2, w + 4, h + 4)) {
            GuiStyles.endWin();
            return;
        }
        ImDrawList dl = ImGui.getWindowDrawList();
        pane(dl, x, y, w, h);
        float pad = 18 * z;
        SoftUi.fitted(dl, "caesar_mark.png", x + pad - 2 * z, y + 10 * z, 20 * z, 20 * z, SoftUi.fade(0xFFFFFFFF, a));
        float searchW = 104 * z, sx = x + w - pad - searchW;
        tabs(dl, x + pad + 28 * z, y + 8 * z, sx - 12 * z - (x + pad + 28 * z));
        SoftUi.rect(dl, sx, y + 9 * z, searchW, 22 * z, 11 * z, SoftUi.fade(0x14FFFFFF, a));
        SoftUi.outline(dl, sx, y + 9 * z, searchW, 22 * z, 11 * z, SoftUi.fade(0x30FFFFFF, a), 1);
        SoftUi.searchField("clarity", dl, sx, y + 9 * z, searchW, 22 * z, z, a, input);
        line(dl, x + pad, y + 40 * z, x + w - pad, y + 40 * z);

        List<ClientModule> mods = GuiStyles.current();
        String key = GuiStyles.tab + "|" + GuiStyles.SEARCH_BUF.get();
        if (!key.equals(listKey)) {
            listKey = key;
            listTime = System.nanoTime();
            SoftUi.resetScroll("clarity.list");
        }
        float slide = SoftUi.anim("clarity.set", selected != null, 11), setW = 214 * z, top = y + 46 * z, bodyH = h - 46 * z - 24 * z;
        float listW = w - pad * 2 - (setW + 14 * z) * slide;
        int flags = ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse;
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarSize, 1);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);
        ImGui.setCursorScreenPos(x + pad, top);
        if (ImGui.beginChild("##clarity_list", listW, bodyH, false, flags)) {
            list(renderer, mods, x + pad, top, listW, bodyH);
        }
        ImGui.endChild();
        if (selected != null) {
            float px = x + w - pad - setW + (1 - slide) * 30 * z, k = a;
            a *= slide;
            line(dl, px - 8 * z, top + 4 * z, px - 8 * z, top + bodyH - 4 * z);
            text(dl, SoftUi.fit(selected.name(), true, 9 * z, setW - 40 * z), true, px, top + 13 * z, 9, 0xFFFFFFFF);
            text(dl, SoftUi.fit(selected.description(), false, 5.8f * z, setW - 6 * z), false, px, top + 24 * z, 5.8f, DIM);
            boolean close = false;
            ImGui.setCursorScreenPos(px + setW - 20 * z, top);
            if (ImGui.invisibleButton("##cl_close", 20 * z, 18 * z) && input) {
                close = true;
            }
            int cc = SoftUi.abgr(SoftUi.fade(ImGui.isItemHovered() ? 0xFFFFFFFF : DIM, a));
            float mx = px + setW - 9 * z, my = top + 9.5f * z, r = 3 * z;
            dl.addLine(mx - r, my - r, mx + r, my + r, cc, 1.2f * z);
            dl.addLine(mx + r, my - r, mx - r, my + r, cc, 1.2f * z);
            ImGui.setCursorScreenPos(px - 5 * z, top + 31 * z);
            if (ImGui.beginChild("##clarity_set", setW + 8 * z, bodyH - 31 * z, false, flags)) {
                float end = SoftRows.draw(renderer, selected, 5 * z, 0, setW - 6 * z, z, a, input);
                ImGui.setCursorPos(0, end);
                ImGui.dummy(1, 8 * z);
                SoftUi.scroll("clarity.set." + selected.id(), 34 * z, input);
            }
            ImGui.endChild();
            a = k;
            if (close) {
                SoftUi.click();
                selected = null;
            }
        }
        ImGui.popStyleColor();
        ImGui.popStyleVar(2);
        int on = 0;
        for (ClientModule m : mods) {
            on += m.isEnabled() ? 1 : 0;
        }
        text(dl, on + " of " + mods.size() + " on", false, x + pad, y + h - 9 * z, 5.8f, DIM);
        String hint = "Left click toggles   Right click settings   Middle click key";
        text(dl, hint, false, x + w - pad - SoftUi.width(hint, false, 5.8f * z), y + h - 9 * z, 5.8f, DIM);
        GuiStyles.endWin();
    }

    private static void pane(ImDrawList dl, float x, float y, float w, float h) {
        float r = 16 * z, tint = GuiStyleModule.panelOpacity();
        if (GuiStyleModule.frost()) {
            // only a hint of frost: the world stays readable through the pane
            FrostGlass.draw(dl, x, y, w, h, r, a * Math.min(0.45f, 0.1f + tint));
        }
        SoftUi.rect(dl, x, y, w, h, r, SoftUi.fade(Math.round(255 * tint) << 24 | 0x05060A, a));
        // two slanted reflections, clipped to the straight part of the pane
        dl.pushClipRect(x + 2, y + 2, x + w - 2, y + h - 2, true);
        for (int i = 0; i < 2; i++) {
            float bx = x + w * (i == 0 ? 0.58f : 0.72f), bw = (i == 0 ? 60 : 18) * z, sl = 90 * z;
            dl.addQuadFilled(bx + sl, y, bx + sl + bw, y, bx - sl + bw, y + h, bx - sl, y + h, SoftUi.abgr(SoftUi.fade(0x08FFFFFF, a)));
        }
        dl.popClipRect();
        SoftUi.outline(dl, x, y, w, h, r, SoftUi.fade(0x3CFFFFFF, a), Math.max(1, 0.7f * z));
        SoftUi.rim(dl, x, y, w, h, r, a, Math.max(1, 0.8f * z));
    }

    private static void line(ImDrawList dl, float x1, float y1, float x2, float y2) {
        dl.addLine(x1, y1, x2, y2, SoftUi.abgr(SoftUi.fade(HAIR, a)), 1);
    }

    /** Text with a soft shadow: it has to stay readable on snow as well as at night. */
    private static void text(ImDrawList dl, String s, boolean bold, float x, float y, float em, int col) {
        float o = Math.max(1, 0.55f * z);
        SoftUi.text(dl, s, bold, x + o, y + o, em * z, SoftUi.fade(0xB4000000, a * (col >>> 24) / 255.0f));
        SoftUi.text(dl, s, bold, x, y, em * z, SoftUi.fade(col, a));
    }

    private static void tabs(ImDrawList dl, float x, float y, float w) {
        List<String> ids = new ArrayList<>(), names = new ArrayList<>();
        ids.add(GuiStyles.FAV);
        names.add("Favorites");
        for (ModuleCategory c : GuiStyles.categories()) {
            ids.add(c.name());
            names.add(c.displayName());
        }
        if (GuiStyleModule.clientTab() && GuiStyles.hasClient()) {
            ids.add(GuiStyles.CLIENT);
            names.add("Client");
        }
        float em = 7.2f, total;
        do {
            total = 0;
            for (String n : names) {
                total += SoftUi.width(n, true, em * z);
            }
            em -= 0.2f;
        } while (total > w - 6 * z * names.size() && em > 4.6f);
        em += 0.2f;
        float gap = Math.max(4 * z, Math.min(18 * z, (w - total) / names.size())), tx = x;
        boolean searching = !GuiStyles.SEARCH_BUF.get().isBlank();
        float ux = 0, uw = 0;
        for (int i = 0; i < ids.size(); i++) {
            float tw = SoftUi.width(names.get(i), true, em * z);
            boolean sel = ids.get(i).equals(GuiStyles.tab) && !searching;
            ImGui.setCursorScreenPos(tx - gap / 2, y);
            if (ImGui.invisibleButton("##ct" + i, tw + gap, 26 * z) && input) {
                GuiStyles.select(ids.get(i));
                selected = null;
                SoftUi.select();
            }
            boolean over = ImGui.isItemHovered() && input;
            if (over) {
                SoftUi.hover("clarity.tab" + i);
            }
            float hv = SoftUi.anim("clarity.tab" + i, over || sel, 10);
            text(dl, names.get(i), true, tx, y + 15 * z, em, GuiStyles.lerp(DIM, 0xFFFFFFFF, hv));
            if (sel) {
                ux = tx - x;
                uw = tw;
            }
            tx += tw + gap;
        }
        float lx = x + SoftUi.value("clarity.ux", ux, 13), lw = SoftUi.value("clarity.uw", uw, 13);
        SoftUi.dot(dl, lx + lw / 2, y + 23 * z, Math.max(1, lw * 0.6f), SoftUi.fade(SoftUi.accent(), 0.35f * a));
        SoftUi.rect(dl, lx, y + 22 * z, lw, 2 * z, z, SoftUi.fade(GuiStyles.lerp(SoftUi.accent(), 0xFFFFFFFF, 0.2f), a));
    }

    private static void list(Object renderer, List<ClientModule> mods, float x, float y, float w, float h) {
        ImDrawList dl = ImGui.getWindowDrawList();
        if (mods.isEmpty()) {
            text(dl, GuiStyles.emptyText(), false, x + 6 * z, y + 20 * z, 7, DIM);
            return;
        }
        int cols = w > 430 * z ? 3 : 2;
        float gap = 14 * z, cw = (w - gap * (cols - 1)) / cols, rh = 22 * z, scroll = ImGui.getScrollY(), age = (System.nanoTime() - listTime) / 1.0e9f, keep = a;
        for (int i = 0; i < mods.size(); i++) {
            float in = Math.max(0, Math.min(1, (age - i / cols * 0.018f) / 0.28f));
            in = 1 - (1 - in) * (1 - in);
            float rx = x + i % cols * (cw + gap) + (1 - in) * 8 * z, ry = y + i / cols * rh - scroll;
            if (ry + rh < y || ry > y + h) {
                continue;
            }
            a = keep * in;
            row(renderer, dl, mods.get(i), rx, ry, cw, rh);
            a = keep;
        }
        ImGui.setCursorPos(0, (mods.size() + cols - 1) / cols * rh);
        ImGui.dummy(1, 1);
        SoftUi.scroll("clarity.list", 40 * z, input);
    }

    private static void row(Object renderer, ImDrawList dl, ClientModule m, float x, float y, float w, float h) {
        ImGui.pushID(m.id());
        ImGui.setCursorScreenPos(x, y);
        boolean hit = ImGui.invisibleButton("##cr", w, h) && input, over = ImGui.isItemHovered() && input;
        boolean right = over && ImGui.isItemClicked(1), middle = over && ImGui.isItemClicked(2);
        ImGui.popID();
        if (over) {
            SoftUi.hover("clarity.row" + m.id());
        }
        float hv = SoftUi.anim("clarity.row" + m.id(), over || m == selected, 12), on = SoftUi.anim("clarity.on" + m.id(), m.isEnabled(), 10);
        int accent = SoftUi.accent(), bright = GuiStyles.lerp(accent, 0xFFFFFFFF, 0.25f);
        SoftUi.rect(dl, x, y + z, w, h - 2 * z, 6 * z, SoftUi.fade(0x1CFFFFFF, a * hv));
        line(dl, x + 4 * z, y + h, x + w - 4 * z, y + h);
        // state: a ring that fills with the accent
        float cx = x + 10 * z, cy = y + h / 2, r = 3.4f * z;
        SoftUi.dot(dl, cx, cy, 11 * z, SoftUi.fade(accent, 0.55f * on * a));
        dl.addCircle(cx, cy, r, SoftUi.abgr(SoftUi.fade(GuiStyles.lerp(0x90FFFFFF, bright, on), a)), 20, Math.max(1, 0.8f * z));
        dl.addCircleFilled(cx, cy, r * 0.72f * on, SoftUi.abgr(SoftUi.fade(bright, a)), 18);
        String key = m.keybind() == -1 ? "" : new GuiCalls(renderer).keyName(m.keybind()).toUpperCase(Locale.ROOT);
        float kw = key.isEmpty() ? 0 : SoftUi.width(key, true, 5.2f * z) + 8 * z;
        String name = SoftUi.fit(m.name(), on > 0.5f, 7.2f * z, w - 30 * z - kw);
        text(dl, name, on > 0.5f, x + 20 * z + 2 * z * hv, y + h / 2 + 2.6f * z, 7.2f, GuiStyles.lerp(SOFT, 0xFFFFFFFF, Math.max(on, hv)));
        if (!key.isEmpty()) {
            text(dl, key, true, x + w - kw, y + h / 2 + 2 * z, 5.2f, DIM);
        }
        if (m.isAction()) {
            SoftUi.chevron(dl, x + w - 6 * z, cy, 2.6f * z, SoftUi.fade(DIM, a), 1.2f * z);
        }
        if (over && GuiStyleModule.descriptions() && m.description() != null && !m.description().isBlank() && selected == null) {
            ImGui.setTooltip(m.description());
        }
        if (hit) {
            if (ImGui.getIO().getKeyShift()) {
                GuiStyleModule.toggleFavorite(m);
                SoftUi.select();
            } else if (m.isAction()) {
                SoftUi.click();
                m.onClick();
            } else {
                m.toggle();
                SoftUi.toggled(m.isEnabled());
            }
        } else if (right || middle) {
            SoftUi.click();
            selected = right && m == selected ? null : m;
            SoftUi.resetScroll("clarity.set." + m.id());
            if (middle) {
                new GuiCalls(renderer).listenForKey(m);
            }
        }
    }
}
