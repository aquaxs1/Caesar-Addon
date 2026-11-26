/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImFont;
import net.caesar.client.gui.mainmenu.ForumEmblem;
import net.caesar.client.gui.mainmenu.MenuFrame;
import net.caesar.client.gui.render.RomanDraw;

final class ForumPill {
    static final int CRIMSON = -3653558;
    static final int GOLD = -996488;
    private static final int SHINE = -3114;
    private static final int DARK = -16054000;
    private static final float BAND = 0.2f;
    private static final float STRIP = 4.0f;
    private static final float STUD = 2.6f;

    private ForumPill() {
    }

    static void frame(MenuFrame menuFrame, float f, float f2, float f3, float f4, float f5, float f6, float f7) {
        float f8;
        ImDrawList imDrawList = menuFrame.bg();
        float f9 = menuFrame.scale();
        float f10 = f4 * 0.5f;
        if (f5 > 0.01f) {
            f8 = f5 * ForumPill.glow(menuFrame) * f7;
            ForumPill.stroke(imDrawList, f, f2, f3, f4, f10, RomanDraw.col(-3653558, 0.12f * f8), 7.0f * f9);
            ForumPill.stroke(imDrawList, f, f2, f3, f4, f10, RomanDraw.col(-3653558, 0.2f * f8), 3.5f * f9);
        }
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-16054000, (0.2f + 0.12f * f5) * f7), f10);
        if (f5 > 0.01f) {
            imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, 0.13f * f5 * f7), f10);
        }
        ForumPill.stroke(imDrawList, f, f2, f3, f4, f10, RomanDraw.col(-16777216, 0.2f * f7), 3.0f * f9);
        ForumPill.stroke(imDrawList, f, f2, f3, f4, f10, RomanDraw.col(RomanDraw.mix(-3653558, -996488, f5), (0.75f + 0.25f * f5) * f7), Math.max(1.0f, f9));
        f8 = 2.6f * f9;
        float f11 = f2 + f4 * 0.5f;
        int n = RomanDraw.col(-996488, (0.6f + 0.4f * f5) * f7);
        ForumPill.stud(imDrawList, f + f10 * 0.72f, f11, f8, n);
        ForumPill.stud(imDrawList, f + f3 - f10 * 0.72f, f11, f8, n);
        if (f6 >= 0.0f) {
            ForumPill.light(imDrawList, f, f2, f3, f4, f10, f9, f6, f7);
        }
    }

    static void halo(MenuFrame menuFrame, ImFont imFont, float f, float f2, float f3, float f4, String string) {
        if (f4 <= 0.01f) {
            return;
        }
        float f5 = menuFrame.scale();
        float f6 = f4 * ForumPill.glow(menuFrame);
        for (int i = 1; i <= 2; ++i) {
            for (int j = 0; j < 8; ++j) {
                double d = (double)j * Math.PI / 4.0;
                float f7 = (float)i * 1.5f * f5;
                menuFrame.spacedText(menuFrame.bg(), imFont, f + (float)Math.cos(d) * f7, f2 + (float)Math.sin(d) * f7, f3, -3653558, (i == 1 ? 0.12f : 0.07f) * f6, string);
            }
        }
    }

    private static float glow(MenuFrame menuFrame) {
        return 0.7f + 0.3f * ForumEmblem.breath(menuFrame.time());
    }

    private static void stud(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        imDrawList.addQuadFilled(f - f3, f2, f, f2 - f3, f + f3, f2, f, f2 + f3, n);
    }

    private static void light(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8) {
        float f9 = f3 * 0.2f;
        float f10 = 5.0f * f6;
        float f11 = 4.0f * f6;
        float f12 = f - f9 + f7 * (f3 + f9 * 2.0f);
        float f13 = f12 - f9;
        int n = (int)Math.ceil(f9 * 2.0f / f11);
        for (int i = 0; i < n; ++i) {
            float f14 = Math.max((float)Math.round(f13 + (float)i * f11), f - f10);
            float f15 = Math.min((float)Math.round(f13 + (float)(i + 1) * f11), f + f3 + f10);
            float f16 = ForumEmblem.smooth(1.0f - Math.abs(f13 + ((float)i + 0.5f) * f11 - f12) / f9);
            if (f16 < 0.02f || f15 <= f14) continue;
            imDrawList.pushClipRect(f14, f2 - f10, f15, f2 + f4 + f10, true);
            ForumPill.stroke(imDrawList, f, f2, f3, f4, f5, RomanDraw.col(-3653558, 0.26f * f16 * f8), 8.0f * f6);
            ForumPill.stroke(imDrawList, f, f2, f3, f4, f5, RomanDraw.col(-996488, 0.42f * f16 * f8), 4.5f * f6);
            ForumPill.stroke(imDrawList, f, f2, f3, f4, f5, RomanDraw.col(-3114, 0.95f * f16 * f8), Math.max(2.0f, 2.0f * f6));
            imDrawList.popClipRect();
        }
    }

    private static void stroke(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, int n, float f6) {
        imDrawList.addRect(f, f2, f + f3, f2 + f4, n, f5, 0, f6);
    }
}
