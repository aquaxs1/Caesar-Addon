package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;

/**
 * The Performance Mode switch on the title screen: a lightning button at the bottom of the right-hand edge dock (move
 * the mouse to the right edge). The same switch is in the Settings tab of the ClickGUI.
 */
public final class PerformanceTitleButton {

    private PerformanceTitleButton() {
    }

    /** Extra room the dock reserves at its bottom for the button: one more slot after a group divider. */
    public static float dockRoom() {
        PerformanceModeModule m = PerformanceModeModule.instance();
        return m != null && PerformanceModeModule.showTitleButton() ? 66.0f : 0.0f;
    }

    /**
     * Drawn after the edge dock (PerformanceDockMixin) into the dock's own draw list, with the dock's own layout:
     * open is its slide-out state 0..1, groups its icon groups.
     */
    public static void dock(Object ctx, float open, java.util.List<?> groups) {
        PerformanceModeModule m = PerformanceModeModule.instance();
        float room = dockRoom();
        if (m == null || room == 0.0f || groups == null || groups.isEmpty()) {
            return;
        }
        float w, h, s, mx, my;
        boolean clicked;
        ImDrawList dl;
        try {
            Class<?> c = ctx.getClass();
            w = (float) c.getMethod("width").invoke(ctx);
            h = (float) c.getMethod("height").invoke(ctx);
            s = (float) c.getMethod("scale").invoke(ctx);
            mx = (float) c.getMethod("mouseX").invoke(ctx);
            my = (float) c.getMethod("mouseY").invoke(ctx);
            clicked = (boolean) c.getMethod("clicked").invoke(ctx);
            dl = (ImDrawList) c.getMethod("bg").invoke(ctx);
        } catch (Throwable e) {
            return;
        }
        float o = Math.max(0.0f, Math.min(1.0f, open));
        float e = 1.0f - (1.0f - o) * (1.0f - o) * (1.0f - o);
        if (e <= 0.01f || dl == null) {
            return;
        }
        int items = 0;
        for (Object g : groups) {
            items += g instanceof java.util.Collection<?> col ? col.size() : 0;
        }
        int g = groups.size();
        float dockW = 58.0f * s;
        float dockH = ((items - g) * 44.0f + (g - 1) * 66.0f) * s + (48.0f + room) * s;
        float top = (h - dockH) * 0.5f;
        float cx = w - dockW * e + dockW * 0.5f, cy = top + dockH - 24.0f * s;
        // divider like the dock's own group separators
        float dy = cy - 33.0f * s;
        dl.addLine(cx - 12 * s, dy, cx + 12 * s, dy, alpha(0xFFB7AE80, 0.35f * e), Math.max(1.0f, s));
        dl.addCircleFilled(cx, dy, 1.6f * s, alpha(0xFFB7AE80, 0.6f * e), 8);
        float r = 17.0f * s;
        boolean hover = (mx - cx) * (mx - cx) + (my - cy) * (my - cy) <= r * r;
        if (hover && clicked) {
            m.toggle();
        }
        boolean on = m.isEnabled();
        if (hover) {
            dl.addCircleFilled(cx, cy, r, alpha(0xFFFFFFFF, 0.08f * e), 24);
        }
        int bolt = on ? alpha(0xFF3CC8F0, e) : alpha(hover ? 0xFFE8E2E2 : 0xFFA9A0A0, e);
        float k = 10.0f * s;
        float[] px = {0.15f, -0.55f, -0.05f, -0.25f, 0.55f, 0.05f, 0.25f};
        float[] py = {-1.0f, 0.12f, 0.12f, 1.0f, -0.18f, -0.18f, -1.0f};
        for (int i = 0; i < px.length; i++) {
            int j = (i + 1) % px.length;
            dl.addLine(cx + px[i] * k, cy + py[i] * k, cx + px[j] * k, cy + py[j] * k, bolt, Math.max(1.4f, 1.6f * s));
        }
        if (on) {
            dl.addTriangleFilled(cx + 0.15f * k, cy - k, cx - 0.55f * k, cy + 0.12f * k, cx + 0.05f * k, cy - 0.18f * k, bolt);
            dl.addTriangleFilled(cx - 0.25f * k, cy + k, cx + 0.55f * k, cy - 0.18f * k, cx - 0.05f * k, cy + 0.12f * k, bolt);
        }
        dl.addCircleFilled(cx + 11 * s, cy + 11 * s, 3.2f * s, on ? alpha(0xFF6BD96B, e) : alpha(0xFF4A4244, e), 12);
        if (hover) {
            String tip = on ? "Performance Mode: On (click to turn off)" : "Performance Mode: Off (click to turn on)";
            try {
                ctx.getClass().getMethod("tooltip", String.class, float.class, float.class).invoke(ctx, tip, cx - r, cy);
            } catch (Throwable ex) {
                ImGui.setTooltip(tip);
            }
        }
    }

    private static int alpha(int abgr, float a) {
        int al = Math.round(((abgr >>> 24) & 0xFF) * Math.max(0.0f, Math.min(1.0f, a)));
        return (al << 24) | (abgr & 0x00FFFFFF);
    }

    /** Old top-left pill, removed in 2.2.2: the switch lives in the edge dock and in the Settings tab. */
    public static void render() {
    }
}
