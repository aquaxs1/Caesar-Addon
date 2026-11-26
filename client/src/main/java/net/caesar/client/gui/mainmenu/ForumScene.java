/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImGui;
import java.util.Random;
import net.caesar.client.gui.clickgui.ThemeImages;
import net.caesar.client.gui.mainmenu.MenuTextures;
import net.caesar.client.gui.render.RomanDraw;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class ForumScene {
    public static final float HORIZON = 0.72f;
    private static final String SKY_IMAGE = "/assets/caesar/textures/gui/menu/bg_sky.jpg";
    private static final String MID_IMAGE = "/assets/caesar/textures/gui/menu/bg_mid.png";
    private static final String NEAR_IMAGE = "/assets/caesar/textures/gui/menu/bg_near.png";
    private static final float CANVAS_W = 2880.0f;
    private static final float CANVAS_H = 1620.0f;
    private static final float SAFE_W = 2560.0f;
    private static final float SAFE_H = 1440.0f;
    private static final float CANVAS_HORIZON = 1127.0f;
    private static final float SKY_DRIFT = 4.0f;
    private static final float MID_DRIFT = 14.0f;
    private static final float NEAR_DRIFT = 32.0f;
    private static final int SKY_NIGHT = -16251124;
    private static final int SKY_DUSK = -15069431;
    private static final int SKY_AMBER = -11194353;
    private static final float SKY_TURN = 0.45f;
    private static final int HORIZON_GLOW = -2062038;
    private static final float HORIZON_GLOW_PEAK = 0.2f;
    private static final float HORIZON_GLOW_REACH = 0.55f;
    private static final int GLOW_RINGS = 12;
    private static final int GLOW_SEGMENTS = 72;
    private static final float[] GLOW_COS;
    private static final float[] GLOW_SIN;
    private static final int PYRAMID_LIT = -12966896;
    private static final int PYRAMID_SHADE = -15397625;
    private static final int FAR_DUNE = -14412277;
    private static final int NEAR_DUNE = -15594746;
    private static final int DUNE_COLUMNS = 160;
    private static final int GRAIN_COUNT = 70;
    private static final float[][] GRAINS;
    private static final float VIGNETTE = 0.55f;

    private ForumScene() {
    }

    public static float horizon(float f) {
        return f * 0.72f;
    }

    public static void draw(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, float f9, float f10) {
        float f11;
        float f12 = Math.max(f / 2560.0f, f2 / 1440.0f);
        float f13 = (f - 2880.0f * f12) * 0.5f;
        if (!ForumScene.layer(imDrawList, SKY_IMAGE, f13, f11 = f5 - 1127.0f * f12, f12, 4.0f, f9, f10)) {
            ForumScene.sky(imDrawList, f, f2, f5);
        }
        if (!ForumScene.layer(imDrawList, MID_IMAGE, f13, f11, f12, 14.0f, f9, f10)) {
            ForumScene.pyramids(imDrawList, f, f2, f5, f3);
        }
        if (!ForumScene.layer(imDrawList, NEAR_IMAGE, f13, f11, f12, 32.0f, f9, f10)) {
            ForumScene.dunes(imDrawList, f, f2, f5, f3, f4);
        }
        ForumScene.sand(imDrawList, f, f2, f5, f3, f4);
        ForumScene.vignette(imDrawList, f, f2);
    }

    private static boolean layer(ImDrawList imDrawList, String string, float f, float f2, float f3, float f4, float f5, float f6) {
        ThemeImages.Texture texture = MenuTextures.original(string);
        if (texture == null) {
            return false;
        }
        float f7 = f - f5 * f4 * f3;
        float f8 = f2 - f6 * f4 * 0.5f * f3;
        imDrawList.addImage((long)texture.id(), f7, f8, f7 + 2880.0f * f3, f8 + 1620.0f * f3);
        return true;
    }

    private static void sky(ImDrawList imDrawList, float f, float f2, float f3) {
        int n = RomanDraw.col(-16251124, 1.0f);
        int n2 = RomanDraw.col(-15069431, 1.0f);
        int n3 = RomanDraw.col(-11194353, 1.0f);
        float f4 = Math.min(f2 * 0.45f, f3);
        imDrawList.addRectFilledMultiColor(0.0f, 0.0f, f, f4, n, n, n2, n2);
        imDrawList.addRectFilledMultiColor(0.0f, f4, f, f3, n2, n2, n3, n3);
        imDrawList.addRectFilled(0.0f, f3, f, f2, RomanDraw.col(-16777216, 1.0f));
        ForumScene.horizonGlow(imDrawList, f * 0.5f, f3, f * 0.55f);
    }

    private static void pyramids(ImDrawList imDrawList, float f, float f2, float f3, float f4) {
        ForumScene.pyramid(imDrawList, f * 0.17f, f3, f * 0.34f, f2 * 0.25f, true, f4);
        ForumScene.pyramid(imDrawList, f * 0.35f, f3, f * 0.13f, f2 * 0.09f, true, f4);
        ForumScene.pyramid(imDrawList, f * 0.83f, f3, f * 0.26f, f2 * 0.19f, false, f4);
        ForumScene.pyramid(imDrawList, f * 0.96f, f3, f * 0.14f, f2 * 0.1f, false, f4);
    }

    private static void dunes(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5) {
        ForumScene.dune(imDrawList, f, f2, f3 + f2 * 0.015f, 9.0f * f4, 0.0021f / f4, 0.7f, f5 * 0.02f, -14412277);
        ForumScene.dune(imDrawList, f, f2, f3 + f2 * 0.09f, 15.0f * f4, 0.0014f / f4, 2.1f, f5 * 0.03f, -15594746);
    }

    private static void sand(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5) {
    }

    private static void vignette(ImDrawList imDrawList, float f, float f2) {
        float f3 = Math.min(f, f2) * 0.3f;
        int n = RomanDraw.col(-16777216, 0.55f);
        int n2 = RomanDraw.col(-16777216, 0.0f);
        imDrawList.addRectFilledMultiColor(0.0f, 0.0f, f3, f2, n, n2, n2, n);
        imDrawList.addRectFilledMultiColor(f - f3, 0.0f, f, f2, n2, n, n, n2);
    }

    public static void veil(ImDrawList imDrawList, float f, float f2, float f3) {
        imDrawList.addRectFilled(0.0f, 0.0f, f, f2, RomanDraw.col(-16120059, f3));
    }

    private static void pyramid(ImDrawList imDrawList, float f, float f2, float f3, float f4, boolean bl, float f5) {
        float f6 = f - f3 * 0.5f;
        float f7 = f + f3 * 0.5f;
        float f8 = f + f3 * 0.06f * (float)(bl ? 1 : -1);
        float f9 = f2 - f4;
        int n = RomanDraw.col(-12966896, 1.0f);
        int n2 = RomanDraw.col(-15397625, 1.0f);
        imDrawList.addTriangleFilled(f6, f2, f8, f9, f, f2, bl ? n2 : n);
        imDrawList.addTriangleFilled(f, f2, f8, f9, f7, f2, bl ? n : n2);
        float f10 = bl ? f7 : f6;
        imDrawList.addLine(f8, f9, f10, f2, RomanDraw.col(-871878, 0.35f), Math.max(1.0f, 1.2f * f5));
        imDrawList.addLine(f8, f9, f, f2, RomanDraw.col(-871878, 0.12f), Math.max(1.0f, f5));
    }

    private static void horizonGlow(ImDrawList imDrawList, float f, float f2, float f3) {
        int n;
        int n2;
        int n3;
        float f4 = ImGui.getFontTexUvWhitePixelX();
        float f5 = ImGui.getFontTexUvWhitePixelY();
        int n4 = 72;
        imDrawList.primReserve(n4 * 3 + 11 * n4 * 6, 1 + 12 * n4);
        int n5 = imDrawList.getVtxCurrentIdx();
        imDrawList.primWriteVtx(f, f2, f4, f5, RomanDraw.col(-2062038, 0.2f));
        for (n3 = 1; n3 <= 12; ++n3) {
            float f6 = (float)n3 / 12.0f;
            float f7 = 1.0f - f6;
            n2 = RomanDraw.col(-2062038, 0.2f * f7 * f7 * (3.0f - 2.0f * f7));
            for (n = 0; n < n4; ++n) {
                imDrawList.primWriteVtx(f + GLOW_COS[n] * f3 * f6, f2 + GLOW_SIN[n] * f3 * f6, f4, f5, n2);
            }
        }
        for (n3 = 0; n3 < n4; ++n3) {
            int n6 = (n3 + 1) % n4;
            imDrawList.primWriteIdx(n5);
            imDrawList.primWriteIdx(n5 + 1 + n3);
            imDrawList.primWriteIdx(n5 + 1 + n6);
            for (int i = 1; i < 12; ++i) {
                n2 = n5 + 1 + (i - 1) * n4;
                n = n2 + n4;
                ForumScene.quad(imDrawList, n2 + n3, n + n3, n + n6, n2 + n6);
            }
        }
    }

    private static void dune(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6, float f7, int n) {
        int n2;
        float f8 = ImGui.getFontTexUvWhitePixelX();
        float f9 = ImGui.getFontTexUvWhitePixelY();
        int n3 = RomanDraw.col(n, 1.0f);
        int n4 = RomanDraw.col(n, 0.0f);
        imDrawList.primReserve(1920, 483);
        int n5 = imDrawList.getVtxCurrentIdx();
        for (n2 = 0; n2 <= 160; ++n2) {
            float f10 = f * (float)n2 / 160.0f;
            double d = f10 * f5 + f6 + f7;
            float f11 = f3 - (float)(Math.sin(d) * (double)f4 + Math.sin(d * 2.3 + 1.7) * (double)f4 * 0.45);
            imDrawList.primWriteVtx(f10, f11 - 0.5f, f8, f9, n4);
            imDrawList.primWriteVtx(f10, f11 + 0.5f, f8, f9, n3);
            imDrawList.primWriteVtx(f10, f2, f8, f9, n3);
        }
        for (n2 = 0; n2 < 160; ++n2) {
            int n6 = n5 + n2 * 3;
            int n7 = n6 + 3;
            ForumScene.quad(imDrawList, n6, n7, n7 + 1, n6 + 1);
            ForumScene.quad(imDrawList, n6 + 1, n7 + 1, n7 + 2, n6 + 2);
        }
    }

    private static void quad(ImDrawList imDrawList, int n, int n2, int n3, int n4) {
        imDrawList.primWriteIdx(n);
        imDrawList.primWriteIdx(n2);
        imDrawList.primWriteIdx(n3);
        imDrawList.primWriteIdx(n);
        imDrawList.primWriteIdx(n3);
        imDrawList.primWriteIdx(n4);
    }

    static {
        int n;
        GLOW_COS = new float[72];
        GLOW_SIN = new float[72];
        GRAINS = new float[70][];
        Random random = new Random(686869L);
        for (n = 0; n < 70; ++n) {
            ForumScene.GRAINS[n] = new float[]{random.nextFloat(), random.nextFloat(), 0.04f + random.nextFloat() * 0.09f, 4.0f + random.nextFloat() * 14.0f, 0.15f + random.nextFloat() * 0.35f};
        }
        for (n = 0; n < 72; ++n) {
            double d = (double)n * Math.PI * 2.0 / 72.0;
            ForumScene.GLOW_COS[n] = (float)Math.cos(d);
            ForumScene.GLOW_SIN[n] = (float)Math.sin(d);
        }
    }
}
