/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImGui;
import net.caesar.client.gui.mainmenu.MenuFrame;
import net.caesar.client.gui.render.RomanDraw;

final class LaurelWreath {
    static final int PAIRS = 13;
    static final float GAP_BOTTOM = 0.2f;
    static final float GAP_TOP = 0.46f;
    static final float LEAF = 0.32f;
    static final float LEAF_WIDTH = 0.42f;
    static final float OUTER_TILT = 0.6f;
    static final float INNER_TILT = 0.5f;
    static final int LEAF_STEPS = 8;
    private static final float CYCLE = 10.0f;
    private static final float FIRST_PASS = 1.4f;
    private static final float WAVE_PASS = 1.6f;
    private static final float WAVE_WIDTH = 0.2f;
    private static final int BACK = -14020328;
    static final int GOLD = -996488;
    static final int DEEP = -4683473;
    static final int OLIVE = -6646717;
    static final int RIB = -8758754;
    static final int LIGHT = -3633;
    static final int CRIMSON = -3653558;
    static final int CRIMSON_DARK = -7461584;
    private static final int RINGS = 10;
    private static final int SEGMENTS = 64;
    private static final float[] BUF = new float[32];

    private LaurelWreath() {
    }

    static void back(MenuFrame menuFrame, float f, float f2, float f3) {
        ImDrawList imDrawList = menuFrame.bg();
        float f4 = menuFrame.scale();
        float f5 = menuFrame.time();
        float f6 = menuFrame.intro(0.0f);
        LaurelWreath.backing(imDrawList, f, f2, f3 * 1.3f, 0.5f * f6);
        float f7 = LaurelWreath.wave(f5);
        LaurelWreath.branch(menuFrame, imDrawList, f, f2, f3, f4, f5, f7, -1.0f);
        LaurelWreath.branch(menuFrame, imDrawList, f, f2, f3, f4, f5, f7, 1.0f);
    }

    static void front(MenuFrame menuFrame, float f, float f2, float f3) {
        float f4;
        int n;
        ImDrawList imDrawList = menuFrame.bg();
        float f5 = menuFrame.scale();
        float f6 = menuFrame.intro(0.1f);
        if (f6 <= 0.01f) {
            return;
        }
        float f7 = menuFrame.time();
        float f8 = f;
        float f9 = f2 + f3;
        float f10 = (float)Math.sin(f7 * 1.3f) * 0.012f * f3;
        float f11 = 1.5f * f5;
        for (n = -1; n <= 1; n += 2) {
            f4 = n;
            float[] fArray = new float[]{f8 + f4 * 0.02f * f3, f9 + 0.01f * f3, f8 + f4 * 0.075f * f3, f9 + 0.05f * f3, f8 + f4 * 0.17f * f3 + f10, f9 + 0.4f * f3, f8 + f4 * 0.08f * f3 + f10, f9 + 0.44f * f3};
            LaurelWreath.poly(imDrawList, fArray, fArray.length, f11, f11 * 1.3f, RomanDraw.col(-16777216, 0.45f * f6));
            LaurelWreath.poly(imDrawList, fArray, fArray.length, 0.0f, 0.0f, RomanDraw.col(RomanDraw.mix(-3653558, -7461584, 0.25f), f6));
            imDrawList.addLine(fArray[0], fArray[1], fArray[6], fArray[7], RomanDraw.col(-996488, 0.55f * f6), Math.max(1.0f, 0.9f * f5));
        }
        for (n = -1; n <= 1; n += 2) {
            f4 = n;
            float f12 = (float)Math.toRadians(n < 0 ? 200.0 : -20.0);
            LaurelWreath.leaf(imDrawList, f8 + f4 * 0.02f * f3 + f11, f9 + f11 * 1.3f, (float)Math.cos(f12), (float)Math.sin(f12), 0.27f * f3, 0.17f * f3, RomanDraw.col(-16777216, 0.45f * f6), 0);
            LaurelWreath.leaf(imDrawList, f8 + f4 * 0.02f * f3, f9, (float)Math.cos(f12), (float)Math.sin(f12), 0.27f * f3, 0.17f * f3, RomanDraw.col(-3653558, f6), RomanDraw.col(RomanDraw.mix(-3653558, -3633, 0.35f), 0.7f * f6));
        }
        float f13 = 0.065f * f3;
        imDrawList.addCircleFilled(f8 + f11, f9 + f11, f13, RomanDraw.col(-16777216, 0.4f * f6), 20);
        imDrawList.addCircleFilled(f8, f9, f13, RomanDraw.col(-7461584, f6), 20);
        imDrawList.addCircleFilled(f8 - f13 * 0.2f, f9 - f13 * 0.25f, f13 * 0.6f, RomanDraw.col(-3653558, f6), 16);
        imDrawList.addCircle(f8, f9, f13, RomanDraw.col(-996488, 0.8f * f6), 20, Math.max(1.0f, 1.2f * f5));
    }

    static float top() {
        return 1.2720001f;
    }

    static float bottom() {
        return 1.45f;
    }

    private static void branch(MenuFrame menuFrame, ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6, float f7) {
        float f8 = LaurelWreath.angle(0.0f, f7);
        float f9 = LaurelWreath.angle(1.0f, f7);
        float f10 = menuFrame.intro(0.05f);
        if (f10 <= 0.01f) {
            return;
        }
        float f11 = f8 + (f9 - f8) * f10;
        imDrawList.pathClear();
        imDrawList.pathArcTo(f + 1.5f * f4, f2 + 2.0f * f4, f3, Math.min(f8, f11), Math.max(f8, f11), 40);
        imDrawList.pathStroke(RomanDraw.col(-16777216, 0.4f * f10), 0, Math.max(1.5f, 3.2f * f4));
        imDrawList.pathClear();
        imDrawList.pathArcTo(f, f2, f3, Math.min(f8, f11), Math.max(f8, f11), 40);
        imDrawList.pathStroke(RomanDraw.col(-4683473, f10), 0, Math.max(1.0f, 2.2f * f4));
        for (int i = 0; i <= 13; ++i) {
            boolean bl = i == 13;
            float f12 = bl ? 1.0f : ((float)i + 0.35f) / 13.0f;
            float f13 = menuFrame.intro(0.1f + f12 * 0.55f);
            if (f13 <= 0.01f) continue;
            float f14 = LaurelWreath.angle(f12, f7);
            float f15 = (float)Math.cos(f14);
            float f16 = (float)Math.sin(f14);
            float f17 = f16 * f7;
            float f18 = -f15 * f7;
            float f19 = f + f15 * f3;
            float f20 = f2 + f16 * f3;
            float f21 = (1.05f - 0.38f * f12) * LaurelWreath.pop(f13);
            float f22 = 0.32f * f3 * f21;
            float f23 = f22 * 0.42f;
            float f24 = LaurelWreath.lit(f6, f12, f5, i, f7);
            float f25 = 1.6f * f4;
            int n = RomanDraw.col(-16777216, 0.42f * f13);
            if (bl) {
                LaurelWreath.leaf(imDrawList, f19 + f25, f20 + f25 * 1.3f, f17, f18, f22 * 0.85f, f23 * 0.85f, n, 0);
                LaurelWreath.drawLeaf(imDrawList, f19, f20, f17, f18, f22 * 0.85f, f23 * 0.85f, -996488, f24, f13, f4);
                continue;
            }
            float f26 = f17 * (float)Math.cos(0.6f) + f15 * (float)Math.sin(0.6f);
            float f27 = f18 * (float)Math.cos(0.6f) + f16 * (float)Math.sin(0.6f);
            float f28 = f17 * (float)Math.cos(0.5) - f15 * (float)Math.sin(0.5);
            float f29 = f18 * (float)Math.cos(0.5) - f16 * (float)Math.sin(0.5);
            int n2 = (i & 1) == 0 ? -996488 : RomanDraw.mix(-996488, -4683473, 0.3f);
            int n3 = RomanDraw.mix(-4683473, -6646717, 0.45f);
            LaurelWreath.leaf(imDrawList, f19 + f25, f20 + f25 * 1.3f, f28, f29, f22 * 0.9f, f23 * 0.9f, n, 0);
            LaurelWreath.drawLeaf(imDrawList, f19, f20, f28, f29, f22 * 0.9f, f23 * 0.9f, n3, f24 * 0.8f, f13, f4);
            LaurelWreath.leaf(imDrawList, f19 + f25, f20 + f25 * 1.3f, f26, f27, f22, f23, n, 0);
            LaurelWreath.drawLeaf(imDrawList, f19, f20, f26, f27, f22, f23, n2, f24, f13, f4);
            if (i % 3 != 1) continue;
            float f30 = f19 + f15 * 0.05f * f3 + f17 * 0.06f * f3;
            float f31 = f20 + f16 * 0.05f * f3 + f18 * 0.06f * f3;
            float f32 = Math.max(1.5f, 0.028f * f3) * f21;
            imDrawList.addCircleFilled(f30 + f25 * 0.6f, f31 + f25 * 0.8f, f32, RomanDraw.col(-16777216, 0.4f * f13), 12);
            imDrawList.addCircleFilled(f30, f31, f32, RomanDraw.col(RomanDraw.mix(-4683473, -3633, 0.2f + 0.6f * f24), f13), 12);
            imDrawList.addCircleFilled(f30 - f32 * 0.3f, f31 - f32 * 0.35f, f32 * 0.35f, RomanDraw.col(-3633, 0.8f * f13), 8);
        }
    }

    static float angle(float f, float f2) {
        float f3 = 2.4815927f;
        float f4 = 1.7707964f + f * f3;
        return f2 < 0.0f ? f4 : (float)Math.PI - f4;
    }

    private static void drawLeaf(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6, int n, float f7, float f8, float f9) {
        int n2 = RomanDraw.mix(n, -3633, 0.65f * f7);
        int n3 = RomanDraw.mix(RomanDraw.mix(n, -3633, 0.3f), -3633, 0.7f * f7);
        LaurelWreath.leaf(imDrawList, f, f2, f3, f4, f5, f6, RomanDraw.col(n2, f8), RomanDraw.col(n3, 0.75f * f8));
        imDrawList.addLine(f + f3 * f5 * 0.05f, f2 + f4 * f5 * 0.05f, f + f3 * f5 * 0.82f, f2 + f4 * f5 * 0.82f, RomanDraw.col(-8758754, 0.55f * f8), Math.max(1.0f, 0.8f * f9));
    }

    static void leaf(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6, int n, int n2) {
        float f7;
        int n3;
        float f8 = -f4;
        float f9 = f3;
        int n4 = 0;
        for (n3 = 0; n3 <= 8; ++n3) {
            float f10 = (float)n3 / 8.0f;
            f7 = LaurelWreath.width(f10) * f6 * 0.5f;
            LaurelWreath.BUF[n4++] = f + f3 * f5 * f10 - f8 * f7;
            LaurelWreath.BUF[n4++] = f2 + f4 * f5 * f10 - f9 * f7;
        }
        n3 = n4;
        for (int i = 7; i > 0; --i) {
            f7 = (float)i / 8.0f;
            float f11 = LaurelWreath.width(f7) * f6 * 0.5f;
            LaurelWreath.BUF[n4++] = f + f3 * f5 * f7 + f8 * f11;
            LaurelWreath.BUF[n4++] = f2 + f4 * f5 * f7 + f9 * f11;
        }
        LaurelWreath.poly(imDrawList, BUF, n4, 0.0f, 0.0f, n);
        if (n2 != 0) {
            LaurelWreath.poly(imDrawList, BUF, n3, 0.0f, 0.0f, n2);
        }
    }

    static float width(float f) {
        return (float)Math.sin(Math.PI * Math.pow(f, 0.8));
    }

    private static float pop(float f) {
        return 0.4f + 0.6f * f;
    }

    static float wave(float f) {
        if (f < 1.4f) {
            return -1.0f;
        }
        float f2 = (f - 1.4f) % 10.0f;
        return f2 < 1.6f ? f2 / 1.6f : -1.0f;
    }

    private static float lit(float f, float f2, float f3, int n, float f4) {
        float f5 = 0.5f + 0.5f * (float)Math.sin(f3 * 1.7f + (float)n * 0.9f + (f4 < 0.0f ? 0.0f : 2.1f));
        float f6 = 0.1f * f5 * f5 * f5;
        if (f >= 0.0f) {
            float f7 = f * 1.4f - 0.2f;
            f6 = Math.max(f6, LaurelWreath.smooth(1.0f - Math.abs(f2 - f7) / 0.2f));
        }
        return f6;
    }

    private static float smooth(float f) {
        f = Math.max(0.0f, Math.min(1.0f, f));
        return f * f * (3.0f - 2.0f * f);
    }

    private static void poly(ImDrawList imDrawList, float[] fArray, int n, float f, float f2, int n2) {
        int n3;
        float f3 = 0.0f;
        for (n3 = 0; n3 < n; n3 += 2) {
            int n4 = (n3 + 2) % n;
            f3 += fArray[n3] * fArray[n4 + 1] - fArray[n4] * fArray[n3 + 1];
        }
        imDrawList.pathClear();
        if (f3 >= 0.0f) {
            for (n3 = 0; n3 < n; n3 += 2) {
                imDrawList.pathLineTo(fArray[n3] + f, fArray[n3 + 1] + f2);
            }
        } else {
            for (n3 = n - 2; n3 >= 0; n3 -= 2) {
                imDrawList.pathLineTo(fArray[n3] + f, fArray[n3 + 1] + f2);
            }
        }
        imDrawList.pathFillConvex(n2);
    }

    private static void backing(ImDrawList imDrawList, float f, float f2, float f3, float f4) {
        int n;
        int n2;
        int n3;
        if (f4 <= 0.01f) {
            return;
        }
        float f5 = ImGui.getFontTexUvWhitePixelX();
        float f6 = ImGui.getFontTexUvWhitePixelY();
        int n4 = 64;
        imDrawList.primReserve(n4 * 3 + 9 * n4 * 6, 1 + 10 * n4);
        int n5 = imDrawList.getVtxCurrentIdx();
        imDrawList.primWriteVtx(f, f2, f5, f6, RomanDraw.col(-14020328, f4));
        for (n3 = 1; n3 <= 10; ++n3) {
            float f7 = (float)n3 / 10.0f;
            float f8 = 1.0f - f7;
            n2 = RomanDraw.col(-14020328, f4 * f8 * f8 * (3.0f - 2.0f * f8));
            for (n = 0; n < n4; ++n) {
                double d = (double)n * Math.PI * 2.0 / (double)n4;
                imDrawList.primWriteVtx(f + (float)Math.cos(d) * f3 * f7, f2 + (float)Math.sin(d) * f3 * f7, f5, f6, n2);
            }
        }
        for (n3 = 0; n3 < n4; ++n3) {
            int n6 = (n3 + 1) % n4;
            imDrawList.primWriteIdx(n5);
            imDrawList.primWriteIdx(n5 + 1 + n3);
            imDrawList.primWriteIdx(n5 + 1 + n6);
            for (int i = 1; i < 10; ++i) {
                n2 = n5 + 1 + (i - 1) * n4;
                n = n2 + n4;
                imDrawList.primWriteIdx(n2 + n3);
                imDrawList.primWriteIdx(n + n3);
                imDrawList.primWriteIdx(n + n6);
                imDrawList.primWriteIdx(n2 + n3);
                imDrawList.primWriteIdx(n + n6);
                imDrawList.primWriteIdx(n2 + n6);
            }
        }
    }
}
