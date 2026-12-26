package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.Setting;

/**
 * The "Settings" and "Browser" tabs of the menu dock (the tabs themselves are added to the client's Tab enum at build
 * time by tools/anubis-1.0/TabFix.java; on Anubis they do not exist and everything stays in the module lists).
 * Client-wide modules move out of the module lists: menu style, Caesar Panel, Font Changer, Performance and the Discord
 * link live here, the HUD modules live in the HUD tab, Hand Pose is always on and Atmosphere is part of Custom Sky.
 */
public final class SettingsTab {
    private static final String TAB_CLASS = "net.anubis.client.gui.ClickGuiRenderer$Tab";
    private static final Set<String> MOVED = Set.of("hud", "radar", "spotify-hud", "keystrokes", "anticheat-status", "gui-style", "title-screen", "caesar-panel", "performance",
        "performance-mode", "game-font", "caesar-discord", "hand-pose", "atmosphere", "browser", "autosave-config");
    private static Boolean available;
    private static Field tabField;
    private static Method switchTab;
    private static List<String> tabNames;
    private static boolean listening;
    private static int ticks;

    private SettingsTab() {
    }

    /** True when the client has the Settings tab (the Caesar Client; not the Anubis addons). */
    public static boolean available() {
        Boolean a = available;
        if (a == null) {
            try {
                Class<?> t = Class.forName(TAB_CLASS);
                boolean found = false;
                for (Object c : t.getEnumConstants()) {
                    found |= "SETTINGS".equals(((Enum<?>) c).name());
                }
                a = found;
            } catch (Throwable e) {
                a = false;
            }
            available = a;
        }
        return a;
    }

    public static boolean movedOut(ClientModule m) {
        return MOVED.contains(m.id());
    }

    /** Hand Pose has no switch any more: it is kept on. */
    public static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        TickEvent.TYPE.listen(SettingsTab.class, e -> {
            if (++ticks % 40 == 0 && available()) {
                ClientModule hands = byId("hand-pose");
                if (hands != null && !hands.isEnabled()) {
                    hands.setEnabled(true);
                }
                // Atmosphere is part of Custom Sky now: a running Atmosphere moves under Custom Sky
                ClientModule atm = byId("atmosphere");
                CustomSkyModule sky = ModuleRegistry.get(CustomSkyModule.class);
                if (atm != null && atm.isEnabled() && sky != null && !sky.isEnabled()) {
                    sky.adoptAtmosphere();
                }
            }
        });
    }

    public static ClientModule byId(String id) {
        for (ClientModule m : ModuleRegistry.all()) {
            if (id.equals(m.id())) {
                return m;
            }
        }
        return null;
    }

    /** The name of the open dock tab, or "" when it cannot be read. */
    public static String tab(Object renderer) {
        try {
            if (tabField == null) {
                Field f = renderer.getClass().getDeclaredField("tab");
                f.setAccessible(true);
                tabField = f;
            }
            Object t = tabField.get(renderer);
            return t == null ? "" : ((Enum<?>) t).name();
        } catch (Throwable e) {
            return "";
        }
    }

    /** Names of the menu's dock tabs in their order; empty when they cannot be switched from here. */
    static List<String> tabs() {
        if (tabNames == null) {
            List<String> l = new ArrayList<>();
            try {
                for (Object c : Class.forName(TAB_CLASS).getEnumConstants()) {
                    l.add(((Enum<?>) c).name());
                }
            } catch (Throwable ignored) {
                // another ClickGUI: its own dock stays
            }
            tabNames = List.copyOf(l);
        }
        return tabNames;
    }

    public static void switchTo(Object renderer, String name) {
        try {
            Class<?> t = Class.forName(TAB_CLASS);
            if (switchTab == null) {
                Method m = renderer.getClass().getDeclaredMethod("switchTab", t);
                m.setAccessible(true);
                switchTab = m;
            }
            for (Object c : t.getEnumConstants()) {
                if (name.equals(((Enum<?>) c).name())) {
                    switchTab.invoke(renderer, c);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Called every menu frame before the dock (GuiStyleMixin). */
    public static void frame(Object renderer) {
        String tab = tab(renderer);
        if ("BROWSER".equals(tab)) {
            switchTo(renderer, "MODULES");
            BrowserModule b = BrowserModule.instance();
            if (b != null) {
                b.onClick();
            }
        } else if ("SETTINGS".equals(tab)) {
            render(new GuiCalls(renderer));
        }
    }

    static final String[] PAGES = {"General", "Panel", "Background", "Widgets"};
    private static int page;
    private static boolean wide;

    /** Width of the card while the Settings page draws it (GuiStyleMixin on beginCard); other cards keep theirs. */
    public static float cardWidth(float normal) {
        if (!wide) {
            return normal;
        }
        float sw = ImGui.getIO().getDisplaySizeX(), sh = ImGui.getIO().getDisplaySizeY();
        float u = Math.max(0.75f, sh / 720.0f);
        return Math.max(normal, Math.min(sw - 56 * u, Math.min(sw * 0.9f, 1120 * u)));
    }

    private static void render(GuiCalls g) {
        wide = true;
        float[] card;
        try {
            card = g.beginCard("##caesar_settings_card", 1.0f, 1.0f);
        } finally {
            wide = false;
        }
        try {
            float w = card[0], h = card[1], top = card[2];
            float u = Math.max(0.75f, ImGui.getIO().getDisplaySizeY() / 720.0f);
            float pad = 28 * u, head = 32 * u;
            g.title("Settings", pad, top + head * 0.5f);
            float tabsY = top + head + 14 * u;
            tabs(pad, tabsY, w - pad * 2, u);
            float bodyY = tabsY + 34 * u + 12 * u;
            float bodyH = Math.max(1, h - bodyY - 12 * u), gap = 22 * u, colW = (w - pad * 2 - gap) / 2;
            ImDrawList dl = ImGui.getWindowDrawList();
            float wx = ImGui.getWindowPosX(), wy = ImGui.getWindowPosY();
            dl.addLine(wx + pad + colW + gap / 2, wy + bodyY + 8 * u, wx + pad + colW + gap / 2, wy + bodyY + bodyH - 8 * u, 0x14FFFFFF);
            for (int col = 0; col < 2; col++) {
                ImGui.setCursorPos(pad - 6 * u + col * (colW + gap), bodyY);
                if (ImGui.beginChild("##caesar_settings_col" + page + "_" + col, colW + 12 * u, bodyH, false, 24)) {
                    MenuAnimationModule.beginChildWindow();
                    float x = 6 * u, cw = colW;
                    column(g, page, col, x, cw, u);
                    ImGui.dummy(1, 18 * u);
                    g.scroll("settings" + page + "_" + col);
                    MenuAnimationModule.endWindow();
                }
                ImGui.endChild();
            }
        } finally {
            g.endCard();
        }
    }

    /** The page tabs at the top: General, Panel, Background, Widgets. */
    private static void tabs(float x, float y, float w, float u) {
        ImDrawList dl = ImGui.getWindowDrawList();
        float wx = ImGui.getWindowPosX(), wy = ImGui.getWindowPosY(), h = 34 * u, gap = 8 * u;
        if (LiquidWidgets.on()) {
            ImGui.setCursorPos(x, y);
            int hit = LiquidWidgets.tabs("##settings_page", PAGES, page, w, h);
            page = hit < 0 ? page : hit;
            return;
        }
        int accent = net.anubis.client.gui.GuiPalette.accent();
        dl.addRectFilled(wx + x, wy + y, wx + x + w, wy + y + h, 0x18FFFFFF, h / 2);
        float tw = (w - 8 * u - gap * (PAGES.length - 1)) / PAGES.length, tx = x + 4 * u;
        for (int i = 0; i < PAGES.length; i++) {
            ImGui.setCursorPos(tx, y + 3 * u);
            if (ImGui.invisibleButton("##settings_page" + i, tw, h - 6 * u)) {
                page = i;
            }
            boolean hover = ImGui.isItemHovered(), sel = i == page;
            float sx = wx + tx, sy = wy + y + 3 * u;
            if (sel) {
                dl.addRectFilled(sx, sy, sx + tw, sy + h - 6 * u, accent, (h - 6 * u) / 2);
            } else if (hover) {
                dl.addRectFilled(sx, sy, sx + tw, sy + h - 6 * u, 0x14FFFFFF, (h - 6 * u) / 2);
            }
            String label = PAGES[i];
            float lw = ImGui.calcTextSizeX(label);
            dl.addText(sx + (tw - lw) / 2, sy + (h - 6 * u - ImGui.getFontSize()) / 2, sel ? 0xFFFFFFFF : hover ? 0xFFF4F2F2 : 0xFFB4ACAC, label);
            tx += tw + gap;
        }
    }

    private static void column(GuiCalls g, int page, int col, float x, float w, float u) {
        TitleScreenModule t = TitleScreenModule.instance();
        switch (page) {
            case 1 -> {
                if (col == 0) {
                    section(g, "Menu", null, GuiStyleModule.instance(), x, w);
                } else {
                    section(g, "Caesar Panel", null, CaesarPanelModule.instance(), x, w);
                }
            }
            case 2 -> {
                if (t == null) {
                    return;
                }
                if (col == 0) {
                    group(g, "Title Screen", x, w, t.style, t.larpGate, t.larpScene, t.weather, t.palette, t.menuBackdrop, t.glide, t.quickJoin);
                    if (!t.style.is(TitleScreenModule.PICTURE)) {
                        g.sectionLabel("Live Background", x);
                        ScenePicker.draw(x, w, u);
                        g.settingRows(x, w, t.liveQuality);
                    }
                } else {
                    group(g, "Own Background", x, w, t.customBackground, t.backgroundImage, t.chooseImage, t.openBackgrounds, t.reloadBackgrounds,
                        t.backgroundDim, t.backgroundMotion);
                    group(g, "Buttons", x, w, t.customButtons, t.buttonColor, t.buttonHover, t.buttonText, t.buttonBorder, t.buttonOpacity, t.buttonRound);
                }
            }
            case 3 -> {
                if (t == null) {
                    return;
                }
                if (col == 0) {
                    group(g, "Widgets", x, w, t.widgets, t.wClock, t.wMusic, t.wVisualizer, t.wWeather, t.weatherCity, t.wSystem, t.wBlock, t.block);
                } else {
                    group(g, "Look", x, w, t.widgetColor, t.widgetOpacity, t.widgetBorder, t.widgetAccent);
                    group(g, "Layout", x, w, t.moveWidgets, t.resetWidgets);
                }
            }
            default -> {
                if (col == 0) {
                    section(g, "Font", byId("game-font"), byId("game-font"), x, w);
                    section(g, "Hand Pose", null, byId("hand-pose"), x, w);
                } else {
                    performance(g, x, w);
                    section(g, "Autosave Config", byId("autosave-config"), null, x, w);
                    section(g, "Browser", null, BrowserModule.engine() ? byId("browser") : null, x, w);
                    discord(g, x, w, u);
                }
            }
        }
    }

    private static void group(GuiCalls g, String title, float x, float w, Setting... settings) {
        g.sectionLabel(title, x);
        ImGui.pushID("grp_" + title);
        g.settingRows(x, w, settings);
        ImGui.popID();
    }

    private static void section(GuiCalls g, String title, ClientModule toggle, ClientModule settings, float x, float w) {
        if (settings == null && toggle == null) {
            return;
        }
        g.sectionLabel(title, x);
        if (toggle != null) {
            ImGui.pushID("toggle_" + toggle.id());
            g.moduleToggle(toggle, x, w);
            ImGui.popID();
        }
        if (settings != null) {
            rows(g, settings.settings(), x, w, "set_" + settings.id());
        }
    }

    private static void performance(GuiCalls g, float x, float w) {
        ClientModule mode = byId("performance-mode"), core = byId("performance");
        if (mode == null && core == null) {
            return;
        }
        g.sectionLabel("Performance", x);
        if (mode != null) {
            ImGui.pushID("toggle_performance");
            g.moduleToggle(mode, x, w);
            ImGui.popID();
            rows(g, mode.settings(), x, w, "set_performance_mode");
        }
        if (core != null && (mode == null || core.isEnabled())) {
            rows(g, core.settings(), x, w, "set_performance_core");
        }
    }

    private static void rows(GuiCalls g, List<Setting> settings, float x, float w, String id) {
        List<Setting> shown = new ArrayList<>(settings);
        if (shown.isEmpty()) {
            return;
        }
        ImGui.pushID(id);
        g.settingRows(x, w, shown.toArray(new Setting[0]));
        ImGui.popID();
    }

    private static void discord(GuiCalls g, float x, float w, float u) {
        ClientModule link = byId("caesar-discord");
        if (link == null) {
            return;
        }
        g.sectionLabel("Discord", x);
        float y = ImGui.getCursorPosY() + 6 * u, bh = 40 * u;
        ImGui.setCursorPos(x, y);
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.FrameRounding, 10 * u);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.Button, 0xFFF26558);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.ButtonHovered, 0xFFF4776B);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.ButtonActive, 0xFFD9564A);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, 0xFFFFFFFF);
        if (ImGui.button("Join the Discord for latest updates##caesar_discord", w, bh)) {
            link.onClick();
        }
        ImGui.popStyleColor(4);
        ImGui.popStyleVar();
    }
}
