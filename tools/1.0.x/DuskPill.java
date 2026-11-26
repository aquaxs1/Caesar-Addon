package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImFont;
import net.caesar.client.gui.EgyptDraw;

/** Hauptmenue-Knopf als roemische Tabula ansata: Tafel mit Doppelrahmen und zwei Schwalbenschwanz-Griffen. */
final class DuskPill {
    static final int CRIMSON = 0xFFC8404A;
    static final int GOLD = 0xFFF0CB78;
    private static final int SHINE = 0xFFFFF3D6;
    private static final int DARK = 0xFF0B0910;

    private DuskPill() {
    }

    static void frame(MenuFrame c, float x, float y, float w, float h, float hover, float pass, float a) {
        ImDrawList dl = c.bg();
        float s = c.scale();
        float ear = h * 0.42f;
        float line = Math.max(1.0f, s);
        if (hover > 0.01f) {
            float glow = hover * DuskPill.glow(c) * a;
            DuskPill.outline(dl, x, y, w, h, ear, EgyptDraw.col(CRIMSON, 0.12f * glow), 7.0f * s);
            DuskPill.outline(dl, x, y, w, h, ear, EgyptDraw.col(CRIMSON, 0.2f * glow), 3.5f * s);
        }
        DuskPill.fill(dl, x, y, w, h, ear, EgyptDraw.col(DARK, (0.32f + 0.1f * hover) * a));
        if (hover > 0.01f) {
            DuskPill.fill(dl, x, y, w, h, ear, EgyptDraw.col(CRIMSON, 0.14f * hover * a));
        }
        DuskPill.outline(dl, x, y, w, h, ear, EgyptDraw.col(0xFF000000, 0.22f * a), 3.0f * s);
        int edge = EgyptDraw.col(EgyptDraw.mix(CRIMSON, GOLD, hover), (0.75f + 0.25f * hover) * a);
        DuskPill.outline(dl, x, y, w, h, ear, edge, line);
        float in = 4.0f * s;
        dl.addRect(x + in, y + in, x + w - in, y + h - in, EgyptDraw.col(EgyptDraw.mix(CRIMSON, GOLD, hover), (0.22f + 0.2f * hover) * a), 0.0f, 0, line);
        float nail = Math.max(1.3f, 1.7f * s);
        int nailCol = EgyptDraw.col(GOLD, (0.55f + 0.45f * hover) * a);
        dl.addCircleFilled(x - ear * 0.6f, y + h * 0.5f, nail, nailCol, 10);
        dl.addCircleFilled(x + w + ear * 0.6f, y + h * 0.5f, nail, nailCol, 10);
        if (pass >= 0.0f) {
            DuskPill.light(dl, x, y, w, h, ear, s, pass, a);
        }
    }

    static void halo(MenuFrame c, ImFont font, float x, float y, float track, float hover, String label) {
        if (hover <= 0.01f) {
            return;
        }
        float s = c.scale();
        float amount = hover * DuskPill.glow(c);
        for (int ring = 1; ring <= 2; ++ring) {
            for (int i = 0; i < 8; ++i) {
                double angle = (double)i * Math.PI / 4.0;
                float d = (float)ring * 1.8f * s;
                c.spacedText(c.bg(), font, x + (float)Math.cos(angle) * d, y + (float)Math.sin(angle) * d, track, CRIMSON, (ring == 1 ? 0.12f : 0.07f) * amount, label);
            }
        }
    }

    private static float glow(MenuFrame c) {
        return 0.7f + 0.3f * DuskEmblem.breath(c.time());
    }

    private static void light(ImDrawList dl, float x, float y, float w, float h, float ear, float s, float pass, float a) {
        float left = x - ear;
        float span = w + 2.0f * ear;
        float half = span * 0.18f;
        float pad = 5.0f * s;
        float step = 4.0f * s;
        float centre = left - half + pass * (span + half * 2.0f);
        float start = centre - half;
        int strips = (int)Math.ceil(half * 2.0f / step);
        for (int i = 0; i < strips; ++i) {
            float x0 = Math.max((float)Math.round(start + (float)i * step), left - pad);
            float x1 = Math.min((float)Math.round(start + (float)(i + 1) * step), left + span + pad);
            float k = DuskEmblem.smooth(1.0f - Math.abs(start + ((float)i + 0.5f) * step - centre) / half);
            if (k < 0.02f || x1 <= x0) continue;
            dl.pushClipRect(x0, y - pad, x1, y + h + pad, true);
            DuskPill.outline(dl, x, y, w, h, ear, EgyptDraw.col(CRIMSON, 0.28f * k * a), 8.0f * s);
            DuskPill.outline(dl, x, y, w, h, ear, EgyptDraw.col(GOLD, 0.45f * k * a), 4.0f * s);
            DuskPill.outline(dl, x, y, w, h, ear, EgyptDraw.col(SHINE, 0.95f * k * a), Math.max(2.0f, 2.0f * s));
            dl.popClipRect();
        }
    }

    private static void outline(ImDrawList dl, float x, float y, float w, float h, float ear, int color, float thickness) {
        dl.addRect(x, y, x + w, y + h, color, 0.0f, 0, thickness);
        float my = y + h * 0.5f;
        float top = y + h * 0.14f;
        float bottom = y + h * 0.86f;
        dl.addTriangle(x, my, x - ear, top, x - ear, bottom, color, thickness);
        dl.addTriangle(x + w, my, x + w + ear, top, x + w + ear, bottom, color, thickness);
    }

    private static void fill(ImDrawList dl, float x, float y, float w, float h, float ear, int color) {
        dl.addRectFilled(x, y, x + w, y + h, color);
        float my = y + h * 0.5f;
        float top = y + h * 0.14f;
        float bottom = y + h * 0.86f;
        dl.addTriangleFilled(x, my, x - ear, top, x - ear, bottom, color);
        dl.addTriangleFilled(x + w, my, x + w + ear, top, x + w + ear, bottom, color);
    }
}
