/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.hud;

import imgui.ImDrawList;
import imgui.ImFont;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.caesar.client.config.Surface;
import net.caesar.client.gui.clickgui.GuiPalette;
import net.caesar.client.gui.clickgui.SurfaceBackground;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class HudChrome {
    static final int TEXT_VALUE = GuiPalette.abgr(-724759);
    static final int TEXT_NAME = GuiPalette.abgr(-1383206);
    static final int TEXT_LABEL = GuiPalette.abgr(-5923149);
    static final int CRIMSON = GuiPalette.abgr(-3653558);
    static final int GOLD = GuiPalette.abgr(-996488);
    static final int MARBLE = GuiPalette.abgr(-724759);
    static final int VIOLET = GuiPalette.abgr(-7173214);
    static final int INK = GuiPalette.abgr(-16054000);
    static final int HEADER = GuiPalette.abgr(-1916292);
    static final float RULE_ALPHA = 0.55f;
    static final int WARN = GuiPalette.abgr(-47814);
    static final int BORDER = 0x17FFFFFF;
    static final int DIVIDER = 0x1FFFFFFF;
    static final int TRACK = 0x1AFFFFFF;
    static final int CHIP_FILL = GuiPalette.abgr(-350873571);
    private static final int TEXT_GUARD = -1946157056;
    private static final Long2FloatOpenHashMap DIGIT_CELLS = new Long2FloatOpenHashMap();
    private static final String[] ASCII = new String[128];

    private HudChrome() {
    }

    static void card(ImDrawList imDrawList, Surface surface, float f, float f2, float f3, float f4, float f5, float f6, boolean bl, float f7) {
        if (f6 <= 0.001f) {
            return;
        }
        if (bl) {
            HudChrome.shadow(imDrawList, f, f2, f3, f4, f5, f6, f7);
        }
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, HudChrome.scaleAlpha(GuiPalette.fill(surface), f6), f5);
        SurfaceBackground.draw(imDrawList, surface, f, f2, f3, f4, f5, f6);
        imDrawList.addRect(f, f2, f + f3, f2 + f4, HudChrome.scaleAlpha(0x17FFFFFF, f6), f5, 0, 1.0f);
        HudChrome.goldRule(imDrawList, f, f2, f3, f5, f6, f7);
    }

    static void goldRule(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6) {
        float f7 = Math.max(f4, 3.0f * f6);
        float f8 = Math.round(f + f7);
        float f9 = Math.round(f + f3 - f7);
        if (f9 - f8 < 8.0f * f6 || f5 <= 0.001f) {
            return;
        }
        float f10 = (float)Math.round(f2) + 1.0f;
        float f11 = f10 + Math.max(1.0f, (float)Math.round(f6));
        float f12 = Math.round((f8 + f9) * 0.5f);
        int n = HudChrome.scaleAlpha(GOLD, f5 * 0.55f);
        int n2 = HudChrome.scaleAlpha(GOLD, 0.0f);
        imDrawList.addRectFilledMultiColor(f8, f10, f12, f11, n2, n, n, n2);
        imDrawList.addRectFilledMultiColor(f12, f10, f9, f11, n, n2, n2, n);
        float f13 = Math.max(1.5f, 2.0f * f6);
        float f14 = (f10 + f11) * 0.5f;
        imDrawList.addQuadFilled(f12, f14 - f13, f12 + f13, f14, f12, f14 + f13, f12 - f13, f14, HudChrome.scaleAlpha(CRIMSON, f5));
    }

    static void sideAccent(ImDrawList imDrawList, float f, boolean bl, float f2, float f3, float f4, float f5) {
        if (f3 - f2 < 2.0f || f4 <= 0.001f) {
            return;
        }
        float f6 = Math.max(1.0f, (float)Math.round(2.0f * f5));
        float f7 = bl ? (float)Math.round(f) - f6 : (float)Math.round(f);
        imDrawList.addRectFilled(f7, Math.round(f2), f7 + f6, (float)Math.round(f3), HudChrome.scaleAlpha(CRIMSON, f4 * 0.9f));
    }

    static void headerRule(ImDrawList imDrawList, float f, float f2, float f3, float f4) {
        float f5 = Math.round(f);
        float f6 = Math.round(f + f3);
        if (f6 - f5 < 4.0f) {
            return;
        }
        float f7 = Math.round(f2);
        int n = HudChrome.scaleAlpha(GOLD, f4 * 0.35f);
        int n2 = HudChrome.scaleAlpha(GOLD, 0.0f);
        imDrawList.addRectFilledMultiColor(f5, f7, f6, f7 + 1.0f, n, n2, n2, n);
    }

    static void shadow(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6, float f7) {
        float f8 = Math.max(1.0f, f7);
        imDrawList.addRectFilled(f - f8, f2 - 0.5f * f8, f + f3 + f8, f2 + f4 + 1.5f * f8, HudChrome.scaleAlpha(0x2E000000, f6), f5 + f8);
        imDrawList.addRectFilled(f - 2.0f * f8, f2 + 0.5f * f8, f + f3 + 2.0f * f8, f2 + f4 + 3.5f * f8, HudChrome.scaleAlpha(0x17000000, f6), f5 + 2.0f * f8);
        imDrawList.addRectFilled(f - 3.0f * f8, f2 + 1.5f * f8, f + f3 + 3.0f * f8, f2 + f4 + 6.0f * f8, HudChrome.scaleAlpha(0xC000000, f6), f5 + 3.0f * f8);
    }

    static void divider(ImDrawList imDrawList, float f, float f2, float f3, float f4) {
        float f5 = Math.round(f);
        float f6 = Math.round(f2 - f3 * 0.5f);
        imDrawList.addRectFilled(f5, f6, f5 + 1.0f, f6 + (float)Math.round(f3), HudChrome.scaleAlpha(0x1FFFFFFF, f4));
    }

    public static boolean needsTextGuard(Surface surface) {
        return surface != null && (surface.opacity.get() < 0.55f || surface.isImage());
    }

    static int px(float f, float f2) {
        return Math.max(6, Math.round(f * f2));
    }

    static float width(ImFont imFont, int n, String string) {
        if (imFont == null || string.isEmpty()) {
            return (float)(string.length() * n) * 0.55f;
        }
        return imFont.calcTextSizeA((float)((float)n), (float)Float.MAX_VALUE, (float)0.0f, (String)string).x;
    }

    static float ascent(ImFont imFont, int n) {
        if (imFont == null || imFont.getFontSize() <= 0.0f) {
            return (float)n * 0.77f;
        }
        return imFont.getAscent() * (float)n / imFont.getFontSize();
    }

    static float baselineOffset(ImFont imFont, int n, ImFont imFont2, int n2) {
        return Math.round(HudChrome.ascent(imFont, n) - HudChrome.ascent(imFont2, n2));
    }

    public static void text(ImDrawList imDrawList, ImFont imFont, int n, float f, float f2, int n2, String string, boolean bl) {
        if (string.isEmpty() || (n2 >>> 24 & 0xFF) == 0) {
            return;
        }
        if (bl) {
            HudChrome.raw(imDrawList, imFont, n, f + 1.0f, f2 + 1.0f, HudChrome.scaleAlpha(-1946157056, (float)(n2 >>> 24 & 0xFF) / 255.0f), string);
        }
        HudChrome.raw(imDrawList, imFont, n, f, f2, n2, string);
    }

    private static void raw(ImDrawList imDrawList, ImFont imFont, int n, float f, float f2, int n2, String string) {
        if (imFont != null) {
            imDrawList.addText(imFont, n, f, f2, n2, string);
        } else {
            imDrawList.addText(f, f2, n2, string);
        }
    }

    private static float digitCell(ImFont imFont, int n) {
        if (imFont == null) {
            return (float)n * 0.6f;
        }
        long l = (long)System.identityHashCode(imFont) << 16 ^ (long)n;
        float f = DIGIT_CELLS.get(l);
        if (!Float.isNaN(f)) {
            return f;
        }
        float f2 = 0.0f;
        for (char c = '0'; c <= '9'; c = (char)(c + '\u0001')) {
            f2 = Math.max(f2, HudChrome.advance(imFont, n, c));
        }
        if (DIGIT_CELLS.size() > 64) {
            DIGIT_CELLS.clear();
        }
        DIGIT_CELLS.put(l, f2);
        return f2;
    }

    private static float advance(ImFont imFont, int n, char c) {
        return imFont.getCharAdvance(c) * (float)n / imFont.getFontSize();
    }

    static float tabularWidth(ImFont imFont, int n, String string) {
        if (imFont == null) {
            return HudChrome.width(null, n, string);
        }
        float f = HudChrome.digitCell(imFont, n);
        float f2 = 0.0f;
        for (int i = 0; i < string.length(); ++i) {
            char c = string.charAt(i);
            f2 += Character.isDigit(c) ? f : HudChrome.advance(imFont, n, c);
        }
        return f2;
    }

    static void tabular(ImDrawList imDrawList, ImFont imFont, int n, float f, float f2, int n2, String string, boolean bl) {
        if (imFont == null) {
            HudChrome.text(imDrawList, null, n, f, f2, n2, string, bl);
            return;
        }
        float f3 = HudChrome.digitCell(imFont, n);
        float f4 = f;
        for (int i = 0; i < string.length(); ++i) {
            char c = string.charAt(i);
            float f5 = HudChrome.advance(imFont, n, c);
            if (Character.isDigit(c)) {
                HudChrome.text(imDrawList, imFont, n, f4 + (f3 - f5) * 0.5f, f2, n2, HudChrome.glyph(c), bl);
                f4 += f3;
                continue;
            }
            if (c != ' ') {
                HudChrome.text(imDrawList, imFont, n, f4, f2, n2, HudChrome.glyph(c), bl);
            }
            f4 += f5;
        }
    }

    private static String glyph(char c) {
        return c < ASCII.length ? ASCII[c] : String.valueOf(c);
    }

    public static int scaleAlpha(int n, float f) {
        int n2 = n >>> 24 & 0xFF;
        int n3 = Math.round((float)n2 * Math.max(0.0f, Math.min(1.0f, f)));
        return n & 0xFFFFFF | n3 << 24;
    }

    static {
        DIGIT_CELLS.defaultReturnValue(Float.NaN);
        for (char c = '\u0000'; c < ASCII.length; c = (char)(c + '\u0001')) {
            HudChrome.ASCII[c] = String.valueOf(c);
        }
    }
}
