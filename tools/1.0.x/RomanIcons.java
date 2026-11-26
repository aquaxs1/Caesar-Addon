package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;

/** Roemische Standarte (Vexillum) statt des Ankh-Icons. Gleiche Masse wie die anderen MenuIcons: Radius r um (x, y). */
final class RomanIcons {
    private RomanIcons() {
    }

    static void standard(ImDrawList dl, float x, float y, float r, int col, float th) {
        int faint = (col & 0x00FFFFFF) | ((int) (((col >>> 24) & 0xFF) * 0.35f) << 24);
        dl.addLine(x, y - 0.78f * r, x, y + 1.08f * r, col, th);
        dl.addTriangleFilled(x - 0.2f * r, y - 0.78f * r, x + 0.2f * r, y - 0.78f * r, x, y - 1.12f * r, col);
        dl.addLine(x - 0.62f * r, y - 0.6f * r, x + 0.62f * r, y - 0.6f * r, col, th);
        dl.addRectFilled(x - 0.5f * r, y - 0.6f * r, x + 0.5f * r, y + 0.14f * r, faint);
        dl.addRect(x - 0.5f * r, y - 0.6f * r, x + 0.5f * r, y + 0.14f * r, col, 0.0f, 0, th);
        for (float f = -0.3f; f <= 0.31f; f += 0.3f) {
            dl.addLine(x + f * r, y + 0.14f * r, x + f * r, y + 0.3f * r, col, th);
        }
        dl.addCircleFilled(x, y + 0.5f * r, 0.14f * r, col, 12);
        dl.addCircleFilled(x, y + 0.8f * r, 0.14f * r, col, 12);
    }

    /** Konto: Buste im Medaillon. */
    static void person(ImDrawList dl, float x, float y, float r, int col, float th) {
        dl.addCircle(x, y, r * 1.05f, col, 32, th);
        dl.addCircleFilled(x, y - r * 0.32f, r * 0.3f, col, 20);
        dl.pathClear();
        dl.pathArcTo(x, y + r * 0.62f, r * 0.58f, (float) Math.PI * 1.08f, (float) Math.PI * 1.92f, 16);
        dl.pathStroke(col, 0, th * 1.4f);
    }

    /** Sprache: Globus mit zwei Breitengraden und schmalem Meridian. */
    static void globe(ImDrawList dl, float x, float y, float r, int col, float th) {
        dl.addCircle(x, y, r, col, 32, th);
        MenuIcons.ellipse(dl, x, y, r * 0.32f, r, col, th);
        float dy = r * 0.45f, dx = r * (float) Math.sqrt(1 - 0.45f * 0.45f);
        dl.addLine(x - dx, y - dy, x + dx, y - dy, col, th);
        dl.addLine(x - dx, y + dy, x + dx, y + dy, col, th);
    }

    /** Barrierefreiheit: Figur im Ring. */
    static void figure(ImDrawList dl, float x, float y, float r, int col, float th) {
        dl.addCircle(x, y, r * 1.05f, col, 32, th);
        float k = 0.68f;
        dl.addCircleFilled(x, y - r * 0.6f, r * 0.15f, col, 12);
        dl.addLine(x - r * 0.62f, y - r * 0.3f, x + r * 0.62f, y - r * 0.3f, col, th);
        dl.addLine(x, y - r * 0.3f, x, y + r * 0.18f, col, th);
        dl.addLine(x, y + r * 0.18f, x - r * 0.38f, y + r * k, col, th);
        dl.addLine(x, y + r * 0.18f, x + r * 0.38f, y + r * k, col, th);
    }

    /** Mods: Truhe mit gewoelbtem Deckel und Schloss. */
    static void folder(ImDrawList dl, float x, float y, float r, int col, float th) {
        float l = x - r, rt = x + r, mid = y - r * 0.15f, bt = y + r * 0.8f, lid = r * 0.6f;
        dl.pathClear();
        for (int i = 0; i <= 16; i++) {
            float ang = (float) (Math.PI + i * Math.PI / 16);
            dl.pathLineTo(x + (float) Math.cos(ang) * r, mid + (float) Math.sin(ang) * lid);
        }
        dl.pathStroke(col, 0, th);
        dl.addRect(l, mid, rt, bt, col, 0.0f, 0, th);
        dl.addRectFilled(x - r * 0.17f, mid - r * 0.08f, x + r * 0.17f, mid + r * 0.3f, col);
    }

    /** Credits: senkrechte Schriftrolle mit runden Staeben. */
    static void scroll(ImDrawList dl, float x, float y, float r, int col, float th) {
        float l = x - r * 0.58f, rt = x + r * 0.58f, tp = y - r * 0.72f, bt = y + r * 0.72f;
        dl.addLine(l, tp, l, bt, col, th);
        dl.addLine(rt, tp, rt, bt, col, th);
        dl.addLine(l - r * 0.2f, tp, rt + r * 0.2f, tp, col, th * 1.4f);
        dl.addLine(l - r * 0.2f, bt, rt + r * 0.2f, bt, col, th * 1.4f);
        for (float sx : new float[] {l - r * 0.28f, rt + r * 0.28f}) {
            dl.addCircleFilled(sx, tp, r * 0.12f, col, 10);
            dl.addCircleFilled(sx, bt, r * 0.12f, col, 10);
        }
        for (int i = -1; i <= 1; i++) {
            float w = i == 1 ? 0.15f : 0.3f;
            dl.addLine(x - r * 0.3f, y + i * r * 0.3f, x + r * w, y + i * r * 0.3f, col, th);
        }
    }
}
