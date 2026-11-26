/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.hud;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import net.caesar.client.gui.clickgui.GuiPalette;
import net.caesar.client.gui.hud.DonutRegionMapData;
import net.caesar.client.gui.hud.HudChrome;
import net.caesar.client.gui.hud.HudEditorScreen;
import net.caesar.client.gui.hud.HudLayoutStore;
import net.caesar.client.gui.hud.HudRenderer;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.module.impl.client.RegionMapModule;
import net.caesar.client.module.setting.ColorSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_310;
import net.minecraft.class_408;
import net.minecraft.class_746;

@Environment(value=EnvType.CLIENT)
public final class RegionMapRenderer {
    private static final float PAD = 10.0f;
    private static final float INFO_GAP = 8.0f;
    private static final float INFO_LINE_H = 22.0f;
    private static final float LEGEND_GAP = 4.0f;
    private static final float LEGEND_ROW_H = 16.0f;
    private static final float LEGEND_SWATCH = 9.0f;
    private static final int LEGEND_COLUMNS = 3;
    private static final float LABEL_GAP = 8.0f;
    private static final float EXPAND_SPEED = 10.0f;
    private static final String MINUS = "\u2212";
    private static final String DOT = "  \u00b7  ";
    private static final String COORDINATE_LABEL = "POS";
    private static final String REGION_LABEL = "REGION";
    private static final String PANEL_HEADER = "REGIONS";
    private static final String HERE_HEADER = "YOU ARE HERE";
    private static final String OUTSIDE = "Outside the map";
    private static boolean expanded;
    private static float expandAnim;
    private static final float[] HANDLE_HIT;
    private static int handleFrame;

    private RegionMapRenderer() {
    }

    public static boolean expanded() {
        return expanded;
    }

    public static void setExpanded(boolean bl) {
        expanded = bl;
    }

    public static boolean toggleAt(float f, float f2) {
        if (!RegionMapRenderer.handleLive() || !RegionMapRenderer.overHandle(f, f2)) {
            return false;
        }
        expanded = !expanded;
        return true;
    }

    private static boolean handleLive() {
        int n = ImGuiManager.getInstance().frameCount() - handleFrame;
        return n >= 0 && n <= 2;
    }

    private static boolean overHandle(float f, float f2) {
        return f >= HANDLE_HIT[0] && f <= HANDLE_HIT[2] && f2 >= HANDLE_HIT[1] && f2 <= HANDLE_HIT[3];
    }

    private static boolean interactive() {
        class_310 class_3102 = class_310.method_1551();
        return class_3102.field_1755 instanceof class_408 || class_3102.field_1755 instanceof HudEditorScreen || HudRenderer.studioPreview();
    }

    public static Size measureSize(RegionMapModule regionMapModule, float f) {
        float f2 = RegionMapRenderer.gridSize(regionMapModule, f);
        float f3 = 10.0f * f;
        float f4 = Math.max(f2, RegionMapRenderer.measureInfoWidth(regionMapModule, f));
        return new Size(Math.round(f4 + f3 * 2.0f), Math.round(f2 + f3 * 2.0f + 8.0f * f + RegionMapRenderer.measureInfoHeight(regionMapModule) * f));
    }

    private static float gridSize(RegionMapModule regionMapModule, float f) {
        float f2 = regionMapModule.cellSize() * f;
        float f3 = regionMapModule.cellGap() * f;
        return 9.0f * (f2 + f3) - f3;
    }

    private static float measureInfoWidth(RegionMapModule regionMapModule, float f) {
        ImGuiManager imGuiManager = ImGuiManager.getInstance();
        int n = HudChrome.px(17.0f, f);
        int n2 = HudChrome.px(14.0f, f);
        float f2 = RegionMapRenderer.labelColumn(regionMapModule, imGuiManager.hudLabelFont(), n2) + 8.0f * f;
        float f3 = regionMapModule.showCoordinates() ? HudChrome.tabularWidth(imGuiManager.hudTextFont(), n, "\u2212000000, \u2212000000") : 0.0f;
        for (String string : DonutRegionMapData.regionTypeShortNames()) {
            f3 = Math.max(f3, HudChrome.width(imGuiManager.hudTextFont(), n, "000  \u00b7  " + string));
        }
        float f4 = regionMapModule.showLegend() ? 3.0f * RegionMapRenderer.legendColumn(imGuiManager.hudLabelFont(), n2, f) - 8.0f * f : 0.0f;
        return (float)Math.ceil(Math.max(f2 + f3, f4));
    }

    private static float legendColumn(ImFont imFont, int n, float f) {
        float f2 = 0.0f;
        for (String string : DonutRegionMapData.regionTypeShortNames()) {
            f2 = Math.max(f2, HudChrome.width(imFont, n, string));
        }
        return 15.0f * f + f2 + 8.0f * f;
    }

    public static void render(ImDrawList imDrawList, RegionMapModule regionMapModule, HudLayoutStore.HudElementState hudElementState) {
        RegionMapRenderer.render(imDrawList, regionMapModule, hudElementState, 1.0f);
    }

    public static void render(ImDrawList imDrawList, RegionMapModule regionMapModule, HudLayoutStore.HudElementState hudElementState, float f) {
        class_310 class_3102 = class_310.method_1551();
        class_746 class_7462 = class_3102.field_1724;
        if (class_7462 == null || imDrawList == null || regionMapModule == null || hudElementState == null) {
            return;
        }
        float f2 = HudRenderer.scaleOf(hudElementState);
        float f3 = regionMapModule.cellSize() * f2;
        float f4 = regionMapModule.cellGap() * f2;
        float f5 = 10.0f * f2;
        int n = 9;
        float f6 = RegionMapRenderer.gridSize(regionMapModule, f2);
        float f7 = Math.round(hudElementState.x);
        float f8 = Math.round(hudElementState.y);
        float f9 = HudRenderer.hudRounding() * f2;
        float f10 = regionMapModule.opacity() * f;
        HudChrome.card(imDrawList, HudRenderer.hudSurface(hudElementState), f7, f8, hudElementState.width, hudElementState.height, f9, f10, regionMapModule.shadow(), f2);
        float f11 = Math.round(f7 + (hudElementState.width - f6) * 0.5f);
        float f12 = f8 + f5;
        float f13 = Math.min(Math.max(2.0f * f2, f9 - f5), f3 * 0.3f);
        for (int i = 0; i < n; ++i) {
            for (int j = 0; j < n; ++j) {
                DonutRegionMapData.RegionInfo regionInfo = DonutRegionMapData.regionInfo(i * n + j);
                if (regionInfo == null) continue;
                float f14 = f11 + (float)j * (f3 + f4);
                float f15 = f12 + (float)i * (f3 + f4);
                int n2 = HudChrome.scaleAlpha(DonutRegionMapData.regionColor(regionInfo.regionType), f10);
                imDrawList.addRectFilled(f14, f15, f14 + f3, f15 + f3, n2, f13);
                if (!regionMapModule.showRegionIds()) continue;
                RegionMapRenderer.drawCenteredCellText(imDrawList, regionInfo.regionId, f14, f15, f3, regionMapModule.textScale(), f10, f2);
            }
        }
        RegionMapRenderer.renderPlayerPin(imDrawList, regionMapModule, class_7462, f11, f12, f3, f4, f10, f2);
        RegionMapRenderer.renderInfoPanel(imDrawList, regionMapModule, class_7462, f7 + f5, f12 + f6 + 8.0f * f2, f10, f2);
        RegionMapRenderer.renderHandleAndDetails(imDrawList, class_7462, hudElementState, f7, f8, f12, f6, f9, f10, regionMapModule.shadow(), f2);
    }

    private static void renderHandleAndDetails(ImDrawList imDrawList, class_746 class_7462, HudLayoutStore.HudElementState hudElementState, float f, float f2, float f3, float f4, float f5, float f6, boolean bl, float f7) {
        float f8;
        float f9 = hudElementState.width;
        float f10 = hudElementState.height;
        float f11 = expanded ? 1.0f : 0.0f;
        if (Math.abs(f11 - (expandAnim += (f11 - expandAnim) * Math.min(1.0f, (f8 = Math.max(ImGui.getIO().getDeltaTime(), 0.001f)) * 10.0f))) < 0.002f) {
            expandAnim = f11;
        }
        float f12 = 10.0f * f7;
        RegionMapRenderer.HANDLE_HIT[0] = f + f9 - f12;
        RegionMapRenderer.HANDLE_HIT[1] = f2;
        RegionMapRenderer.HANDLE_HIT[2] = f + f9;
        RegionMapRenderer.HANDLE_HIT[3] = f2 + f10;
        handleFrame = ImGuiManager.getInstance().frameCount();
        DetailsSize detailsSize = RegionMapRenderer.measureDetails(f7);
        float f13 = 4.0f * f7;
        float f14 = ImGui.getIO().getDisplaySizeX();
        boolean bl2 = f + f9 + f13 + detailsSize.width() > f14 && f - f13 - detailsSize.width() >= 0.0f;
        boolean bl3 = RegionMapRenderer.interactive() && RegionMapRenderer.overHandle(ImGui.getMousePosX(), ImGui.getMousePosY());
        float f15 = Math.max(2.0f, (float)Math.round(3.0f * f7));
        float f16 = Math.round(f + f9 - 4.0f * f7 - f15);
        float f17 = Math.round(f3);
        float f18 = Math.round(f3 + f4);
        float f19 = Math.round((f17 + f18) * 0.5f);
        float f20 = 12.0f * f7;
        int n = HudChrome.scaleAlpha(HudChrome.GOLD, f6 * (bl3 ? 0.9f : (expanded ? 0.6f : 0.32f)));
        imDrawList.addRectFilled(f16, f17, f16 + f15, f19 - f20 * 0.5f, n, f15 * 0.5f);
        imDrawList.addRectFilled(f16, f19 + f20 * 0.5f, f16 + f15, f18, n, f15 * 0.5f);
        float f21 = 4.0f * f7;
        float f22 = 4.0f * f7;
        float f23 = f16 + f15 * 0.5f;
        float f24 = expanded == bl2 ? 1.0f : -1.0f;
        int n2 = HudChrome.scaleAlpha(bl3 ? HudChrome.GOLD : HudChrome.CRIMSON, f6);
        imDrawList.addTriangleFilled(f23 + f24 * f21 * 0.5f, f19, f23 - f24 * f21 * 0.5f, f19 - f22, f23 - f24 * f21 * 0.5f, f19 + f22, n2);
        if (expandAnim <= 0.004f) {
            return;
        }
        float f25 = RegionMapRenderer.easeOutCubic(expandAnim);
        float f26 = detailsSize.width();
        float f27 = detailsSize.height();
        float f28 = bl2 ? f - f13 - f26 : f + f9 + f13;
        float f29 = f6 * Math.min(1.0f, expandAnim * 1.4f);
        float f30 = bl2 ? f28 + f26 * (1.0f - f25) : f28;
        float f31 = bl2 ? f28 + f26 : f28 + f26 * f25;
        float f32 = (bl2 ? 1.0f : -1.0f) * 10.0f * f7 * (1.0f - f25);
        float f33 = 8.0f * f7;
        imDrawList.pushClipRect(f30 - (bl2 ? 0.0f : f33), f2 - f33, f31 + (bl2 ? f33 : 0.0f), f2 + f27 + f33, true);
        RegionMapRenderer.renderDetails(imDrawList, class_7462, hudElementState, Math.round(f28 + f32), f2, f26, f27, f5, f29, bl, f7);
        imDrawList.popClipRect();
    }

    private static DetailsSize measureDetails(float f) {
        ImGuiManager imGuiManager = ImGuiManager.getInstance();
        ImFont imFont = imGuiManager.hudTextFont();
        ImFont imFont2 = imGuiManager.hudLabelFont();
        int n = HudChrome.px(15.0f, f);
        int n2 = HudChrome.px(13.0f, f);
        String[] stringArray = DonutRegionMapData.regionTypeNames();
        String[] stringArray2 = DonutRegionMapData.regionTypeShortNames();
        float f2 = 0.0f;
        float f3 = 0.0f;
        float f4 = 0.0f;
        for (int i = 0; i < stringArray.length; ++i) {
            f2 = Math.max(f2, HudChrome.width(imFont2, n2, stringArray2[i]));
            f3 = Math.max(f3, HudChrome.width(imFont, n, stringArray[i]));
            f4 = Math.max(f4, HudChrome.width(imFont2, n2, RegionMapRenderer.cellsLabel(DonutRegionMapData.regionTypeCells(i))));
        }
        float f5 = 10.0f * f;
        float f6 = 15.0f * f + f2 + 8.0f * f + f3 + 14.0f * f + f4;
        float f7 = Math.max(HudChrome.width(imFont, n, "000  \u00b7  EU Central"), HudChrome.tabularWidth(imFont2, n2, "X  \u2212000000 to \u2212000000"));
        float f8 = Math.max(Math.max(f6, f7), Math.max(HudChrome.width(imFont2, n2, OUTSIDE), HudChrome.width(imFont2, n2, HERE_HEADER)));
        float f9 = 18.0f * f;
        float f10 = 18.0f * f;
        float f11 = f5 + f10 + 4.0f * f + (float)stringArray.length * f9 + 8.0f * f + f10 + 3.0f * f9 + f5 * 0.6f;
        return new DetailsSize((float)Math.ceil(f8 + f5 * 2.0f), (float)Math.ceil(f11));
    }

    private static void renderDetails(ImDrawList imDrawList, class_746 class_7462, HudLayoutStore.HudElementState hudElementState, float f, float f2, float f3, float f4, float f5, float f6, boolean bl, float f7) {
        int n;
        ImGuiManager imGuiManager = ImGuiManager.getInstance();
        ImFont imFont = imGuiManager.hudTextFont();
        ImFont imFont2 = imGuiManager.hudLabelFont();
        int n2 = HudChrome.px(15.0f, f7);
        int n3 = HudChrome.px(13.0f, f7);
        float f8 = 10.0f * f7;
        float f9 = 18.0f * f7;
        float f10 = 18.0f * f7;
        HudChrome.card(imDrawList, HudRenderer.hudSurface(hudElementState), f, f2, f3, f4, f5, f6, bl, f7);
        float f11 = HudChrome.baselineOffset(imFont, n2, imFont2, n3);
        float f12 = (float)Math.floor((f9 - (float)n2) * 0.5f);
        float f13 = (float)Math.floor((f10 - (float)n3) * 0.5f);
        float f14 = f + f8;
        float f15 = f2 + f8;
        HudChrome.text(imDrawList, imFont2, n3, f14, f15 + f13, HudChrome.scaleAlpha(HudChrome.HEADER, f6), PANEL_HEADER, true);
        HudChrome.headerRule(imDrawList, f14, f15 + f10, f3 - f8 * 2.0f, f6);
        f15 += f10 + 4.0f * f7;
        String[] stringArray = DonutRegionMapData.regionTypeNames();
        String[] stringArray2 = DonutRegionMapData.regionTypeShortNames();
        int[] nArray = DonutRegionMapData.regionTypeColors();
        double d = class_7462.method_23317();
        double d2 = class_7462.method_23321();
        int n4 = DonutRegionMapData.regionTypeAt(d, d2);
        float f16 = 0.0f;
        String[] stringArray3 = stringArray2;
        int n5 = stringArray3.length;
        for (n = 0; n < n5; ++n) {
            String string = stringArray3[n];
            f16 = Math.max(f16, HudChrome.width(imFont2, n3, string));
        }
        float f17 = 9.0f * f7;
        for (n5 = 0; n5 < stringArray.length; ++n5) {
            boolean bl2;
            float f18 = f15 + (float)n5 * f9;
            boolean bl3 = bl2 = n5 == n4;
            if (bl2) {
                imDrawList.addRectFilled(f + 3.0f * f7, f18, f + f3 - 3.0f * f7, f18 + f9, HudChrome.scaleAlpha(HudChrome.CRIMSON, f6 * 0.16f), 3.0f * f7);
                HudChrome.sideAccent(imDrawList, f + 3.0f * f7, false, f18 + 3.0f * f7, f18 + f9 - 3.0f * f7, f6, f7);
            }
            float f19 = f18 + (f9 - f17) * 0.5f;
            imDrawList.addRectFilled(f14, f19, f14 + f17, f19 + f17, HudChrome.scaleAlpha(nArray[n5], f6), 2.0f * f7);
            float f20 = f14 + 15.0f * f7;
            HudChrome.text(imDrawList, imFont2, n3, f20, f18 + f12 + f11, HudChrome.scaleAlpha(HudChrome.GOLD, f6 * (bl2 ? 1.0f : 0.8f)), stringArray2[n5], true);
            float f21 = f20 + f16 + 8.0f * f7;
            HudChrome.text(imDrawList, imFont, n2, f21, f18 + f12, HudChrome.scaleAlpha(bl2 ? HudChrome.TEXT_VALUE : HudChrome.TEXT_NAME, f6), stringArray[n5], true);
            String string = RegionMapRenderer.cellsLabel(DonutRegionMapData.regionTypeCells(n5));
            float f22 = HudChrome.width(imFont2, n3, string);
            HudChrome.text(imDrawList, imFont2, n3, f + f3 - f8 - f22, f18 + f12 + f11, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f6), string, true);
        }
        HudChrome.text(imDrawList, imFont2, n3, f14, (f15 += (float)stringArray.length * f9 + 8.0f * f7) + f13, HudChrome.scaleAlpha(HudChrome.HEADER, f6), HERE_HEADER, true);
        HudChrome.headerRule(imDrawList, f14, f15 + f10, f3 - f8 * 2.0f, f6);
        f15 += f10;
        int[] nArray2 = DonutRegionMapData.worldToGrid(d, d2);
        n = DonutRegionMapData.regionAt(d, d2);
        if (n < 0 || n4 < 0) {
            HudChrome.text(imDrawList, imFont2, n3, f14, f15 + f12 + f11, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f6), OUTSIDE, true);
            return;
        }
        HudChrome.text(imDrawList, imFont, n2, f14, f15 + f12, HudChrome.scaleAlpha(HudChrome.TEXT_VALUE, f6), n + DOT + stringArray[n4], true);
        long l = DonutRegionMapData.cellMinX(nArray2[0]);
        long l2 = DonutRegionMapData.cellMinZ(nArray2[1]);
        HudChrome.tabular(imDrawList, imFont2, n3, f14, (f15 += f9) + f12 + f11, HudChrome.scaleAlpha(HudChrome.TEXT_NAME, f6), "X  " + RegionMapRenderer.number(l) + " to " + RegionMapRenderer.number(l + 50000L), true);
        HudChrome.tabular(imDrawList, imFont2, n3, f14, (f15 += f9) + f12 + f11, HudChrome.scaleAlpha(HudChrome.TEXT_NAME, f6), "Z  " + RegionMapRenderer.number(l2) + " to " + RegionMapRenderer.number(l2 + 50000L), true);
    }

    private static String cellsLabel(int n) {
        return n == 1 ? "1 cell" : n + " cells";
    }

    private static void drawCenteredCellText(ImDrawList imDrawList, int n, float f, float f2, float f3, float f4, float f5, float f6) {
        ImFont imFont = ImGuiManager.getInstance().hudLabelFont();
        int n2 = Math.max(8, HudChrome.px(14.0f * f4 * 0.85f, f6));
        String string = String.valueOf(n);
        float f7 = f + (f3 - HudChrome.width(imFont, n2, string)) * 0.5f;
        float f8 = f2 + (f3 - (float)n2) * 0.5f;
        HudChrome.text(imDrawList, imFont, n2, f7, f8, HudChrome.scaleAlpha(HudChrome.TEXT_VALUE, f5), string, true);
    }

    private static void renderPlayerPin(ImDrawList imDrawList, RegionMapModule regionMapModule, class_746 class_7462, float f, float f2, float f3, float f4, float f5, float f6) {
        double d;
        double d2 = class_7462.method_23317();
        int[] nArray = DonutRegionMapData.worldToGrid(d2, d = class_7462.method_23321());
        if (nArray[0] < 0 || nArray[0] >= 9 || nArray[1] < 0 || nArray[1] >= 9) {
            return;
        }
        double[] dArray = DonutRegionMapData.worldToCellPosition(d2, d);
        float f7 = f + (float)nArray[0] * (f3 + f4) + (float)(dArray[0] * (double)f3);
        float f8 = f2 + (float)nArray[1] * (f3 + f4) + (float)(dArray[1] * (double)f3);
        double d3 = Math.toRadians((double)(-class_7462.method_36454()) - 90.0);
        float f9 = 9.0f * regionMapModule.playerScale() * f6;
        int n = HudChrome.scaleAlpha(RegionMapRenderer.toAbgr(regionMapModule.playerIndicatorColor()), f5);
        float f10 = f7 + (float)(Math.cos(d3) * (double)f9);
        float f11 = f8 - (float)(Math.sin(d3) * (double)f9);
        float f12 = f7 + (float)(Math.cos(d3 + Math.toRadians(135.0)) * (double)f9);
        float f13 = f8 - (float)(Math.sin(d3 + Math.toRadians(135.0)) * (double)f9);
        float f14 = f7 + (float)(Math.cos(d3 - Math.toRadians(135.0)) * (double)f9);
        float f15 = f8 - (float)(Math.sin(d3 - Math.toRadians(135.0)) * (double)f9);
        imDrawList.addTriangleFilled(f10, f11, f12, f13, f14, f15, n);
        imDrawList.addTriangle(f10, f11, f12, f13, f14, f15, HudChrome.scaleAlpha(-1728053248, f5), 1.0f);
    }

    private static void renderInfoPanel(ImDrawList imDrawList, RegionMapModule regionMapModule, class_746 class_7462, float f, float f2, float f3, float f4) {
        ImGuiManager imGuiManager = ImGuiManager.getInstance();
        ImFont imFont = imGuiManager.hudTextFont();
        ImFont imFont2 = imGuiManager.hudLabelFont();
        int n = HudChrome.px(17.0f, f4);
        int n2 = HudChrome.px(14.0f, f4);
        float f5 = HudChrome.baselineOffset(imFont, n, imFont2, n2);
        float f6 = f + RegionMapRenderer.labelColumn(regionMapModule, imFont2, n2) + 8.0f * f4;
        float f7 = 22.0f * f4;
        float f8 = (float)Math.floor((f7 - (float)n) * 0.5f);
        float f9 = f2 + f8;
        int n3 = HudChrome.scaleAlpha(HudChrome.HEADER, f3 * 0.85f);
        if (regionMapModule.showCoordinates()) {
            HudChrome.text(imDrawList, imFont2, n2, f, f9 + f5, n3, COORDINATE_LABEL, false);
            HudChrome.tabular(imDrawList, imFont, n, f6, f9, HudChrome.scaleAlpha(HudChrome.TEXT_VALUE, f3), RegionMapRenderer.number((long)Math.floor(class_7462.method_23317())) + ", " + RegionMapRenderer.number((long)Math.floor(class_7462.method_23321())), false);
            f9 += f7;
        }
        int n4 = DonutRegionMapData.regionAt(class_7462.method_23317(), class_7462.method_23321());
        int n5 = DonutRegionMapData.regionTypeAt(class_7462.method_23317(), class_7462.method_23321());
        HudChrome.text(imDrawList, imFont2, n2, f, f9 + f5, n3, REGION_LABEL, false);
        String string = n4 < 0 ? "?" : n4 + DOT + DonutRegionMapData.regionTypeShort(n5);
        HudChrome.text(imDrawList, imFont, n, f6, f9, HudChrome.scaleAlpha(HudChrome.TEXT_NAME, f3), string, false);
        if (!regionMapModule.showLegend()) {
            return;
        }
        float f10 = f2 + f7 * (float)RegionMapRenderer.infoLines(regionMapModule) + 4.0f * f4;
        float f11 = 16.0f * f4;
        float f12 = 9.0f * f4;
        float f13 = RegionMapRenderer.legendColumn(imFont2, n2, f4);
        String[] stringArray = DonutRegionMapData.regionTypeShortNames();
        int[] nArray = DonutRegionMapData.regionTypeColors();
        for (int i = 0; i < stringArray.length; ++i) {
            float f14 = f + (float)(i % 3) * f13;
            float f15 = f10 + (float)(i / 3) * f11;
            float f16 = f15 + (f11 - f12) * 0.5f;
            boolean bl = i == n5;
            imDrawList.addRectFilled(f14, f16, f14 + f12, f16 + f12, HudChrome.scaleAlpha(nArray[i], f3), 2.0f * f4);
            if (bl) {
                float f17 = 1.5f * f4;
                imDrawList.addRect(f14 - f17, f16 - f17, f14 + f12 + f17, f16 + f12 + f17, HudChrome.scaleAlpha(HudChrome.GOLD, f3), 3.0f * f4, 0, 1.0f);
            }
            HudChrome.text(imDrawList, imFont2, n2, f14 + f12 + 6.0f * f4, f15 + (float)Math.floor((f11 - (float)n2) * 0.5f), HudChrome.scaleAlpha(bl ? HudChrome.TEXT_VALUE : HudChrome.TEXT_NAME, f3), stringArray[i], false);
        }
    }

    private static int infoLines(RegionMapModule regionMapModule) {
        return regionMapModule.showCoordinates() ? 2 : 1;
    }

    private static int legendRows() {
        return (DonutRegionMapData.regionTypeShortNames().length + 3 - 1) / 3;
    }

    private static float labelColumn(RegionMapModule regionMapModule, ImFont imFont, int n) {
        float f = HudChrome.width(imFont, n, REGION_LABEL);
        return regionMapModule.showCoordinates() ? Math.max(HudChrome.width(imFont, n, COORDINATE_LABEL), f) : f;
    }

    private static float measureInfoHeight(RegionMapModule regionMapModule) {
        float f = 22.0f * (float)RegionMapRenderer.infoLines(regionMapModule);
        if (regionMapModule.showLegend()) {
            f += 4.0f + (float)RegionMapRenderer.legendRows() * 16.0f;
        }
        return f;
    }

    private static float easeOutCubic(float f) {
        float f2 = 1.0f - Math.max(0.0f, Math.min(1.0f, f));
        return 1.0f - f2 * f2 * f2;
    }

    private static String number(long l) {
        return l < 0L ? MINUS + -l : Long.toString(l);
    }

    private static int toAbgr(ColorSetting colorSetting) {
        return GuiPalette.abgr(colorSetting.argb());
    }

    static {
        HANDLE_HIT = new float[4];
        handleFrame = -1000;
    }

    @Environment(value=EnvType.CLIENT)
    public record Size(float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record DetailsSize(float width, float height) {
    }
}
