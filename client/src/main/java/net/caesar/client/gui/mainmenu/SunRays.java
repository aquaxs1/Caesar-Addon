/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import net.caesar.client.gui.render.RomanDraw;

final class SunRays {
    private static final int RAYS = 18;
    private static final int COLOR = -15254;

    private SunRays() {
    }

    static void draw(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5) {
        float f6 = f5 * 0.035f;
        for (int i = 0; i < 18; ++i) {
            float f7 = f6 + (float)((double)i * Math.PI * 2.0 / 18.0);
            boolean bl = (i & 1) == 0;
            float f8 = 0.5f + 0.5f * (float)Math.sin(f5 * 0.7f + (float)i * 1.3f);
            float f9 = f3 * 1.02f;
            float f10 = f3 * ((bl ? 1.5f : 1.3f) + 0.06f * f8);
            float f11 = bl ? 0.06f : 0.045f;
            float f12 = (float)Math.cos(f7);
            float f13 = (float)Math.sin(f7);
            float f14 = (float)Math.cos(f7 - f11);
            float f15 = (float)Math.sin(f7 - f11);
            float f16 = (float)Math.cos(f7 + f11);
            float f17 = (float)Math.sin(f7 + f11);
            int n = RomanDraw.col(-15254, (bl ? 0.16f : 0.1f) * (0.6f + 0.4f * f8));
            imDrawList.addTriangleFilled(f + f14 * f9, f2 + f15 * f9, f + f16 * f9, f2 + f17 * f9, f + f12 * f10, f2 + f13 * f10, n);
        }
    }
}
