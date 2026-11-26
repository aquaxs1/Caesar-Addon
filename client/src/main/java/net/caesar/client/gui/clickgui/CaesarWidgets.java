/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.clickgui;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.type.ImString;
import java.util.List;
import java.util.Locale;
import net.caesar.client.gui.clickgui.CaesarTheme;
import net.caesar.client.gui.clickgui.ClickGuiRenderer;
import net.caesar.client.gui.clickgui.GuiPalette;
import net.caesar.client.gui.clickgui.Motion;
import net.caesar.client.gui.hud.HudChrome;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.util.perf.MobilePerformance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class CaesarWidgets {
    private static final float POPUP_MAX_H = 280.0f;
    private static final Motion.Store ANIM = new Motion.Store();
    private static float localScale = 1.0f;

    private CaesarWidgets() {
    }

    public static float s(float f) {
        return f * ImGuiManager.getInstance().uiScale() * localScale;
    }

    public static float localScale() {
        return localScale;
    }

    public static void setLocalScale(float f) {
        localScale = f > 0.05f ? f : 1.0f;
    }

    public static float animate(int n, boolean bl, float f) {
        return CaesarWidgets.ease(n, bl ? 1.0f : 0.0f, f);
    }

    private static float ease(int n, float f, float f2) {
        return ANIM.ease(n, f, ClickGuiRenderer.animationDelta(ImGuiManager.getInstance().frameDelta()), f2);
    }

    public static void text(ImDrawList imDrawList, ImFont imFont, float f, float f2, int n, String string) {
        CaesarWidgets.text(imDrawList, imFont, f, f2, n, string, false);
    }

    public static void text(ImDrawList imDrawList, ImFont imFont, float f, float f2, int n, String string, boolean bl) {
        int n2 = imFont != null ? Math.round(imFont.getFontSize() * localScale) : 0;
        HudChrome.text(imDrawList, imFont, n2, f, f2, CaesarWidgets.c(n), string, bl);
    }

    public static float textWidth(ImFont imFont, String string) {
        return imFont != null ? imFont.calcTextSizeAX(imFont.getFontSize() * localScale, Float.MAX_VALUE, 0.0f, string) : ImGui.calcTextSize((String)string).x;
    }

    public static float lineHeight(ImFont imFont) {
        return imFont != null ? imFont.getFontSize() * localScale : ImGui.getTextLineHeight();
    }

    public static String ellipsize(ImFont imFont, String string, float f) {
        int n;
        if (CaesarWidgets.textWidth(imFont, string) <= f) {
            return string;
        }
        for (n = string.length(); n > 0 && CaesarWidgets.textWidth(imFont, string.substring(0, n) + "...") > f; --n) {
        }
        return string.substring(0, n).stripTrailing() + "...";
    }

    public static int c(int n) {
        return ImGui.getColorU32i(n);
    }

    public static int withAlpha(int n, float f) {
        int n2 = Math.round((float)(n >>> 24 & 0xFF) * Math.max(0.0f, Math.min(1.0f, f)));
        return n2 << 24 | n & 0xFFFFFF;
    }

    public static void drawSwitch(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5) {
        float f6 = f4 * 0.5f;
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, CaesarWidgets.c(CaesarTheme.lerpColor(-11911366, GuiPalette.accent(), f5)), f6);
        float f7 = f6 - CaesarWidgets.s(2.5f);
        float f8 = f + f6 + (f3 - 2.0f * f6) * f5;
        imDrawList.addCircleFilled(f8, f2 + f6 + CaesarWidgets.s(1.0f), f7, CaesarWidgets.c(0x33000000), MobilePerformance.uiSegments(24, f7));
        imDrawList.addCircleFilled(f8, f2 + f6, f7, CaesarWidgets.c(-461067), MobilePerformance.uiSegments(24, f7));
    }

    public static boolean sliderFloat(String string, float[] fArray, float f, float f2, float f3) {
        return CaesarWidgets.sliderFloat(string, fArray, f, f2, f3, null);
    }

    public static boolean sliderFloat(String string, float[] fArray, float f, float f2, float f3, Snap snap) {
        float f4;
        float f5 = CaesarWidgets.s(18.0f);
        float f6 = ImGui.getCursorScreenPosX();
        float f7 = ImGui.getCursorScreenPosY() + f5 * 0.5f;
        ImGui.invisibleButton(string, f3, f5);
        boolean bl = ImGui.isItemHovered();
        boolean bl2 = ImGui.isItemActive();
        float f8 = CaesarWidgets.animate(ImGui.getItemID(), bl || bl2, 16.0f);
        boolean bl3 = false;
        if (bl2) {
            f4 = Math.max(0.0f, Math.min(1.0f, (ImGui.getIO().getMousePosX() - f6) / Math.max(1.0f, f3)));
            float f9 = f + f4 * (f2 - f);
            if (snap != null) {
                f9 = snap.apply(f9);
            }
            if (f9 != fArray[0]) {
                fArray[0] = f9;
                bl3 = true;
            }
        }
        f4 = CaesarWidgets.frac(fArray[0], f, f2);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        float f10 = CaesarWidgets.s(4.0f);
        float f11 = CaesarWidgets.s(6.5f) + CaesarWidgets.s(1.5f) * f8;
        float f12 = CaesarWidgets.s(7.0f);
        float f13 = f6 + f12;
        float f14 = f6 + f3 - f12;
        float f15 = f13 + f4 * (f14 - f13);
        imDrawList.addRectFilled(f13, f7 - f10 * 0.5f, f14, f7 + f10 * 0.5f, CaesarWidgets.c(-12240588), f10);
        if (f15 > f13 + 0.5f) {
            imDrawList.addRectFilled(f13, f7 - f10 * 0.5f, f15, f7 + f10 * 0.5f, CaesarWidgets.c(GuiPalette.accent()), f10);
        }
        if (f8 > 0.01f) {
            imDrawList.addCircleFilled(f15, f7, f11 + CaesarWidgets.s(4.0f), CaesarWidgets.c(CaesarWidgets.withAlpha(GuiPalette.accent(), 0.25f * f8)), MobilePerformance.uiSegments(24, f11 + CaesarWidgets.s(4.0f)));
        }
        imDrawList.addCircleFilled(f15, f7 + CaesarWidgets.s(1.0f), f11, CaesarWidgets.c(0x40000000), MobilePerformance.uiSegments(24, f11));
        imDrawList.addCircleFilled(f15, f7, f11, CaesarWidgets.c(-461067), MobilePerformance.uiSegments(24, f11));
        return bl3;
    }

    public static boolean chipButton(String string, String string2, float f, float f2, boolean bl) {
        float f3 = ImGui.getCursorScreenPosX();
        float f4 = ImGui.getCursorScreenPosY();
        boolean bl2 = ImGui.invisibleButton(string, f, f2);
        boolean bl3 = ImGui.isItemHovered();
        boolean bl4 = ImGui.isItemActive();
        float f5 = CaesarWidgets.animate(ImGui.getItemID(), bl3, 18.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        int n = bl ? CaesarTheme.lerpColor(GuiPalette.accent(), GuiPalette.accentHover(), f5 * 0.35f) : CaesarTheme.lerpColor(-13226454, -12240588, f5);
        int n2 = n;
        if (bl4) {
            n = CaesarTheme.lerpColor(n, -16777216, 0.12f);
        }
        imDrawList.addRectFilled(f3, f4, f3 + f, f4 + f2, CaesarWidgets.c(n), CaesarWidgets.s(7.0f));
        ImFont imFont = ImGui.getFont();
        float f6 = CaesarWidgets.textWidth(imFont, string2);
        CaesarWidgets.text(imDrawList, imFont, f3 + (f - f6) * 0.5f, f4 + (f2 - CaesarWidgets.lineHeight(imFont)) * 0.5f, bl ? -1 : -461582, string2);
        return bl2;
    }

    public static boolean iconButton(String string, float f) {
        float f2 = ImGui.getCursorScreenPosX();
        float f3 = ImGui.getCursorScreenPosY();
        boolean bl = ImGui.invisibleButton(string, f, f);
        float f4 = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 18.0f);
        ImGui.getWindowDrawList().addCircleFilled(f2 + f * 0.5f, f3 + f * 0.5f, f * 0.5f, CaesarWidgets.c(CaesarTheme.lerpColor(-13226454, -12240588, f4)), MobilePerformance.uiSegments(32, f * 0.5f));
        return bl;
    }

    public static int segmented(String string, String[] stringArray, int n, float f, float f2) {
        float f3 = ImGui.getCursorPosX();
        float f4 = ImGui.getCursorPosY();
        float f5 = ImGui.getCursorScreenPosX();
        float f6 = ImGui.getCursorScreenPosY();
        float f7 = CaesarWidgets.s(3.0f);
        float f8 = CaesarWidgets.s(8.0f);
        float f9 = (f - f7 * 2.0f) / (float)stringArray.length;
        float f10 = CaesarWidgets.ease(ImGui.getID(string), f7 + (float)n * f9, 18.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        imDrawList.addRectFilled(f5, f6, f5 + f, f6 + f2, CaesarWidgets.c(-13226454), f8);
        imDrawList.addRectFilled(f5 + f10, f6 + f7, f5 + f10 + f9, f6 + f2 - f7, CaesarWidgets.c(GuiPalette.accent()), f8 - f7);
        ImFont imFont = ImGui.getFont();
        int n2 = -1;
        for (int i = 0; i < stringArray.length; ++i) {
            ImGui.setCursorPos(f3 + f7 + (float)i * f9, f4 + f7);
            if (ImGui.invisibleButton(string + i, f9, f2 - f7 * 2.0f)) {
                n2 = i;
            }
            float f11 = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 18.0f);
            float f12 = f5 + f7 + (float)i * f9 + f9 * 0.5f;
            float f13 = Math.max(0.0f, 1.0f - Math.abs(f12 - (f5 + f10 + f9 * 0.5f)) / (f9 * 0.5f));
            int n3 = CaesarTheme.lerpColor(CaesarTheme.lerpColor(-4542808, -461582, f11), -1, f13);
            float f14 = CaesarWidgets.textWidth(imFont, stringArray[i]);
            CaesarWidgets.text(imDrawList, imFont, f12 - f14 * 0.5f, f6 + (f2 - CaesarWidgets.lineHeight(imFont)) * 0.5f, n3, stringArray[i]);
        }
        return n2;
    }

    public static int dropdown(String string, String string2, List<String> list, float f, float f2) {
        return CaesarWidgets.dropdown(string, string2, string2, list, f, f2, null);
    }

    public static int dropdown(String string, String string2, String string3, List<String> list, float f, float f2, ImString imString) {
        String string4 = string + "_popup";
        float f3 = ImGui.getCursorScreenPosX();
        float f4 = ImGui.getCursorScreenPosY();
        if (ImGui.invisibleButton(string, f, f2)) {
            ImGui.openPopup(string4);
            if (imString != null) {
                imString.set("");
            }
        }
        boolean bl = ImGui.isPopupOpen(string4);
        float f5 = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered() || bl, 18.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        float f6 = CaesarWidgets.s(7.0f);
        imDrawList.addRectFilled(f3, f4, f3 + f, f4 + f2, CaesarWidgets.c(CaesarTheme.lerpColor(-13226454, -12240588, f5)), f6);
        if (bl) {
            imDrawList.addRect(f3, f4, f3 + f, f4 + f2, CaesarWidgets.c(CaesarWidgets.withAlpha(GuiPalette.accent(), 0.8f)), f6, 0, CaesarWidgets.s(1.2f));
        }
        ImFont imFont = ImGui.getFont();
        CaesarWidgets.text(imDrawList, imFont, f3 + CaesarWidgets.s(10.0f), f4 + (f2 - CaesarWidgets.lineHeight(imFont)) * 0.5f, string2.isEmpty() ? -4542808 : -461582, CaesarWidgets.ellipsize(imFont, string3, f - CaesarWidgets.s(34.0f)));
        CaesarWidgets.chevron(imDrawList, f3 + f - CaesarWidgets.s(14.0f), f4 + f2 * 0.5f, CaesarWidgets.s(4.0f), -4542808, bl);
        int n = -1;
        float f7 = CaesarWidgets.animate(ImGui.getID(string4), bl, 22.0f);
        float f8 = CaesarWidgets.s(30.0f);
        float f9 = ImGui.getIO().getDisplaySizeY() - (f4 + f2);
        float f10 = CaesarWidgets.s(6.0f) * (1.0f - f7);
        if (f9 < CaesarWidgets.s(290.0f) && f4 > f9) {
            ImGui.setNextWindowPos(f3, f4 - CaesarWidgets.s(4.0f) + f10, 1, 0.0f, 1.0f);
        } else {
            ImGui.setNextWindowPos(f3, f4 + f2 + CaesarWidgets.s(4.0f) - f10);
        }
        ImGui.setNextWindowSizeConstraints(f, 0.0f, f, CaesarWidgets.s(280.0f));
        ImGui.pushStyleVar(0, Math.max(0.05f, f7));
        ImGui.pushStyleVar(2, CaesarWidgets.s(4.0f), CaesarWidgets.s(4.0f));
        ImGui.pushStyleVar(14, 0.0f, CaesarWidgets.s(2.0f));
        if (ImGui.beginPopup(string4, 8)) {
            int n2;
            float f11 = f - CaesarWidgets.s(8.0f);
            String string5 = "";
            if (imString != null) {
                if (ImGui.isWindowAppearing()) {
                    ImGui.setKeyboardFocusHere();
                }
                ImGui.pushStyleVar(11, CaesarWidgets.s(8.0f), CaesarWidgets.s(6.0f));
                ImGui.setNextItemWidth(f11);
                ImGui.inputTextWithHint("##search", "Search...", imString);
                boolean bl2 = CaesarWidgets.submittedWithEnter();
                ImGui.popStyleVar();
                string5 = imString.get().trim().toLowerCase(Locale.ROOT);
                if (bl2) {
                    for (n2 = 0; n2 < list.size() && n < 0; ++n2) {
                        if (!CaesarWidgets.matches(list.get(n2), string5)) continue;
                        n = n2;
                    }
                    if (n >= 0) {
                        ImGui.closeCurrentPopup();
                    }
                }
            }
            ImDrawList imDrawList2 = ImGui.getWindowDrawList();
            n2 = 0;
            for (int i = 0; i < list.size(); ++i) {
                String string6 = list.get(i);
                if (!CaesarWidgets.matches(string6, string5)) continue;
                n2 = 1;
                float f12 = ImGui.getCursorScreenPosX();
                float f13 = ImGui.getCursorScreenPosY();
                if (ImGui.invisibleButton("##opt" + i, f11, f8)) {
                    n = i;
                    ImGui.closeCurrentPopup();
                }
                boolean bl3 = string6.equals(string2);
                float f14 = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 20.0f);
                if (f14 > 0.01f) {
                    imDrawList2.addRectFilled(f12, f13, f12 + f11, f13 + f8, CaesarWidgets.c(CaesarWidgets.withAlpha(-12240588, f14)), CaesarWidgets.s(6.0f));
                }
                CaesarWidgets.text(imDrawList2, imFont, f12 + CaesarWidgets.s(10.0f), f13 + (f8 - CaesarWidgets.lineHeight(imFont)) * 0.5f, bl3 ? GuiPalette.accent() : -461582, CaesarWidgets.ellipsize(imFont, string6, f11 - CaesarWidgets.s(34.0f)));
                if (!bl3) continue;
                CaesarWidgets.check(imDrawList2, f12 + f11 - CaesarWidgets.s(14.0f), f13 + f8 * 0.5f, CaesarWidgets.s(5.0f), GuiPalette.accent());
            }
            if (n2 == 0) {
                float f15 = ImGui.getCursorScreenPosX();
                float f16 = ImGui.getCursorScreenPosY();
                ImGui.dummy(f11, f8);
                CaesarWidgets.text(imDrawList2, imFont, f15 + CaesarWidgets.s(10.0f), f16 + (f8 - CaesarWidgets.lineHeight(imFont)) * 0.5f, -4542808, list.isEmpty() ? "Nothing to pick yet" : "No matches");
            }
            ImGui.endPopup();
        }
        ImGui.popStyleVar(3);
        return n;
    }

    private static boolean matches(String string, String string2) {
        return string2.isEmpty() || string.toLowerCase(Locale.ROOT).contains(string2);
    }

    public static boolean submittedWithEnter() {
        return ImGui.isItemDeactivated() && (ImGui.isKeyPressed(525, false) || ImGui.isKeyPressed(627, false));
    }

    public static void chevron(ImDrawList imDrawList, float f, float f2, float f3, int n, boolean bl) {
        float f4 = bl ? -f3 * 0.5f : f3 * 0.5f;
        imDrawList.addLine(f - f3, f2 - f4, f, f2 + f4, CaesarWidgets.c(n), CaesarWidgets.s(1.6f));
        imDrawList.addLine(f, f2 + f4, f + f3, f2 - f4, CaesarWidgets.c(n), CaesarWidgets.s(1.6f));
    }

    public static void chevronLeft(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        imDrawList.addLine(f + f3 * 0.5f, f2 - f3, f - f3 * 0.5f, f2, CaesarWidgets.c(n), CaesarWidgets.s(2.0f));
        imDrawList.addLine(f - f3 * 0.5f, f2, f + f3 * 0.5f, f2 + f3, CaesarWidgets.c(n), CaesarWidgets.s(2.0f));
    }

    public static void chevronRight(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        imDrawList.addLine(f - f3 * 0.5f, f2 - f3, f + f3 * 0.5f, f2, CaesarWidgets.c(n), CaesarWidgets.s(2.0f));
        imDrawList.addLine(f + f3 * 0.5f, f2, f - f3 * 0.5f, f2 + f3, CaesarWidgets.c(n), CaesarWidgets.s(2.0f));
    }

    public static void chevronRotated(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        float f5 = (float)Math.cos(f4);
        float f6 = (float)Math.sin(f4);
        float f7 = f + f5 * f3 * 0.5f;
        float f8 = f2 + f6 * f3 * 0.5f;
        float f9 = f - f5 * f3 * 0.5f;
        float f10 = f2 - f6 * f3 * 0.5f;
        imDrawList.addLine(f9 - f6 * f3, f10 + f5 * f3, f7, f8, CaesarWidgets.c(n), CaesarWidgets.s(1.6f));
        imDrawList.addLine(f7, f8, f9 + f6 * f3, f10 - f5 * f3, CaesarWidgets.c(n), CaesarWidgets.s(1.6f));
    }

    public static void check(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        imDrawList.addLine(f - f3, f2, f - f3 * 0.3f, f2 + f3 * 0.7f, CaesarWidgets.c(n), CaesarWidgets.s(1.8f));
        imDrawList.addLine(f - f3 * 0.3f, f2 + f3 * 0.7f, f + f3, f2 - f3 * 0.7f, CaesarWidgets.c(n), CaesarWidgets.s(1.8f));
    }

    public static void cross(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        imDrawList.addLine(f - f3, f2 - f3, f + f3, f2 + f3, CaesarWidgets.c(n), CaesarWidgets.s(1.6f));
        imDrawList.addLine(f - f3, f2 + f3, f + f3, f2 - f3, CaesarWidgets.c(n), CaesarWidgets.s(1.6f));
    }

    public static void magnifier(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = f3 * 0.62f;
        imDrawList.addCircle(f - f3 * 0.15f, f2 - f3 * 0.15f, f4, CaesarWidgets.c(n), MobilePerformance.uiSegments(20, f4), CaesarWidgets.s(1.6f));
        imDrawList.addLine(f + f3 * 0.3f, f2 + f3 * 0.3f, f + f3, f2 + f3, CaesarWidgets.c(n), CaesarWidgets.s(1.8f));
    }

    public static void crosshair(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = CaesarWidgets.s(1.5f);
        imDrawList.addCircle(f, f2, f3 * 0.62f, CaesarWidgets.c(n), MobilePerformance.uiSegments(20, f3 * 0.62f), f4);
        imDrawList.addLine(f, f2 - f3, f, f2 - f3 * 0.35f, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f, f2 + f3 * 0.35f, f, f2 + f3, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f - f3, f2, f - f3 * 0.35f, f2, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f + f3 * 0.35f, f2, f + f3, f2, CaesarWidgets.c(n), f4);
    }

    public static void move(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        int n2 = CaesarWidgets.c(n);
        float f4 = CaesarWidgets.s(1.5f);
        float f5 = f3 * 0.42f;
        float f6 = f3 - f5 * 0.8f;
        imDrawList.addLine(f - f6, f2, f + f6, f2, n2, f4);
        imDrawList.addLine(f, f2 - f6, f, f2 + f6, n2, f4);
        imDrawList.addTriangleFilled(f - f3, f2, f - f3 + f5, f2 - f5, f - f3 + f5, f2 + f5, n2);
        imDrawList.addTriangleFilled(f + f3, f2, f + f3 - f5, f2 + f5, f + f3 - f5, f2 - f5, n2);
        imDrawList.addTriangleFilled(f, f2 - f3, f + f5, f2 - f3 + f5, f - f5, f2 - f3 + f5, n2);
        imDrawList.addTriangleFilled(f, f2 + f3, f - f5, f2 + f3 - f5, f + f5, f2 + f3 - f5, n2);
    }

    public static void grid(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = f3 * 0.18f;
        float f5 = f3 * 0.8f;
        imDrawList.addRectFilled(f - f5, f2 - f5, f - f4, f2 - f4, CaesarWidgets.c(n), CaesarWidgets.s(1.5f));
        imDrawList.addRectFilled(f + f4, f2 - f5, f + f5, f2 - f4, CaesarWidgets.c(n), CaesarWidgets.s(1.5f));
        imDrawList.addRectFilled(f - f5, f2 + f4, f - f4, f2 + f5, CaesarWidgets.c(n), CaesarWidgets.s(1.5f));
        imDrawList.addRectFilled(f + f4, f2 + f4, f + f5, f2 + f5, CaesarWidgets.c(n), CaesarWidgets.s(1.5f));
    }

    public static void ring(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        imDrawList.addCircle(f, f2, f3 * 0.62f, CaesarWidgets.c(n), MobilePerformance.uiSegments(24, f3 * 0.62f), f3 * 0.42f);
    }

    public static void eye(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = CaesarWidgets.s(1.5f);
        imDrawList.addBezierQuadratic(f - f3, f2, f, f2 - f3 * 1.15f, f + f3, f2, CaesarWidgets.c(n), f4, 16);
        imDrawList.addBezierQuadratic(f - f3, f2, f, f2 + f3 * 1.15f, f + f3, f2, CaesarWidgets.c(n), f4, 16);
        imDrawList.addCircleFilled(f, f2, f3 * 0.3f, CaesarWidgets.c(n), MobilePerformance.uiSegments(16, f3 * 0.3f));
    }

    public static void monitor(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = CaesarWidgets.s(1.5f);
        imDrawList.addRect(f - f3, f2 - f3 * 0.8f, f + f3, f2 + f3 * 0.4f, CaesarWidgets.c(n), CaesarWidgets.s(2.0f), 0, f4);
        imDrawList.addLine(f, f2 + f3 * 0.4f, f, f2 + f3 * 0.8f, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f - f3 * 0.5f, f2 + f3 * 0.85f, f + f3 * 0.5f, f2 + f3 * 0.85f, CaesarWidgets.c(n), f4);
    }

    public static void papyrus(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = CaesarWidgets.s(1.5f);
        float f5 = f3 * 0.36f;
        float f6 = f3 * 0.85f;
        float f7 = f3 * 0.62f;
        imDrawList.addRect(f - f3, f2 - f6, f - f3 + f5, f2 + f6, CaesarWidgets.c(n), f5 * 0.5f, 0, f4);
        imDrawList.addRect(f + f3 - f5, f2 - f6, f + f3, f2 + f6, CaesarWidgets.c(n), f5 * 0.5f, 0, f4);
        imDrawList.addLine(f - f3 + f5, f2 - f7, f + f3 - f5, f2 - f7, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f - f3 + f5, f2 + f7, f + f3 - f5, f2 + f7, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f - f3 * 0.3f, f2 - f3 * 0.15f, f + f3 * 0.3f, f2 - f3 * 0.15f, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f - f3 * 0.3f, f2 + f3 * 0.22f, f + f3 * 0.12f, f2 + f3 * 0.22f, CaesarWidgets.c(n), f4);
    }

    public static void house(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = CaesarWidgets.s(1.5f);
        imDrawList.addLine(f - f3, f2 - f3 * 0.05f, f, f2 - f3 * 0.95f, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f, f2 - f3 * 0.95f, f + f3, f2 - f3 * 0.05f, CaesarWidgets.c(n), f4);
        imDrawList.addRect(f - f3 * 0.7f, f2 - f3 * 0.3f, f + f3 * 0.7f, f2 + f3 * 0.85f, CaesarWidgets.c(n), 0.0f, 0, f4);
        imDrawList.addRectFilled(f - f3 * 0.2f, f2 + f3 * 0.25f, f + f3 * 0.2f, f2 + f3 * 0.85f, CaesarWidgets.c(n));
    }

    public static void ankh(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = CaesarWidgets.s(1.5f);
        float f5 = f2 - f3 * 0.15f;
        float f6 = f2 - f3;
        imDrawList.addBezierCubic(f, f5, f - f3 * 0.62f, f5 - f3 * 0.3f, f - f3 * 0.5f, f6, f, f6, CaesarWidgets.c(n), f4, 12);
        imDrawList.addBezierCubic(f, f5, f + f3 * 0.62f, f5 - f3 * 0.3f, f + f3 * 0.5f, f6, f, f6, CaesarWidgets.c(n), f4, 12);
        imDrawList.addLine(f - f3 * 0.72f, f5, f + f3 * 0.72f, f5, CaesarWidgets.c(n), f4);
        imDrawList.addLine(f, f5, f, f2 + f3, CaesarWidgets.c(n), f4);
    }

    public static void tesserae(ImDrawList imDrawList, float f, float f2, float f3, int n, int n2) {
        float f4 = f3 * 0.16f;
        float f5 = f3 * 0.86f;
        float f6 = CaesarWidgets.s(1.5f);
        float f7 = CaesarWidgets.s(1.5f);
        imDrawList.addRect(f - f5, f2 - f5, f - f4, f2 - f4, CaesarWidgets.c(n), f6, 0, f7);
        imDrawList.addRectFilled(f + f4, f2 - f5, f + f5, f2 - f4, CaesarWidgets.c(n2), f6);
        imDrawList.addRect(f - f5, f2 + f4, f - f4, f2 + f5, CaesarWidgets.c(n), f6, 0, f7);
        imDrawList.addRect(f + f4, f2 + f4, f + f5, f2 + f5, CaesarWidgets.c(n), f6, 0, f7);
    }

    public static void visor(ImDrawList imDrawList, float f, float f2, float f3, int n, int n2) {
        float f4 = CaesarWidgets.s(1.5f);
        int n3 = CaesarWidgets.c(n);
        imDrawList.addRect(f - f3, f2 - f3 * 0.78f, f + f3, f2 + f3 * 0.5f, n3, CaesarWidgets.s(2.5f), 0, f4);
        imDrawList.addLine(f - f3 * 0.45f, f2 + f3 * 0.9f, f + f3 * 0.45f, f2 + f3 * 0.9f, n3, f4);
        imDrawList.addLine(f, f2 + f3 * 0.5f, f, f2 + f3 * 0.9f, n3, f4);
        float f5 = f2 - f3 * 0.14f;
        float f6 = f3 * 0.56f;
        imDrawList.addBezierQuadratic(f - f6, f5, f, f5 - f3 * 0.55f, f + f6, f5, n3, f4, 12);
        imDrawList.addBezierQuadratic(f - f6, f5, f, f5 + f3 * 0.55f, f + f6, f5, n3, f4, 12);
        imDrawList.addCircleFilled(f, f5, f3 * 0.17f, CaesarWidgets.c(n2), 12);
    }

    public static void palette(ImDrawList imDrawList, float f, float f2, float f3, int n, int n2) {
        float f4 = CaesarWidgets.s(1.5f);
        int n3 = CaesarWidgets.c(n);
        float f5 = f3 * 0.92f;
        imDrawList.pathClear();
        imDrawList.pathArcTo(f, f2, f5, 0.55f, 5.8500004f, MobilePerformance.uiSegments(28, f5));
        imDrawList.pathStroke(n3, 0, f4);
        float f6 = 0.55f;
        float f7 = 5.8500004f;
        float f8 = f + (float)Math.cos(f6) * f5;
        float f9 = f2 + (float)Math.sin(f6) * f5;
        float f10 = f + (float)Math.cos(f7) * f5;
        float f11 = f2 + (float)Math.sin(f7) * f5;
        imDrawList.addBezierQuadratic(f10, f11, f + f3 * 0.25f, f2 + f3 * 0.12f, f8, f9, n3, f4, 10);
        float f12 = f3 * 0.16f;
        imDrawList.addCircleFilled(f - f3 * 0.42f, f2 - f3 * 0.3f, f12, CaesarWidgets.c(n2), 10);
        imDrawList.addCircleFilled(f + f3 * 0.05f, f2 - f3 * 0.52f, f12, CaesarWidgets.c(-8860688), 10);
        imDrawList.addCircleFilled(f - f3 * 0.48f, f2 + f3 * 0.28f, f12, CaesarWidgets.c(-1052428), 10);
    }

    public static void scroll(ImDrawList imDrawList, float f, float f2, float f3, int n, int n2) {
        float f4 = CaesarWidgets.s(1.5f);
        int n3 = CaesarWidgets.c(n);
        float f5 = f3 * 0.62f;
        float f6 = f3 * 0.26f;
        imDrawList.addRect(f - f5, f2 - f3 * 0.78f, f + f5, f2 + f3 * 0.78f, n3, 0.0f, 0, f4);
        imDrawList.addRectFilled(f - f5 - f3 * 0.22f, f2 - f3 - f6 * 0.2f, f + f5 + f3 * 0.22f, f2 - f3 + f6, CaesarWidgets.c(n), f6 * 0.5f);
        imDrawList.addRectFilled(f - f5 - f3 * 0.22f, f2 + f3 - f6, f + f5 + f3 * 0.22f, f2 + f3 + f6 * 0.2f, CaesarWidgets.c(n), f6 * 0.5f);
        imDrawList.addLine(f - f5 * 0.6f, f2 - f3 * 0.32f, f + f5 * 0.6f, f2 - f3 * 0.32f, n3, f4);
        imDrawList.addLine(f - f5 * 0.6f, f2 + f3 * 0.02f, f + f5 * 0.6f, f2 + f3 * 0.02f, n3, f4);
        imDrawList.addLine(f - f5 * 0.6f, f2 + f3 * 0.36f, f + f5 * 0.15f, f2 + f3 * 0.36f, CaesarWidgets.c(n2), f4);
    }

    public static void busts(ImDrawList imDrawList, float f, float f2, float f3, int n, int n2) {
        float f4 = CaesarWidgets.s(1.5f);
        float f5 = f3 * 0.3f;
        float f6 = f + f3 * 0.36f;
        imDrawList.addCircle(f6, f2 - f3 * 0.42f, f5 * 0.9f, CaesarWidgets.c(n), 14, f4);
        imDrawList.pathClear();
        imDrawList.pathArcTo(f6, f2 + f3 * 0.62f, f3 * 0.52f, 3.3f, 6.12f, 12);
        imDrawList.pathStroke(CaesarWidgets.c(n), 0, f4);
        float f7 = f - f3 * 0.3f;
        imDrawList.addCircleFilled(f7, f2 - f3 * 0.3f, f5, CaesarWidgets.c(n2), 16);
        imDrawList.pathClear();
        imDrawList.pathArcTo(f7, f2 + f3 * 0.86f, f3 * 0.66f, 3.25f, 6.17f, 14);
        imDrawList.pathFillConvex(CaesarWidgets.c(n2));
    }

    public static void laurel(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        int n2 = CaesarWidgets.c(n);
        float f4 = CaesarWidgets.s(1.2f);
        float f5 = f3 * 0.42f;
        for (int i = -1; i <= 1; i += 2) {
            float f6 = i < 0 ? 1.95f : 1.19f;
            float f7 = i < 0 ? 4.25f : -1.11f;
            float f8 = Math.signum(f7 - f6);
            imDrawList.pathClear();
            imDrawList.pathArcTo(f, f2, f3, f6, f7, 14);
            imDrawList.pathStroke(n2, 0, f4);
            for (int j = 0; j < 5; ++j) {
                float f9 = f6 + (f7 - f6) * ((float)j + 0.6f) / 5.0f;
                float f10 = f + (float)Math.cos(f9) * f3;
                float f11 = f2 + (float)Math.sin(f9) * f3;
                float f12 = -((float)Math.sin(f9)) * f8;
                float f13 = (float)Math.cos(f9) * f8;
                for (int k = -1; k <= 1; k += 2) {
                    float f14 = 0.6f * (float)k;
                    float f15 = f12 * (float)Math.cos(f14) - f13 * (float)Math.sin(f14);
                    float f16 = f12 * (float)Math.sin(f14) + f13 * (float)Math.cos(f14);
                    float f17 = k * i > 0 ? f5 : f5 * 0.85f;
                    float f18 = f10 + f15 * f17 * 0.5f;
                    float f19 = f11 + f16 * f17 * 0.5f;
                    float f20 = f17 * 0.3f;
                    imDrawList.addQuadFilled(f10, f11, f18 - f16 * f20, f19 + f15 * f20, f10 + f15 * f17, f11 + f16 * f17, f18 + f16 * f20, f19 - f15 * f20, n2);
                }
            }
        }
    }

    public static void diamond(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        imDrawList.addQuadFilled(f, f2 - f3, f + f3, f2, f, f2 + f3, f - f3, f2, CaesarWidgets.c(n));
    }

    private static float frac(float f, float f2, float f3) {
        float f4 = f3 - f2;
        return f4 < 1.0E-6f ? 0.0f : Math.max(0.0f, Math.min(1.0f, (f - f2) / f4));
    }

    @FunctionalInterface
    @Environment(value=EnvType.CLIENT)
    public static interface Snap {
        public float apply(float var1);
    }
}
