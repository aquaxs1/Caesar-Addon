package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import net.caesar.client.gui.EgyptDraw;

/** Langsam kreisende Sonnenstrahlen hinter der Sonnenscheibe (Sol Invictus). */
final class SunRays {
    private static final int RAYS = 18;
    private static final int COLOR = 0xFFFFC46A;

    private SunRays() {
    }

    static void draw(ImDrawList dl, float x, float y, float r, float scale, float time) {
        float spin = time * 0.035f;
        for (int i = 0; i < RAYS; i++) {
            float a = spin + (float) (i * Math.PI * 2.0 / RAYS);
            boolean longRay = (i & 1) == 0;
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 0.7f + i * 1.3f);
            float inner = r * 1.02f;
            float outer = r * ((longRay ? 1.5f : 1.3f) + 0.06f * pulse);
            float half = (longRay ? 0.06f : 0.045f);
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float cl = (float) Math.cos(a - half), sl = (float) Math.sin(a - half);
            float cr = (float) Math.cos(a + half), sr = (float) Math.sin(a + half);
            int col = EgyptDraw.col(COLOR, (longRay ? 0.16f : 0.1f) * (0.6f + 0.4f * pulse));
            dl.addTriangleFilled(x + cl * inner, y + sl * inner, x + cr * inner, y + sr * inner, x + ca * outer, y + sa * outer, col);
        }
    }
}
