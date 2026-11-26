/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImFont;
import net.caesar.client.gui.clickgui.ThemeImages;
import net.caesar.client.gui.mainmenu.MenuAction;
import net.caesar.client.gui.mainmenu.MenuContext;
import net.caesar.client.gui.render.RomanDraw;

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
    private static final float[][] GLINTS = new float[][]{{0.655f, 0.05f, 4.6f}, {0.31f, 0.2f, 6.4f}};
    private static final int GOLD = -871878;
    private static final int WARM = -11654;
    private static final int LIGHT = -3633;

    private CaesarEmblem() {
    }

    static void draw(MenuContext menuContext, float f, float f2, float f3, float f4) {
        float f5 = menuContext.time();
        float f6 = CaesarEmblem.cycle(f5);
        CaesarEmblem.head(menuContext, f, f2, f3, f5, f6);
        CaesarEmblem.name(menuContext, f, f4, f6);
    }

    private static float cycle(float f) {
        return f < 1.4f ? -1.0f : (f - 1.4f) % 10.0f;
    }

    static float buttonPass(MenuContext menuContext, int n) {
        float f = CaesarEmblem.cycle(menuContext.time());
        if (f < 0.0f) {
            return -1.0f;
        }
        int n2 = MenuAction.MAIN.size();
        float f2 = (f - 1.7f - (float)(n2 - 1 - n) * 0.18f) / 1.0f;
        return f2 < 0.0f || f2 > 1.0f ? -1.0f : 1.0f - f2;
    }

    static float breath(float f) {
        return 0.5f - 0.5f * (float)Math.cos((double)f * Math.PI * 2.0 / 4.5);
    }

    private static void head(MenuContext menuContext, float f, float f2, float f3, float f4, float f5) {
        ThemeImages.Texture texture = menuContext.head();
        if (texture == null) {
            return;
        }
        ImDrawList imDrawList = menuContext.bg();
        float f6 = menuContext.intro(0.0f);
        float f7 = CaesarEmblem.smooth(f6);
        float f8 = (1.0f - f7) * 18.0f * menuContext.scale();
        float f9 = f - (f3 *= 0.92f + 0.08f * f7) * 0.5f;
        float f10 = f2 - f3 * 0.5f + f8;
        float f11 = f3 / (float)texture.width();
        float f12 = 14.0f * f11;
        menuContext.image(imDrawList, menuContext.headBlur(5), f9 - f12, f10 - f12, f9 + f3 + f12, f10 + f3 + f12, -11654, (0.22f + 0.18f * CaesarEmblem.breath(f4)) * f6);
        menuContext.image(imDrawList, menuContext.headBlur(3), f9 + 3.0f * f11, f10 + 5.0f * f11, f9 + f3 + 3.0f * f11, f10 + f3 + 5.0f * f11, -16777216, 0.55f * f6);
        menuContext.image(imDrawList, texture, f9, f10, f9 + f3, f10 + f3, -1, f6);
        if (f5 >= 0.0f && f5 < 1.3f) {
            CaesarEmblem.band(menuContext, f9, f10, f3, CaesarEmblem.smooth(f5 / 1.3f), f6);
        }
        for (float[] fArray : GLINTS) {
            float f13;
            float f14 = f13 = f5 < 0.0f ? 0.0f : CaesarEmblem.flash((f5 - fArray[2]) / 0.9f);
            if (!(f13 > 0.01f)) continue;
            CaesarEmblem.glint(imDrawList, f9 + fArray[0] * f3, f10 + fArray[1] * f3, f3 * 0.07f, f13 * f6, menuContext.scale());
        }
    }

    private static void band(MenuContext menuContext, float f, float f2, float f3, float f4, float f5) {
        ThemeImages.Texture texture = menuContext.headMask();
        if (texture == null) {
            return;
        }
        ImDrawList imDrawList = menuContext.bg();
        float f6 = f3 * 0.11f;
        float f7 = f3 * 0.12f;
        float f8 = f2 - f6 - f7 + f4 * (f3 + 2.0f * f6 + 2.0f * f7);
        float f9 = f + f3;
        float[] fArray = new float[]{f8 - f6 + f7, f8 + f7, f8 + f6 + f7, f8 - f6 - f7, f8 - f7, f8 + f6 - f7};
        int n = RomanDraw.col(-3633, 0.0f);
        int n2 = RomanDraw.col(-3633, 0.8f * f5);
        imDrawList.pushClipRect(f, f2, f9, f2 + f3, true);
        imDrawList.pushTextureID(texture.id());
        imDrawList.primReserve(12, 6);
        int n3 = imDrawList.getVtxCurrentIdx();
        for (int i = 0; i < 6; ++i) {
            float f10 = i < 3 ? f : f9;
            imDrawList.primWriteVtx(f10, fArray[i], (f10 - f) / f3, (fArray[i] - f2) / f3, i % 3 == 1 ? n2 : n);
        }
        CaesarEmblem.quad(imDrawList, n3, n3 + 1, n3 + 4, n3 + 3);
        CaesarEmblem.quad(imDrawList, n3 + 1, n3 + 2, n3 + 5, n3 + 4);
        imDrawList.popTextureID();
        imDrawList.popClipRect();
    }

    private static void glint(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5) {
        float f6 = f3 * (0.6f + 0.4f * f4);
        float f7 = Math.max(1.0f, 1.3f * f5);
        imDrawList.addCircleFilled(f, f2, f3 * 0.45f, RomanDraw.col(-11654, 0.25f * f4), 16);
        imDrawList.addLine(f - f6, f2, f + f6, f2, RomanDraw.col(-3633, 0.9f * f4), f7);
        imDrawList.addLine(f, f2 - f6 * 1.3f, f, f2 + f6 * 1.3f, RomanDraw.col(-3633, 0.9f * f4), f7);
        imDrawList.addCircleFilled(f, f2, Math.max(1.2f, f3 * 0.12f), RomanDraw.col(-3633, f4), 12);
    }

    private static void name(MenuContext menuContext, float f, float f2, float f3) {
        ImDrawList imDrawList = menuContext.bg();
        ImFont imFont = menuContext.nameFont();
        float f4 = menuContext.scale();
        float f5 = 7.0f * f4;
        float f6 = menuContext.spacedWidth(imFont, NAME, f5);
        float f7 = f - f6 * 0.5f;
        float f8 = f3 < 0.0f ? -1.0f : (f3 - 0.4f) / 1.1f;
        float f9 = f7;
        int n = NAME.length();
        for (int i = 0; i < n; ++i) {
            String string = String.valueOf(NAME.charAt(i));
            float f10 = menuContext.textWidth(imFont, string);
            float f11 = Math.abs((float)i - (float)(n - 1) * 0.5f) / ((float)(n - 1) * 0.5f);
            float f12 = menuContext.intro(0.25f + f11 * 0.3f);
            float f13 = f2 - (1.0f - CaesarEmblem.smooth(f12)) * 7.0f * f4;
            float f14 = 1.0f - (f9 + f10 * 0.5f - f7) / f6;
            float f15 = f8 < 0.0f || f8 > 1.0f ? 0.0f : CaesarEmblem.smooth(Math.max(0.0f, 1.0f - Math.abs(f8 * 1.4f - 0.2f - f14) / 0.18f));
            menuContext.text(imDrawList, imFont, f9 + f4, f13 + 1.5f * f4, -16777216, 0.7f * f12, string);
            menuContext.text(imDrawList, imFont, f9, f13, RomanDraw.mix(-871878, -3633, f15), f12, string);
            f9 += f10 + f5;
        }
    }

    private static float flash(float f) {
        if (f <= 0.0f || f >= 1.0f) {
            return 0.0f;
        }
        return f < 0.3f ? CaesarEmblem.smooth(f / 0.3f) : CaesarEmblem.smooth(1.0f - (f - 0.3f) / 0.7f);
    }

    private static float smooth(float f) {
        f = Math.max(0.0f, Math.min(1.0f, f));
        return f * f * (3.0f - 2.0f * f);
    }

    private static void quad(ImDrawList imDrawList, int n, int n2, int n3, int n4) {
        imDrawList.primWriteIdx(n);
        imDrawList.primWriteIdx(n2);
        imDrawList.primWriteIdx(n3);
        imDrawList.primWriteIdx(n);
        imDrawList.primWriteIdx(n3);
        imDrawList.primWriteIdx(n4);
    }
}
