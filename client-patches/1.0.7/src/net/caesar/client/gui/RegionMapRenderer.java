/*
 * Decompiled with CFR 0.152; Caesar 1.0.6: compact legend with short region names and a
 * clickable handle on the right edge that slides out a details panel with the full names.
 */
package net.caesar.client.gui;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import net.caesar.client.gui.DonutRegionMapData;
import net.caesar.client.gui.GuiPalette;
import net.caesar.client.gui.HudChrome;
import net.caesar.client.gui.HudEditorScreen;
import net.caesar.client.gui.HudLayoutStore;
import net.caesar.client.gui.HudRenderer;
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
    private static final String MINUS = "−";
    private static final String DOT = "  ·  ";
    private static final String COORDINATE_LABEL = "POS";
    private static final String REGION_LABEL = "REGION";
    private static final String PANEL_HEADER = "REGIONS";
    private static final String HERE_HEADER = "YOU ARE HERE";
    private static final String OUTSIDE = "Outside the map";
    private static boolean expanded;
    private static float expandAnim;
    private static final float[] HANDLE_HIT = new float[4];
    private static int handleFrame = -1000;

    private RegionMapRenderer() {
    }

    public static boolean expanded() {
        return expanded;
    }

    public static void setExpanded(boolean value) {
        expanded = value;
    }

    public static boolean toggleAt(float mouseX, float mouseY) {
        if (!RegionMapRenderer.handleLive() || !RegionMapRenderer.overHandle(mouseX, mouseY)) {
            return false;
        }
        expanded = !expanded;
        return true;
    }

    private static boolean handleLive() {
        int age = ImGuiManager.getInstance().frameCount() - handleFrame;
        return age >= 0 && age <= 2;
    }

    private static boolean overHandle(float mouseX, float mouseY) {
        return mouseX >= HANDLE_HIT[0] && mouseX <= HANDLE_HIT[2] && mouseY >= HANDLE_HIT[1] && mouseY <= HANDLE_HIT[3];
    }

    private static boolean interactive() {
        class_310 mc = class_310.method_1551();
        return mc.field_1755 instanceof class_408 || mc.field_1755 instanceof HudEditorScreen || HudRenderer.studioPreview();
    }

    public static Size measureSize(RegionMapModule module, float scale) {
        float gridSize = RegionMapRenderer.gridSize(module, scale);
        float pad = 10.0f * scale;
        float contentW = Math.max(gridSize, RegionMapRenderer.measureInfoWidth(module, scale));
        return new Size(Math.round(contentW + pad * 2.0f), Math.round(gridSize + pad * 2.0f + 8.0f * scale + RegionMapRenderer.measureInfoHeight(module) * scale));
    }

    private static float gridSize(RegionMapModule module, float scale) {
        float cellSize = module.cellSize() * scale;
        float cellGap = module.cellGap() * scale;
        return 9.0f * (cellSize + cellGap) - cellGap;
    }

    private static float measureInfoWidth(RegionMapModule module, float scale) {
        ImGuiManager m = ImGuiManager.getInstance();
        int textPx = HudChrome.px(17.0f, scale);
        int labelPx = HudChrome.px(14.0f, scale);
        float labelCol = RegionMapRenderer.labelColumn(module, m.hudLabelFont(), labelPx) + 8.0f * scale;
        float values = module.showCoordinates() ? HudChrome.tabularWidth(m.hudTextFont(), textPx, "−000000, −000000") : 0.0f;
        for (String name : DonutRegionMapData.regionTypeShortNames()) {
            values = Math.max(values, HudChrome.width(m.hudTextFont(), textPx, "000" + DOT + name));
        }
        float legend = module.showLegend() ? (float)LEGEND_COLUMNS * RegionMapRenderer.legendColumn(m.hudLabelFont(), labelPx, scale) - 8.0f * scale : 0.0f;
        return (float)Math.ceil(Math.max(labelCol + values, legend));
    }

    private static float legendColumn(ImFont labelFont, int labelPx, float scale) {
        float widest = 0.0f;
        for (String name : DonutRegionMapData.regionTypeShortNames()) {
            widest = Math.max(widest, HudChrome.width(labelFont, labelPx, name));
        }
        return 15.0f * scale + widest + 8.0f * scale;
    }

    public static void render(ImDrawList dl, RegionMapModule module, HudLayoutStore.HudElementState layout) {
        RegionMapRenderer.render(dl, module, layout, 1.0f);
    }

    public static void render(ImDrawList dl, RegionMapModule module, HudLayoutStore.HudElementState layout, float fade) {
        class_310 mc = class_310.method_1551();
        class_746 localPlayer = mc.field_1724;
        if (dl == null || module == null || layout == null) {
            return;
        }
        double worldX;
        double worldZ;
        float worldYaw;
        if (localPlayer != null) {
            worldX = localPlayer.method_23317();
            worldZ = localPlayer.method_23321();
            worldYaw = localPlayer.method_36454();
        } else if (HudRenderer.editing(mc)) {
            worldX = 12345.0;
            worldZ = -3456.0;
            worldYaw = 135.0f;
        } else {
            return;
        }
        float scale = HudRenderer.scaleOf(layout);
        float cellSize = module.cellSize() * scale;
        float cellGap = module.cellGap() * scale;
        float pad = 10.0f * scale;
        int mapSize = 9;
        float gridSize = RegionMapRenderer.gridSize(module, scale);
        float x = Math.round(layout.x);
        float y = Math.round(layout.y);
        float r = HudRenderer.hudRounding() * scale;
        float alpha = module.opacity() * fade;
        HudChrome.card(dl, HudRenderer.hudSurface(layout), x, y, layout.width, layout.height, r, alpha, module.shadow(), scale);
        float gridX = Math.round(x + (layout.width - gridSize) * 0.5f);
        float gridY = y + pad;
        float cellR = Math.min(Math.max(2.0f * scale, r - pad), cellSize * 0.3f);
        for (int row = 0; row < mapSize; ++row) {
            for (int col = 0; col < mapSize; ++col) {
                DonutRegionMapData.RegionInfo info = DonutRegionMapData.regionInfo(row * mapSize + col);
                if (info == null) continue;
                float cx = gridX + (float)col * (cellSize + cellGap);
                float cy = gridY + (float)row * (cellSize + cellGap);
                int color = HudChrome.scaleAlpha(DonutRegionMapData.regionColor(info.regionType), alpha);
                dl.addRectFilled(cx, cy, cx + cellSize, cy + cellSize, color, cellR);
                if (!module.showRegionIds()) continue;
                RegionMapRenderer.drawCenteredCellText(dl, info.regionId, cx, cy, cellSize, module.textScale(), alpha, scale);
            }
        }
        RegionMapRenderer.renderPlayerPin(dl, module, worldX, worldZ, worldYaw, gridX, gridY, cellSize, cellGap, alpha, scale);
        RegionMapRenderer.renderInfoPanel(dl, module, worldX, worldZ, worldYaw, x + pad, gridY + gridSize + 8.0f * scale, alpha, scale);
        RegionMapRenderer.renderHandleAndDetails(dl, worldX, worldZ, worldYaw, layout, x, y, gridY, gridSize, r, alpha, module.shadow(), scale);
    }

    private static void renderHandleAndDetails(ImDrawList dl, double worldX, double worldZ, float worldYaw, HudLayoutStore.HudElementState layout, float x, float y, float gridY, float gridSize, float r, float alpha, boolean shadow, float scale) {
        float w = layout.width;
        float h = layout.height;
        float dt = Math.max(ImGui.getIO().getDeltaTime(), 0.001f);
        float target = expanded ? 1.0f : 0.0f;
        expandAnim += (target - expandAnim) * Math.min(1.0f, dt * 10.0f);
        if (Math.abs(target - expandAnim) < 0.002f) {
            expandAnim = target;
        }
        float pad = 10.0f * scale;
        HANDLE_HIT[0] = x + w - pad;
        HANDLE_HIT[1] = y;
        HANDLE_HIT[2] = x + w;
        HANDLE_HIT[3] = y + h;
        handleFrame = ImGuiManager.getInstance().frameCount();
        DetailsSize details = RegionMapRenderer.measureDetails(scale);
        float gap = 4.0f * scale;
        float screenW = ImGui.getIO().getDisplaySizeX();
        boolean flyLeft = x + w + gap + details.width() > screenW && x - gap - details.width() >= 0.0f;
        boolean hover = RegionMapRenderer.interactive() && RegionMapRenderer.overHandle(ImGui.getMousePosX(), ImGui.getMousePosY());
        float bw = Math.max(2.0f, (float)Math.round(3.0f * scale));
        float bl = Math.round(x + w - 4.0f * scale - bw);
        float top = Math.round(gridY);
        float bottom = Math.round(gridY + gridSize);
        float mid = Math.round((top + bottom) * 0.5f);
        float notch = 12.0f * scale;
        int bar = HudChrome.scaleAlpha(HudChrome.GOLD, alpha * (hover ? 0.9f : (expanded ? 0.6f : 0.32f)));
        dl.addRectFilled(bl, top, bl + bw, mid - notch * 0.5f, bar, bw * 0.5f);
        dl.addRectFilled(bl, mid + notch * 0.5f, bl + bw, bottom, bar, bw * 0.5f);
        float chevW = 4.0f * scale;
        float chevH = 4.0f * scale;
        float ccx = bl + bw * 0.5f;
        float dir = expanded == flyLeft ? 1.0f : -1.0f;
        int chev = HudChrome.scaleAlpha(hover ? HudChrome.GOLD : HudChrome.CRIMSON, alpha);
        dl.addTriangleFilled(ccx + dir * chevW * 0.5f, mid, ccx - dir * chevW * 0.5f, mid - chevH, ccx - dir * chevW * 0.5f, mid + chevH, chev);
        if (expandAnim <= 0.004f) {
            return;
        }
        float e = RegionMapRenderer.easeOutCubic(expandAnim);
        float pw = details.width();
        float ph = details.height();
        float px = flyLeft ? x - gap - pw : x + w + gap;
        float pa = alpha * Math.min(1.0f, expandAnim * 1.4f);
        float revealL = flyLeft ? px + pw * (1.0f - e) : px;
        float revealR = flyLeft ? px + pw : px + pw * e;
        float slide = (flyLeft ? 1.0f : -1.0f) * 10.0f * scale * (1.0f - e);
        float bleed = 8.0f * scale;
        dl.pushClipRect(revealL - (flyLeft ? 0.0f : bleed), y - bleed, revealR + (flyLeft ? bleed : 0.0f), y + ph + bleed, true);
        RegionMapRenderer.renderDetails(dl, worldX, worldZ, worldYaw, layout, Math.round(px + slide), y, pw, ph, r, pa, shadow, scale);
        dl.popClipRect();
    }

    private static DetailsSize measureDetails(float scale) {
        ImGuiManager m = ImGuiManager.getInstance();
        ImFont textFont = m.hudTextFont();
        ImFont labelFont = m.hudLabelFont();
        int textPx = HudChrome.px(15.0f, scale);
        int labelPx = HudChrome.px(13.0f, scale);
        String[] names = DonutRegionMapData.regionTypeNames();
        String[] shorts = DonutRegionMapData.regionTypeShortNames();
        float shortCol = 0.0f;
        float nameCol = 0.0f;
        float countCol = 0.0f;
        for (int i = 0; i < names.length; ++i) {
            shortCol = Math.max(shortCol, HudChrome.width(labelFont, labelPx, shorts[i]));
            nameCol = Math.max(nameCol, HudChrome.width(textFont, textPx, names[i]));
            countCol = Math.max(countCol, HudChrome.width(labelFont, labelPx, RegionMapRenderer.cellsLabel(DonutRegionMapData.regionTypeCells(i))));
        }
        float pad = 10.0f * scale;
        float rows = 15.0f * scale + shortCol + 8.0f * scale + nameCol + 14.0f * scale + countCol;
        float here = Math.max(HudChrome.width(textFont, textPx, "000" + DOT + "EU Central"), HudChrome.tabularWidth(labelFont, labelPx, "X  −000000 to −000000"));
        float width = Math.max(Math.max(rows, here), Math.max(HudChrome.width(labelFont, labelPx, OUTSIDE), HudChrome.width(labelFont, labelPx, HERE_HEADER)));
        float rowH = 18.0f * scale;
        float headerH = 18.0f * scale;
        float height = pad + headerH + 4.0f * scale + (float)names.length * rowH + 8.0f * scale + headerH + 3.0f * rowH + pad * 0.6f;
        return new DetailsSize((float)Math.ceil(width + pad * 2.0f), (float)Math.ceil(height));
    }

    private static void renderDetails(ImDrawList dl, double worldX, double worldZ, float worldYaw, HudLayoutStore.HudElementState layout, float x, float y, float w, float h, float r, float alpha, boolean shadow, float scale) {
        ImGuiManager m = ImGuiManager.getInstance();
        ImFont textFont = m.hudTextFont();
        ImFont labelFont = m.hudLabelFont();
        int textPx = HudChrome.px(15.0f, scale);
        int labelPx = HudChrome.px(13.0f, scale);
        float pad = 10.0f * scale;
        float rowH = 18.0f * scale;
        float headerH = 18.0f * scale;
        HudChrome.card(dl, HudRenderer.hudSurface(layout), x, y, w, h, r, alpha, shadow, scale);
        float labelOffset = HudChrome.baselineOffset(textFont, textPx, labelFont, labelPx);
        float textInset = (float)Math.floor((rowH - (float)textPx) * 0.5f);
        float headInset = (float)Math.floor((headerH - (float)labelPx) * 0.5f);
        float cx = x + pad;
        float cy = y + pad;
        HudChrome.text(dl, labelFont, labelPx, cx, cy + headInset, HudChrome.scaleAlpha(HudChrome.HEADER, alpha), PANEL_HEADER, true);
        HudChrome.headerRule(dl, cx, cy + headerH, w - pad * 2.0f, alpha);
        cy += headerH + 4.0f * scale;
        String[] names = DonutRegionMapData.regionTypeNames();
        String[] shorts = DonutRegionMapData.regionTypeShortNames();
        int[] colors = DonutRegionMapData.regionTypeColors();
        double px = worldX;
        double pz = worldZ;
        int current = DonutRegionMapData.regionTypeAt(px, pz);
        float shortCol = 0.0f;
        for (String sh : shorts) {
            shortCol = Math.max(shortCol, HudChrome.width(labelFont, labelPx, sh));
        }
        float swatch = 9.0f * scale;
        for (int i = 0; i < names.length; ++i) {
            float rowTop = cy + (float)i * rowH;
            boolean here = i == current;
            if (here) {
                dl.addRectFilled(x + 3.0f * scale, rowTop, x + w - 3.0f * scale, rowTop + rowH, HudChrome.scaleAlpha(HudChrome.CRIMSON, alpha * 0.16f), 3.0f * scale);
                HudChrome.sideAccent(dl, x + 3.0f * scale, false, rowTop + 3.0f * scale, rowTop + rowH - 3.0f * scale, alpha, scale);
            }
            float swatchY = rowTop + (rowH - swatch) * 0.5f;
            dl.addRectFilled(cx, swatchY, cx + swatch, swatchY + swatch, HudChrome.scaleAlpha(colors[i], alpha), 2.0f * scale);
            float sx = cx + 15.0f * scale;
            HudChrome.text(dl, labelFont, labelPx, sx, rowTop + textInset + labelOffset, HudChrome.scaleAlpha(HudChrome.GOLD, alpha * (here ? 1.0f : 0.8f)), shorts[i], true);
            float nx = sx + shortCol + 8.0f * scale;
            HudChrome.text(dl, textFont, textPx, nx, rowTop + textInset, HudChrome.scaleAlpha(here ? HudChrome.TEXT_VALUE : HudChrome.TEXT_NAME, alpha), names[i], true);
            String cells = RegionMapRenderer.cellsLabel(DonutRegionMapData.regionTypeCells(i));
            float cw = HudChrome.width(labelFont, labelPx, cells);
            HudChrome.text(dl, labelFont, labelPx, x + w - pad - cw, rowTop + textInset + labelOffset, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, alpha), cells, true);
        }
        cy += (float)names.length * rowH + 8.0f * scale;
        HudChrome.text(dl, labelFont, labelPx, cx, cy + headInset, HudChrome.scaleAlpha(HudChrome.HEADER, alpha), HERE_HEADER, true);
        HudChrome.headerRule(dl, cx, cy + headerH, w - pad * 2.0f, alpha);
        cy += headerH;
        int[] grid = DonutRegionMapData.worldToGrid(px, pz);
        int regionId = DonutRegionMapData.regionAt(px, pz);
        if (regionId < 0 || current < 0) {
            HudChrome.text(dl, labelFont, labelPx, cx, cy + textInset + labelOffset, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, alpha), OUTSIDE, true);
            return;
        }
        HudChrome.text(dl, textFont, textPx, cx, cy + textInset, HudChrome.scaleAlpha(HudChrome.TEXT_VALUE, alpha), regionId + DOT + names[current], true);
        cy += rowH;
        long minX = DonutRegionMapData.cellMinX(grid[0]);
        long minZ = DonutRegionMapData.cellMinZ(grid[1]);
        HudChrome.tabular(dl, labelFont, labelPx, cx, cy + textInset + labelOffset, HudChrome.scaleAlpha(HudChrome.TEXT_NAME, alpha), "X  " + RegionMapRenderer.number(minX) + " to " + RegionMapRenderer.number(minX + 50000L), true);
        cy += rowH;
        HudChrome.tabular(dl, labelFont, labelPx, cx, cy + textInset + labelOffset, HudChrome.scaleAlpha(HudChrome.TEXT_NAME, alpha), "Z  " + RegionMapRenderer.number(minZ) + " to " + RegionMapRenderer.number(minZ + 50000L), true);
    }

    private static String cellsLabel(int cells) {
        return cells == 1 ? "1 cell" : cells + " cells";
    }

    private static void drawCenteredCellText(ImDrawList dl, int regionId, float cx, float cy, float size, float textScale, float alpha, float scale) {
        ImFont font = ImGuiManager.getInstance().hudLabelFont();
        int fontPx = Math.max(8, HudChrome.px(14.0f * textScale * 0.85f, scale));
        String label = String.valueOf(regionId);
        float tx = cx + (size - HudChrome.width(font, fontPx, label)) * 0.5f;
        float ty = cy + (size - (float)fontPx) * 0.5f;
        HudChrome.text(dl, font, fontPx, tx, ty, HudChrome.scaleAlpha(HudChrome.TEXT_VALUE, alpha), label, true);
    }

    private static void renderPlayerPin(ImDrawList dl, RegionMapModule module, double worldX, double worldZ, float worldYaw, float gridX, float gridY, float cellSize, float cellGap, float alpha, float scale) {
        double pz;
        double px = worldX;
        int[] grid = DonutRegionMapData.worldToGrid(px, pz = worldZ);
        if (grid[0] < 0 || grid[0] >= 9 || grid[1] < 0 || grid[1] >= 9) {
            return;
        }
        double[] cellPos = DonutRegionMapData.worldToCellPosition(px, pz);
        float centerX = gridX + (float)grid[0] * (cellSize + cellGap) + (float)(cellPos[0] * (double)cellSize);
        float centerY = gridY + (float)grid[1] * (cellSize + cellGap) + (float)(cellPos[1] * (double)cellSize);
        double angle = Math.toRadians((double)(-worldYaw) - 90.0);
        float arrowSize = 9.0f * module.playerScale() * scale;
        int color = HudChrome.scaleAlpha(RegionMapRenderer.toAbgr(module.playerIndicatorColor()), alpha);
        float tipX = centerX + (float)(Math.cos(angle) * (double)arrowSize);
        float tipY = centerY - (float)(Math.sin(angle) * (double)arrowSize);
        float leftX = centerX + (float)(Math.cos(angle + Math.toRadians(135.0)) * (double)arrowSize);
        float leftY = centerY - (float)(Math.sin(angle + Math.toRadians(135.0)) * (double)arrowSize);
        float rightX = centerX + (float)(Math.cos(angle - Math.toRadians(135.0)) * (double)arrowSize);
        float rightY = centerY - (float)(Math.sin(angle - Math.toRadians(135.0)) * (double)arrowSize);
        dl.addTriangleFilled(tipX, tipY, leftX, leftY, rightX, rightY, color);
        dl.addTriangle(tipX, tipY, leftX, leftY, rightX, rightY, HudChrome.scaleAlpha(-1728053248, alpha), 1.0f);
    }

    private static void renderInfoPanel(ImDrawList dl, RegionMapModule module, double worldX, double worldZ, float worldYaw, float x, float y, float alpha, float scale) {
        ImGuiManager m = ImGuiManager.getInstance();
        ImFont textFont = m.hudTextFont();
        ImFont labelFont = m.hudLabelFont();
        int textPx = HudChrome.px(17.0f, scale);
        int labelPx = HudChrome.px(14.0f, scale);
        float labelOffset = HudChrome.baselineOffset(textFont, textPx, labelFont, labelPx);
        float valueX = x + RegionMapRenderer.labelColumn(module, labelFont, labelPx) + 8.0f * scale;
        float lineH = 22.0f * scale;
        float textInset = (float)Math.floor((lineH - (float)textPx) * 0.5f);
        float lineTop = y + textInset;
        int labelColor = HudChrome.scaleAlpha(HudChrome.HEADER, alpha * 0.85f);
        if (module.showCoordinates()) {
            HudChrome.text(dl, labelFont, labelPx, x, lineTop + labelOffset, labelColor, COORDINATE_LABEL, false);
            HudChrome.tabular(dl, textFont, textPx, valueX, lineTop, HudChrome.scaleAlpha(HudChrome.TEXT_VALUE, alpha), RegionMapRenderer.number((long)Math.floor(worldX)) + ", " + RegionMapRenderer.number((long)Math.floor(worldZ)), false);
            lineTop += lineH;
        }
        int regionId = DonutRegionMapData.regionAt(worldX, worldZ);
        int regionType = DonutRegionMapData.regionTypeAt(worldX, worldZ);
        HudChrome.text(dl, labelFont, labelPx, x, lineTop + labelOffset, labelColor, REGION_LABEL, false);
        String value = regionId < 0 ? "?" : regionId + DOT + DonutRegionMapData.regionTypeShort(regionType);
        HudChrome.text(dl, textFont, textPx, valueX, lineTop, HudChrome.scaleAlpha(HudChrome.TEXT_NAME, alpha), value, false);
        if (!module.showLegend()) {
            return;
        }
        float legendY = y + lineH * (float)RegionMapRenderer.infoLines(module) + 4.0f * scale;
        float rowH = 16.0f * scale;
        float swatch = 9.0f * scale;
        float colW = RegionMapRenderer.legendColumn(labelFont, labelPx, scale);
        String[] names = DonutRegionMapData.regionTypeShortNames();
        int[] colors = DonutRegionMapData.regionTypeColors();
        for (int i = 0; i < names.length; ++i) {
            float colX = x + (float)(i % LEGEND_COLUMNS) * colW;
            float rowY = legendY + (float)(i / LEGEND_COLUMNS) * rowH;
            float swatchY = rowY + (rowH - swatch) * 0.5f;
            boolean here = i == regionType;
            dl.addRectFilled(colX, swatchY, colX + swatch, swatchY + swatch, HudChrome.scaleAlpha(colors[i], alpha), 2.0f * scale);
            if (here) {
                float o = 1.5f * scale;
                dl.addRect(colX - o, swatchY - o, colX + swatch + o, swatchY + swatch + o, HudChrome.scaleAlpha(HudChrome.GOLD, alpha), 3.0f * scale, 0, 1.0f);
            }
            HudChrome.text(dl, labelFont, labelPx, colX + swatch + 6.0f * scale, rowY + (float)Math.floor((rowH - (float)labelPx) * 0.5f), HudChrome.scaleAlpha(here ? HudChrome.TEXT_VALUE : HudChrome.TEXT_NAME, alpha), names[i], false);
        }
    }

    private static int infoLines(RegionMapModule module) {
        return module.showCoordinates() ? 2 : 1;
    }

    private static int legendRows() {
        return (DonutRegionMapData.regionTypeShortNames().length + LEGEND_COLUMNS - 1) / LEGEND_COLUMNS;
    }

    private static float labelColumn(RegionMapModule module, ImFont labelFont, int labelPx) {
        float region = HudChrome.width(labelFont, labelPx, REGION_LABEL);
        return module.showCoordinates() ? Math.max(HudChrome.width(labelFont, labelPx, COORDINATE_LABEL), region) : region;
    }

    private static float measureInfoHeight(RegionMapModule module) {
        float height = 22.0f * (float)RegionMapRenderer.infoLines(module);
        if (module.showLegend()) {
            height += 4.0f + (float)RegionMapRenderer.legendRows() * 16.0f;
        }
        return height;
    }

    private static float easeOutCubic(float value) {
        float inv = 1.0f - Math.max(0.0f, Math.min(1.0f, value));
        return 1.0f - inv * inv * inv;
    }

    private static String number(long value) {
        return value < 0L ? MINUS + -value : Long.toString(value);
    }

    private static int toAbgr(ColorSetting color) {
        return GuiPalette.abgr(color.argb());
    }

    @Environment(value=EnvType.CLIENT)
    public record Size(float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record DetailsSize(float width, float height) {
    }
}
