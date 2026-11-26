/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.clickgui;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.type.ImString;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.caesar.client.config.ThemeStore;
import net.caesar.client.gui.clickgui.CaesarWidgets;
import net.caesar.client.gui.clickgui.ClickGuiRenderer;
import net.caesar.client.gui.clickgui.GuiPalette;
import net.caesar.client.gui.icons.ItemIcons;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.setting.Setting;
import net.caesar.client.module.setting.StringListSetting;
import net.caesar.client.module.setting.StringSetting;
import net.caesar.client.util.text.ItemEnchants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_6880;
import net.minecraft.class_7923;
import net.minecraft.class_9334;

@Environment(value=EnvType.CLIENT)
final class ItemPickerEditor {
    private static final int INLINE_MAX_ROWS = 8;
    private static final float HEADER_H = 40.0f;
    private static final float INLINE_ROW_H = 38.0f;
    private static final float LIST_PAD = 4.0f;
    private static final float EMPTY_H = 44.0f;
    private static final float LIST_W = 820.0f;
    private static final float SINGLE_W = 560.0f;
    private static final float ENCHANT_W = 560.0f;
    private static final float PICKER_MAX_H = 760.0f;
    private static final float ENCHANT_MAX_H = 640.0f;
    private static final float PICKER_ROW_H = 42.0f;
    private static final float COLUMN_GAP = 28.0f;
    private static final float TAB_BAR_ROOM = 86.0f;
    private static final float ICON_SLOT = 32.0f;
    private static final float PRESET_ICON = 48.0f;
    private static final float PRESET_GAP = 8.0f;
    private static final int LIST_BG = CaesarWidgets.withAlpha(-13226454, 0.5f);
    private static final int ROW_HOVER = 0x12FFFFFF;
    private static final int SCRIM = 0x73000000;
    private static final String SELECT_LABEL = "Select";
    private static final String EDIT_LABEL = "Edit";
    private static final String NO_ITEMS = "No items yet";
    private static final String NO_ITEM = "No item selected";
    private static final String ANY_ENCHANTS = "Any enchantments";
    private static final String LIST_TITLE = "Select Items";
    private static final String SINGLE_TITLE = "Select Item";
    private static final String ENCHANT_TITLE = "Enchantments";
    private static final String AVAILABLE_TITLE = "All items";
    private static final String CHOSEN_TITLE = "Selected";
    private static final String NO_MATCHES = "No items match";
    private static final String NONE_CHOSEN = "Nothing selected yet";
    private static final String SEARCH_HINT = "Search items...";
    private static final String CLEAR_LABEL = "Clear";
    private static final String DONE_LABEL = "Done";
    private static final String TEXT_HINT = "text match";
    private static final String UNKNOWN_HINT = "unknown item";
    private static final String ENCHANT_HELP = "Pick what the item must have. Clashing enchantments turn off on their own.";
    private static final String NO_WORLD = "Join a world to load enchantments.";
    private static final String NO_ENCHANTS = "This item takes no enchantments.";
    private static final String FULL_LIST = "The list is full";
    private static final String OTHER_ITEMS = "Other items";
    private static final int PICKER_FLAGS = 8639;
    private static final int LEV_INSERT = 1;
    private static final int LEV_SUBSTITUTE = 8;
    private static final int LEV_DELETE = 8;
    private static final List<ItemInfo> ITEMS = new ArrayList<ItemInfo>();
    private static final Reference2ObjectOpenHashMap<class_1792, ItemInfo> BY_ITEM = new Reference2ObjectOpenHashMap();
    private static final Map<StringSetting.Preset, class_1799> PRESET_ICONS = new HashMap<StringSetting.Preset, class_1799>();
    private static String language;
    private static int namesGeneration;
    private static int[] levPrev;
    private static int[] levCur;
    private final Reference2ObjectOpenHashMap<StringListSetting, float[]> inlineScroll = new Reference2ObjectOpenHashMap();
    private final Reference2ObjectOpenHashMap<StringSetting, Summary> summaries = new Reference2ObjectOpenHashMap();
    private ClientModule pickerModule;
    private StringListSetting listTarget;
    private StringSetting itemTarget;
    private String pickerSubtitle;
    private final ImString search = new ImString(64);
    private boolean focusSearch;
    private boolean searchActive;
    private boolean pickerJustOpened;
    private long pickerOpenedAt;
    private final float[] availableScroll = new float[2];
    private final float[] chosenScroll = new float[2];
    private ItemInfo[] available = new ItemInfo[0];
    private ItemInfo[] chosen = new ItemInfo[0];
    private long[] sortKeys = new long[0];
    private int availableCount;
    private int chosenCount;
    private Object columnsTarget;
    private long columnsRevision = -1L;
    private String columnsKey;
    private int columnsGeneration = -1;
    private StringSetting enchantTarget;
    private class_1792 enchantItem;
    private String enchantSubtitle;
    private final List<EnchantRow> enchantRows = new ArrayList<EnchantRow>();
    private boolean enchantsLoaded;
    private long enchantOpenedAt;
    private boolean enchantJustOpened;
    private final float[] enchantScroll = new float[2];

    ItemPickerEditor() {
    }

    float renderList(ClientModule module, StringListSetting setting, float pad, float contentW, float startY) {
        ItemPickerEditor.beginFrame();
        ImDrawList dl = ImGui.getWindowDrawList();
        ImFont font = ImGuiManager.getInstance().moduleFont();
        ImFont small = ImGuiManager.getInstance().smallFont();
        float cardX0 = ImGui.getWindowPosX();
        float originY = ImGui.getWindowPosY() - ImGui.getScrollY();
        List<String> values = setting.get();
        ImGui.setCursorPos(pad, startY + CaesarWidgets.s(10.0f));
        ImGui.textUnformatted(setting.name());
        float labelCy = originY + startY + CaesarWidgets.s(10.0f) + ImGui.getTextLineHeight() * 0.5f;
        ItemPickerEditor.countPill(dl, small, ImGui.getItemRectMaxX() + CaesarWidgets.s(8.0f), labelCy, Integer.toString(values.size()));
        if (ItemPickerEditor.headerChip("##pick_items", SELECT_LABEL, cardX0 + pad + contentW, labelCy, font)) {
            this.openList(module, setting);
        }
        float listY = startY + CaesarWidgets.s(40.0f);
        float step = CaesarWidgets.s(38.0f);
        int n = values.size();
        float boxH = n == 0 ? CaesarWidgets.s(44.0f) : (float)Math.min(n, 8) * step + CaesarWidgets.s(4.0f) * 2.0f;
        float bx = cardX0 + pad;
        float by = originY + listY;
        dl.addRectFilled(bx, by, bx + contentW, by + boxH, CaesarWidgets.c(LIST_BG), CaesarWidgets.s(10.0f));
        String removed = null;
        if (n == 0) {
            CaesarWidgets.text(dl, font, bx + CaesarWidgets.s(14.0f), by + (boxH - CaesarWidgets.lineHeight(font)) * 0.5f, -4542808, NO_ITEMS);
        } else if (n <= 8) {
            removed = this.drawEntries(dl, values, pad, listY + CaesarWidgets.s(4.0f), contentW, step, 0, n, font, small);
        } else {
            ImGui.setCursorPos(pad, listY + CaesarWidgets.s(4.0f));
            if (ImGui.beginChild("##chosen_items", contentW, boxH - CaesarWidgets.s(4.0f) * 2.0f, false, 24)) {
                ImGui.setCursorPos(0.0f, 0.0f);
                ImGui.dummy(1.0f, (float)n * step);
                float scroll = ImGui.getScrollY();
                int first = Math.max(0, (int)(scroll / step));
                int last = Math.min(n, (int)Math.ceil((scroll + ImGui.getWindowHeight()) / step));
                removed = this.drawEntries(ImGui.getWindowDrawList(), values, 0.0f, 0.0f, contentW, step, first, last, font, small);
                ClickGuiRenderer.smoothScroll(this.inlineScroll.computeIfAbsent(setting, k -> new float[2]), ItemPickerEditor.frameDelta());
            }
            ImGui.endChild();
        }
        if (removed != null) {
            setting.removeValue(removed);
        }
        return CaesarWidgets.s(40.0f) + boxH + CaesarWidgets.s(12.0f);
    }

    float renderItem(ClientModule module, StringSetting setting, float pad, float contentW, float startY) {
        boolean boxHovered;
        ItemPickerEditor.beginFrame();
        ImDrawList dl = ImGui.getWindowDrawList();
        ImFont font = ImGuiManager.getInstance().moduleFont();
        ImFont small = ImGuiManager.getInstance().smallFont();
        float cardX0 = ImGui.getWindowPosX();
        float originY = ImGui.getWindowPosY() - ImGui.getScrollY();
        ImGui.setCursorPos(pad, startY + CaesarWidgets.s(10.0f));
        ImGui.textUnformatted(setting.name());
        float labelCy = originY + startY + CaesarWidgets.s(10.0f) + ImGui.getTextLineHeight() * 0.5f;
        boolean open = ItemPickerEditor.headerChip("##pick_item", SELECT_LABEL, cardX0 + pad + contentW, labelCy, font);
        float boxY = startY + CaesarWidgets.s(40.0f);
        float boxH = CaesarWidgets.s(38.0f) + CaesarWidgets.s(4.0f) * 2.0f;
        float bx = cardX0 + pad;
        float by = originY + boxY;
        float cy = by + boxH * 0.5f;
        float lineH = CaesarWidgets.lineHeight(font);
        float smallH = CaesarWidgets.lineHeight(small);
        String raw = setting.get().trim();
        float btn = CaesarWidgets.s(22.0f);
        float right = bx + contentW - CaesarWidgets.s(10.0f);
        boolean clear = false;
        boolean clearHovered = false;
        if (!raw.isEmpty()) {
            ImGui.setCursorScreenPos(right - btn, cy - btn * 0.5f);
            clear = ImGui.invisibleButton("##clear_item", btn, btn);
            clearHovered = ImGui.isItemHovered();
        }
        float boxButtonW = raw.isEmpty() ? contentW : Math.max(1.0f, contentW - btn - CaesarWidgets.s(14.0f));
        ImGui.setCursorScreenPos(bx, by);
        if (ImGui.invisibleButton("##item_box", boxButtonW, boxH)) {
            open = true;
        }
        dl.addRectFilled(bx, by, bx + contentW, by + boxH, CaesarWidgets.c((boxHovered = ImGui.isItemHovered()) ? CaesarWidgets.withAlpha(-13226454, 0.8f) : LIST_BG), CaesarWidgets.s(10.0f));
        if (raw.isEmpty()) {
            CaesarWidgets.text(dl, font, bx + CaesarWidgets.s(14.0f), cy - lineH * 0.5f, -4542808, NO_ITEM);
        } else {
            if (clearHovered) {
                dl.addCircleFilled(right - btn * 0.5f, cy, btn * 0.5f, CaesarWidgets.c(-12240588), 20);
            }
            CaesarWidgets.cross(dl, right - btn * 0.5f, cy, CaesarWidgets.s(3.5f), clearHovered ? -10856974 : -4542808);
            float textRight = right - btn - CaesarWidgets.s(8.0f);
            class_1792 item = ItemEnchants.resolve(raw);
            float ix = bx + CaesarWidgets.s(8.0f);
            if (item != null) {
                ItemInfo info = ItemPickerEditor.info(item);
                float icon = ItemIcons.pixels(CaesarWidgets.s(32.0f));
                ItemIcons.draw(dl, item, ix, cy - icon * 0.5f, icon, 1.0f);
                float tx = ix + icon + CaesarWidgets.s(10.0f);
                ItemPickerEditor.drawLabel(dl, font, small, tx, cy, textRight - tx, info.name, info.stored, -461582, lineH, smallH);
            } else {
                ItemPickerEditor.drawLabel(dl, font, small, ix + CaesarWidgets.s(6.0f), cy, textRight - ix - CaesarWidgets.s(6.0f), raw, UNKNOWN_HINT, -10856974, lineH, smallH);
            }
        }
        if (clear) {
            setting.set("");
            if (setting.enchantSetting() != null) {
                setting.enchantSetting().set("");
            }
        } else if (open) {
            this.openItem(module, setting);
        }
        return CaesarWidgets.s(40.0f) + boxH + CaesarWidgets.s(12.0f);
    }

    float renderPresets(ClientModule module, StringSetting setting, float pad, float contentW, float startY) {
        ItemPickerEditor.beginFrame();
        ImDrawList dl = ImGui.getWindowDrawList();
        ImFont font = ImGuiManager.getInstance().moduleFont();
        ImFont small = ImGuiManager.getInstance().smallFont();
        float cardX0 = ImGui.getWindowPosX();
        float originY = ImGui.getWindowPosY() - ImGui.getScrollY();
        ImGui.setCursorPos(pad, startY + CaesarWidgets.s(10.0f));
        ImGui.textUnformatted(setting.name());
        List<StringSetting.Preset> presets = setting.presets();
        String value = setting.get().trim();
        StringSetting.Preset chosen = null;
        for (StringSetting.Preset preset : presets) {
            if (!preset.value().equalsIgnoreCase(value)) continue;
            chosen = preset;
        }
        int accent = GuiPalette.accent();
        float gap = CaesarWidgets.s(8.0f);
        float lineH = CaesarWidgets.lineHeight(font);
        float smallH = CaesarWidgets.lineHeight(small);
        float icon = ItemIcons.pixels(CaesarWidgets.s(48.0f));
        float tileW = (contentW - gap * (float)(presets.size() - 1)) / (float)presets.size();
        float tileH = icon + CaesarWidgets.s(30.0f) + smallH;
        float top = originY + startY + CaesarWidgets.s(40.0f);
        for (int i = 0; i < presets.size(); ++i) {
            StringSetting.Preset preset = presets.get(i);
            boolean selected = preset == chosen;
            float x0 = cardX0 + pad + (float)i * (tileW + gap);
            ImGui.setCursorScreenPos(x0, top);
            ImGui.pushID(i);
            boolean clicked = ImGui.invisibleButton("##preset", tileW, tileH);
            boolean hovered = ImGui.isItemHovered();
            ImGui.popID();
            ItemPickerEditor.presetTile(dl, x0, top, tileW, tileH, selected, hovered, accent);
            ItemIcons.draw(dl, ItemPickerEditor.presetIcon(preset), x0 + (tileW - icon) * 0.5f, top + CaesarWidgets.s(12.0f), icon, 1.0f);
            String shown = CaesarWidgets.ellipsize(small, preset.label(), tileW - CaesarWidgets.s(10.0f));
            float labelW = CaesarWidgets.textWidth(small, shown);
            CaesarWidgets.text(dl, small, x0 + (tileW - labelW) * 0.5f, top + tileH - CaesarWidgets.s(12.0f) - smallH, selected || hovered ? -461582 : -2042416, shown);
            if (hovered && !shown.equals(preset.label())) {
                ClickGuiRenderer.showTooltip(preset.label());
            }
            if (!clicked) continue;
            setting.set(preset.value());
        }
        boolean otherChosen = chosen == null && !value.isEmpty();
        class_1792 other = otherChosen ? ItemEnchants.resolve(value) : null;
        float rowY = top + tileH + gap;
        float rowH = CaesarWidgets.s(38.0f) + CaesarWidgets.s(4.0f) * 2.0f;
        float bx = cardX0 + pad;
        float cy = rowY + rowH * 0.5f;
        ImGui.setCursorScreenPos(bx, rowY);
        boolean open = ImGui.invisibleButton("##other_items", contentW, rowH);
        boolean hovered = ImGui.isItemHovered();
        ItemPickerEditor.presetTile(dl, bx, rowY, contentW, rowH, otherChosen, hovered, accent);
        float slot = ItemIcons.pixels(CaesarWidgets.s(32.0f));
        float ix = bx + CaesarWidgets.s(10.0f);
        float tx = ix + slot + CaesarWidgets.s(10.0f);
        float avail = bx + contentW - CaesarWidgets.s(14.0f) - tx;
        if (other != null) {
            ItemIcons.draw(dl, other, ix, cy - slot * 0.5f, slot, 1.0f);
            ItemPickerEditor.drawLabel(dl, font, small, tx, cy, avail, ItemPickerEditor.info((class_1792)other).name, OTHER_ITEMS, -461582, lineH, smallH);
        } else {
            float gx = ix + slot * 0.5f;
            float r = slot * 0.34f;
            int glyph = CaesarWidgets.c(hovered ? -461582 : -4542808);
            dl.addCircle(gx, cy, r, glyph, 24, CaesarWidgets.s(1.5f));
            dl.addLine(gx - r * 0.5f, cy, gx + r * 0.5f, cy, glyph, CaesarWidgets.s(1.5f));
            dl.addLine(gx, cy - r * 0.5f, gx, cy + r * 0.5f, glyph, CaesarWidgets.s(1.5f));
            ItemPickerEditor.drawLabel(dl, font, small, tx, cy, avail, otherChosen ? value : OTHER_ITEMS, otherChosen ? OTHER_ITEMS : null, hovered || otherChosen ? -461582 : -2042416, lineH, smallH);
        }
        if (open) {
            this.openItem(module, setting);
        }
        return CaesarWidgets.s(40.0f) + tileH + gap + rowH + CaesarWidgets.s(12.0f);
    }

    private static void presetTile(ImDrawList dl, float x, float y, float w, float h, boolean selected, boolean hovered, int accent) {
        int fill = selected ? CaesarWidgets.withAlpha(accent, 0.18f) : (hovered ? CaesarWidgets.withAlpha(-13226454, 0.8f) : LIST_BG);
        dl.addRectFilled(x, y, x + w, y + h, CaesarWidgets.c(fill), CaesarWidgets.s(10.0f));
        if (selected) {
            dl.addRect(x, y, x + w, y + h, CaesarWidgets.c(CaesarWidgets.withAlpha(accent, 0.9f)), CaesarWidgets.s(10.0f), 0, CaesarWidgets.s(1.5f));
        }
    }

    private static class_1799 presetIcon(StringSetting.Preset preset) {
        class_1799 stack = PRESET_ICONS.get(preset);
        if (stack != null) {
            return stack;
        }
        class_1792 item = ItemEnchants.resolve(preset.icon());
        stack = new class_1799(item == null ? class_1802.field_8077 : item);
        if (preset.glint()) {
            stack.method_57379(class_9334.field_49641, true);
        }
        PRESET_ICONS.put(preset, stack);
        return stack;
    }

    float renderEnchants(ClientModule module, StringSetting setting, float pad, float contentW, float startY) {
        boolean hovered;
        ItemPickerEditor.beginFrame();
        ImDrawList dl = ImGui.getWindowDrawList();
        ImFont font = ImGuiManager.getInstance().moduleFont();
        float cardX0 = ImGui.getWindowPosX();
        float originY = ImGui.getWindowPosY() - ImGui.getScrollY();
        ImGui.setCursorPos(pad, startY + CaesarWidgets.s(10.0f));
        ImGui.textUnformatted(setting.name());
        float labelCy = originY + startY + CaesarWidgets.s(10.0f) + ImGui.getTextLineHeight() * 0.5f;
        boolean open = ItemPickerEditor.headerChip("##edit_enchants", EDIT_LABEL, cardX0 + pad + contentW, labelCy, font);
        float boxY = startY + CaesarWidgets.s(40.0f);
        float boxH = CaesarWidgets.s(38.0f) + CaesarWidgets.s(4.0f) * 2.0f;
        float bx = cardX0 + pad;
        float by = originY + boxY;
        ImGui.setCursorScreenPos(bx, by);
        if (ImGui.invisibleButton("##enchant_box", contentW, boxH)) {
            open = true;
        }
        dl.addRectFilled(bx, by, bx + contentW, by + boxH, CaesarWidgets.c((hovered = ImGui.isItemHovered()) ? CaesarWidgets.withAlpha(-13226454, 0.8f) : LIST_BG), CaesarWidgets.s(10.0f));
        String summary = this.summary(setting);
        float lineH = CaesarWidgets.lineHeight(font);
        float tx = bx + CaesarWidgets.s(14.0f);
        float avail = contentW - CaesarWidgets.s(28.0f);
        if (summary.isEmpty()) {
            CaesarWidgets.text(dl, font, tx, by + (boxH - lineH) * 0.5f, -4542808, ANY_ENCHANTS);
        } else {
            String shown = CaesarWidgets.ellipsize(font, summary, avail);
            CaesarWidgets.text(dl, font, tx, by + (boxH - lineH) * 0.5f, -461582, shown);
            if (hovered && !shown.equals(summary)) {
                ClickGuiRenderer.showTooltip(summary);
            }
        }
        if (open) {
            this.openEnchants(module, setting);
        }
        return CaesarWidgets.s(40.0f) + boxH + CaesarWidgets.s(12.0f);
    }

    void renderWindows() {
        if (this.listTarget != null || this.itemTarget != null) {
            this.renderPicker();
        } else if (this.enchantTarget != null) {
            this.renderEnchantWindow();
        }
    }

    void close() {
        this.closePicker();
        this.closeEnchants();
    }

    boolean closeWindow() {
        if (this.listTarget != null || this.itemTarget != null) {
            this.closePicker();
            return true;
        }
        if (this.enchantTarget != null) {
            this.closeEnchants();
            return true;
        }
        return false;
    }

    private String drawEntries(ImDrawList dl, List<String> values, float x, float y, float w, float step, int first, int last, ImFont font, ImFont small) {
        boolean windowHovered = ImGui.isWindowHovered();
        float icon = ItemIcons.pixels(CaesarWidgets.s(32.0f));
        float btn = CaesarWidgets.s(22.0f);
        float lineH = CaesarWidgets.lineHeight(font);
        float smallH = CaesarWidgets.lineHeight(small);
        String removed = null;
        for (int i = first; i < last; ++i) {
            boolean hovered;
            String value = values.get(i);
            ImGui.setCursorPos(x, y + (float)i * step);
            float x0 = ImGui.getCursorScreenPosX();
            float y0 = ImGui.getCursorScreenPosY();
            float cy = y0 + step * 0.5f;
            if (windowHovered && ImGui.isMouseHoveringRect(x0, y0, x0 + w, y0 + step)) {
                dl.addRectFilled(x0 + CaesarWidgets.s(4.0f), y0 + CaesarWidgets.s(1.0f), x0 + w - CaesarWidgets.s(4.0f), y0 + step - CaesarWidgets.s(1.0f), CaesarWidgets.c(0x12FFFFFF), CaesarWidgets.s(7.0f));
            }
            ImGui.pushID(i);
            float right = x0 + w - CaesarWidgets.s(10.0f);
            ImGui.setCursorScreenPos(right - btn, cy - btn * 0.5f);
            if (ImGui.invisibleButton("##remove", btn, btn)) {
                removed = value;
            }
            if (hovered = ImGui.isItemHovered()) {
                dl.addCircleFilled(right - btn * 0.5f, cy, btn * 0.5f, CaesarWidgets.c(-12240588), 20);
            }
            CaesarWidgets.cross(dl, right - btn * 0.5f, cy, CaesarWidgets.s(3.5f), hovered ? -10856974 : -4542808);
            ImGui.popID();
            right -= btn + CaesarWidgets.s(8.0f);
            float ix = x0 + CaesarWidgets.s(8.0f);
            class_1792 item = ItemEnchants.resolve(value);
            if (item != null) {
                ItemInfo info = ItemPickerEditor.info(item);
                ItemIcons.draw(dl, item, ix, cy - icon * 0.5f, icon, 1.0f);
                float tx = ix + icon + CaesarWidgets.s(10.0f);
                ItemPickerEditor.drawLabel(dl, font, small, tx, cy, right - tx, info.name, info.stored, -461582, lineH, smallH);
                continue;
            }
            float tx = ix + CaesarWidgets.s(6.0f);
            ItemPickerEditor.drawLabel(dl, font, small, tx, cy, right - tx, value, TEXT_HINT, -2042416, lineH, smallH);
        }
        return removed;
    }

    private static void drawLabel(ImDrawList dl, ImFont font, ImFont small, float x, float cy, float avail, String text, String hint, int color, float lineH, float smallH) {
        if (avail <= 0.0f) {
            return;
        }
        String shown = CaesarWidgets.ellipsize(font, text, avail);
        CaesarWidgets.text(dl, font, x, cy - lineH * 0.5f, color, shown);
        float used = CaesarWidgets.textWidth(font, shown);
        float room = avail - used - CaesarWidgets.s(6.0f);
        if (hint != null && room >= CaesarWidgets.s(40.0f)) {
            CaesarWidgets.text(dl, small, x + used + CaesarWidgets.s(6.0f), cy - smallH * 0.5f, -4542808, CaesarWidgets.ellipsize(small, hint, room));
        }
    }

    private void openList(ClientModule module, StringListSetting setting) {
        this.closeEnchants();
        this.listTarget = setting;
        this.itemTarget = null;
        this.startPicker(module, setting.name());
    }

    private void openItem(ClientModule module, StringSetting setting) {
        this.closeEnchants();
        this.itemTarget = setting;
        this.listTarget = null;
        this.startPicker(module, setting.name());
    }

    private void startPicker(ClientModule module, String settingName) {
        this.pickerModule = module;
        this.pickerSubtitle = module.name() + " / " + settingName;
        this.search.set("");
        this.focusSearch = true;
        this.searchActive = false;
        this.pickerOpenedAt = System.nanoTime();
        this.pickerJustOpened = true;
        this.chosenScroll[1] = 0.0f;
        this.chosenScroll[0] = 0.0f;
        this.availableScroll[1] = 0.0f;
        this.availableScroll[0] = 0.0f;
        this.columnsTarget = null;
    }

    private void closePicker() {
        this.listTarget = null;
        this.itemTarget = null;
        this.columnsTarget = null;
    }

    private void renderPicker() {
        ItemPickerEditor.beginFrame();
        boolean list = this.listTarget != null;
        float sw = ImGui.getIO().getDisplaySizeX();
        float sh = ImGui.getIO().getDisplaySizeY();
        float margin = CaesarWidgets.s(16.0f);
        float w = Math.min(sw - margin * 2.0f, CaesarWidgets.s(list ? 820.0f : 560.0f));
        float h = Math.min(sh - CaesarWidgets.s(86.0f) - CaesarWidgets.s(32.0f), CaesarWidgets.s(760.0f));
        float open = ClickGuiRenderer.easeOut(ClickGuiRenderer.elapsed(this.pickerOpenedAt, 200.0f));
        float x = Math.round((sw - w) * 0.5f);
        float y = Math.round(Math.max(margin, (sh - CaesarWidgets.s(86.0f) - h) * 0.5f + CaesarWidgets.s(8.0f)) + CaesarWidgets.s(14.0f) * (1.0f - open));
        float rounding = ClickGuiRenderer.cardRounding();
        ImGui.setNextWindowPos(0.0f, 0.0f, 1);
        ImGui.setNextWindowSize(sw, sh, 1);
        if (this.pickerJustOpened) {
            ImGui.setNextWindowFocus();
        }
        ImGui.pushStyleVar(0, Math.max(0.01f, open));
        ImGui.pushStyleVar(2, 0.0f, 0.0f);
        ImGui.pushStyleVar(14, 0.0f, 0.0f);
        ImGui.pushStyleVar(4, 0.0f);
        boolean closeClicked = false;
        ItemInfo picked = null;
        ItemInfo dropped = null;
        boolean visible = ImGui.begin("##item_picker", 8639);
        if (this.pickerJustOpened) {
            imgui.internal.ImGui.bringWindowToDisplayFront(imgui.internal.ImGui.getCurrentWindow());
        }
        if (visible) {
            String emptyLeft;
            ImDrawList dl = ImGui.getWindowDrawList();
            dl.addRectFilled(0.0f, 0.0f, sw, sh, CaesarWidgets.c(0x73000000));
            ItemPickerEditor.shadow(dl, x, y, w, h, rounding);
            dl.addRectFilled(x, y, x + w, y + h, CaesarWidgets.c(GuiPalette.abgr(ThemeStore.get().cards.color.argbWithAlpha(255))), rounding);
            dl.addRect(x, y, x + w, y + h, CaesarWidgets.c(0x12FFFFFF), rounding, 0, 1.0f);
            ImFont font = ImGuiManager.getInstance().moduleFont();
            ImFont small = ImGuiManager.getInstance().smallFont();
            float pad = CaesarWidgets.s(24.0f);
            float top = y + CaesarWidgets.s(22.0f);
            float btn = CaesarWidgets.s(28.0f);
            ClickGuiRenderer.drawCardTitle(list ? LIST_TITLE : SINGLE_TITLE, x + pad, top + btn * 0.5f);
            ImGui.setCursorPos(x + w - pad - btn, top);
            if (CaesarWidgets.iconButton("##close", btn)) {
                closeClicked = true;
            }
            CaesarWidgets.cross(dl, x + w - pad - btn * 0.5f, top + btn * 0.5f, CaesarWidgets.s(4.5f), -461582);
            if (list && ItemPickerEditor.chip("##clear_items", CLEAR_LABEL, this.listTarget.get().isEmpty(), x + w - pad - btn - CaesarWidgets.s(10.0f), top + btn * 0.5f, small, "Takes every item off the list")) {
                this.listTarget.clear();
            }
            float subY = top + btn + CaesarWidgets.s(2.0f);
            CaesarWidgets.text(dl, small, x + pad, subY, -4542808, this.pickerSubtitle);
            ImGui.setCursorPos(x + pad, subY + CaesarWidgets.lineHeight(small) + CaesarWidgets.s(14.0f));
            ImGui.pushStyleVar(11, CaesarWidgets.s(12.0f), CaesarWidgets.s(8.0f));
            ImGui.setNextItemWidth(w - pad * 2.0f);
            if (this.focusSearch) {
                ImGui.setKeyboardFocusHere();
                this.focusSearch = false;
            }
            boolean enter = this.searchActive && (ImGui.isKeyPressed(525, false) || ImGui.isKeyPressed(627, false));
            ImGui.inputTextWithHint("##item_search", SEARCH_HINT, this.search);
            this.searchActive = ImGui.isItemActive();
            ImGui.popStyleVar();
            float headerY = ImGui.getItemRectMaxY() + CaesarWidgets.s(18.0f);
            String before = this.columnsKey;
            this.refreshColumns();
            if (before != null && !before.equals(this.columnsKey)) {
                this.chosenScroll[1] = 0.0f;
                this.chosenScroll[0] = 0.0f;
                this.availableScroll[1] = 0.0f;
                this.availableScroll[0] = 0.0f;
            }
            if (enter && !this.search.get().isBlank() && this.availableCount > 0) {
                picked = this.available[0];
                this.focusSearch = list;
            }
            float headerH = CaesarWidgets.s(28.0f);
            float listTop = headerY + headerH + CaesarWidgets.s(10.0f);
            float listBottom = y + h - CaesarWidgets.s(18.0f);
            float listH = Math.max(1.0f, listBottom - listTop);
            String string = emptyLeft = this.search.get().isBlank() ? NONE_CHOSEN : NO_MATCHES;
            if (list) {
                float colW = (w - pad * 2.0f - CaesarWidgets.s(28.0f)) * 0.5f;
                float leftX = x + pad;
                float rightX = leftX + colW + CaesarWidgets.s(28.0f);
                ItemPickerEditor.columnHeader(dl, font, small, leftX, headerY, headerH, colW, AVAILABLE_TITLE, this.listTarget.canAdd() ? Integer.toString(this.availableCount) : FULL_LIST);
                ItemPickerEditor.columnHeader(dl, font, small, rightX, headerY, headerH, colW, CHOSEN_TITLE, Integer.toString(this.chosenCount));
                float dividerX = Math.round(leftX + colW + CaesarWidgets.s(28.0f) * 0.5f);
                dl.addLine(dividerX, headerY, dividerX, listBottom, CaesarWidgets.c(0xFFFFFFF), 1.0f);
                ItemInfo add = this.column("##available", this.available, this.availableCount, true, null, leftX, listTop, colW, listH, this.availableScroll, NO_MATCHES, font, small);
                ItemInfo remove = this.column("##chosen", this.chosen, this.chosenCount, false, null, rightX, listTop, colW, listH, this.chosenScroll, emptyLeft, font, small);
                if (add != null) {
                    picked = add;
                }
                if (remove != null) {
                    dropped = remove;
                }
            } else {
                float colW = w - pad * 2.0f;
                ItemPickerEditor.columnHeader(dl, font, small, x + pad, headerY, headerH, colW, AVAILABLE_TITLE, Integer.toString(this.availableCount));
                class_1792 current = ItemEnchants.resolve(this.itemTarget.get());
                ItemInfo choice = this.column("##single", this.available, this.availableCount, true, current, x + pad, listTop, colW, listH, this.availableScroll, NO_MATCHES, font, small);
                if (choice != null) {
                    picked = choice;
                }
            }
            if (!this.pickerJustOpened && ImGui.isMouseClicked(0) && ImGui.isWindowHovered() && !ImGui.isMouseHoveringRect(x, y, x + w, y + h)) {
                closeClicked = true;
            }
        }
        ImGui.end();
        ImGui.popStyleVar(4);
        this.pickerJustOpened = false;
        if (dropped != null && this.listTarget != null) {
            ItemPickerEditor.removeFromList(this.listTarget, dropped.item);
        }
        if (picked != null) {
            if (this.listTarget != null) {
                this.listTarget.addValue(picked.stored);
            } else if (this.itemTarget != null) {
                this.pickItem(picked);
                return;
            }
        }
        if (closeClicked) {
            this.closePicker();
        }
    }

    private void pickItem(ItemInfo picked) {
        StringSetting setting = this.itemTarget;
        ClientModule module = this.pickerModule;
        class_1792 previous = ItemEnchants.resolve(setting.get());
        setting.set(picked.stored);
        this.closePicker();
        StringSetting enchants = setting.enchantSetting();
        if (enchants == null) {
            return;
        }
        if (previous != picked.item) {
            enchants.set("");
        }
        if (module != null && ItemEnchants.supports(picked.item)) {
            this.openEnchants(module, enchants);
        }
    }

    private static void removeFromList(StringListSetting setting, class_1792 item) {
        for (String value : setting.get()) {
            if (ItemEnchants.resolve(value) != item) continue;
            setting.removeValue(value);
            return;
        }
    }

    private ItemInfo column(String id, ItemInfo[] rows, int count, boolean adding, class_1792 current, float x, float y, float w, float h, float[] scroll, String emptyText, ImFont font, ImFont small) {
        ItemInfo clicked = null;
        ImGui.setCursorPos(x, y);
        if (ImGui.beginChild(id, w, h, false, 24)) {
            float step = CaesarWidgets.s(42.0f);
            float rowW = w - CaesarWidgets.s(6.0f);
            float rowH = step - CaesarWidgets.s(2.0f);
            ImGui.setCursorPos(0.0f, 0.0f);
            ImGui.dummy(1.0f, (float)count * step + CaesarWidgets.s(6.0f));
            ImDrawList dl = ImGui.getWindowDrawList();
            if (count == 0) {
                CaesarWidgets.text(dl, font, ImGui.getWindowPosX() + CaesarWidgets.s(8.0f), ImGui.getWindowPosY() + CaesarWidgets.s(12.0f), -4542808, emptyText);
            } else {
                float lineH = CaesarWidgets.lineHeight(font);
                float smallH = CaesarWidgets.lineHeight(small);
                float icon = ItemIcons.pixels(CaesarWidgets.s(32.0f));
                float btnR = CaesarWidgets.s(11.0f);
                float scrollY = ImGui.getScrollY();
                int first = Math.max(0, (int)(scrollY / step));
                int last = Math.min(count, (int)Math.ceil((scrollY + ImGui.getWindowHeight()) / step));
                int accent = GuiPalette.accent();
                for (int i = first; i < last; ++i) {
                    boolean selected;
                    ItemInfo row = rows[i];
                    ImGui.setCursorPos(0.0f, (float)i * step);
                    float x0 = ImGui.getCursorScreenPosX();
                    float y0 = ImGui.getCursorScreenPosY();
                    float cy = y0 + rowH * 0.5f;
                    ImGui.pushID(row.rawId);
                    if (ImGui.invisibleButton("##row", rowW, rowH)) {
                        clicked = row;
                    }
                    boolean hovered = ImGui.isItemHovered();
                    ImGui.popID();
                    boolean bl = selected = current != null && row.item == current;
                    if (selected) {
                        dl.addRectFilled(x0, y0, x0 + rowW, y0 + rowH, CaesarWidgets.c(CaesarWidgets.withAlpha(accent, 0.18f)), CaesarWidgets.s(8.0f));
                    } else if (hovered) {
                        dl.addRectFilled(x0, y0, x0 + rowW, y0 + rowH, CaesarWidgets.c(0x12FFFFFF), CaesarWidgets.s(8.0f));
                    }
                    float ix = x0 + CaesarWidgets.s(6.0f);
                    ItemIcons.draw(dl, row.item, ix, cy - icon * 0.5f, icon, 1.0f);
                    float bx = x0 + rowW - CaesarWidgets.s(8.0f) - btnR;
                    float tx = ix + icon + CaesarWidgets.s(12.0f);
                    ItemPickerEditor.drawLabel(dl, font, small, tx, cy, bx - btnR - CaesarWidgets.s(10.0f) - tx, row.name, row.stored, hovered || selected ? -461582 : -2042416, lineH, smallH);
                    if (selected) {
                        dl.addCircleFilled(bx, cy, btnR, CaesarWidgets.c(accent), 24);
                        CaesarWidgets.check(dl, bx, cy, btnR * 0.5f, -1);
                        continue;
                    }
                    int fill = !hovered ? -13226454 : (adding ? accent : -10856974);
                    int glyph = hovered ? -1 : -4542808;
                    dl.addCircleFilled(bx, cy, btnR, CaesarWidgets.c(fill), 24);
                    dl.addLine(bx - btnR * 0.45f, cy, bx + btnR * 0.45f, cy, CaesarWidgets.c(glyph), CaesarWidgets.s(1.6f));
                    if (!adding) continue;
                    dl.addLine(bx, cy - btnR * 0.45f, bx, cy + btnR * 0.45f, CaesarWidgets.c(glyph), CaesarWidgets.s(1.6f));
                }
            }
            ClickGuiRenderer.smoothScroll(scroll, ItemPickerEditor.frameDelta());
        }
        ImGui.endChild();
        return clicked;
    }

    private void refreshColumns() {
        Setting target = this.listTarget != null ? this.listTarget : this.itemTarget;
        long revision = this.listTarget != null ? this.listTarget.revision() : this.itemTarget.revision();
        String key = this.search.get();
        if (target == this.columnsTarget && revision == this.columnsRevision && key.equals(this.columnsKey) && this.columnsGeneration == namesGeneration) {
            return;
        }
        this.columnsTarget = target;
        this.columnsRevision = revision;
        this.columnsKey = key;
        this.columnsGeneration = namesGeneration;
        ReferenceOpenHashSet<class_1792> picked = new ReferenceOpenHashSet<class_1792>();
        if (this.listTarget != null) {
            for (String value : this.listTarget.get()) {
                class_1792 item = ItemEnchants.resolve(value);
                if (item == null) continue;
                picked.add(item);
            }
        }
        String filter = key.trim().toLowerCase(Locale.ROOT);
        String[] words = filter.split(" ");
        int size = ITEMS.size();
        if (this.available.length < size) {
            this.available = new ItemInfo[size];
            this.chosen = new ItemInfo[size];
            this.sortKeys = new long[size];
        }
        int count = 0;
        for (int i = 0; i < size; ++i) {
            ItemInfo info = ITEMS.get(i);
            if (picked.contains(info.item)) continue;
            if (filter.isEmpty()) {
                this.sortKeys[count++] = i;
                continue;
            }
            int distance = ItemPickerEditor.matchDistance(info, filter, words);
            if (distance < 0) continue;
            this.sortKeys[count++] = (long)distance << 32 | (long)i;
        }
        Arrays.sort(this.sortKeys, 0, count);
        for (int k = 0; k < count; ++k) {
            this.available[k] = ITEMS.get((int)this.sortKeys[k]);
        }
        this.availableCount = count;
        int shown = 0;
        if (this.listTarget != null) {
            for (String value : this.listTarget.get()) {
                class_1792 item = ItemEnchants.resolve(value);
                if (item == null) continue;
                ItemInfo info = ItemPickerEditor.info(item);
                if (!filter.isEmpty() && ItemPickerEditor.matchDistance(info, filter, words) < 0) continue;
                this.chosen[shown++] = info;
            }
        }
        this.chosenCount = shown;
    }

    private void openEnchants(ClientModule module, StringSetting setting) {
        this.closePicker();
        this.enchantTarget = setting;
        this.enchantItem = setting.enchantItem() == null ? null : ItemEnchants.resolve(setting.enchantItem().get());
        String itemName = this.enchantItem == null ? "No item" : ItemPickerEditor.info((class_1792)this.enchantItem).name;
        this.enchantSubtitle = module.name() + " / " + itemName;
        this.loadEnchantRows();
        this.enchantOpenedAt = System.nanoTime();
        this.enchantJustOpened = true;
        this.enchantScroll[1] = 0.0f;
        this.enchantScroll[0] = 0.0f;
    }

    private void closeEnchants() {
        this.enchantTarget = null;
        this.enchantItem = null;
        this.enchantRows.clear();
    }

    private void loadEnchantRows() {
        this.enchantRows.clear();
        boolean bl = this.enchantsLoaded = class_310.method_1551().field_1687 != null;
        if (!this.enchantsLoaded || this.enchantItem == null) {
            return;
        }
        Map<String, Integer> current = ItemEnchants.parse(this.enchantTarget.get());
        for (class_6880<class_1887> holder : ItemEnchants.applicable(this.enchantItem)) {
            EnchantRow row = new EnchantRow(holder);
            Integer level = current.get(row.key);
            if (level == null) {
                level = current.get(ItemEnchants.key(row.name));
            }
            if (level != null) {
                row.on = true;
                row.level = Math.max(1, Math.min(row.max, level));
            }
            this.enchantRows.add(row);
        }
    }

    private void writeEnchants() {
        ArrayList<Object> parts = new ArrayList<Object>();
        for (EnchantRow row : this.enchantRows) {
            if (!row.on) continue;
            parts.add(row.max > 1 ? row.path + " " + row.level : row.path);
        }
        this.enchantTarget.set(String.join((CharSequence)", ", parts));
    }

    private void toggle(EnchantRow row) {
        boolean bl = row.on = !row.on;
        if (row.on) {
            for (EnchantRow other : this.enchantRows) {
                if (other == row || !other.on || class_1887.method_60033(row.holder, other.holder)) continue;
                other.on = false;
            }
        }
        this.writeEnchants();
    }

    private void renderEnchantWindow() {
        ItemPickerEditor.beginFrame();
        float sw = ImGui.getIO().getDisplaySizeX();
        float sh = ImGui.getIO().getDisplaySizeY();
        float margin = CaesarWidgets.s(16.0f);
        float w = Math.min(sw - margin * 2.0f, CaesarWidgets.s(560.0f));
        float h = Math.min(sh - CaesarWidgets.s(86.0f) - CaesarWidgets.s(32.0f), CaesarWidgets.s(640.0f));
        float open = ClickGuiRenderer.easeOut(ClickGuiRenderer.elapsed(this.enchantOpenedAt, 200.0f));
        float x = Math.round((sw - w) * 0.5f);
        float y = Math.round(Math.max(margin, (sh - CaesarWidgets.s(86.0f) - h) * 0.5f + CaesarWidgets.s(8.0f)) + CaesarWidgets.s(14.0f) * (1.0f - open));
        float rounding = ClickGuiRenderer.cardRounding();
        ImGui.setNextWindowPos(0.0f, 0.0f, 1);
        ImGui.setNextWindowSize(sw, sh, 1);
        if (this.enchantJustOpened) {
            ImGui.setNextWindowFocus();
        }
        ImGui.pushStyleVar(0, Math.max(0.01f, open));
        ImGui.pushStyleVar(2, 0.0f, 0.0f);
        ImGui.pushStyleVar(14, 0.0f, 0.0f);
        ImGui.pushStyleVar(4, 0.0f);
        boolean closeClicked = false;
        EnchantRow toggled = null;
        boolean visible = ImGui.begin("##enchant_picker", 8639);
        if (this.enchantJustOpened) {
            imgui.internal.ImGui.bringWindowToDisplayFront(imgui.internal.ImGui.getCurrentWindow());
        }
        if (visible) {
            ImDrawList dl = ImGui.getWindowDrawList();
            dl.addRectFilled(0.0f, 0.0f, sw, sh, CaesarWidgets.c(0x73000000));
            ItemPickerEditor.shadow(dl, x, y, w, h, rounding);
            dl.addRectFilled(x, y, x + w, y + h, CaesarWidgets.c(GuiPalette.abgr(ThemeStore.get().cards.color.argbWithAlpha(255))), rounding);
            dl.addRect(x, y, x + w, y + h, CaesarWidgets.c(0x12FFFFFF), rounding, 0, 1.0f);
            ImFont font = ImGuiManager.getInstance().moduleFont();
            ImFont small = ImGuiManager.getInstance().smallFont();
            float pad = CaesarWidgets.s(24.0f);
            float top = y + CaesarWidgets.s(22.0f);
            float btn = CaesarWidgets.s(28.0f);
            ClickGuiRenderer.drawCardTitle(ENCHANT_TITLE, x + pad, top + btn * 0.5f);
            ImGui.setCursorPos(x + w - pad - btn, top);
            if (CaesarWidgets.iconButton("##close", btn)) {
                closeClicked = true;
            }
            CaesarWidgets.cross(dl, x + w - pad - btn * 0.5f, top + btn * 0.5f, CaesarWidgets.s(4.5f), -461582);
            float subY = top + btn + CaesarWidgets.s(2.0f);
            float smallH = CaesarWidgets.lineHeight(small);
            float lineH = CaesarWidgets.lineHeight(font);
            float subX = x + pad;
            if (this.enchantItem != null) {
                float icon = ItemIcons.pixels(CaesarWidgets.s(20.0f));
                ItemIcons.draw(dl, this.enchantItem, subX, subY + smallH * 0.5f - icon * 0.5f, icon, 1.0f);
                subX += icon + CaesarWidgets.s(8.0f);
            }
            CaesarWidgets.text(dl, small, subX, subY, -4542808, this.enchantSubtitle);
            float helpY = subY + smallH + CaesarWidgets.s(8.0f);
            CaesarWidgets.text(dl, small, x + pad, helpY, -4542808, CaesarWidgets.ellipsize(small, ENCHANT_HELP, w - pad * 2.0f));
            float footerH = CaesarWidgets.s(32.0f);
            float listTop = helpY + smallH + CaesarWidgets.s(14.0f);
            float listBottom = y + h - CaesarWidgets.s(20.0f) - footerH - CaesarWidgets.s(12.0f);
            float listH = Math.max(1.0f, listBottom - listTop);
            float colW = w - pad * 2.0f;
            dl.addLine(x + pad, listTop - CaesarWidgets.s(6.0f), x + pad + colW, listTop - CaesarWidgets.s(6.0f), CaesarWidgets.c(0xFFFFFFF), 1.0f);
            if (!this.enchantsLoaded || this.enchantRows.isEmpty()) {
                CaesarWidgets.text(dl, font, x + pad + CaesarWidgets.s(8.0f), listTop + CaesarWidgets.s(10.0f), -4542808, this.enchantsLoaded ? NO_ENCHANTS : NO_WORLD);
            } else {
                ImGui.setCursorPos(x + pad, listTop);
                if (ImGui.beginChild("##enchant_rows", colW, listH, false, 24)) {
                    float step = CaesarWidgets.s(42.0f);
                    float rowW = colW - CaesarWidgets.s(6.0f);
                    float rowH = step - CaesarWidgets.s(2.0f);
                    ImGui.setCursorPos(0.0f, 0.0f);
                    ImGui.dummy(1.0f, (float)this.enchantRows.size() * step + CaesarWidgets.s(6.0f));
                    ImDrawList rows = ImGui.getWindowDrawList();
                    int accent = GuiPalette.accent();
                    float scrollY = ImGui.getScrollY();
                    int first = Math.max(0, (int)(scrollY / step));
                    int last = Math.min(this.enchantRows.size(), (int)Math.ceil((scrollY + ImGui.getWindowHeight()) / step));
                    for (int i = first; i < last; ++i) {
                        EnchantRow row = this.enchantRows.get(i);
                        ImGui.setCursorPos(0.0f, (float)i * step);
                        float x0 = ImGui.getCursorScreenPosX();
                        float y0 = ImGui.getCursorScreenPosY();
                        float cy = y0 + rowH * 0.5f;
                        float stepperW = row.max > 1 ? CaesarWidgets.s(112.0f) : 0.0f;
                        ImGui.pushID(i);
                        if (ImGui.invisibleButton("##toggle", Math.max(1.0f, rowW - stepperW), rowH)) {
                            toggled = row;
                        }
                        boolean hovered = ImGui.isItemHovered();
                        if (row.on) {
                            rows.addRectFilled(x0, y0, x0 + rowW, y0 + rowH, CaesarWidgets.c(CaesarWidgets.withAlpha(accent, 0.14f)), CaesarWidgets.s(8.0f));
                        } else if (hovered) {
                            rows.addRectFilled(x0, y0, x0 + rowW, y0 + rowH, CaesarWidgets.c(0x12FFFFFF), CaesarWidgets.s(8.0f));
                        }
                        float box = CaesarWidgets.s(18.0f);
                        float bx = x0 + CaesarWidgets.s(10.0f);
                        rows.addRectFilled(bx, cy - box * 0.5f, bx + box, cy + box * 0.5f, CaesarWidgets.c(-13226454), CaesarWidgets.s(4.0f));
                        rows.addRect(bx + 0.5f, cy - box * 0.5f + 0.5f, bx + box - 0.5f, cy + box * 0.5f - 0.5f, CaesarWidgets.c(row.on ? accent : (hovered ? 0x40FFFFFF : 0x1AFFFFFF)), CaesarWidgets.s(4.0f), 0, 1.0f);
                        if (row.on) {
                            CaesarWidgets.check(rows, bx + box * 0.5f, cy, box * 0.28f, accent);
                        }
                        float tx = bx + box + CaesarWidgets.s(12.0f);
                        String label = row.max > 1 ? row.name + "  (max " + ItemEnchants.roman(row.max) + ")" : row.name;
                        CaesarWidgets.text(rows, font, tx, cy - lineH * 0.5f, row.on || hovered ? -461582 : -2042416, CaesarWidgets.ellipsize(font, label, x0 + rowW - stepperW - CaesarWidgets.s(10.0f) - tx));
                        if (row.max > 1) {
                            float chipW = CaesarWidgets.s(28.0f);
                            float chipH = CaesarWidgets.s(26.0f);
                            float right = x0 + rowW - CaesarWidgets.s(8.0f);
                            ImGui.setCursorScreenPos(right - chipW, cy - chipH * 0.5f);
                            if (CaesarWidgets.chipButton("##up", "+", chipW, chipH, false) && row.level < row.max) {
                                ++row.level;
                                if (!row.on) {
                                    toggled = row;
                                } else {
                                    this.writeEnchants();
                                }
                            }
                            String levelText = ItemEnchants.roman(row.level);
                            float levelW = CaesarWidgets.s(40.0f);
                            float lx = right - chipW - levelW;
                            CaesarWidgets.text(rows, font, lx + (levelW - CaesarWidgets.textWidth(font, levelText)) * 0.5f, cy - lineH * 0.5f, row.on ? -461582 : -4542808, levelText);
                            ImGui.setCursorScreenPos(lx - chipW, cy - chipH * 0.5f);
                            if (CaesarWidgets.chipButton("##down", "-", chipW, chipH, false) && row.level > 1) {
                                --row.level;
                                if (!row.on) {
                                    toggled = row;
                                } else {
                                    this.writeEnchants();
                                }
                            }
                        }
                        ImGui.popID();
                    }
                    ClickGuiRenderer.smoothScroll(this.enchantScroll, ItemPickerEditor.frameDelta());
                }
                ImGui.endChild();
            }
            float footerY = y + h - CaesarWidgets.s(20.0f) - footerH;
            float doneW = CaesarWidgets.textWidth(font, DONE_LABEL) + CaesarWidgets.s(36.0f);
            ImGui.setCursorPos(x + w - pad - doneW, footerY);
            if (CaesarWidgets.chipButton("##done", DONE_LABEL, doneW, footerH, true)) {
                closeClicked = true;
            }
            float clearW = CaesarWidgets.textWidth(font, CLEAR_LABEL) + CaesarWidgets.s(36.0f);
            ImGui.setCursorPos(x + pad, footerY);
            boolean any = false;
            for (EnchantRow row : this.enchantRows) {
                any |= row.on;
            }
            ImGui.beginDisabled(!any);
            if (CaesarWidgets.chipButton("##clear_enchants", CLEAR_LABEL, clearW, footerH, false)) {
                for (EnchantRow row : this.enchantRows) {
                    row.on = false;
                }
                this.writeEnchants();
            }
            ImGui.endDisabled();
            if (!this.enchantJustOpened && ImGui.isMouseClicked(0) && ImGui.isWindowHovered() && !ImGui.isMouseHoveringRect(x, y, x + w, y + h)) {
                closeClicked = true;
            }
        }
        ImGui.end();
        ImGui.popStyleVar(4);
        this.enchantJustOpened = false;
        if (toggled != null) {
            this.toggle(toggled);
        }
        if (closeClicked) {
            this.closeEnchants();
        }
    }

    private String summary(StringSetting setting) {
        Summary cached = this.summaries.get(setting);
        if (cached != null && cached.revision() == setting.revision() && cached.names() == namesGeneration) {
            return cached.text();
        }
        Map<String, Integer> parsed = ItemEnchants.parse(setting.get());
        ArrayList<Object> parts = new ArrayList<Object>();
        List<class_6880<class_1887>> all = ItemEnchants.all();
        for (Map.Entry<String, Integer> entry : parsed.entrySet()) {
            String name = null;
            int max = 0;
            for (class_6880<class_1887> holder : all) {
                if (!ItemEnchants.key(ItemEnchants.path(holder)).equals(entry.getKey())) continue;
                name = holder.comp_349().comp_2686().getString();
                max = holder.comp_349().method_8183();
                break;
            }
            if (name == null) {
                name = entry.getKey();
            }
            parts.add(max == 1 ? name : name + " " + ItemEnchants.roman(entry.getValue()));
        }
        String text = String.join((CharSequence)", ", parts);
        this.summaries.put(setting, new Summary(setting.revision(), namesGeneration, text));
        return text;
    }

    private static boolean headerChip(String id, String label, float right, float cy, ImFont font) {
        float chipW = CaesarWidgets.textWidth(font, label) + CaesarWidgets.s(28.0f);
        float chipH = CaesarWidgets.s(28.0f);
        ImGui.setCursorScreenPos(right - chipW, cy - chipH * 0.5f);
        return CaesarWidgets.chipButton(id, label, chipW, chipH, false);
    }

    private static boolean chip(String id, String label, boolean disabled, float right, float cy, ImFont small, String tooltip) {
        boolean pushed = ClickGuiRenderer.pushFont(small);
        float chipW = CaesarWidgets.textWidth(small, label) + CaesarWidgets.s(20.0f);
        float chipH = CaesarWidgets.lineHeight(small) + CaesarWidgets.s(12.0f);
        ImGui.setCursorPos(right - chipW, cy - chipH * 0.5f);
        ImGui.beginDisabled(disabled);
        boolean clicked = CaesarWidgets.chipButton(id, label, chipW, chipH, false);
        ImGui.endDisabled();
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip(tooltip);
        }
        if (pushed) {
            ImGui.popFont();
        }
        return clicked;
    }

    private static void columnHeader(ImDrawList dl, ImFont font, ImFont small, float x, float y, float h, float w, String title, String count) {
        float cy = y + h * 0.5f;
        CaesarWidgets.text(dl, font, x + CaesarWidgets.s(4.0f), cy - CaesarWidgets.lineHeight(font) * 0.5f, -461582, title);
        ItemPickerEditor.countPill(dl, small, x + CaesarWidgets.s(4.0f) + CaesarWidgets.textWidth(font, title) + CaesarWidgets.s(8.0f), cy, count);
        dl.addLine(x, y + h + CaesarWidgets.s(4.0f), x + w, y + h + CaesarWidgets.s(4.0f), CaesarWidgets.c(0xFFFFFFF), 1.0f);
    }

    private static void countPill(ImDrawList dl, ImFont small, float x, float cy, String count) {
        float w = CaesarWidgets.textWidth(small, count) + CaesarWidgets.s(14.0f);
        float h = CaesarWidgets.lineHeight(small) + CaesarWidgets.s(6.0f);
        float y = cy - h * 0.5f;
        dl.addRectFilled(x, y, x + w, y + h, CaesarWidgets.c(-13226454), h * 0.5f);
        CaesarWidgets.text(dl, small, x + CaesarWidgets.s(7.0f), y + CaesarWidgets.s(3.0f), -4542808, count);
    }

    private static void shadow(ImDrawList dl, float x, float y, float w, float h, float rounding) {
        for (int i = 1; i <= 6; ++i) {
            float e = CaesarWidgets.s(2.5f) * (float)i;
            dl.addRectFilled(x - e, y - e + CaesarWidgets.s(4.0f), x + w + e, y + h + e + CaesarWidgets.s(4.0f), CaesarWidgets.c(0x14000000), rounding + e);
        }
    }

    private static void beginFrame() {
        ItemPickerEditor.refreshNames();
    }

    private static ItemInfo info(class_1792 item) {
        ItemPickerEditor.refreshNames();
        ItemInfo info = BY_ITEM.get(item);
        if (info == null) {
            info = new ItemInfo(item);
            info.name = item.method_7854().method_7964().getString();
            info.nameLower = info.name.toLowerCase(Locale.ROOT);
            BY_ITEM.put(item, info);
        }
        return info;
    }

    private static void refreshNames() {
        String selected = class_310.method_1551().method_1526().method_4669();
        if (selected.equals(language) && !ITEMS.isEmpty()) {
            return;
        }
        language = selected;
        if (ITEMS.isEmpty()) {
            for (class_1792 item : class_7923.field_41178) {
                if (item == class_1802.field_8162) continue;
                ItemInfo info2 = new ItemInfo(item);
                ITEMS.add(info2);
                BY_ITEM.put(item, info2);
            }
        }
        for (ItemInfo info3 : ITEMS) {
            info3.name = info3.item.method_7854().method_7964().getString();
            info3.nameLower = info3.name.toLowerCase(Locale.ROOT);
        }
        ITEMS.sort(Comparator.comparing(info -> info.nameLower).thenComparing(info -> info.id));
        ++namesGeneration;
    }

    private static int matchDistance(ItemInfo info, String filter, String[] words) {
        int found = Math.max(ItemPickerEditor.wordsFound(info.nameLower, words), ItemPickerEditor.wordsFound(info.idLower, words));
        int nameDistance = ItemPickerEditor.levenshtein(filter, info.nameLower);
        int idDistance = ItemPickerEditor.levenshtein(filter, info.idLower);
        float relevancy = Math.max(1.0f - (float)nameDistance / (float)Math.max(1, info.nameLower.length()), 1.0f - (float)idDistance / (float)Math.max(1, info.idLower.length()));
        return found > 0 || relevancy >= 0.5f ? Math.min(nameDistance, idDistance) : -1;
    }

    private static int wordsFound(String text, String[] words) {
        int found = 0;
        for (String word : words) {
            if (!text.contains(word)) {
                return 0;
            }
            if (word.isEmpty()) continue;
            int at = text.indexOf(word);
            while (at >= 0) {
                ++found;
                at = text.indexOf(word, at + word.length());
            }
        }
        return found;
    }

    private static int levenshtein(String from, String to) {
        int n = from.length();
        int m = to.length();
        if (n == 0) {
            return m * 1;
        }
        if (m == 0) {
            return n * 8;
        }
        if (levPrev.length <= m) {
            levPrev = new int[m + 1];
            levCur = new int[m + 1];
        }
        int[] prev = levPrev;
        int[] cur = levCur;
        for (int j = 0; j <= m; ++j) {
            prev[j] = j * 1;
        }
        for (int i = 1; i <= n; ++i) {
            cur[0] = i * 8;
            char typed = from.charAt(i - 1);
            for (int j = 1; j <= m; ++j) {
                int substitute = prev[j - 1] + (typed == to.charAt(j - 1) ? 0 : 8);
                cur[j] = Math.min(Math.min(prev[j] + 8, cur[j - 1] + 1), substitute);
            }
            int[] swap = prev;
            prev = cur;
            cur = swap;
        }
        return prev[m];
    }

    private static float frameDelta() {
        return ClickGuiRenderer.animationDelta(Math.max(ImGui.getIO().getDeltaTime(), 0.001f));
    }

    static {
        levPrev = new int[64];
        levCur = new int[64];
    }

    @Environment(value=EnvType.CLIENT)
    private static final class ItemInfo {
        final class_1792 item;
        final int rawId;
        final String id;
        final String stored;
        final String idLower;
        String name;
        String nameLower;

        ItemInfo(class_1792 item) {
            this.item = item;
            this.rawId = class_7923.field_41178.method_10206(item);
            class_2960 key = class_7923.field_41178.method_10221(item);
            this.id = key.toString();
            this.stored = ItemEnchants.stored(item);
            this.idLower = this.id.toLowerCase(Locale.ROOT);
        }
    }

    @Environment(value=EnvType.CLIENT)
    private static final class EnchantRow {
        final class_6880<class_1887> holder;
        final String path;
        final String key;
        final String name;
        final int max;
        int level;
        boolean on;

        EnchantRow(class_6880<class_1887> holder) {
            this.holder = holder;
            this.path = ItemEnchants.path(holder);
            this.key = ItemEnchants.key(this.path);
            this.name = holder.comp_349().comp_2686().getString();
            this.level = this.max = Math.max(1, holder.comp_349().method_8183());
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record Summary(long revision, int names, String text) {
    }
}
