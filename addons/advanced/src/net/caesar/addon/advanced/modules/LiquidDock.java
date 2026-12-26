package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;

/**
 * The dock of the style Liquid Glass: a glass capsule at the bottom with the menu's tabs. The pill under the open tab is
 * liquid: its front edge runs ahead and its back edge follows, so it stretches on the way and settles.
 */
final class LiquidDock {
    private static final Spring LEFT = new Spring(0), RIGHT = new Spring(0), RISE = new Spring(0);
    private static int lastFrame = -10;
    private static boolean placed;
    private static Method drawIcon;
    private static boolean noIcon;

    private LiquidDock() {
    }

    /** Height the dock needs at the bottom of the screen, in units. */
    static final float ROOM = 82;

    static void draw(Object renderer, float alpha) {
        float sw = ImGui.getIO().getDisplaySizeX(), sh = ImGui.getIO().getDisplaySizeY(), z = LiquidPanel.scale(sw, sh);
        List<String> tabs = SettingsTab.tabs();
        if (tabs.isEmpty()) {
            return;
        }
        int frame = ImGui.getFrameCount();
        if (frame - lastFrame > 2 || frame < lastFrame) {
            RISE.jump(0);
            placed = false;
        }
        lastFrame = frame;
        float rise = RISE.once(1, 0.5f, 0.72f), a = Math.min(1, Math.max(0, rise)) * alpha;
        String current = SettingsTab.tab(renderer);
        float pad = 6 * z, side = 19 * z, icon = 9 * z, gap = 10 * z, h = 54 * z, em = 15 * z;
        float[] w = new float[tabs.size()];
        float full = pad * 2;
        for (int i = 0; i < w.length; i++) {
            w[i] = side * 2 + icon * 2 + gap + SoftUi.width(label(tabs.get(i)), true, em);
            full += w[i];
        }
        boolean small = full > sw * 0.96f;
        if (small) { // narrow window: only the open tab keeps its name
            full = pad * 2;
            for (int i = 0; i < w.length; i++) {
                w[i] = tabs.get(i).equals(current) ? w[i] : side * 1.4f + icon * 2;
                full += w[i];
            }
        }
        float x = Math.round((sw - full) / 2), y = Math.round(sh - h - 24 * z + (1 - rise) * 90 * z), m = 44 * z;
        ImGui.setNextWindowPos(x - m, y - m);
        ImGui.setNextWindowSize(full + m * 2, h + m * 2);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        boolean open = ImGui.begin("##liquid_dock", ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoScrollWithMouse);
        ImGui.popStyleVar();
        if (open) {
            ImDrawList dl = ImGui.getWindowDrawList();
            Glass.pane(dl, x, y, full, h, h / 2).tint(LiquidPanel.smoke(0x9412141A), LiquidPanel.smoke(0xA80A0B10)).lens(20 * z, 40 * z * GuiStyleModule.bend())
                .shadow(30 * z, 0.42f, 8 * z).alpha(a).draw();
            float tx = pad, from = 0, to = 0;
            for (int i = 0; i < w.length; i++) {
                if (tabs.get(i).equals(current)) {
                    from = tx;
                    to = tx + w[i];
                }
                tx += w[i];
            }
            if (!placed && to > 0) {
                placed = true;
                LEFT.jump(from / z);
                RIGHT.jump(to / z);
            }
            float[] pill = LiquidPanel.stretch(LEFT, RIGHT, from / z, to / z);
            float px = x + pill[0] * z, pw = (pill[1] - pill[0]) * z, squash = Math.min(5 * z, Math.max(0, pw - (to - from)) * 0.05f);
            Glass.gel(dl, px, y + pad + squash, pw, h - pad * 2 - squash * 2, (h - pad * 2) / 2 - squash, 0x40FFFFFF, 0x24FFFFFF).alpha(a).draw();
            tx = x + pad;
            for (int i = 0; i < w.length; i++) {
                String tab = tabs.get(i);
                boolean sel = tab.equals(current);
                ImGui.setCursorScreenPos(tx, y);
                if (ImGui.invisibleButton("##dock" + tab, w[i], h) && !sel) {
                    SoftUi.select();
                    ClickFx.ring(ImGui.getMousePosX(), ImGui.getMousePosY(), 0xFFFFFFFF, 30 * z, 0.4f);
                    SettingsTab.switchTo(renderer, tab);
                }
                boolean over = ImGui.isItemHovered();
                if (over) {
                    SoftUi.hover("dock." + tab);
                }
                float hv = Spring.to("dock.h" + tab, over && !sel, 0.28f, 0.7f), on = Spring.to("dock.o" + tab, sel, 0.3f, 1);
                float dip = Spring.to("dock.p" + tab, ImGui.isItemActive(), 0.22f, 0.6f);
                int col = SoftUi.fade(GuiStyles.lerp(0xB8FFFFFF, 0xFFFFFFFF, Math.max(on, hv)), a);
                int start = dl.getVtxCurrentIdx();
                boolean named = !small || sel;
                float cx = named ? tx + side + icon : tx + w[i] / 2, cy = y + h / 2;
                icon(renderer, dl, tab, cx, cy, icon, col, SoftUi.fade(GuiStyles.lerp(SoftUi.accent(), 0xFFFFFFFF, 0.25f), a));
                if (named) {
                    SoftUi.text(dl, label(tab), true, tx + side + icon * 2 + gap, cy + em * 0.36f, em, col);
                }
                SoftUi.zoom(dl, start, tx + w[i] / 2, cy, 1 + 0.05f * hv - 0.07f * dip);
                tx += w[i];
            }
        }
        ImGui.end();
    }

    static String label(String tab) {
        return tab.equals("HUD") ? tab : tab.charAt(0) + tab.substring(1).toLowerCase(Locale.ROOT);
    }

    /** The menu's own dock icons (some come from GuiStyles.dockIcon through its mixin). */
    private static void icon(Object renderer, ImDrawList dl, String tab, float x, float y, float r, int argb, int accent) {
        if (!noIcon) {
            try {
                if (drawIcon == null) {
                    for (Method m : renderer.getClass().getDeclaredMethods()) {
                        if (m.getName().equals("drawDockIcon") && m.getParameterCount() == 7) {
                            m.setAccessible(true);
                            drawIcon = m;
                        }
                    }
                }
                if (drawIcon != null) {
                    for (Object c : drawIcon.getParameterTypes()[1].getEnumConstants()) {
                        if (((Enum<?>) c).name().equals(tab)) {
                            drawIcon.invoke(null, dl, c, x, y, r, SoftUi.abgr(argb), SoftUi.abgr(accent));
                            return;
                        }
                    }
                }
            } catch (Throwable t) {
                noIcon = true;
            }
        }
        if (!GuiStyles.dockIcon(dl, tab, x, y, r, SoftUi.abgr(argb), SoftUi.abgr(accent))) {
            dl.addCircle(x, y, r * 0.8f, SoftUi.abgr(argb), 0, Math.max(1, r * 0.18f));
        }
    }
}
