package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.Setting;
import net.caesar.addon.advanced.PanelView;
import net.minecraft.class_310;

/**
 * Menu style "Smooth Sober": the panel of SoberClient by Violet (GPL-3.0; the build by yepestein) rebuilt for the
 * Caesar menu with the same layout, sizes, colours, motion, animated sky and sounds. Modules, accent colour, logo and
 * the tabs at the top are Caesar's. All sizes are in units of z = 1/358 of the screen height, as in the original.
 */
final class SoberPanel {
    private static final int LABEL2 = 0x99EBEBF5, LABEL3 = 0x4DEBEBF5, OFF = 0x5C787880;
    private static final long START = System.nanoTime();
    private static ClientModule selected;
    private static String listKey = "";
    private static long listTime;
    private static float a = 1, z = 1;
    private static boolean input;
    private static int drawnFrame = -10;

    private SoberPanel() {
    }

    /** The dock at the bottom is replaced by the tabs at the top while this panel is on screen. */
    static boolean replacesDock() {
        return drawnFrame == ImGui.getFrameCount() && !GuiStyles.passive && SettingsTab.tabs().size() > 1;
    }

    static void draw(Object renderer, float sw, float sh, float alpha) {
        GuiStyles.ownMotion = true;
        float open = SoftUi.opening();
        a = SoftUi.openAlpha(open);
        input = !GuiStyles.passive;
        if (input) {
            drawnFrame = ImGui.getFrameCount();
        }
        z = Math.min(sw / 770.0f, sh / 358.0f) * GuiStyleModule.size();
        z = Math.min(z, Math.min((sw - 8) / 560.0f, (sh - 8) / 252.0f));
        float ww = 560 * z, wh = 252 * z, wx = Math.round((sw - ww) / 2), wy = Math.round((sh - wh) / 2);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        boolean on = GuiStyles.begin("##gs_sober", wx - 30 * z, wy - 26 * z, ww + 60 * z, wh + 60 * z);
        ImGui.popStyleVar();
        if (on) {
            ImDrawList dl = ImGui.getWindowDrawList();
            float cx = wx + ww / 2, cy = wy + wh / 2, s = SoftUi.openScale(open);
            window(dl, wx, wy, ww, wh);
            sidebar(renderer, dl, wx, wy, wh);
            top(renderer, dl, wx, wy, ww);
            SoftUi.zoom(dl, cx, cy, s);
            content(renderer, wx, wy, ww, wh, cx, cy, s);
        }
        GuiStyles.endWin();
    }

    private static int c(int argb) {
        return SoftUi.fade(argb, a);
    }

    private static void text(ImDrawList dl, String s, boolean bold, float x, float y, float em, int col) {
        SoftUi.text(dl, s, bold, x, y, em * z, c(col));
    }

    private static float width(String s, boolean bold, float em) {
        return SoftUi.width(s, bold, em * z);
    }

    // ---- window ----

    private static void window(ImDrawList dl, float x, float y, float w, float h) {
        float r = 28 * z;
        for (int i = 7; i >= 1; i--) {
            float g = 3.1f * z * i;
            SoftUi.rect(dl, x - g, y - g + 8 * z, w + g * 2, h + g * 2, r + g, c(0x0B000000));
        }
        if (GuiStyleModule.frost()) {
            FrostGlass.draw(dl, x, y, w, h, r, a);
        }
        SoftUi.rect(dl, x, y, w, h, r, c(Math.round(255 * GuiStyleModule.panelOpacity()) << 24 | 0x16161A));
        if (GuiStyleModule.panelSky()) {
            sky(dl, x, y, w, h, (System.nanoTime() - START) * 1.0e-9);
        }
        int accent = SoftUi.accent() & 0xFFFFFF;
        SoftUi.rect(dl, x + z, y + z, w - 2 * z, h - 2 * z, r - z, c(52 << 24 | accent));
        SoftUi.outline(dl, x + z, y + z, w - 2 * z, h - 2 * z, r - z, c(156 << 24 | accent), Math.max(1, z * 0.6f));
        SoftUi.rect(dl, x, y, w, h, r, c(0x0AFFFFFF));
        SoftUi.rim(dl, x, y, w, h, r, a, Math.max(1, z * 0.6f));
    }

    private static double cycle(double v) {
        return v - Math.floor(v);
    }

    private static void light(ImDrawList dl, float x, float y, float r, float alpha255) {
        SoftUi.dot(dl, x, y, r, SoftUi.white(alpha255));
    }

    /** Twinkling stars, Saturn with its moon, drifting mist, a comet, meteors and lightning (Silver.sky and Storm). */
    private static void sky(ImDrawList dl, float x, float y, float w, float h, double t) {
        float s = Math.min(w / 672.0f, h / 314.0f);
        for (int i = 0; i < 68; i++) {
            float px = x + w * (0.045f + 0.91f * (float) cycle(i * 0.618034)), py = y + h * (0.05f + 0.9f * (float) cycle(i * 0.754878 + 0.15));
            float v = a * (float) (0.67 + 0.33 * Math.sin(t * (1.0 + i % 4 * 0.27) + i * 7.8));
            if (px > x + w * 0.29 && py > y + h * 0.28 && py < y + h * 0.92) {
                v *= 0.24f;
            }
            light(dl, px, py, Math.max(1.6f, s * (i % 6 == 0 ? 3.0f : 1.6f)), v * 214);
            if (i % 9 == 0) {
                light(dl, px, py, 6 * s, v * 70);
            }
        }
        float r = 45 * s, sx = x + w * 0.175f, sy = y + h * 0.126f + 3 * s * (float) Math.sin(t * 0.44);
        SoftUi.image(dl, "sober/saturn.png", sx - r, sy - r * 7 / 12, r * 2, r * 7 / 6, SoftUi.white(218 * a));
        double o = t * 0.49;
        light(dl, sx + 36 * s * (float) Math.cos(o), sy + s * (float) (7 * Math.sin(o) - 10 * Math.cos(o)), 3 * s, 224 * a);
        for (int i = 0; i < 5; i++) {
            float v = (float) cycle(t * (0.019 + 0.004 * i) + i * 0.371 + 0.18);
            float mx = x + w * (0.032f + 0.55f * (i % 2 == 0 ? v : 1 - v)), my = y + h * ((i % 2 == 0 ? 0.71f : 0.018f) + 0.026f * (float) Math.sin(t * 0.34 + i));
            SoftUi.image(dl, i % 2 == 0 ? "sober/veil0.png" : "sober/veil1.png", mx, Math.max(y + 2 * s, my), w * 0.385f, h * 0.235f,
                SoftUi.white((float) (a * (i % 2 == 0 ? 166 : 113) * Math.sin(v * Math.PI))));
        }
        float v = (float) (cycle((t + 0.28) / 4.6) * 3.6);
        if (v < 1) {
            float px = x + w * (0.835f - 0.36f * v), py = y + h * (0.087f + 0.155f * v), k = a * (float) Math.sin(v * Math.PI);
            dl.addTriangleFilled(px, py - s * 0.65f, px + 68 * s, py - 14 * s, px, py + s * 0.65f, SoftUi.abgr(SoftUi.white(164 * k)));
            light(dl, px, py, 6 * s, 108 * k);
            light(dl, px, py, 2 * s, 255 * k);
        }
        storm(dl, x, y, w, h, s, t);
    }

    private static void storm(ImDrawList dl, float x, float y, float w, float h, float s, double t) {
        double m = t % 3.7;
        if (m < 1.45) {
            float p = (float) (m / 1.45), k = a * (float) Math.sin(p * Math.PI), px = x + w * (0.86f - 0.42f * p), py = y + h * (0.105f + 0.18f * p);
            for (int i = 0; i < 14; i++) {
                float f = i / 14.0f, th = Math.max(0.8f, s * (1 - f));
                dl.addLine(px + i * 4 * s, py - i * 1.6f * s, px + (i + 1) * 4 * s, py - (i + 1) * 1.6f * s, SoftUi.abgr(SoftUi.white(180 * k * (1 - f) * (1 - f))), th);
            }
            light(dl, px, py, 5 * s, 100 * k);
            light(dl, px, py, 1.7f * s, 245 * k);
        }
        double b = (t + 4.8) % 7.6;
        if (b <= 0.85) {
            float k = a * (float) (Math.min(1, b * 22) * Math.pow(1 - b / 0.85, 2));
            int n = (int) ((t + 4.8) / 7.6);
            float px = x + w * (n % 2 == 0 ? 0.822f : 0.54f), py = y + h * 0.055f;
            light(dl, px, py, 15 * s, 38 * k);
            bolt(dl, px, py, s, k, n, 16, -1.2f);
        }
    }

    private static void bolt(ImDrawList dl, float x, float y, float s, float k, int seed, int steps, float drift) {
        for (int i = 0; i < steps; i++) {
            float nx = x + s * (drift + 3.6f * (float) Math.sin(i * 14.65 + seed * 5.1)), ny = y + s * 3.2f, f = 1 - (float) i / steps;
            for (int p = 1; p <= 2; p++) {
                dl.addLine(x, y, nx, ny, SoftUi.abgr(SoftUi.white(k * f * (p == 1 ? 160 : 24))), Math.max(1, s * (0.44f + 0.76f * f) * p * p));
            }
            if (steps == 16 && (i == 3 || i == 8)) {
                bolt(dl, nx, ny, s, k * 0.65f, seed + i, 6, 3);
            }
            x = nx;
            y = ny;
        }
    }

    // ---- sidebar ----

    private static void sidebar(Object renderer, ImDrawList dl, float wx, float wy, float wh) {
        float x = wx + 8 * z, y = wy + 8 * z, h = wh - 16 * z, line = Math.max(1, z * 0.6f);
        SoftUi.rect(dl, x, y, 138 * z, h, 20 * z, c(0x12FFFFFF));
        SoftUi.rim(dl, x, y, 138 * z, h, 20 * z, a, line);
        SoftUi.fitted(dl, "caesar_mark.png", x + 11 * z, wy + 14 * z, 22 * z, 22 * z, c(0xFFFFFFFF));
        text(dl, "Modules", true, x + 12 * z, wy + 50 * z, 5.8f, LABEL2);

        List<String> ids = new ArrayList<>(), names = new ArrayList<>();
        List<ModuleCategory> cats = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        ids.add(GuiStyles.FAV);
        names.add("Favorites");
        cats.add(null);
        counts.add(GuiStyleModule.favorites().size());
        for (ModuleCategory m : GuiStyles.categories()) {
            ids.add(m.name());
            names.add(m.displayName());
            cats.add(m);
            counts.add(PanelView.inCategory(m).size());
        }
        if (GuiStyleModule.clientTab() && GuiStyles.hasClient()) {
            ids.add(GuiStyles.CLIENT);
            names.add("Client");
            cats.add(GuiStyles.clientCategory());
            counts.add(PanelView.inCategory(GuiStyles.clientCategory()).size());
        }
        float listY = wy + 57 * z, bottom = y + h - 33 * z, step = 19 * z;
        boolean profile = ids.size() * 15.5f * z <= bottom - listY;
        step = Math.min(step, ((profile ? bottom : y + h - 8 * z) - listY) / ids.size());
        float rh = step - z, px = x + 8 * z, pw = 122 * z;
        boolean searching = !GuiStyles.SEARCH_BUF.get().isBlank();
        int at = ids.indexOf(GuiStyles.tab);
        float pill = SoftUi.value("sober.pill", Math.max(0, at), 12.7f), show = SoftUi.anim("sober.pillOn", at >= 0 && !searching, 8);
        SoftUi.rect(dl, px, listY + pill * step, pw, rh, 11 * z, SoftUi.fade(c(SoftUi.accent()), show));
        for (int i = 0; i < ids.size(); i++) {
            float ry = listY + i * step;
            boolean sel = i == at && !searching;
            ImGui.setCursorScreenPos(px, ry);
            if (ImGui.invisibleButton("##cat" + i, pw, step) && input) {
                GuiStyles.select(ids.get(i));
                selected = null;
                SoftUi.select();
            }
            boolean over = ImGui.isItemHovered() && input;
            if (over) {
                SoftUi.hover("sober.cat" + i);
            }
            float hv = SoftUi.anim("sober.cat" + i, over, 8), on = SoftUi.anim("sober.catOn" + i, sel, 8);
            SoftUi.rect(dl, px, ry, pw, rh, 11 * z, SoftUi.white(20 * hv * (1 - on) * a));
            int ic = SoftUi.abgr(c(GuiStyles.lerp(0xFFB4B4BC, 0xFFFFFFFF, on)));
            float my = ry + rh / 2;
            if (cats.get(i) == null) {
                GuiStyles.star(dl, px + 14 * z, my, 5 * z, ic);
            } else {
                GuiStyles.icon(dl, cats.get(i), px + 14 * z, my, 5 * z, ic);
            }
            text(dl, SoftUi.fit(names.get(i), false, 7.2f * z, 76 * z), false, px + 27 * z, my + 2.6f * z, 7.2f, 0xFFFFFFFF);
            String n = String.valueOf(counts.get(i));
            text(dl, n, false, px + pw - 9 * z - width(n, false, 6.6f), my + 2.5f * z, 6.6f, GuiStyles.lerp(LABEL2, 0xE6FFFFFF, on));
        }
        if (profile) {
            float py = y + h - 31 * z;
            dl.addLine(x + 12 * z, py - 3 * z, x + 126 * z, py - 3 * z, SoftUi.abgr(c(0x27FFFFFF)), 1);
            profile(dl, x + 12 * z, py + 3 * z, 118 * z, 18 * z);
        }
    }

    private static void profile(ImDrawList dl, float x, float y, float w, float s) {
        ThemeImages.Texture face = TitleScreens.remote("avatar", 64);
        String name = "Player";
        try {
            name = class_310.method_1551().method_1548().method_1676();
        } catch (Throwable ignored) {
            // no account
        }
        if (face != null) {
            dl.addImageRounded(face.id(), x, y, x + s, y + s, 0, 0, 1, 1, SoftUi.abgr(c(0xFFFFFFFF)), 5 * z);
        } else {
            SoftUi.rect(dl, x, y, s, s, s / 2, c(OFF));
            String l = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
            text(dl, l, true, x + (s - width(l, true, 8)) / 2, y + 12 * z, 8, 0xFFFFFFFF);
        }
        SoftUi.outline(dl, x, y, s, s, 5 * z, c(0x2BFFFFFF), 1);
        text(dl, SoftUi.fit(name, true, 7 * z, w - s - 10 * z), true, x + s + 7 * z, y + 8 * z, 7, 0xFFFFFFFF);
        int on = 0;
        for (ClientModule m : PanelView.all()) {
            on += m.isEnabled() ? 1 : 0;
        }
        text(dl, on + " modules on", false, x + s + 7 * z, y + 16.5f * z, 5.8f, LABEL2);
    }

    // ---- top bar ----

    private static void top(Object renderer, ImDrawList dl, float wx, float wy, float ww) {
        float x = wx + 160 * z, y = wy + 13 * z, h = 24 * z, line = Math.max(1, z * 0.6f), right = wx + ww - 14 * z;
        List<String> tabs = SettingsTab.tabs();
        String current = SettingsTab.tab(renderer);
        float used = 0;
        if (tabs.size() > 1) {
            float labels = 0;
            for (String t : tabs) {
                labels += width(label(t), true, 6.6f);
            }
            float pad = Math.max(7 * z, Math.min(18 * z, (right - 32 * z - 98 * z - x - 6 * z - labels) / tabs.size()));
            used = 6 * z + labels + pad * tabs.size();
            SoftUi.rect(dl, x, y, used, h, h / 2, c(0x1FFFFFFF));
            SoftUi.rim(dl, x, y, used, h, h / 2, a, line);
            float tx = x + 3 * z, pillX = tx, pillW = 0;
            for (String t : tabs) {
                float w = width(label(t), true, 6.6f) + pad;
                if (t.equals(current)) {
                    pillX = tx;
                    pillW = w;
                }
                tx += w;
            }
            SoftUi.rect(dl, x + SoftUi.value("sober.tabX", pillX - x, 13), y + 3 * z, SoftUi.value("sober.tabW", pillW, 13), 18 * z, 9 * z, c(0x2AFFFFFF));
            tx = x + 3 * z;
            for (String t : tabs) {
                boolean sel = t.equals(current);
                float w = width(label(t), true, 6.6f) + pad;
                ImGui.setCursorScreenPos(tx, y);
                if (ImGui.invisibleButton("##tab" + t, w, h) && input && !sel) {
                    SoftUi.click();
                    SettingsTab.switchTo(renderer, t);
                }
                boolean over = ImGui.isItemHovered() && input;
                if (over) {
                    SoftUi.hover("sober.tab" + t);
                }
                float hv = SoftUi.anim("sober.tab" + t, over, 8);
                text(dl, label(t), sel, tx + (w - width(label(t), sel, 6.6f)) / 2, y + 14.5f * z, 6.6f, sel ? 0xFFFFFFFF : GuiStyles.lerp(0xDAFFFFFF, 0xFFFFFFFF, hv));
                tx += w;
            }
        }
        // close
        float bx = right - h;
        if (button(dl, "close", bx, y, h, h)) {
            class_310.method_1551().method_1507(null);
        }
        float m = 3.2f * z, cx = bx + h / 2, cy = y + h / 2;
        int w = SoftUi.abgr(c(0xFFFFFFFF));
        dl.addLine(cx - m, cy - m, cx + m, cy + m, w, 1.3f * z);
        dl.addLine(cx + m, cy - m, cx - m, cy + m, w, 1.3f * z);
        // search
        float sr = bx - 6 * z, sw = Math.min(118 * z, sr - (x + used + (used > 0 ? 8 * z : 0)));
        if (sw > 40 * z) {
            search(dl, sr - sw, y, sw, h, line);
        }
    }

    private static String label(String tab) {
        return tab.equals("HUD") ? tab : tab.charAt(0) + tab.substring(1).toLowerCase(Locale.ROOT);
    }

    private static boolean button(ImDrawList dl, String id, float x, float y, float w, float h) {
        ImGui.setCursorScreenPos(x, y);
        boolean hit = ImGui.invisibleButton("##" + id, w, h) && input;
        boolean over = ImGui.isItemHovered() && input;
        if (over) {
            SoftUi.hover("sober." + id);
        }
        SoftUi.rect(dl, x, y, w, h, h / 2, c(0x24FFFFFF));
        SoftUi.rect(dl, x, y, w, h, h / 2, SoftUi.white(26 * a * SoftUi.anim("sober." + id, over, 8)));
        SoftUi.rim(dl, x, y, w, h, h / 2, a, Math.max(1, z * 0.6f));
        return hit;
    }

    private static void search(ImDrawList dl, float x, float y, float w, float h, float line) {
        boolean any = !GuiStyles.SEARCH_BUF.get().isBlank();
        SoftUi.rect(dl, x, y, w, h, h / 2, c(any ? 0x34FFFFFF : 0x24FFFFFF));
        SoftUi.rim(dl, x, y, w, h, h / 2, a, line);
        SoftUi.searchField("sober", dl, x, y, w, h, z, a, input);
    }

    // ---- content ----

    private static void content(Object renderer, float wx, float wy, float ww, float wh, float cx, float cy, float s) {
        float x = wx + 160 * z, w = ww - 174 * z, y = wy + 70 * z, h = wh - 14 * z - 70 * z;
        ImDrawList dl = ImGui.getWindowDrawList();
        int from = dl.getVtxCurrentIdx();
        List<ClientModule> mods = GuiStyles.current();
        String key = GuiStyles.tab + "|" + GuiStyles.SEARCH_BUF.get();
        if (!key.equals(listKey)) {
            listKey = key;
            listTime = System.nanoTime();
            SoftUi.resetScroll("sober.grid");
            if (!GuiStyles.SEARCH_BUF.get().isBlank()) {
                selected = null;
            }
        }
        int on = 0;
        for (ClientModule m : mods) {
            on += m.isEnabled() ? 1 : 0;
        }
        String title = GuiStyles.SEARCH_BUF.get().isBlank() ? GuiStyles.tabTitle() : "\u201C" + GuiStyles.SEARCH_BUF.get().trim() + "\u201D";
        text(dl, SoftUi.fit(title, true, 12 * z, w - 80 * z), true, x, wy + 61 * z, 12, 0xFFFFFFFF);
        String info = on + " on  \u00B7  " + mods.size() + (mods.size() == 1 ? " module" : " modules");
        text(dl, info, false, x + w - width(info, false, 5.8f), wy + 61 * z, 5.8f, LABEL2);
        float drawer = SoftUi.anim("sober.drawer", selected != null, 14);
        if (selected != null) {
            float dy = y + (1 - drawer) * 6 * z;
            SoftUi.rect(dl, x, dy, w, h, 14 * z, c(0x1AFFFFFF));
            SoftUi.rim(dl, x, dy, w, h, 14 * z, a, Math.max(1, z * 0.6f));
            drawerHead(dl, x, dy, w);
        }
        SoftUi.zoom(dl, from, cx, cy, s);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarSize, 1);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);
        int flags = ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse;
        if (selected == null) {
            ImGui.setCursorScreenPos(x, y);
            if (ImGui.beginChild("##sober_grid", w, h, false, flags)) {
                grid(renderer, mods, x, y, w, h);
                SoftUi.zoom(ImGui.getWindowDrawList(), cx, cy, s);
            }
            ImGui.endChild();
        } else {
            float dy = y + 41 * z + (1 - drawer) * 6 * z;
            ImGui.setCursorScreenPos(x + 6 * z, dy);
            if (ImGui.beginChild("##sober_drawer", w - 12 * z, h - 45 * z, false, flags)) {
                ClientModule m = selected;
                float end = SoftRows.draw(renderer, m, 8 * z, 2 * z, w - 28 * z, z, a * drawer, input);
                ImGui.setCursorPos(0, end);
                ImGui.dummy(1, 8 * z);
                SoftUi.scroll("sober.set." + m.id(), 34 * z, input);
                scrollbar(x + w - 9 * z, dy, h - 45 * z);
                SoftUi.zoom(ImGui.getWindowDrawList(), cx, cy, s);
            }
            ImGui.endChild();
        }
        ImGui.popStyleColor();
        ImGui.popStyleVar(2);
    }

    private static void scrollbar(float x, float y, float h) {
        float max = ImGui.getScrollMaxY();
        if (max > 1) {
            float full = h + max, len = Math.max(18 * z, (h - 12 * z) * h / full), at = y + 6 * z + (h - 12 * z - len) * ImGui.getScrollY() / max;
            SoftUi.rect(ImGui.getWindowDrawList(), x, at, 2 * z, len, z, c(0x5AFFFFFF));
        }
    }

    private static void drawerHead(ImDrawList dl, float x, float y, float w) {
        float dw = width("Done", true, 7.4f), bx = x + w - 12 * z - dw;
        ImGui.setCursorScreenPos(bx - 6 * z, y + 6 * z);
        boolean hit = ImGui.invisibleButton("##done", dw + 12 * z, 18 * z) && input, over = ImGui.isItemHovered() && input;
        ClientModule m = selected;
        text(dl, "Done", true, bx, y + 18 * z, 7.4f, GuiStyles.lerp(GuiStyles.lerp(SoftUi.accent(), 0xFFFFFFFF, 0.25f), 0xFFFFFFFF, SoftUi.anim("sober.done", over, 10)));
        float right = bx - 12 * z;
        if (!m.isAction()) {
            right -= 26 * z;
            ImGui.setCursorScreenPos(right, y + 8 * z);
            if (ImGui.invisibleButton("##dtoggle", 24 * z, 14 * z) && input) {
                m.toggle();
                SoftUi.toggled(m.isEnabled());
            }
            SoftUi.toggle(dl, right, y + 8 * z, 24 * z, 14 * z, SoftUi.anim("sober.on" + m.id(), m.isEnabled(), 10), SoftUi.accent(), a);
        }
        text(dl, SoftUi.fit(m.name(), true, 9 * z, right - x - 24 * z), true, x + 12 * z, y + 18 * z, 9, 0xFFFFFFFF);
        text(dl, SoftUi.fit(m.description(), false, 6 * z, w - 24 * z), false, x + 12 * z, y + 30 * z, 6, LABEL2);
        dl.addLine(x + 12 * z, y + 37 * z, x + w - 12 * z, y + 37 * z, SoftUi.abgr(c(0x2AFFFFFF)), 1);
        if (hit) {
            SoftUi.click();
            selected = null;
        }
    }

    private static void grid(Object renderer, List<ClientModule> mods, float x, float y, float w, float h) {
        ImDrawList dl = ImGui.getWindowDrawList();
        if (mods.isEmpty()) {
            String t = GuiStyles.SEARCH_BUF.get().isBlank() ? "Nothing here yet" : "No Results";
            text(dl, t, true, x + (w - width(t, true, 9)) / 2, y + 44 * z, 9, 0xFFFFFFFF);
            String e = SoftUi.fit(GuiStyles.emptyText(), false, 6.6f * z, w - 10 * z);
            text(dl, e, false, x + (w - width(e, false, 6.6f)) / 2, y + 56 * z, 6.6f, LABEL2);
            return;
        }
        float cw = w / 2, rh = 32 * z, scroll = ImGui.getScrollY(), age = (System.nanoTime() - listTime) / 1.0e9f, keep = a;
        for (int i = 0; i < mods.size(); i++) {
            float in = Math.max(0, Math.min(1, (age - i / 2 * 0.04f) / 0.3f));
            in = 1 - (1 - in) * (1 - in) * (1 - in);
            float cy = y + i / 2 * rh - scroll + (1 - in) * 6 * z;
            if (cy + rh < y || cy > y + h) {
                continue;
            }
            a = keep * in;
            card(renderer, dl, mods.get(i), x + i % 2 * cw, cy, cw);
            a = keep;
        }
        ImGui.setCursorPos(0, (mods.size() + 1) / 2 * rh);
        ImGui.dummy(1, 1);
        SoftUi.scroll("sober.grid", 38 * z, input);
        scrollbar(x + w - 2 * z, y, h);
    }

    private static boolean hasSettings(ClientModule m) {
        for (Setting s : m.settings()) {
            if (s.isVisible() && !(m.isAction() && s == m.showInHud())) {
                return true;
            }
        }
        return false;
    }

    private static void card(Object renderer, ImDrawList dl, ClientModule m, float x, float y, float w) {
        ImGui.pushID(m.id());
        ImGui.setCursorScreenPos(x + 3 * z, y);
        boolean hit = ImGui.invisibleButton("##card", w - 6 * z, 30 * z) && input, over = ImGui.isItemHovered() && input;
        boolean right = over && ImGui.isItemClicked(1), middle = over && ImGui.isItemClicked(2);
        ImGui.popID();
        if (over) {
            SoftUi.hover("sober.card" + m.id());
        }
        y += 4 * z;
        float hv = SoftUi.anim("sober.card" + m.id(), over, 12), on = SoftUi.anim("sober.on" + m.id(), m.isEnabled(), 10);
        float bx = x + 3 * z, by = y - z, bw = w - 6 * z, bh = 26 * z, line = Math.max(1, z * 0.6f), lit = Math.max(hv, on * 0.55f);
        SoftUi.rect(dl, bx, by, bw, bh, 10 * z, c(82 << 24 | 0x060608));
        SoftUi.rect(dl, bx + line, by + line, bw - 2 * line, bh - 2 * line, 9 * z, SoftUi.white(a * (6 + on * 11 + hv * 18)));
        SoftUi.outline(dl, bx, by, bw, bh, 10 * z, SoftUi.white(a * (28 + 48 * on + hv * 99)), line);
        light(dl, bx + 14 * z, by + 13 * z, 12 * z, a * (19 + on * 35 + hv * 42));
        if (lit > 0.02f) {
            // a light that wanders along the top edge of active and hovered cards
            double t = System.nanoTime() * 1.0e-9;
            float lx = bx + 14 * z + (bw - 28 * z) * (0.5f + 0.48f * (float) Math.sin(0.91 * t + x / z * 0.01 + y / z * 0.025));
            light(dl, lx, by + z, 8 * z, a * lit * 78);
            SoftUi.rect(dl, lx - 7 * z, by, 14 * z, line, 0, SoftUi.white(a * lit * 167));
        }
        float tx = x + w - 36 * z;
        float textRight = tx - 8 * z;
        boolean settings = hasSettings(m), overChevron = false;
        if (m.isAction()) {
            SoftUi.chevron(dl, x + w - 18 * z, y + 12 * z, 3.6f * z, c(GuiStyles.lerp(LABEL2, 0xFFFFFFFF, hv)), 1.4f * z);
            textRight = x + w - 28 * z;
        } else {
            SoftUi.toggle(dl, tx, y + 5 * z, 24 * z, 14 * z, on, SoftUi.accent(), a);
            if (settings) {
                float mx = ImGui.getMousePosX();
                overChevron = over && mx > tx - 18 * z && mx < tx - 2 * z;
                SoftUi.chevron(dl, tx - 10 * z, y + 12 * z, 3.6f * z, c(overChevron ? 0xFFFFFFFF : GuiStyles.lerp(LABEL3, LABEL2, hv)), 1.4f * z);
                textRight = tx - 18 * z;
            }
        }
        float ix = x + 10 * z, iy = y + 4.5f * z;
        SoftUi.rect(dl, ix, iy, 15 * z, 15 * z, 4.5f * z, c(GuiStyles.lerp(0x38FFFFFF, SoftUi.accent(), on * 0.85f)));
        GuiStyles.icon(dl, m.category(), ix + 7.5f * z, iy + 7.5f * z, 4.6f * z, SoftUi.abgr(c(0xFFFFFFFF)));
        float nx = x + 33 * z;
        String name = SoftUi.fit(m.name(), false, 6.8f * z, Math.max(20 * z, textRight - nx - (m.keybind() == -1 ? 4 : 22) * z));
        text(dl, name, false, nx, y + 10.6f * z, 6.8f, 0xFFFFFFFF);
        float after = nx + width(name, false, 6.8f) + 5 * z;
        if (m.keybind() != -1) {
            String k = new GuiCalls(renderer).keyName(m.keybind()).toUpperCase(Locale.ROOT);
            float kw = Math.max(10 * z, width(k, true, 4.8f) + 7 * z);
            if (after + kw < textRight) {
                SoftUi.rect(dl, after, y + 3.5f * z, kw, 9 * z, 4 * z, c(OFF));
                text(dl, k, true, after + (kw - width(k, true, 4.8f)) / 2, y + 9.8f * z, 4.8f, 0xFFFFFFFF);
                after += kw + 4 * z;
            }
        }
        if (GuiStyleModule.isFavorite(m) && after + 8 * z < textRight) {
            GuiStyles.star(dl, after + 3 * z, y + 8 * z, 3 * z, SoftUi.abgr(c(GuiStyles.lerp(SoftUi.accent(), 0xFFFFFFFF, 0.3f))));
        }
        if (GuiStyleModule.descriptions()) {
            text(dl, SoftUi.fit(m.description(), false, 5.4f * z, textRight - nx), false, nx, y + 19 * z, 5.4f, LABEL2);
        }
        if (hit && ImGui.getIO().getKeyShift()) {
            GuiStyleModule.toggleFavorite(m);
            SoftUi.select();
        } else if (hit && !overChevron) {
            if (m.isAction()) {
                SoftUi.click();
                m.onClick();
            } else {
                m.toggle();
                SoftUi.toggled(m.isEnabled());
            }
        } else if (right || middle || hit) {
            SoftUi.click();
            selected = m;
            SoftUi.forget("sober.drawer");
            SoftUi.anim("sober.drawer", false, 14);
            SoftUi.resetScroll("sober.set." + m.id());
            if (middle) {
                new GuiCalls(renderer).listenForKey(m);
            }
        }
    }
}
