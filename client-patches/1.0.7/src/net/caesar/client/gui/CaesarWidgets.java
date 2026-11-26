/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  imgui.ImDrawList
 *  imgui.ImFont
 *  imgui.ImGui
 *  imgui.type.ImString
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 */
package net.caesar.client.gui;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.type.ImString;
import java.util.List;
import java.util.Locale;
import net.caesar.client.gui.CaesarTheme;
import net.caesar.client.gui.ClickGuiRenderer;
import net.caesar.client.gui.GuiPalette;
import net.caesar.client.gui.HudChrome;
import net.caesar.client.gui.Motion;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.util.MobilePerformance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class CaesarWidgets {
    private static final float POPUP_MAX_H = 280.0f;
    private static final Motion.Store ANIM = new Motion.Store();
    private static float localScale = 1.0f;

    private CaesarWidgets() {
    }

    public static float s(float v) {
        return v * ImGuiManager.getInstance().uiScale() * localScale;
    }

    public static float localScale() {
        return localScale;
    }

    public static void setLocalScale(float scale) {
        localScale = scale > 0.05f ? scale : 1.0f;
    }

    public static float animate(int key, boolean on, float speed) {
        return CaesarWidgets.ease(key, on ? 1.0f : 0.0f, speed);
    }

    private static float ease(int key, float target, float speed) {
        return ANIM.ease(key, target, ClickGuiRenderer.animationDelta(ImGuiManager.getInstance().frameDelta()), speed);
    }

    public static void text(ImDrawList dl, ImFont font, float x, float y, int color, String text) {
        CaesarWidgets.text(dl, font, x, y, color, text, false);
    }

    public static void text(ImDrawList dl, ImFont font, float x, float y, int color, String text, boolean guard) {
        int size = font != null ? Math.round(font.getFontSize() * localScale) : 0;
        HudChrome.text(dl, font, size, x, y, CaesarWidgets.c(color), text, guard);
    }

    public static float textWidth(ImFont font, String text) {
        return font != null ? font.calcTextSizeAX(font.getFontSize() * localScale, Float.MAX_VALUE, 0.0f, text) : ImGui.calcTextSize((String)text).x;
    }

    public static float lineHeight(ImFont font) {
        return font != null ? font.getFontSize() * localScale : ImGui.getTextLineHeight();
    }

    public static String ellipsize(ImFont font, String text, float maxW) {
        int end;
        if (CaesarWidgets.textWidth(font, text) <= maxW) {
            return text;
        }
        for (end = text.length(); end > 0 && CaesarWidgets.textWidth(font, text.substring(0, end) + "...") > maxW; --end) {
        }
        return text.substring(0, end).stripTrailing() + "...";
    }

    public static int c(int color) {
        return ImGui.getColorU32i((int)color);
    }

    public static int withAlpha(int color, float alpha) {
        int a = Math.round((float)(color >>> 24 & 0xFF) * Math.max(0.0f, Math.min(1.0f, alpha)));
        return a << 24 | color & 0xFFFFFF;
    }

    public static void drawSwitch(ImDrawList dl, float x, float y, float w, float h, float t) {
        float r = h * 0.5f;
        dl.addRectFilled(x, y, x + w, y + h, CaesarWidgets.c(CaesarTheme.lerpColor(-11911366, GuiPalette.accent(), t)), r);
        float knobR = r - CaesarWidgets.s(2.5f);
        float cx = x + r + (w - 2.0f * r) * t;
        dl.addCircleFilled(cx, y + r + CaesarWidgets.s(1.0f), knobR, CaesarWidgets.c(0x33000000), MobilePerformance.uiSegments(24, knobR));
        dl.addCircleFilled(cx, y + r, knobR, CaesarWidgets.c(-461067), MobilePerformance.uiSegments(24, knobR));
    }

    public static boolean sliderFloat(String id, float[] value, float min, float max, float width) {
        return CaesarWidgets.sliderFloat(id, value, min, max, width, null);
    }

    public static boolean sliderFloat(String id, float[] value, float min, float max, float width, Snap snap) {
        float t;
        float hitH = CaesarWidgets.s(18.0f);
        float sx = ImGui.getCursorScreenPosX();
        float cy = ImGui.getCursorScreenPosY() + hitH * 0.5f;
        ImGui.invisibleButton((String)id, (float)width, (float)hitH);
        boolean hovered = ImGui.isItemHovered();
        boolean held = ImGui.isItemActive();
        float focus = CaesarWidgets.animate(ImGui.getItemID(), hovered || held, 16.0f);
        boolean changed = false;
        if (held) {
            t = Math.max(0.0f, Math.min(1.0f, (ImGui.getIO().getMousePosX() - sx) / Math.max(1.0f, width)));
            float nv = min + t * (max - min);
            if (snap != null) {
                nv = snap.apply(nv);
            }
            if (nv != value[0]) {
                value[0] = nv;
                changed = true;
            }
        }
        t = CaesarWidgets.frac(value[0], min, max);
        ImDrawList dl = ImGui.getWindowDrawList();
        float trackH = CaesarWidgets.s(4.0f);
        float knobR = CaesarWidgets.s(6.5f) + CaesarWidgets.s(1.5f) * focus;
        float inset = CaesarWidgets.s(7.0f);
        float x0 = sx + inset;
        float x1 = sx + width - inset;
        float fillX = x0 + t * (x1 - x0);
        dl.addRectFilled(x0, cy - trackH * 0.5f, x1, cy + trackH * 0.5f, CaesarWidgets.c(-12240588), trackH);
        if (fillX > x0 + 0.5f) {
            dl.addRectFilled(x0, cy - trackH * 0.5f, fillX, cy + trackH * 0.5f, CaesarWidgets.c(GuiPalette.accent()), trackH);
        }
        if (focus > 0.01f) {
            dl.addCircleFilled(fillX, cy, knobR + CaesarWidgets.s(4.0f), CaesarWidgets.c(CaesarWidgets.withAlpha(GuiPalette.accent(), 0.25f * focus)), MobilePerformance.uiSegments(24, knobR + CaesarWidgets.s(4.0f)));
        }
        dl.addCircleFilled(fillX, cy + CaesarWidgets.s(1.0f), knobR, CaesarWidgets.c(0x40000000), MobilePerformance.uiSegments(24, knobR));
        dl.addCircleFilled(fillX, cy, knobR, CaesarWidgets.c(-461067), MobilePerformance.uiSegments(24, knobR));
        return changed;
    }

    public static boolean chipButton(String id, String label, float w, float h, boolean active) {
        int bg;
        float sx = ImGui.getCursorScreenPosX();
        float sy = ImGui.getCursorScreenPosY();
        boolean clicked = ImGui.invisibleButton((String)id, (float)w, (float)h);
        boolean hovered = ImGui.isItemHovered();
        boolean held = ImGui.isItemActive();
        float hover = CaesarWidgets.animate(ImGui.getItemID(), hovered, 18.0f);
        ImDrawList dl = ImGui.getWindowDrawList();
        int n = bg = active ? CaesarTheme.lerpColor(GuiPalette.accent(), GuiPalette.accentHover(), hover * 0.35f) : CaesarTheme.lerpColor(-13226454, -12240588, hover);
        if (held) {
            bg = CaesarTheme.lerpColor(bg, -16777216, 0.12f);
        }
        dl.addRectFilled(sx, sy, sx + w, sy + h, CaesarWidgets.c(bg), CaesarWidgets.s(7.0f));
        ImFont font = ImGui.getFont();
        float tw = CaesarWidgets.textWidth(font, label);
        CaesarWidgets.text(dl, font, sx + (w - tw) * 0.5f, sy + (h - CaesarWidgets.lineHeight(font)) * 0.5f, active ? -1 : -461582, label);
        return clicked;
    }

    public static boolean iconButton(String id, float size) {
        float sx = ImGui.getCursorScreenPosX();
        float sy = ImGui.getCursorScreenPosY();
        boolean clicked = ImGui.invisibleButton((String)id, (float)size, (float)size);
        float hover = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 18.0f);
        ImGui.getWindowDrawList().addCircleFilled(sx + size * 0.5f, sy + size * 0.5f, size * 0.5f, CaesarWidgets.c(CaesarTheme.lerpColor(-13226454, -12240588, hover)), MobilePerformance.uiSegments(32, size * 0.5f));
        return clicked;
    }

    public static int segmented(String id, String[] labels, int selected, float w, float h) {
        float localX = ImGui.getCursorPosX();
        float localY = ImGui.getCursorPosY();
        float bx = ImGui.getCursorScreenPosX();
        float by = ImGui.getCursorScreenPosY();
        float inner = CaesarWidgets.s(3.0f);
        float r = CaesarWidgets.s(8.0f);
        float segW = (w - inner * 2.0f) / (float)labels.length;
        float pillX = CaesarWidgets.ease(ImGui.getID((String)id), inner + (float)selected * segW, 18.0f);
        ImDrawList dl = ImGui.getWindowDrawList();
        dl.addRectFilled(bx, by, bx + w, by + h, CaesarWidgets.c(-13226454), r);
        dl.addRectFilled(bx + pillX, by + inner, bx + pillX + segW, by + h - inner, CaesarWidgets.c(GuiPalette.accent()), r - inner);
        ImFont font = ImGui.getFont();
        int clicked = -1;
        for (int i = 0; i < labels.length; ++i) {
            ImGui.setCursorPos((float)(localX + inner + (float)i * segW), (float)(localY + inner));
            if (ImGui.invisibleButton((String)(id + i), (float)segW, (float)(h - inner * 2.0f))) {
                clicked = i;
            }
            float hover = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 18.0f);
            float centre = bx + inner + (float)i * segW + segW * 0.5f;
            float cover = Math.max(0.0f, 1.0f - Math.abs(centre - (bx + pillX + segW * 0.5f)) / (segW * 0.5f));
            int color = CaesarTheme.lerpColor(CaesarTheme.lerpColor(-4542808, -461582, hover), -1, cover);
            float tw = CaesarWidgets.textWidth(font, labels[i]);
            CaesarWidgets.text(dl, font, centre - tw * 0.5f, by + (h - CaesarWidgets.lineHeight(font)) * 0.5f, color, labels[i]);
        }
        return clicked;
    }

    public static int dropdown(String id, String current, List<String> options, float w, float h) {
        return CaesarWidgets.dropdown(id, current, current, options, w, h, null);
    }

    public static int dropdown(String id, String current, String label, List<String> options, float w, float h, ImString query) {
        String popupId = id + "_popup";
        float sx = ImGui.getCursorScreenPosX();
        float sy = ImGui.getCursorScreenPosY();
        if (ImGui.invisibleButton((String)id, (float)w, (float)h)) {
            ImGui.openPopup((String)popupId);
            if (query != null) {
                query.set("");
            }
        }
        boolean open = ImGui.isPopupOpen((String)popupId);
        float hover = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered() || open, 18.0f);
        ImDrawList dl = ImGui.getWindowDrawList();
        float r = CaesarWidgets.s(7.0f);
        dl.addRectFilled(sx, sy, sx + w, sy + h, CaesarWidgets.c(CaesarTheme.lerpColor(-13226454, -12240588, hover)), r);
        if (open) {
            dl.addRect(sx, sy, sx + w, sy + h, CaesarWidgets.c(CaesarWidgets.withAlpha(GuiPalette.accent(), 0.8f)), r, 0, CaesarWidgets.s(1.2f));
        }
        ImFont font = ImGui.getFont();
        CaesarWidgets.text(dl, font, sx + CaesarWidgets.s(10.0f), sy + (h - CaesarWidgets.lineHeight(font)) * 0.5f, current.isEmpty() ? -4542808 : -461582, CaesarWidgets.ellipsize(font, label, w - CaesarWidgets.s(34.0f)));
        CaesarWidgets.chevron(dl, sx + w - CaesarWidgets.s(14.0f), sy + h * 0.5f, CaesarWidgets.s(4.0f), -4542808, open);
        int picked = -1;
        float popupAnim = CaesarWidgets.animate(ImGui.getID((String)popupId), open, 22.0f);
        float itemH = CaesarWidgets.s(30.0f);
        float roomBelow = ImGui.getIO().getDisplaySizeY() - (sy + h);
        float slide = CaesarWidgets.s(6.0f) * (1.0f - popupAnim);
        if (roomBelow < CaesarWidgets.s(290.0f) && sy > roomBelow) {
            ImGui.setNextWindowPos((float)sx, (float)(sy - CaesarWidgets.s(4.0f) + slide), (int)1, (float)0.0f, (float)1.0f);
        } else {
            ImGui.setNextWindowPos((float)sx, (float)(sy + h + CaesarWidgets.s(4.0f) - slide));
        }
        ImGui.setNextWindowSizeConstraints((float)w, (float)0.0f, (float)w, (float)CaesarWidgets.s(280.0f));
        ImGui.pushStyleVar((int)0, (float)Math.max(0.05f, popupAnim));
        ImGui.pushStyleVar((int)2, (float)CaesarWidgets.s(4.0f), (float)CaesarWidgets.s(4.0f));
        ImGui.pushStyleVar((int)14, (float)0.0f, (float)CaesarWidgets.s(2.0f));
        if (ImGui.beginPopup((String)popupId, (int)8)) {
            float rowW = w - CaesarWidgets.s(8.0f);
            String needle = "";
            if (query != null) {
                if (ImGui.isWindowAppearing()) {
                    ImGui.setKeyboardFocusHere();
                }
                ImGui.pushStyleVar((int)11, (float)CaesarWidgets.s(8.0f), (float)CaesarWidgets.s(6.0f));
                ImGui.setNextItemWidth((float)rowW);
                ImGui.inputTextWithHint((String)"##search", (String)"Search...", (ImString)query);
                boolean enter = CaesarWidgets.submittedWithEnter();
                ImGui.popStyleVar();
                needle = query.get().trim().toLowerCase(Locale.ROOT);
                if (enter) {
                    for (int i = 0; i < options.size() && picked < 0; ++i) {
                        if (!CaesarWidgets.matches(options.get(i), needle)) continue;
                        picked = i;
                    }
                    if (picked >= 0) {
                        ImGui.closeCurrentPopup();
                    }
                }
            }
            ImDrawList pdl = ImGui.getWindowDrawList();
            boolean any = false;
            for (int i = 0; i < options.size(); ++i) {
                String option = options.get(i);
                if (!CaesarWidgets.matches(option, needle)) continue;
                any = true;
                float rx = ImGui.getCursorScreenPosX();
                float ry = ImGui.getCursorScreenPosY();
                if (ImGui.invisibleButton((String)("##opt" + i), (float)rowW, (float)itemH)) {
                    picked = i;
                    ImGui.closeCurrentPopup();
                }
                boolean selected = option.equals(current);
                float rowHover = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 20.0f);
                if (rowHover > 0.01f) {
                    pdl.addRectFilled(rx, ry, rx + rowW, ry + itemH, CaesarWidgets.c(CaesarWidgets.withAlpha(-12240588, rowHover)), CaesarWidgets.s(6.0f));
                }
                CaesarWidgets.text(pdl, font, rx + CaesarWidgets.s(10.0f), ry + (itemH - CaesarWidgets.lineHeight(font)) * 0.5f, selected ? GuiPalette.accent() : -461582, CaesarWidgets.ellipsize(font, option, rowW - CaesarWidgets.s(34.0f)));
                if (!selected) continue;
                CaesarWidgets.check(pdl, rx + rowW - CaesarWidgets.s(14.0f), ry + itemH * 0.5f, CaesarWidgets.s(5.0f), GuiPalette.accent());
            }
            if (!any) {
                float rx = ImGui.getCursorScreenPosX();
                float ry = ImGui.getCursorScreenPosY();
                ImGui.dummy((float)rowW, (float)itemH);
                CaesarWidgets.text(pdl, font, rx + CaesarWidgets.s(10.0f), ry + (itemH - CaesarWidgets.lineHeight(font)) * 0.5f, -4542808, options.isEmpty() ? "Nothing to pick yet" : "No matches");
            }
            ImGui.endPopup();
        }
        ImGui.popStyleVar((int)3);
        return picked;
    }

    private static boolean matches(String option, String needle) {
        return needle.isEmpty() || option.toLowerCase(Locale.ROOT).contains(needle);
    }

    public static boolean submittedWithEnter() {
        return ImGui.isItemDeactivated() && (ImGui.isKeyPressed((int)525, (boolean)false) || ImGui.isKeyPressed((int)627, (boolean)false));
    }

    public static void chevron(ImDrawList dl, float cx, float cy, float r, int color, boolean up) {
        float dy = up ? -r * 0.5f : r * 0.5f;
        dl.addLine(cx - r, cy - dy, cx, cy + dy, CaesarWidgets.c(color), CaesarWidgets.s(1.6f));
        dl.addLine(cx, cy + dy, cx + r, cy - dy, CaesarWidgets.c(color), CaesarWidgets.s(1.6f));
    }

    public static void chevronLeft(ImDrawList dl, float cx, float cy, float r, int color) {
        dl.addLine(cx + r * 0.5f, cy - r, cx - r * 0.5f, cy, CaesarWidgets.c(color), CaesarWidgets.s(2.0f));
        dl.addLine(cx - r * 0.5f, cy, cx + r * 0.5f, cy + r, CaesarWidgets.c(color), CaesarWidgets.s(2.0f));
    }

    public static void chevronRight(ImDrawList dl, float cx, float cy, float r, int color) {
        dl.addLine(cx - r * 0.5f, cy - r, cx + r * 0.5f, cy, CaesarWidgets.c(color), CaesarWidgets.s(2.0f));
        dl.addLine(cx + r * 0.5f, cy, cx - r * 0.5f, cy + r, CaesarWidgets.c(color), CaesarWidgets.s(2.0f));
    }

    public static void chevronRotated(ImDrawList dl, float cx, float cy, float r, int color, float angle) {
        float dx = (float)Math.cos(angle);
        float dy = (float)Math.sin(angle);
        float tipX = cx + dx * r * 0.5f;
        float tipY = cy + dy * r * 0.5f;
        float backX = cx - dx * r * 0.5f;
        float backY = cy - dy * r * 0.5f;
        dl.addLine(backX - dy * r, backY + dx * r, tipX, tipY, CaesarWidgets.c(color), CaesarWidgets.s(1.6f));
        dl.addLine(tipX, tipY, backX + dy * r, backY - dx * r, CaesarWidgets.c(color), CaesarWidgets.s(1.6f));
    }

    public static void check(ImDrawList dl, float cx, float cy, float r, int color) {
        dl.addLine(cx - r, cy, cx - r * 0.3f, cy + r * 0.7f, CaesarWidgets.c(color), CaesarWidgets.s(1.8f));
        dl.addLine(cx - r * 0.3f, cy + r * 0.7f, cx + r, cy - r * 0.7f, CaesarWidgets.c(color), CaesarWidgets.s(1.8f));
    }

    public static void cross(ImDrawList dl, float cx, float cy, float r, int color) {
        dl.addLine(cx - r, cy - r, cx + r, cy + r, CaesarWidgets.c(color), CaesarWidgets.s(1.6f));
        dl.addLine(cx - r, cy + r, cx + r, cy - r, CaesarWidgets.c(color), CaesarWidgets.s(1.6f));
    }

    public static void magnifier(ImDrawList dl, float cx, float cy, float r, int color) {
        float cr = r * 0.62f;
        dl.addCircle(cx - r * 0.15f, cy - r * 0.15f, cr, CaesarWidgets.c(color), MobilePerformance.uiSegments(20, cr), CaesarWidgets.s(1.6f));
        dl.addLine(cx + r * 0.3f, cy + r * 0.3f, cx + r, cy + r, CaesarWidgets.c(color), CaesarWidgets.s(1.8f));
    }

    public static void crosshair(ImDrawList dl, float cx, float cy, float r, int color) {
        float t = CaesarWidgets.s(1.5f);
        dl.addCircle(cx, cy, r * 0.62f, CaesarWidgets.c(color), MobilePerformance.uiSegments(20, r * 0.62f), t);
        dl.addLine(cx, cy - r, cx, cy - r * 0.35f, CaesarWidgets.c(color), t);
        dl.addLine(cx, cy + r * 0.35f, cx, cy + r, CaesarWidgets.c(color), t);
        dl.addLine(cx - r, cy, cx - r * 0.35f, cy, CaesarWidgets.c(color), t);
        dl.addLine(cx + r * 0.35f, cy, cx + r, cy, CaesarWidgets.c(color), t);
    }

    public static void move(ImDrawList dl, float cx, float cy, float r, int color) {
        int col = CaesarWidgets.c(color);
        float t = CaesarWidgets.s(1.5f);
        float head = r * 0.42f;
        float shaft = r - head * 0.8f;
        dl.addLine(cx - shaft, cy, cx + shaft, cy, col, t);
        dl.addLine(cx, cy - shaft, cx, cy + shaft, col, t);
        dl.addTriangleFilled(cx - r, cy, cx - r + head, cy - head, cx - r + head, cy + head, col);
        dl.addTriangleFilled(cx + r, cy, cx + r - head, cy + head, cx + r - head, cy - head, col);
        dl.addTriangleFilled(cx, cy - r, cx + head, cy - r + head, cx - head, cy - r + head, col);
        dl.addTriangleFilled(cx, cy + r, cx - head, cy + r - head, cx + head, cy + r - head, col);
    }

    public static void grid(ImDrawList dl, float cx, float cy, float r, int color) {
        float g = r * 0.18f;
        float c = r * 0.8f;
        dl.addRectFilled(cx - c, cy - c, cx - g, cy - g, CaesarWidgets.c(color), CaesarWidgets.s(1.5f));
        dl.addRectFilled(cx + g, cy - c, cx + c, cy - g, CaesarWidgets.c(color), CaesarWidgets.s(1.5f));
        dl.addRectFilled(cx - c, cy + g, cx - g, cy + c, CaesarWidgets.c(color), CaesarWidgets.s(1.5f));
        dl.addRectFilled(cx + g, cy + g, cx + c, cy + c, CaesarWidgets.c(color), CaesarWidgets.s(1.5f));
    }

    public static void ring(ImDrawList dl, float cx, float cy, float r, int color) {
        dl.addCircle(cx, cy, r * 0.62f, CaesarWidgets.c(color), MobilePerformance.uiSegments(24, r * 0.62f), r * 0.42f);
    }

    public static void eye(ImDrawList dl, float cx, float cy, float r, int color) {
        float t = CaesarWidgets.s(1.5f);
        dl.addBezierQuadratic(cx - r, cy, cx, cy - r * 1.15f, cx + r, cy, CaesarWidgets.c(color), t, 16);
        dl.addBezierQuadratic(cx - r, cy, cx, cy + r * 1.15f, cx + r, cy, CaesarWidgets.c(color), t, 16);
        dl.addCircleFilled(cx, cy, r * 0.3f, CaesarWidgets.c(color), MobilePerformance.uiSegments(16, r * 0.3f));
    }

    public static void monitor(ImDrawList dl, float cx, float cy, float r, int color) {
        float t = CaesarWidgets.s(1.5f);
        dl.addRect(cx - r, cy - r * 0.8f, cx + r, cy + r * 0.4f, CaesarWidgets.c(color), CaesarWidgets.s(2.0f), 0, t);
        dl.addLine(cx, cy + r * 0.4f, cx, cy + r * 0.8f, CaesarWidgets.c(color), t);
        dl.addLine(cx - r * 0.5f, cy + r * 0.85f, cx + r * 0.5f, cy + r * 0.85f, CaesarWidgets.c(color), t);
    }

    public static void papyrus(ImDrawList dl, float cx, float cy, float r, int color) {
        float t = CaesarWidgets.s(1.5f);
        float rollW = r * 0.36f;
        float rollH = r * 0.85f;
        float sheetH = r * 0.62f;
        dl.addRect(cx - r, cy - rollH, cx - r + rollW, cy + rollH, CaesarWidgets.c(color), rollW * 0.5f, 0, t);
        dl.addRect(cx + r - rollW, cy - rollH, cx + r, cy + rollH, CaesarWidgets.c(color), rollW * 0.5f, 0, t);
        dl.addLine(cx - r + rollW, cy - sheetH, cx + r - rollW, cy - sheetH, CaesarWidgets.c(color), t);
        dl.addLine(cx - r + rollW, cy + sheetH, cx + r - rollW, cy + sheetH, CaesarWidgets.c(color), t);
        dl.addLine(cx - r * 0.3f, cy - r * 0.15f, cx + r * 0.3f, cy - r * 0.15f, CaesarWidgets.c(color), t);
        dl.addLine(cx - r * 0.3f, cy + r * 0.22f, cx + r * 0.12f, cy + r * 0.22f, CaesarWidgets.c(color), t);
    }

    public static void house(ImDrawList dl, float cx, float cy, float r, int color) {
        float t = CaesarWidgets.s(1.5f);
        dl.addLine(cx - r, cy - r * 0.05f, cx, cy - r * 0.95f, CaesarWidgets.c(color), t);
        dl.addLine(cx, cy - r * 0.95f, cx + r, cy - r * 0.05f, CaesarWidgets.c(color), t);
        dl.addRect(cx - r * 0.7f, cy - r * 0.3f, cx + r * 0.7f, cy + r * 0.85f, CaesarWidgets.c(color), 0.0f, 0, t);
        dl.addRectFilled(cx - r * 0.2f, cy + r * 0.25f, cx + r * 0.2f, cy + r * 0.85f, CaesarWidgets.c(color));
    }

    public static void ankh(ImDrawList dl, float cx, float cy, float r, int color) {
        float t = CaesarWidgets.s(1.5f);
        float barY = cy - r * 0.15f;
        float top = cy - r;
        dl.addBezierCubic(cx, barY, cx - r * 0.62f, barY - r * 0.3f, cx - r * 0.5f, top, cx, top, CaesarWidgets.c(color), t, 12);
        dl.addBezierCubic(cx, barY, cx + r * 0.62f, barY - r * 0.3f, cx + r * 0.5f, top, cx, top, CaesarWidgets.c(color), t, 12);
        dl.addLine(cx - r * 0.72f, barY, cx + r * 0.72f, barY, CaesarWidgets.c(color), t);
        dl.addLine(cx, barY, cx, cy + r, CaesarWidgets.c(color), t);
    }

    public static void tesserae(ImDrawList dl, float cx, float cy, float r, int color, int accent) {
        float g = r * 0.16f;
        float c = r * 0.86f;
        float round = CaesarWidgets.s(1.5f);
        float t = CaesarWidgets.s(1.5f);
        dl.addRect(cx - c, cy - c, cx - g, cy - g, CaesarWidgets.c(color), round, 0, t);
        dl.addRectFilled(cx + g, cy - c, cx + c, cy - g, CaesarWidgets.c(accent), round);
        dl.addRect(cx - c, cy + g, cx - g, cy + c, CaesarWidgets.c(color), round, 0, t);
        dl.addRect(cx + g, cy + g, cx + c, cy + c, CaesarWidgets.c(color), round, 0, t);
    }

    public static void visor(ImDrawList dl, float cx, float cy, float r, int color, int accent) {
        float t = CaesarWidgets.s(1.5f);
        int col = CaesarWidgets.c(color);
        dl.addRect(cx - r, cy - r * 0.78f, cx + r, cy + r * 0.5f, col, CaesarWidgets.s(2.5f), 0, t);
        dl.addLine(cx - r * 0.45f, cy + r * 0.9f, cx + r * 0.45f, cy + r * 0.9f, col, t);
        dl.addLine(cx, cy + r * 0.5f, cx, cy + r * 0.9f, col, t);
        float ey = cy - r * 0.14f;
        float ew = r * 0.56f;
        dl.addBezierQuadratic(cx - ew, ey, cx, ey - r * 0.55f, cx + ew, ey, col, t, 12);
        dl.addBezierQuadratic(cx - ew, ey, cx, ey + r * 0.55f, cx + ew, ey, col, t, 12);
        dl.addCircleFilled(cx, ey, r * 0.17f, CaesarWidgets.c(accent), 12);
    }

    public static void palette(ImDrawList dl, float cx, float cy, float r, int color, int accent) {
        float t = CaesarWidgets.s(1.5f);
        int col = CaesarWidgets.c(color);
        float pr = r * 0.92f;
        dl.pathClear();
        dl.pathArcTo(cx, cy, pr, 0.55f, 0.55f + 5.3f, MobilePerformance.uiSegments(28, pr));
        dl.pathStroke(col, 0, t);
        float a0 = 0.55f;
        float a1 = 0.55f + 5.3f;
        float ex0 = cx + (float)Math.cos(a0) * pr;
        float ey0 = cy + (float)Math.sin(a0) * pr;
        float ex1 = cx + (float)Math.cos(a1) * pr;
        float ey1 = cy + (float)Math.sin(a1) * pr;
        dl.addBezierQuadratic(ex1, ey1, cx + r * 0.25f, cy + r * 0.12f, ex0, ey0, col, t, 10);
        float d = r * 0.16f;
        dl.addCircleFilled(cx - r * 0.42f, cy - r * 0.3f, d, CaesarWidgets.c(accent), 10);
        dl.addCircleFilled(cx + r * 0.05f, cy - r * 0.52f, d, CaesarWidgets.c(-8860688), 10);
        dl.addCircleFilled(cx - r * 0.48f, cy + r * 0.28f, d, CaesarWidgets.c(-1052428), 10);
    }

    public static void scroll(ImDrawList dl, float cx, float cy, float r, int color, int accent) {
        float t = CaesarWidgets.s(1.5f);
        int col = CaesarWidgets.c(color);
        float w = r * 0.62f;
        float rollH = r * 0.26f;
        dl.addRect(cx - w, cy - r * 0.78f, cx + w, cy + r * 0.78f, col, 0.0f, 0, t);
        dl.addRectFilled(cx - w - r * 0.22f, cy - r - rollH * 0.2f, cx + w + r * 0.22f, cy - r + rollH, CaesarWidgets.c(color), rollH * 0.5f);
        dl.addRectFilled(cx - w - r * 0.22f, cy + r - rollH, cx + w + r * 0.22f, cy + r + rollH * 0.2f, CaesarWidgets.c(color), rollH * 0.5f);
        dl.addLine(cx - w * 0.6f, cy - r * 0.32f, cx + w * 0.6f, cy - r * 0.32f, col, t);
        dl.addLine(cx - w * 0.6f, cy + r * 0.02f, cx + w * 0.6f, cy + r * 0.02f, col, t);
        dl.addLine(cx - w * 0.6f, cy + r * 0.36f, cx + w * 0.15f, cy + r * 0.36f, CaesarWidgets.c(accent), t);
    }

    public static void busts(ImDrawList dl, float cx, float cy, float r, int color, int accent) {
        float t = CaesarWidgets.s(1.5f);
        float hr = r * 0.3f;
        float bx = cx + r * 0.36f;
        dl.addCircle(bx, cy - r * 0.42f, hr * 0.9f, CaesarWidgets.c(color), 14, t);
        dl.pathClear();
        dl.pathArcTo(bx, cy + r * 0.62f, r * 0.52f, 3.3f, 6.12f, 12);
        dl.pathStroke(CaesarWidgets.c(color), 0, t);
        float fx = cx - r * 0.3f;
        dl.addCircleFilled(fx, cy - r * 0.3f, hr, CaesarWidgets.c(accent), 16);
        dl.pathClear();
        dl.pathArcTo(fx, cy + r * 0.86f, r * 0.66f, 3.25f, 6.17f, 14);
        dl.pathFillConvex(CaesarWidgets.c(accent));
    }

    public static void laurel(ImDrawList dl, float cx, float cy, float r, int color) {
        int col = CaesarWidgets.c(color);
        float t = CaesarWidgets.s(1.2f);
        float len = r * 0.42f;
        for (int side = -1; side <= 1; side += 2) {
            float start = side < 0 ? 1.95f : 1.19f;
            float end = side < 0 ? 4.25f : -1.11f;
            float dir = Math.signum(end - start);
            dl.pathClear();
            dl.pathArcTo(cx, cy, r, start, end, 14);
            dl.pathStroke(col, 0, t);
            for (int i = 0; i < 5; ++i) {
                float ang = start + (end - start) * ((float)i + 0.6f) / 5.0f;
                float px = cx + (float)Math.cos(ang) * r;
                float py = cy + (float)Math.sin(ang) * r;
                float dx = -(float)Math.sin(ang) * dir;
                float dy = (float)Math.cos(ang) * dir;
                for (int k = -1; k <= 1; k += 2) {
                    float rot = 0.6f * (float)k;
                    float ax = dx * (float)Math.cos(rot) - dy * (float)Math.sin(rot);
                    float ay = dx * (float)Math.sin(rot) + dy * (float)Math.cos(rot);
                    float l = k * side > 0 ? len : len * 0.85f;
                    float mx = px + ax * l * 0.5f;
                    float my = py + ay * l * 0.5f;
                    float w = l * 0.3f;
                    dl.addQuadFilled(px, py, mx - ay * w, my + ax * w, px + ax * l, py + ay * l, mx + ay * w, my - ax * w, col);
                }
            }
        }
    }

    public static void diamond(ImDrawList dl, float cx, float cy, float r, int color) {
        dl.addQuadFilled(cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, CaesarWidgets.c(color));
    }

    private static float frac(float v, float min, float max) {
        float r = max - min;
        return r < 1.0E-6f ? 0.0f : Math.max(0.0f, Math.min(1.0f, (v - min) / r));
    }

    @FunctionalInterface
    @Environment(value=EnvType.CLIENT)
    public static interface Snap {
        public float apply(float var1);
    }
}
