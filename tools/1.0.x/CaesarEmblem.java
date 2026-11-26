package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImFont;
import net.caesar.client.gui.EgyptDraw;
import net.caesar.client.gui.ThemeImages;

/** Caesar-Emblem im Hauptmenue: Kopf mit goldenem Schein, Lorbeer-Glanz, Lichtband von oben nach unten, Name von der Mitte aus. */
final class CaesarEmblem {
    private static final String NAME = "CAESAR CLIENT";
    private static final float NAME_TRACK = 7.0f;
    private static final float CYCLE = 10.0f;
    private static final float FIRST_PASS = 1.4f;
    private static final float BAND_PASS = 1.3f;
    private static final float NAME_START = 0.4f;
    private static final float NAME_PASS = 1.1f;
    private static final float BUTTON_START = 1.7f;
    private static final float BUTTON_STAGGER = 0.18f;
    private static final float BUTTON_PASS = 1.0f;
    private static final float BREATH = 4.5f;
    /** Glanzpunkte auf dem Lorbeer (Anteil der Bildbreite/-hoehe) und wann sie im Zyklus aufleuchten. */
    private static final float[][] GLINTS = {{0.655f, 0.05f, 4.6f}, {0.31f, 0.2f, 6.4f}};
    private static final int GOLD = 0xFFF2B23A;
    private static final int WARM = 0xFFFFD27A;
    private static final int LIGHT = 0xFFFFF1CF;

    private CaesarEmblem() {
    }

    static void draw(MenuContext c, float cx, float cy, float size, float nameY) {
        float t = c.time();
        float cycle = cycle(t);
        head(c, cx, cy, size, t, cycle);
        name(c, cx, nameY, cycle);
    }

    private static float cycle(float t) {
        return t < FIRST_PASS ? -1.0f : (t - FIRST_PASS) % CYCLE;
    }

    /** Lichtlauf ueber die Buttons: von unten nach oben und von rechts nach links. */
    static float buttonPass(MenuContext c, int n) {
        float cycle = cycle(c.time());
        if (cycle < 0.0f) {
            return -1.0f;
        }
        int count = MenuAction.MAIN.size();
        float p = (cycle - BUTTON_START - (count - 1 - n) * BUTTON_STAGGER) / BUTTON_PASS;
        return p < 0.0f || p > 1.0f ? -1.0f : 1.0f - p;
    }

    static float breath(float t) {
        return 0.5f - 0.5f * (float) Math.cos(t * Math.PI * 2.0 / BREATH);
    }

    private static void head(MenuContext c, float cx, float cy, float size, float t, float cycle) {
        ThemeImages.Texture head = c.head();
        if (head == null) {
            return;
        }
        ImDrawList dl = c.bg();
        float in = c.intro(0.0f);
        float e = smooth(in);
        size *= 0.92f + 0.08f * e;
        float rise = (1.0f - e) * 18.0f * c.scale();
        float x0 = cx - size * 0.5f;
        float y0 = cy - size * 0.5f + rise;
        float px = size / head.width();

        float pad = 14.0f * px;
        c.image(dl, c.headBlur(5), x0 - pad, y0 - pad, x0 + size + pad, y0 + size + pad, WARM, (0.22f + 0.18f * breath(t)) * in);
        c.image(dl, c.headBlur(3), x0 + 3 * px, y0 + 5 * px, x0 + size + 3 * px, y0 + size + 5 * px, 0xFF000000, 0.55f * in);
        c.image(dl, head, x0, y0, x0 + size, y0 + size, -1, in);

        if (cycle >= 0.0f && cycle < BAND_PASS) {
            band(c, x0, y0, size, smooth(cycle / BAND_PASS), in);
        }
        for (float[] g : GLINTS) {
            float k = cycle < 0.0f ? 0.0f : flash((cycle - g[2]) / 0.9f);
            if (k > 0.01f) {
                glint(dl, x0 + g[0] * size, y0 + g[1] * size, size * 0.07f, k * in, c.scale());
            }
        }
    }

    /** Waagrechtes Lichtband, das von oben nach unten ueber den Kopf faehrt (nur auf dem Kopf sichtbar). */
    private static void band(MenuContext c, float x0, float y0, float size, float progress, float alpha) {
        ThemeImages.Texture mask = c.headMask();
        if (mask == null) {
            return;
        }
        ImDrawList dl = c.bg();
        float half = size * 0.11f;
        float tilt = size * 0.12f;
        float mid = y0 - half - tilt + progress * (size + 2 * half + 2 * tilt);
        float x1 = x0 + size;
        float[] ys = {mid - half + tilt, mid + tilt, mid + half + tilt, mid - half - tilt, mid - tilt, mid + half - tilt};
        int edge = EgyptDraw.col(LIGHT, 0.0f);
        int centre = EgyptDraw.col(LIGHT, 0.8f * alpha);
        dl.pushClipRect(x0, y0, x1, y0 + size, true);
        dl.pushTextureID(mask.id());
        dl.primReserve(12, 6);
        int first = dl.getVtxCurrentIdx();
        for (int i = 0; i < 6; ++i) {
            float x = i < 3 ? x0 : x1;
            dl.primWriteVtx(x, ys[i], (x - x0) / size, (ys[i] - y0) / size, i % 3 == 1 ? centre : edge);
        }
        quad(dl, first, first + 1, first + 4, first + 3);
        quad(dl, first + 1, first + 2, first + 5, first + 4);
        dl.popTextureID();
        dl.popClipRect();
    }

    /** Kleiner vierzackiger Funkelstern. */
    private static void glint(ImDrawList dl, float x, float y, float r, float k, float s) {
        float len = r * (0.6f + 0.4f * k);
        float th = Math.max(1.0f, 1.3f * s);
        dl.addCircleFilled(x, y, r * 0.45f, EgyptDraw.col(WARM, 0.25f * k), 16);
        dl.addLine(x - len, y, x + len, y, EgyptDraw.col(LIGHT, 0.9f * k), th);
        dl.addLine(x, y - len * 1.3f, x, y + len * 1.3f, EgyptDraw.col(LIGHT, 0.9f * k), th);
        dl.addCircleFilled(x, y, Math.max(1.2f, r * 0.12f), EgyptDraw.col(LIGHT, k), 12);
    }

    /** Buchstaben erscheinen von der Mitte nach aussen und sinken von oben ein; der Glanz laeuft von rechts nach links. */
    private static void name(MenuContext c, float cx, float y, float cycle) {
        ImDrawList dl = c.bg();
        ImFont font = c.nameFont();
        float s = c.scale();
        float track = NAME_TRACK * s;
        float width = c.spacedWidth(font, NAME, track);
        float left = cx - width * 0.5f;
        float light = cycle < 0.0f ? -1.0f : (cycle - NAME_START) / NAME_PASS;
        float x = left;
        int n = NAME.length();
        for (int i = 0; i < n; ++i) {
            String glyph = String.valueOf(NAME.charAt(i));
            float w = c.textWidth(font, glyph);
            float fromMid = Math.abs(i - (n - 1) * 0.5f) / ((n - 1) * 0.5f);
            float a = c.intro(0.25f + fromMid * 0.3f);
            float ly = y - (1.0f - smooth(a)) * 7.0f * s;
            float at = 1.0f - (x + w * 0.5f - left) / width;
            float k = light < 0.0f || light > 1.0f ? 0.0f
                    : smooth(Math.max(0.0f, 1.0f - Math.abs(light * 1.4f - 0.2f - at) / 0.18f));
            c.text(dl, font, x + s, ly + 1.5f * s, 0xFF000000, 0.7f * a, glyph);
            c.text(dl, font, x, ly, EgyptDraw.mix(GOLD, LIGHT, k), a, glyph);
            x += w + track;
        }
    }

    private static float flash(float x) {
        if (x <= 0.0f || x >= 1.0f) {
            return 0.0f;
        }
        return x < 0.3f ? smooth(x / 0.3f) : smooth(1.0f - (x - 0.3f) / 0.7f);
    }

    private static float smooth(float x) {
        x = Math.max(0.0f, Math.min(1.0f, x));
        return x * x * (3.0f - 2.0f * x);
    }

    private static void quad(ImDrawList dl, int a, int b, int c, int d) {
        dl.primWriteIdx(a);
        dl.primWriteIdx(b);
        dl.primWriteIdx(c);
        dl.primWriteIdx(a);
        dl.primWriteIdx(c);
        dl.primWriteIdx(d);
    }
}
