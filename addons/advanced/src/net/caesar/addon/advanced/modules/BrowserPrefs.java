package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.type.ImString;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;

/** Third page of the browser's side sheet: its settings, the same ones as on the Settings page of the menu. */
final class BrowserPrefs {
    private static final ImString HOME = new ImString(512);
    private static boolean typing;
    private static float wx, wy, w, z, a, y;

    private BrowserPrefs() {
    }

    /** Draws the rows into the scrolling child window; returns their height. */
    static float draw(BrowserScreen s, float width, float unit, float alpha) {
        BrowserModule m = BrowserModule.instance();
        if (m == null) {
            return 0;
        }
        ImDrawList dl = ImGui.getWindowDrawList();
        wx = ImGui.getWindowPosX();
        wy = ImGui.getWindowPosY() - ImGui.getScrollY();
        w = width;
        z = unit;
        a = alpha;
        y = 0;
        title(dl, "Search and new tabs");
        choice(dl, m.search, "Search engine");
        choice(dl, m.newTab, "New tabs show");
        if (m.home.isVisible()) {
            home(dl, m);
        }
        if (m.live.isVisible()) {
            toggle(dl, m.live, "Live background", "Moves behind the start page");
        }
        title(dl, "Opening and closing");
        toggle(dl, m.lastTabs, "Open the last tabs again", "After the game was closed");
        toggle(dl, m.keepOpen, "Keep pages open on Esc", "Music and videos go on while you play");
        toggle(dl, m.showChat, "Chat beside the page", null);
        title(dl, "Privacy");
        toggle(dl, m.history, "Save the history", "Only on this computer");
        y += 8 * z;
        float x = wx + 6 * z, bw = (w - 20 * z) / 2, h = 32 * z;
        if (BrowserUi.pill(dl, "##web_forget", "Clear history", x, wy + y, bw, h, false, a)) {
            BrowserPanels.askClearHistory();
        }
        if (BrowserUi.pill(dl, "##web_cookies", "Clear cookies", x + bw + 8 * z, wy + y, bw, h, false, a)) {
            BrowserPanels.askClearCookies(s);
        }
        return y + h + 10 * z;
    }

    private static void title(ImDrawList dl, String text) {
        BrowserUi.text(dl, text, true, wx + 12 * z, wy + y + (y == 0 ? 14 : 22) * z, 12.4f * z, BrowserUi.white(0.6f * a));
        y += (y == 0 ? 28 : 36) * z;
    }

    private static void label(ImDrawList dl, String text, String more, float h, float room) {
        float cy = wy + y + h / 2;
        BrowserUi.text(dl, SoftUi.fit(text, false, 13.2f * z, room), false, wx + 12 * z, more == null ? cy : cy - 7.5f * z, 13.2f * z, BrowserUi.white(0.95f * a));
        if (more != null) {
            BrowserUi.text(dl, SoftUi.fit(more, false, 11.4f * z, room), false, wx + 12 * z, cy + 8.5f * z, 11.4f * z, BrowserUi.white(0.48f * a));
        }
    }

    private static void toggle(ImDrawList dl, BooleanSetting b, String text, String more) {
        float h = (more == null ? 38 : 44) * z, tw = 36 * z, th = 20 * z;
        boolean hit = BrowserUi.row(dl, "##pref_" + text, wx, wy + y, w, h, false, a) == 1;
        if (hit) {
            b.set(!b.get());
        }
        label(dl, text, more, h, w - tw - 36 * z);
        float on = Spring.to("web.pref_" + text, b.get(), 0.32f, 0.78f);
        LiquidPanel.toggle(dl, wx + w - tw - 12 * z, wy + y + (h - th) / 2, tw, th, on, 28 * on * (1 - on), SoftUi.accent(), a);
        y += h;
    }

    private static void choice(ImDrawList dl, ModeSetting m, String text) {
        float h = 38 * z, em = 13 * z, vw = Math.min(w * 0.5f, SoftUi.width(m.get(), false, em));
        if (BrowserUi.row(dl, "##pref_" + text, wx, wy + y, w, h, false, a) == 1) {
            BrowserPanels.choose(m, wx + w, wy + y + h + 2 * z);
        }
        label(dl, text, null, h, w - vw - 52 * z);
        float right = wx + w - 14 * z, cy = wy + y + h / 2;
        ModuleIcons.draw(dl, "down", right - 4 * z, cy, 4.4f * z, BrowserUi.white(0.7f * a), 1.5f * z);
        BrowserUi.text(dl, SoftUi.fit(m.get(), false, em, vw + z), false, right - 16 * z - vw, cy, em, BrowserUi.white(0.7f * a));
        y += h;
    }

    /** Address of the home page; taken over when the field is left. */
    private static void home(ImDrawList dl, BrowserModule m) {
        float h = 32 * z, x = wx + 6 * z, fw = w - 12 * z;
        if (!typing) {
            HOME.set(m.home.get());
        }
        Glass.tile(dl, x, wy + y, fw, h, h / 2).tint(0x1CFFFFFF, 0x12FFFFFF).edge(0x26FFFFFF).mouse(0.4f).alpha(a).draw();
        BrowserUi.input("##web_home", "Address of your home page", HOME, x + 14 * z, wy + y, fw - 28 * z, h, 13 * z, a, false);
        boolean now = ImGui.isItemActive();
        if (typing && !now) {
            m.home.set(HOME.get().strip());
        }
        typing = now;
        y += h + 6 * z;
    }
}
