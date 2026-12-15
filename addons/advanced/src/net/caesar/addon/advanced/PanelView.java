package net.caesar.addon.advanced;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiWindowFlags;
import java.util.ArrayList;
import java.util.List;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.ModuleRegistry;
import net.caesar.addon.advanced.modules.CaesarPanelModule;
import net.caesar.addon.advanced.modules.SettingsTab;

/**
 * Splits the ClickGUI into an Anubis panel and a Caesar panel. The ClickGUI calls inCategory/all/revision/frame here
 * instead of ModuleRegistry (patched in by tools/anubis-1.0/PanelHook.java, or a mixin in Classic).
 */
public final class PanelView {
    private static boolean caesarView;
    private static boolean pendingCaesar;
    private static long lastFrame;
    private static boolean dragging, pressed;
    private static float pressX, pressY;

    private PanelView() {
    }

    private static int mode() {
        CaesarPanelModule m = CaesarPanelModule.instance();
        return m == null ? CaesarPanelModule.INTEGRATED : m.panelMode();
    }

    public static boolean isCaesar(ClientModule m) {
        return m.getClass().getName().startsWith("net.caesar.addon.") && !(m instanceof CaesarPanelModule);
    }

    public static boolean showingCaesar() {
        return mode() != CaesarPanelModule.INTEGRATED && caesarView;
    }

    public static void setCaesarView(boolean caesar) {
        caesarView = caesar;
    }

    public static void openCaesarNext() {
        pendingCaesar = true;
    }

    private static List<ClientModule> filter(List<ClientModule> in) {
        boolean tabs = SettingsTab.available();
        if (mode() == CaesarPanelModule.INTEGRATED && !tabs) {
            return in;
        }
        List<ClientModule> out = new ArrayList<>(in.size());
        for (ClientModule m : in) {
            if (tabs && SettingsTab.movedOut(m)) {
                continue;
            }
            if (mode() == CaesarPanelModule.INTEGRATED || m instanceof CaesarPanelModule || isCaesar(m) == caesarView) {
                out.add(m);
            }
        }
        return out;
    }

    public static List<ClientModule> inCategory(ModuleCategory c) {
        return filter(ModuleRegistry.inCategory(c));
    }

    public static List<ClientModule> all() {
        return filter(ModuleRegistry.all());
    }

    /** Changes whenever the visible set changes, so the GUI rebuilds its panel list. */
    public static int revision() {
        return ModuleRegistry.revision() * 8 + mode() * 2 + (caesarView ? 1 : 0);
    }

    /** Called at the end of every ClickGUI frame. */
    public static void frame() {
        long now = System.currentTimeMillis();
        int mode = mode();
        if (now - lastFrame > 300L) {
            // the menu just opened: the normal key shows Anubis, the Caesar Panel key shows Caesar
            if (mode == CaesarPanelModule.SEPARATE) {
                caesarView = pendingCaesar;
            }
            pendingCaesar = false;
        }
        lastFrame = now;
        if (mode == CaesarPanelModule.SPLIT) {
            switcher();
        } else if (mode == CaesarPanelModule.SEPARATE) {
            badge();
        }
    }

    private static void switcher() {
        CaesarPanelModule m = CaesarPanelModule.instance();
        float sw = ImGui.getIO().getDisplaySizeX(), sh = ImGui.getIO().getDisplaySizeY();
        float u = Math.max(0.75f, sh / 720.0f);
        String a = "ANUBIS", c = "CAESAR";
        float pad = 14.0f * u, half = Math.max(ImGui.calcTextSizeX(a), ImGui.calcTextSizeX(c)) + pad * 2;
        float w = half * 2 + 6.0f * u, h = ImGui.getFontSize() + 14.0f * u;
        float x = m.switchX() * (sw - w), y = m.switchY() * (sh - h);
        ImGui.setNextWindowPos(x, y);
        ImGui.setNextWindowSize(w, h);
        int flags = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoSavedSettings
            | ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoFocusOnAppearing;
        if (ImGui.begin("##caesar_panel_switch", flags)) {
            ImGui.setCursorPos(0, 0);
            ImGui.invisibleButton("##switch", w, h);
            boolean hovered = ImGui.isItemHovered();
            if (ImGui.isItemActive()) {
                float dx = ImGui.getIO().getMouseDeltaX(), dy = ImGui.getIO().getMouseDeltaY();
                if (!pressed) {
                    pressed = true;
                    pressX = ImGui.getMousePosX();
                    pressY = ImGui.getMousePosY();
                }
                if (dragging || Math.abs(ImGui.getMousePosX() - pressX) + Math.abs(ImGui.getMousePosY() - pressY) > 4.0f) {
                    dragging = true;
                    m.moveSwitch(dx / Math.max(1.0f, sw - w), dy / Math.max(1.0f, sh - h));
                }
            } else if (ImGui.isItemDeactivated()) {
                if (!dragging) {
                    caesarView = ImGui.getMousePosX() >= x + w / 2;
                }
                dragging = false;
                pressed = false;
            }
            ImDrawList dl = ImGui.getWindowDrawList();
            float r = h / 2;
            dl.addRectFilled(x, y, x + w, y + h, 0xE0140F0C, r);
            dl.addRect(x, y, x + w, y + h, hovered ? 0xC078CBF0 : 0x60FFFFFF, r, 0, 1.0f);
            float kx = caesarView ? x + w - half - 3 * u : x + 3 * u;
            dl.addRectFilled(kx, y + 3 * u, kx + half, y + h - 3 * u, caesarView ? 0xFF4A40C8 : 0xFF5A5A5A, r - 3 * u);
            float ty = y + (h - ImGui.getFontSize()) / 2;
            dl.addText(x + 3 * u + (half - ImGui.calcTextSizeX(a)) / 2, ty, caesarView ? 0xA0FFFFFF : 0xFFFFFFFF, a);
            dl.addText(x + w - half - 3 * u + (half - ImGui.calcTextSizeX(c)) / 2, ty, caesarView ? 0xFFFFFFFF : 0xA0FFFFFF, c);
        }
        ImGui.end();
    }

    private static void badge() {
        if (!caesarView) {
            return;
        }
        String t = "CAESAR PANEL";
        float sw = ImGui.getIO().getDisplaySizeX();
        float u = Math.max(0.75f, ImGui.getIO().getDisplaySizeY() / 720.0f);
        float w = ImGui.calcTextSizeX(t) + 24 * u, h = ImGui.getFontSize() + 10 * u, x = (sw - w) / 2, y = 8 * u;
        ImDrawList dl = ImGui.getForegroundDrawList();
        dl.addRectFilled(x, y, x + w, y + h, 0xE04A40C8, h / 2);
        dl.addText(x + 12 * u, y + 5 * u, 0xFFFFFFFF, t);
    }
}
