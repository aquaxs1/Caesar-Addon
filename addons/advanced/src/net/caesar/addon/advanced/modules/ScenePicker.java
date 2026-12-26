package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import net.anubis.client.module.setting.ModeSetting;

/** Choosing the animated background: a small moving picture of every scene, a click takes it. */
final class ScenePicker {
    private static int turn;

    private ScenePicker() {
    }

    /** Draws the cards from the cursor on, x inside the current window. */
    static void draw(float x, float w, float u) {
        TitleScreenModule m = TitleScreenModule.instance();
        if (m == null) {
            return;
        }
        ModeSetting live = m.live;
        String[] names = LiveScenes.names();
        int cols = w > 460 * u ? 3 : 2;
        float gap = 8 * u, cw = (w - gap * (cols - 1)) / cols, ch = cw * 9 / 16, top = ImGui.getCursorPosY() + 2 * u;
        int[] palette = TitleScreenModule.palette(); // null = every scene in its own colours
        int[] plain = palette == null ? TitlePalette.stops(TitlePalette.MONO) : palette;
        ImDrawList dl = ImGui.getWindowDrawList();
        float s = ImGui.getIO().getDisplayFramebufferScaleX();
        int pw = Math.round(Math.min(480, cw * 1.25f * s)), ph = Math.round(pw * 9 / 16.0f);
        // one card per frame gets a new picture, and the one under the mouse gets it every frame; so the shaders are not all
        // compiled in the same frame either
        turn = (turn + 1) % names.length;
        for (int i = 0; i < names.length; i++) {
            float cx = x + (i % cols) * (cw + gap), cy = top + (i / cols) * (ch + gap);
            ImGui.setCursorPos(cx, cy);
            boolean hit = ImGui.invisibleButton("##scene" + i, cw, ch), over = ImGui.isItemHovered(), sel = live.is(names[i]);
            if (hit && !sel) {
                live.set(names[i]);
                live.notifyChanged();
                SoftUi.select();
            }
            if (!ImGui.isItemVisible()) {
                continue;
            }
            float px = ImGui.getItemRectMinX(), py = ImGui.getItemRectMinY(), r = 9 * u;
            float k = Spring.to("scene.h" + i, over, 0.35f, 0.7f), on = Spring.to("scene.s" + i, sel, 0.35f, 0.8f);
            int first = dl.getVtxCurrentIdx();
            int picture = i == 0 ? 0 : over || i == turn ? LiveScenes.preview(names[i], pw, ph, palette) : LiveScenes.lastPreview(names[i]);
            if (picture != 0) {
                float in = 0.03f * (1 - k);
                dl.addImageRounded(picture, px, py, px + cw, py + ch, in, 1 - in, 1 - in, in, 0xFFFFFFFF, r);
            } else {
                // the style's own picture: just its colours and a small sign
                Glass.gel(dl, px, py, cw, ch, r, 0xFF000000 | plain[2] & 0xFFFFFF, 0xFF000000 | plain[0] & 0xFFFFFF).draw();
                ModuleIcons.draw(dl, "image", px + cw / 2, py + ch * 0.4f, ch * (0.17f + 0.02f * k), 0xB0FFFFFF, Math.max(1, 1.3f * u));
            }
            String label = i == 0 ? "Style's Own" : names[i];
            float em = Math.min(12.5f * u, cw * 0.1f), lw = SoftUi.width(label, true, em) + 14 * u, lh = em * 1.75f;
            SoftUi.rect(dl, px + 6 * u, py + ch - lh - 6 * u, lw, lh, lh / 2, GuiStyles.lerp(0xA0101014, 0xE6000000 | SoftUi.accent() & 0xFFFFFF, Math.max(0, Math.min(1, on))));
            SoftUi.text(dl, label, true, px + 13 * u, py + ch - 6 * u - lh / 2 + em * 0.36f, em, 0xFFFFFFFF);
            SoftUi.outline(dl, px, py, cw, ch, r, GuiStyles.lerp(0x24FFFFFF, SoftUi.accent(), Math.max(0, Math.min(1, on))), Math.max(1, (1 + on) * u));
            SoftUi.zoom(dl, first, px + cw / 2, py + ch / 2, 1 + 0.02f * k);
        }
        int rows = (names.length + cols - 1) / cols;
        ImGui.setCursorPos(x, top + rows * (ch + gap));
        ImGui.dummy(1, 6 * u);
    }
}
