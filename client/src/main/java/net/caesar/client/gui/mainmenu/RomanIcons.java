/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import net.caesar.client.gui.mainmenu.MenuIcons;

public final class RomanIcons {
    private RomanIcons() {
    }

    static void standard(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        int n2 = n & 0xFFFFFF | (int)((float)(n >>> 24 & 0xFF) * 0.35f) << 24;
        imDrawList.addLine(f, f2 - 0.78f * f3, f, f2 + 1.08f * f3, n, f4);
        imDrawList.addTriangleFilled(f - 0.2f * f3, f2 - 0.78f * f3, f + 0.2f * f3, f2 - 0.78f * f3, f, f2 - 1.12f * f3, n);
        imDrawList.addLine(f - 0.62f * f3, f2 - 0.6f * f3, f + 0.62f * f3, f2 - 0.6f * f3, n, f4);
        imDrawList.addRectFilled(f - 0.5f * f3, f2 - 0.6f * f3, f + 0.5f * f3, f2 + 0.14f * f3, n2);
        imDrawList.addRect(f - 0.5f * f3, f2 - 0.6f * f3, f + 0.5f * f3, f2 + 0.14f * f3, n, 0.0f, 0, f4);
        for (float f5 = -0.3f; f5 <= 0.31f; f5 += 0.3f) {
            imDrawList.addLine(f + f5 * f3, f2 + 0.14f * f3, f + f5 * f3, f2 + 0.3f * f3, n, f4);
        }
        imDrawList.addCircleFilled(f, f2 + 0.5f * f3, 0.14f * f3, n, 12);
        imDrawList.addCircleFilled(f, f2 + 0.8f * f3, 0.14f * f3, n, 12);
    }

    public static void person(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        imDrawList.addCircle(f, f2, f3 * 1.05f, n, 32, f4);
        imDrawList.addCircleFilled(f, f2 - f3 * 0.32f, f3 * 0.3f, n, 20);
        imDrawList.pathClear();
        imDrawList.pathArcTo(f, f2 + f3 * 0.62f, f3 * 0.58f, 3.3929203f, 6.031858f, 16);
        imDrawList.pathStroke(n, 0, f4 * 1.4f);
    }

    public static void globe(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        imDrawList.addCircle(f, f2, f3, n, 32, f4);
        MenuIcons.ellipse(imDrawList, f, f2, f3 * 0.32f, f3, n, f4);
        float f5 = f3 * 0.45f;
        float f6 = f3 * (float)Math.sqrt(0.7975f);
        imDrawList.addLine(f - f6, f2 - f5, f + f6, f2 - f5, n, f4);
        imDrawList.addLine(f - f6, f2 + f5, f + f6, f2 + f5, n, f4);
    }

    static void figure(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        imDrawList.addCircle(f, f2, f3 * 1.05f, n, 32, f4);
        float f5 = 0.68f;
        imDrawList.addCircleFilled(f, f2 - f3 * 0.6f, f3 * 0.15f, n, 12);
        imDrawList.addLine(f - f3 * 0.62f, f2 - f3 * 0.3f, f + f3 * 0.62f, f2 - f3 * 0.3f, n, f4);
        imDrawList.addLine(f, f2 - f3 * 0.3f, f, f2 + f3 * 0.18f, n, f4);
        imDrawList.addLine(f, f2 + f3 * 0.18f, f - f3 * 0.38f, f2 + f3 * f5, n, f4);
        imDrawList.addLine(f, f2 + f3 * 0.18f, f + f3 * 0.38f, f2 + f3 * f5, n, f4);
    }

    static void folder(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        float f5 = f - f3;
        float f6 = f + f3;
        float f7 = f2 - f3 * 0.15f;
        float f8 = f2 + f3 * 0.8f;
        float f9 = f3 * 0.6f;
        imDrawList.pathClear();
        for (int i = 0; i <= 16; ++i) {
            float f10 = (float)(Math.PI + (double)i * Math.PI / 16.0);
            imDrawList.pathLineTo(f + (float)Math.cos(f10) * f3, f7 + (float)Math.sin(f10) * f9);
        }
        imDrawList.pathStroke(n, 0, f4);
        imDrawList.addRect(f5, f7, f6, f8, n, 0.0f, 0, f4);
        imDrawList.addRectFilled(f - f3 * 0.17f, f7 - f3 * 0.08f, f + f3 * 0.17f, f7 + f3 * 0.3f, n);
    }

    static void scroll(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        float f5 = f - f3 * 0.58f;
        float f6 = f + f3 * 0.58f;
        float f7 = f2 - f3 * 0.72f;
        float f8 = f2 + f3 * 0.72f;
        imDrawList.addLine(f5, f7, f5, f8, n, f4);
        imDrawList.addLine(f6, f7, f6, f8, n, f4);
        imDrawList.addLine(f5 - f3 * 0.2f, f7, f6 + f3 * 0.2f, f7, n, f4 * 1.4f);
        imDrawList.addLine(f5 - f3 * 0.2f, f8, f6 + f3 * 0.2f, f8, n, f4 * 1.4f);
        for (float f9 : new float[]{f5 - f3 * 0.28f, f6 + f3 * 0.28f}) {
            imDrawList.addCircleFilled(f9, f7, f3 * 0.12f, n, 10);
            imDrawList.addCircleFilled(f9, f8, f3 * 0.12f, n, 10);
        }
        for (int i = -1; i <= 1; ++i) {
            float f10 = i == 1 ? 0.15f : 0.3f;
            imDrawList.addLine(f - f3 * 0.3f, f2 + (float)i * f3 * 0.3f, f + f3 * f10, f2 + (float)i * f3 * 0.3f, n, f4);
        }
    }
}
