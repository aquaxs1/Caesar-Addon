package net.caesar.addon.advanced.modules;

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
import net.caesar.addon.advanced.mixin.ClickGuiInvoker;

/**
 * The "Settings" and "Browser" tabs of the menu dock (the tabs themselves are added to the client's Tab enum at build
 * time by tools/anubis-1.0/TabFix.java; on Anubis they do not exist and everything stays in the module lists).
 * Client-wide modules move out of the module lists: menu style, Caesar Panel, Font Changer, Performance and the Discord
 * link live here, the HUD modules live in the HUD tab, Hand Pose is always on and Atmosphere is part of Custom Sky.
 */
public final class SettingsTab {
    private static final String TAB_CLASS = "net.anubis.client.gui.ClickGuiRenderer$Tab";
    private static final Set<String> MOVED = Set.of("hud", "radar", "spotify-hud", "keystrokes", "gui-style", "caesar-panel", "performance",
        "performance-mode", "game-font", "caesar-discord", "hand-pose", "atmosphere", "browser");
    private static Boolean available;
    private static Field tabField;
    private static Method switchTab;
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
            render((ClickGuiInvoker) renderer);
        }
    }

    private static void render(ClickGuiInvoker g) {
        float[] card = g.caesar$beginCard("##caesar_settings_card", 1.0f, 1.0f);
        try {
            float w = card[0], h = card[1], top = card[2];
            float u = Math.max(0.75f, ImGui.getIO().getDisplaySizeY() / 720.0f);
            float pad = 24 * u, head = 32 * u;
            ClickGuiInvoker.caesar$title("Settings", pad, top + head * 0.5f, false);
            float bodyY = top + head + 8 * u;
            ImGui.setCursorPos(0, bodyY);
            if (ImGui.beginChild("##caesar_settings_body", w, Math.max(1, h - bodyY - 10 * u), false, 24)) {
                float x = pad, cw = w - pad * 2;
                section(g, "Menu", null, GuiStyleModule.instance(), x, cw);
                section(g, "Caesar Panel", null, CaesarPanelModule.instance(), x, cw);
                section(g, "Font", byId("game-font"), byId("game-font"), x, cw);
                performance(g, x, cw);
                section(g, "Hand Pose", null, byId("hand-pose"), x, cw);
                discord(g, x, cw, u);
                ImGui.dummy(1, 18 * u);
            }
            ImGui.endChild();
        } finally {
            g.caesar$endCard();
        }
    }

    private static void section(ClickGuiInvoker g, String title, ClientModule toggle, ClientModule settings, float x, float w) {
        if (settings == null && toggle == null) {
            return;
        }
        g.caesar$sectionLabel(title, x);
        if (toggle != null) {
            ImGui.pushID("toggle_" + toggle.id());
            g.caesar$moduleToggle(toggle, x, w);
            ImGui.popID();
        }
        if (settings != null) {
            rows(g, settings.settings(), x, w, "set_" + settings.id());
        }
    }

    private static void performance(ClickGuiInvoker g, float x, float w) {
        ClientModule mode = byId("performance-mode"), core = byId("performance");
        if (mode == null && core == null) {
            return;
        }
        g.caesar$sectionLabel("Performance", x);
        if (mode != null) {
            ImGui.pushID("toggle_performance");
            g.caesar$moduleToggle(mode, x, w);
            ImGui.popID();
            rows(g, mode.settings(), x, w, "set_performance_mode");
        }
        if (core != null && (mode == null || core.isEnabled())) {
            rows(g, core.settings(), x, w, "set_performance_core");
        }
    }

    private static void rows(ClickGuiInvoker g, List<Setting> settings, float x, float w, String id) {
        List<Setting> shown = new ArrayList<>(settings);
        if (shown.isEmpty()) {
            return;
        }
        ImGui.pushID(id);
        g.caesar$settingRows(x, w, shown.toArray(new Setting[0]));
        ImGui.popID();
    }

    private static void discord(ClickGuiInvoker g, float x, float w, float u) {
        ClientModule link = byId("caesar-discord");
        if (link == null) {
            return;
        }
        g.caesar$sectionLabel("Discord", x);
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
