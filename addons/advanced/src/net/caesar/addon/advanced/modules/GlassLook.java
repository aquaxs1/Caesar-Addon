package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImDrawFlags;

/**
 * Glass Look (GUI Style setting): menus as glossy glass. The panels get see-through fills (the client's menu blur shows
 * through), a light sheen on the upper part, a bright rim with a highlight along the top edge and a soft diagonal
 * reflection. Made after the glass GUI of Larp Client, drawn with our own code (no files from it).
 * Where the glass shader runs (Glass), the panels are real panes instead: blurred game, bent at the rim, tinted with the
 * colour they would have been filled with.
 * Colours are ImGui ABGR ints; only the alpha byte is changed, so it works for both byte orders.
 */
public final class GlassLook {
    /** The colour of the panel that was filled last and still has to get its pane. */
    private static int waiting;
    private static boolean filled;

    private GlassLook() {
    }

    /** Glass drawn by the shader. */
    public static boolean real() {
        return on() && Glass.ready();
    }

    public static boolean on() {
        return GuiStyleModule.glass();
    }

    private static int white(float a) {
        int v = Math.max(0, Math.min(255, Math.round(a * 255)));
        return (v << 24) | 0xFFFFFF;
    }

    /** The fill colour made see-through (Glass Opacity), or unchanged when the look is off. */
    public static int fill(int color) {
        if (!on()) {
            return color;
        }
        if (Glass.ready()) {
            if (!filled) { // the first colour is the panel's, the next ones belong to parts of it
                filled = true;
                waiting = color;
            }
            return color & 0xFFFFFF;
        }
        float a = ((color >>> 24) & 0xFF) / 255.0f * GuiStyleModule.glassOpacity();
        return (Math.round(a * 255) << 24) | (color & 0xFFFFFF);
    }

    /** Fill for a module tile: a faint white glass pane brighter on hover; null colour when off. */
    public static int tile(int color, float hover) {
        if (!on()) {
            return color;
        }
        return white(0.045f + 0.05f * hover + 0.03f * GuiStyleModule.gloss());
    }

    /** Sheen, rim and reflection over a panel that was just filled. rounding/flags as for addRectFilled. */
    public static void finish(ImDrawList dl, float x1, float y1, float x2, float y2, float rounding, int flags) {
        if (!on() || x2 - x1 < 4 || y2 - y1 < 4) {
            filled = false;
            return;
        }
        if (Glass.ready()) {
            pane(dl, x1, y1, x2 - x1, y2 - y1, rounding, true);
            return;
        }
        float g = GuiStyleModule.gloss(), h = y2 - y1, w = x2 - x1;
        int top = flags == 0 ? ImDrawFlags.RoundCornersTop : flags & ImDrawFlags.RoundCornersTop;
        if (top == 0) {
            top = ImDrawFlags.RoundCornersNone;
        }
        // sheen: stacked bands fade from the top edge downwards
        float sheen = Math.min(h * 0.5f, 160);
        for (int i = 0; i < 4; i++) {
            float k = (i + 1) / 4.0f;
            dl.addRectFilled(x1, y1, x2, y1 + sheen * k, white(0.018f * g + 0.006f), rounding, top);
        }
        // diagonal reflection, clipped to the panel
        dl.pushClipRect(x1, y1, x2, y2, true);
        float s = Math.min(w, h);
        dl.addQuadFilled(x1 + w * 0.10f, y1, x1 + w * 0.10f + s * 0.35f, y1, x1 + w * 0.10f - s * 0.25f, y1 + h, x1 + w * 0.10f - s * 0.60f, y1 + h, white(0.035f * g));
        dl.addQuadFilled(x1 + w * 0.10f + s * 0.45f, y1, x1 + w * 0.10f + s * 0.52f, y1, x1 + w * 0.10f - s * 0.08f, y1 + h, x1 + w * 0.10f - s * 0.15f, y1 + h, white(0.03f * g));
        dl.popClipRect();
        // rim: thin light border, brighter along the top edge, dark hairline inside the bottom
        dl.addRect(x1 + 0.5f, y1 + 0.5f, x2 - 0.5f, y2 - 0.5f, white(0.10f + 0.14f * g), rounding, flags, 1.2f);
        float inset = Math.max(rounding, 6);
        dl.addLine(x1 + inset, y1 + 1.0f, x2 - inset, y1 + 1.0f, white(0.25f + 0.40f * g), 1.4f);
        dl.addLine(x1 + inset, y2 - 1.5f, x2 - inset, y2 - 1.5f, 0x30000000, 1.0f);
    }

    /** Same over the current ImGui window (client cards and classic panels), right after it began. */
    public static void finishWindow(float rounding) {
        if (!on()) {
            return;
        }
        float x = ImGui.getWindowPosX(), y = ImGui.getWindowPosY();
        if (Glass.ready()) {
            if (filled) { // cards have their pane already (behindCard)
                pane(ImGui.getWindowDrawList(), x, y, ImGui.getWindowWidth(), ImGui.getWindowHeight(), rounding, false);
            }
            return;
        }
        finish(ImGui.getWindowDrawList(), x, y, x + ImGui.getWindowWidth(), y + ImGui.getWindowHeight(), rounding, 0);
    }

    /** The pane of a client card, drawn before the card's own header; false when the card needs its old shadow. */
    public static boolean card(float rounding) {
        if (!on() || !Glass.ready() || !filled) {
            return false;
        }
        pane(ImGui.getWindowDrawList(), ImGui.getWindowPosX(), ImGui.getWindowPosY(), ImGui.getWindowWidth(), ImGui.getWindowHeight(), rounding, true);
        return true;
    }

    private static void pane(ImDrawList dl, float x, float y, float w, float h, float r, boolean shadow) {
        int c = filled ? SoftUi.abgr(waiting) : 0xFF141012; // ABGR and ARGB swap with the same step
        filled = false;
        float own = (c >>> 24) / 255.0f, a = GuiStyleModule.liquid() ? own * (0.2f + GuiStyleModule.smoke() * 0.75f) : own * (0.3f + 0.7f * GuiStyleModule.glassOpacity());
        float u = Glass.unit(), gloss = GuiStyleModule.liquid() ? 1 : 0.4f + GuiStyleModule.gloss();
        int rgb = c & 0xFFFFFF, top = Math.round(255 * Math.min(1, a * 0.94f)) << 24 | rgb, bottom = Math.round(255 * Math.min(1, a * 1.08f)) << 24 | rgb;
        dl.pushClipRectFullScreen(); // the shadow lies outside the window
        Glass.pane(dl, x, y, w, h, r).tint(top, bottom).lens(Math.min(30 * u, Math.min(w, h) * 0.4f), 60 * u * GuiStyleModule.bend()).shine(gloss)
            .frost(GuiStyleModule.liquidFrost()).shadow(shadow ? 36 * u : 0, shadow ? 0.45f : 0, 10 * u).alpha(ImGui.getStyle().getAlpha()).draw();
        dl.popClipRect();
    }
}
