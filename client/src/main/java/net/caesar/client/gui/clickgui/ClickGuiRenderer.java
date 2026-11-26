/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.clickgui;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.glfw.CaesarKeys;
import imgui.type.ImBoolean;
import imgui.type.ImString;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.io.IOException;
import java.lang.invoke.LambdaMetafactory;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.anubis.client.gui.AndroidSystemPicker;
import net.caesar.client.config.BundledDefaults;
import net.caesar.client.config.ConfigProfiles;
import net.caesar.client.config.FriendStore;
import net.caesar.client.config.HudTheme;
import net.caesar.client.config.ModuleCodes;
import net.caesar.client.config.ModuleConfigStore;
import net.caesar.client.config.ProfileException;
import net.caesar.client.config.Surface;
import net.caesar.client.config.ThemeStore;
import net.caesar.client.gui.clickgui.BlockListEditor;
import net.caesar.client.gui.clickgui.CaesarTheme;
import net.caesar.client.gui.clickgui.CaesarWidgets;
import net.caesar.client.gui.clickgui.GuiPalette;
import net.caesar.client.gui.clickgui.ItemPickerEditor;
import net.caesar.client.gui.clickgui.Motion;
import net.caesar.client.gui.clickgui.PanelStateStore;
import net.caesar.client.gui.clickgui.ProfileList;
import net.caesar.client.gui.clickgui.SurfaceBackground;
import net.caesar.client.gui.clickgui.ThemeImages;
import net.caesar.client.gui.hud.HudChrome;
import net.caesar.client.gui.hud.HudEditorScreen;
import net.caesar.client.gui.hud.HudLayoutStore;
import net.caesar.client.gui.hud.HudRenderer;
import net.caesar.client.gui.screen.FileDialogs;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.client.HotkeysModule;
import net.caesar.client.module.impl.client.HudModule;
import net.caesar.client.module.impl.client.PerformanceModule;
import net.caesar.client.module.impl.client.RadarModule;
import net.caesar.client.module.impl.client.RegionMapModule;
import net.caesar.client.module.impl.render.character.CharacterModule;
import net.caesar.client.module.setting.ActionSetting;
import net.caesar.client.module.setting.BlockColorListSetting;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.ColorSetting;
import net.caesar.client.module.setting.ItemColorListSetting;
import net.caesar.client.module.setting.KeySetting;
import net.caesar.client.module.setting.ModeSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.module.setting.Setting;
import net.caesar.client.module.setting.StringListSetting;
import net.caesar.client.module.setting.StringSetting;
import net.caesar.client.util.perf.MobilePerformance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_156;
import net.minecraft.class_310;
import org.lwjgl.glfw.GLFW;

@Environment(value=EnvType.CLIENT)
public final class ClickGuiRenderer {
    private static final float PANEL_W = 212.0f;
    private static final float PANEL_GAP = 14.0f;
    private static final float PANEL_TOP = 28.0f;
    private static final float HEADER_H = 42.0f;
    private static final float ROW_H = 30.0f;
    private static final float ROW_GAP = 2.0f;
    private static final float ROW_INSET = 6.0f;
    private static final int HEADER_BAND = 0xEFFFFFF;
    private static final int ROW_RULE = 0x24FFFFFF;
    private static final float CARD_W = 460.0f;
    private static final float CARD_MAX_H = 760.0f;
    private static final float CARD_PAD = 24.0f;
    private static final float SETTING_ROW_H = 46.0f;
    private static final float TAB_BAR_H = 44.0f;
    private static final float TAB_BAR_BOTTOM = 26.0f;
    private static final float INSPECTOR_W = 360.0f;
    private static final float SMALL_TOG_W = 16.0f;
    private static final float SMALL_TOG_H = 16.0f;
    public static final int ERROR_TEXT = -10856974;
    private static final int[] AVATAR_COLORS = new int[]{-624588, -10893516, -16080897, -2207057, -10536961, -3690448, -2730408, -16724737};
    private static final int PANEL_FLAGS = 123;
    private static final int CARD_FLAGS = 8511;
    public static final int CHILD_FLAGS = 24;
    private static final String PANEL_ID_PREFIX = "##panel_";
    private static final String SEARCH_PANEL_ID = "##panel_search";
    private static final int STYLE_VAR_COUNT = 11;
    private static final int DYNAMIC_COLOR_COUNT = 10;
    private static final int[] THEME_COLORS = new int[]{0, -461582, 1, -4542808, 3, 0, 4, -14015199, 5, 0x14FFFFFF, 6, 0, 7, -13226454, 8, -12240588, 9, -12240588, 21, -13226454, 22, -12240588, 24, -13226454, 25, -12240588, 27, 0xFFFFFFF, 14, 0, 15, 0x30FFFFFF, 16, 0x50FFFFFF, 17, 0x70FFFFFF, 30, 0, 31, 0, 32, 0, 53, 0};
    private Tab tab = Tab.MODULES;
    private final long guiOpenedAt;
    private long viewChangedAt = this.guiOpenedAt = System.nanoTime();
    private static final int GOLD = -8860688;
    private static final int GOLD_RULE = -1938240528;
    private static final int GOLD_EDGE = 1282984944;
    private static final int GOLD_HAIR = 343460848;
    private static boolean dockPinned;
    private float dockExpand;
    private float dockIndicatorY = -1.0f;
    private ThemeStore.PanelStyle curPanel;
    private String curPanelKey;
    private String panelEditKey;
    private String hoveredPanelKey;
    private final List<String> panelRectKeys = new ArrayList<String>();
    private ClientModule settingsModule;
    private boolean cardJustOpened;
    private boolean dividerPending;
    private boolean panelGuard;
    private boolean tabBarGuard;
    private boolean cardGuard;
    private boolean cardTextLift;
    private final HashMap<String, float[]> scroll = new HashMap();
    private static float scrollDragFrom;
    private static final ImBoolean SCROLLBAR_HOVERED;
    private static final ImBoolean SCROLLBAR_HELD;
    private ClientModule listeningModule = null;
    private boolean listeningFirstFrame = false;
    private KeySetting listeningKeySetting = null;
    private boolean listeningKeyFirstFrame = false;
    private final ImBoolean colorPickerOpen = new ImBoolean(false);
    private ClientModule activeColorModule = null;
    private ColorSetting activeColorSetting = null;
    private final ImString globalSearch = new ImString(128);
    private boolean focusSearch;
    private float searchBodyH;
    private final Map<String, float[]> panelSpots = new HashMap<String, float[]>();
    private CategoryPanel[] panelCache = new CategoryPanel[0];
    private int panelCacheRevision = -1;
    private final Map<String, float[]> panelFold = new HashMap<String, float[]>();
    private final Map<String, Motion.Rows> rowMotion = new HashMap<String, Motion.Rows>();
    private final Int2ObjectOpenHashMap<String> keyLabels = new Int2ObjectOpenHashMap();
    private int cachedRegistryRevision = -1;
    private String cachedGlobalSearch = "";
    private List<ClientModule> cachedGlobalResults = List.of();
    private final ImString friendInput = new ImString(32);
    private boolean focusFriendInput;
    private String friendMessage;
    private long friendMessageAt;
    private final ImString profileInput = new ImString(64);
    private boolean focusProfileInput;
    private String configMessage;
    private boolean configMessageError;
    private long configMessageAt;
    private String moduleCodeFor;
    private String moduleCodeMessage;
    private boolean moduleCodeError;
    private long moduleCodeAt;
    private final ProfileList profileList = new ProfileList(this::setConfigMessage);
    private String pendingConfirm;
    private long pendingConfirmAt;
    private String themeMessage;
    private boolean themeMessageError;
    private long themeMessageAt;
    private Surface themeSurface;
    private boolean inspectMode;
    private final List<float[]> panelRects = new ArrayList<float[]>();
    private float[] cardRect;
    private float[] tabBarRect;
    private float[] inspectorRect;
    private Surface hoveredSurface;
    private boolean rowDividers;
    private float rowAboveEmphasis;
    private boolean focusInspector;
    private long previewChangedAt;
    private String hudElementId;
    private boolean focusHudInspector;
    private String hudMessage;
    private boolean hudMessageError;
    private long hudMessageAt;
    private final BlockListEditor blockLists = new BlockListEditor();
    private final ItemPickerEditor itemPickers = new ItemPickerEditor();
    private ItemColorListSetting activeItemColorPalette = null;
    private boolean itemColorWindowOpen = false;
    private final ImString itemSearchBuf = new ImString(256);
    private ItemColorListSetting.ItemEntry activeItemColorEntry = null;
    private boolean editingItemDefaultColor = false;
    private final HashMap<ItemColorListSetting.ItemEntry, Float> itemEntryTogAnim = new HashMap();
    private final ImBoolean itemColorPickerOpen = new ImBoolean(false);

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render() {
        float f = ClickGuiRenderer.animationDelta(Math.max(ImGui.getIO().getDeltaTime(), 0.001f));
        ThemeStore themeStore = ThemeStore.get();
        this.panelGuard = HudChrome.needsTextGuard(themeStore.panels);
        this.tabBarGuard = HudChrome.needsTextGuard(themeStore.tabBar);
        this.cardGuard = HudChrome.needsTextGuard(themeStore.cards);
        this.cardTextLift = themeStore.cards.isImage() && !themeStore.cards.isBanner();
        CaesarWidgets.setLocalScale(1.0f);
        ClickGuiRenderer.applyTheme();
        boolean bl = ClickGuiRenderer.pushFont(ImGuiManager.getInstance().moduleFont());
        try {
            float f2 = ImGui.getIO().getDisplaySizeX();
            float f3 = ImGui.getIO().getDisplaySizeY();
            float f4 = ClickGuiRenderer.easeOut(ClickGuiRenderer.elapsed(this.guiOpenedAt, 240.0f));
            float f5 = ClickGuiRenderer.easeOut(ClickGuiRenderer.elapsed(this.viewChangedAt, 260.0f));
            float f6 = Math.max(0.01f, f4 * f5);
            ImGui.getBackgroundDrawList().addRectFilled(0.0f, 0.0f, f2, f3, CaesarWidgets.withAlpha(-16777216, themeStore.backgroundDim.get() * f4));
            Path path = ThemeImages.get().takePendingImport();
            if (path != null) {
                this.importHeaderImage(path);
            }
            this.handleShortcuts();
            switch (this.tab.ordinal()) {
                case 0: {
                    if (this.settingsModule == null) {
                        this.renderModulePanels(f, f6);
                        break;
                    }
                    this.renderModuleCard(this.settingsModule, f, f6, f5);
                    break;
                }
                case 1: {
                    this.renderHudStudio(f, f6, f5);
                    break;
                }
                case 4: {
                    this.renderFriendsCard(f, f6, f5);
                    break;
                }
                case 2: {
                    this.renderThemeStudio(f, f6, f5);
                    break;
                }
                case 3: {
                    this.renderConfigCard(f, f6, f5);
                }
            }
            this.renderDock(f, f4);
            this.renderColorPickerWindow();
            this.blockLists.renderWindows();
            this.itemPickers.renderWindows();
            this.renderItemColorPaletteWindow();
            this.closeCardOnOutsideClick();
        }
        finally {
            CaesarWidgets.setLocalScale(1.0f);
            this.curPanel = null;
            this.curPanelKey = null;
            if (bl) {
                ImGui.popFont();
            }
            ClickGuiRenderer.removeTheme();
        }
        AndroidSystemPicker.render();
    }

    private void handleShortcuts() {
        if (this.tab == Tab.MODULES && this.settingsModule == null && ImGui.getIO().getKeyCtrl() && ImGui.isKeyPressed(551)) {
            this.focusSearch = true;
        }
    }

    private void switchTab(Tab tab) {
        if (tab == this.tab) {
            return;
        }
        this.closeSettings();
        this.tab = tab;
        this.viewChangedAt = System.nanoTime();
        this.pendingConfirm = null;
        this.profileList.disarm();
        if (tab == Tab.CONFIG) {
            ConfigProfiles.getInstance().refresh();
        }
    }

    private void renderModulePanels(float f, float f2) {
        CategoryPanel[] categoryPanelArray = this.visiblePanels();
        boolean bl = this.panelSpots.containsKey(SEARCH_PANEL_ID);
        for (CategoryPanel categoryPanel : categoryPanelArray) {
            bl &= this.panelSpots.containsKey(categoryPanel.id());
        }
        if (!bl) {
            this.placeNewPanels(categoryPanelArray);
        }
        for (CategoryPanel categoryPanel : categoryPanelArray) {
            this.renderCategoryPanel(categoryPanel, f, f2);
        }
        this.renderSearchPanel(f, f2);
    }

    private CategoryPanel[] visiblePanels() {
        int n = ModuleRegistry.revision();
        if (n != this.panelCacheRevision) {
            ArrayList<CategoryPanel> arrayList = new ArrayList<CategoryPanel>();
            for (ModuleCategory moduleCategory : ModuleCategory.values()) {
                if (this.modulesFor(moduleCategory).isEmpty()) continue;
                arrayList.add(new CategoryPanel(moduleCategory, PANEL_ID_PREFIX + moduleCategory.name(), "##rows_" + moduleCategory.name()));
            }
            this.panelCache = (CategoryPanel[])arrayList.toArray(CategoryPanel[]::new);
            this.panelCacheRevision = n;
        }
        return this.panelCache;
    }

    private void renderCategoryPanel(CategoryPanel categoryPanel, float f, float f2) {
        this.enterPanel(categoryPanel.id());
        List<ClientModule> list = this.modulesFor(categoryPanel.category());
        float f3 = Math.min(ClickGuiRenderer.rowListHeight(list.size()), ClickGuiRenderer.maxListHeight());
        float f4 = this.unfolded(categoryPanel, f);
        if (f4 < 1.0f) {
            ImGui.setNextWindowSize(this.panelWidth(), this.panelHeaderH() + f3 * f4, 1);
        }
        if (this.beginPanel(categoryPanel.id(), f2)) {
            String string = categoryPanel.category().displayName();
            this.drawPanelChrome(string, categoryPanel.category());
            this.recordPanelRect();
            this.renderFoldControl(categoryPanel.category(), f4);
            if (f4 > 0.0f) {
                this.renderRowList(categoryPanel.rowsId(), list, f3, false, f);
            }
        }
        this.endPanel();
    }

    private static String panelKey(String string) {
        if (string == null) {
            return null;
        }
        String string2 = string.startsWith(PANEL_ID_PREFIX) ? string.substring(PANEL_ID_PREFIX.length()) : string;
        return string2.toLowerCase(Locale.ROOT);
    }

    private void enterPanel(String string) {
        ThemeStore themeStore = ThemeStore.get();
        this.curPanelKey = ClickGuiRenderer.panelKey(string);
        this.curPanel = themeStore.panelStyle(this.curPanelKey);
        this.panelGuard = HudChrome.needsTextGuard(this.curPanel.surface);
        CaesarWidgets.setLocalScale(this.curPanel.scale.get());
    }

    private float panelWidth() {
        return CaesarWidgets.s(this.curPanel != null ? this.curPanel.width.get() : 212.0f);
    }

    private float panelHeaderH() {
        return CaesarWidgets.s(this.curPanel != null ? this.curPanel.titleHeight.get() : 42.0f);
    }

    private static ThemeStore.PanelStyle placementStyle() {
        return ThemeStore.get().panelFrame;
    }

    private static float placementW() {
        ThemeStore.PanelStyle panelStyle = ClickGuiRenderer.placementStyle();
        return CaesarWidgets.s(panelStyle.width.get()) * panelStyle.scale.get();
    }

    private static float placementHeader() {
        ThemeStore.PanelStyle panelStyle = ClickGuiRenderer.placementStyle();
        return CaesarWidgets.s(panelStyle.titleHeight.get()) * panelStyle.scale.get();
    }

    public static float dockReserve() {
        return CaesarWidgets.s(80.0f);
    }

    private float unfolded(CategoryPanel categoryPanel, float f) {
        float f2 = PanelStateStore.getInstance().isCollapsed(categoryPanel.category()) ? 0.0f : 1.0f;
        float[] fArray = this.panelFold.get(categoryPanel.id());
        if (fArray == null) {
            fArray = new float[]{f2};
            this.panelFold.put(categoryPanel.id(), fArray);
        }
        fArray[0] = ClickGuiRenderer.smooth(fArray[0], f2, f, 14.0f);
        if (Math.abs(fArray[0] - f2) < 0.002f) {
            fArray[0] = f2;
        }
        return fArray[0];
    }

    private void renderFoldControl(ModuleCategory moduleCategory, float f) {
        float f2 = ImGui.getWindowPosX();
        float f3 = ImGui.getWindowPosY();
        float f4 = ImGui.getWindowWidth();
        float f5 = this.panelHeaderH();
        float f6 = CaesarWidgets.s(22.0f);
        float f7 = f2 + f4 - CaesarWidgets.s(20.0f);
        float f8 = f3 + f5 * 0.5f;
        boolean bl = !this.inspectMode && ImGui.isWindowHovered() && ImGui.isMouseHoveringRect(f2, f3, f2 + f4, f3 + f5);
        ImGui.setCursorScreenPos(f7 - f6 * 0.5f, f8 - f6 * 0.5f);
        boolean bl2 = ImGui.invisibleButton("##fold", f6, f6) && !this.inspectMode;
        float f9 = CaesarWidgets.animate(ImGui.getItemID(), bl, 18.0f);
        ImGui.setCursorPos(0.0f, f5);
        if (bl2 || bl && ImGui.isMouseClicked(1)) {
            PanelStateStore panelStateStore;
            panelStateStore.setCollapsed(moduleCategory, !(panelStateStore = PanelStateStore.getInstance()).isCollapsed(moduleCategory));
        }
        CaesarWidgets.chevronRotated(ImGui.getWindowDrawList(), f7, f8, CaesarWidgets.s(4.0f), CaesarTheme.lerpColor(-4542808, -461582, f9), f * 1.5707964f);
    }

    private void renderSearchPanel(float f, float f2) {
        this.enterPanel(SEARCH_PANEL_ID);
        if (this.beginPanel(SEARCH_PANEL_ID, f2)) {
            this.drawPanelChrome("Search", null);
            this.recordPanelRect();
            float f3 = this.panelWidth();
            float f4 = CaesarWidgets.s(6.0f) + CaesarWidgets.s(2.0f);
            ImGui.setCursorPos(f4, this.panelHeaderH() - CaesarWidgets.s(4.0f));
            ImGui.pushStyleVar(11, CaesarWidgets.s(10.0f), CaesarWidgets.s(7.0f));
            ImGui.setNextItemWidth(f3 - f4 * 2.0f);
            if (this.focusSearch) {
                ImGui.setKeyboardFocusHere();
                this.focusSearch = false;
            }
            ImGui.inputTextWithHint("##globalsearch", "Search modules...", this.globalSearch);
            ImGui.popStyleVar();
            ImGui.dummy(0.0f, CaesarWidgets.s(8.0f));
            String string = ClickGuiRenderer.normalizeSearch(this.globalSearch.get());
            List<ClientModule> list = string.isEmpty() ? List.of() : this.searchModules(string);
            List<ClientModule> list2 = list;
            float f5 = string.isEmpty() ? 0.0f : (list.isEmpty() ? CaesarWidgets.s(34.0f) : Math.min(ClickGuiRenderer.rowListHeight(list.size()), ClickGuiRenderer.maxListHeight()));
            this.searchBodyH = ClickGuiRenderer.smooth(this.searchBodyH, f5, f, 14.0f);
            if (Math.abs(this.searchBodyH - f5) < 0.5f) {
                this.searchBodyH = f5;
            }
            if (this.searchBodyH >= 1.0f) {
                if (list.isEmpty()) {
                    ImGui.beginChild("##search_empty", f3, this.searchBodyH, false, 24);
                    String string2 = "No results";
                    ImFont imFont = ImGui.getFont();
                    CaesarWidgets.text(ImGui.getWindowDrawList(), imFont, ImGui.getWindowPosX() + (f3 - CaesarWidgets.textWidth(imFont, string2)) * 0.5f, ImGui.getWindowPosY() + CaesarWidgets.s(4.0f), -4542808, string2, this.panelGuard);
                    ImGui.endChild();
                } else {
                    this.renderRowList("##search_rows", list, this.searchBodyH, true, f);
                }
            }
        }
        this.endPanel();
    }

    private boolean beginPanel(String string, float f) {
        float[] fArray = this.panelSpots.get(string);
        float f2 = this.panelWidth();
        ImGui.setNextWindowPos(fArray[0], fArray[1], 4);
        ImGui.setNextWindowSizeConstraints(f2, 0.0f, f2, Float.MAX_VALUE);
        ImGui.pushStyleVar(0, f);
        ImGui.pushStyleVar(2, 0.0f, 0.0f);
        ImGui.pushStyleVar(14, 0.0f, 0.0f);
        ImGui.pushStyleVar(3, this.panelRounding());
        ImGui.pushStyleColor(2, this.curPanel != null ? GuiPalette.fill(this.curPanel.surface) : GuiPalette.panelBg());
        boolean bl = ImGui.begin(string, 123);
        if (bl) {
            float f3 = CaesarWidgets.localScale();
            if (f3 != 1.0f) {
                ImGui.setWindowFontScale(f3);
            }
            float f4 = ImGui.getIO().getDisplaySizeX() - ClickGuiRenderer.dockReserve() - ImGui.getWindowWidth();
            if (ImGui.getWindowPosX() > f4 && f4 > 0.0f) {
                ImGui.setWindowPos(f4, ImGui.getWindowPosY());
            }
        }
        fArray[0] = ImGui.getWindowPosX();
        fArray[1] = ImGui.getWindowPosY();
        return bl;
    }

    private void endPanel() {
        ImGui.end();
        ImGui.popStyleColor();
        ImGui.popStyleVar(4);
        CaesarWidgets.setLocalScale(1.0f);
        this.curPanel = null;
        this.curPanelKey = null;
        this.panelGuard = HudChrome.needsTextGuard(ThemeStore.get().panels);
    }

    private void drawPanelChrome(String string, ModuleCategory moduleCategory) {
        float f = ImGui.getWindowPosX();
        float f2 = ImGui.getWindowPosY();
        float f3 = ImGui.getWindowWidth();
        float f4 = ImGui.getWindowHeight();
        ThemeStore.PanelStyle panelStyle = this.curPanel != null ? this.curPanel : ThemeStore.get().panelFrame;
        float f5 = this.panelRounding();
        if (panelStyle.shadow.get()) {
            ClickGuiRenderer.drawShadow(f, f2, f3, f4, f5, 4);
        }
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        SurfaceBackground.draw(imDrawList, panelStyle.surface, f, f2, f3, f4, f5);
        ImFont imFont = ImGuiManager.getInstance().categoryFont();
        float f6 = this.panelHeaderH();
        ClickGuiRenderer.drawHeaderBand(imDrawList, f, f2, f3, f6, f5);
        float f7 = CaesarWidgets.s(7.0f);
        float f8 = f + CaesarWidgets.s(14.0f) + f7;
        float f9 = f2 + f6 * 0.5f;
        if (moduleCategory == null) {
            CaesarWidgets.magnifier(imDrawList, f8, f9, f7, -4542808);
        } else {
            ClickGuiRenderer.drawCategoryIcon(imDrawList, moduleCategory, f8, f9, f7, -4542808);
        }
        float f10 = f8 + f7 + CaesarWidgets.s(9.0f);
        float f11 = f2 + (f6 - CaesarWidgets.lineHeight(imFont)) * 0.5f;
        CaesarWidgets.text(imDrawList, imFont, f10, f11, -461582, string, this.panelGuard);
        float f12 = panelStyle.border.get();
        if (f12 > 0.0f) {
            float f13 = CaesarWidgets.s(f12);
            float f14 = f13 * 0.5f;
            imDrawList.addRect(f + f14, f2 + f14, f + f3 - f14, f2 + f4 - f14, CaesarWidgets.c(GuiPalette.abgr(panelStyle.borderColor.argb())), Math.max(0.0f, f5 - f14), 0, f13);
        }
        ImGui.dummy(f3, f6);
    }

    private static void drawHeaderBand(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5) {
        float f6 = Math.min(f4, f5 + CaesarWidgets.s(2.0f));
        int n = CaesarWidgets.c(CaesarWidgets.withAlpha(0xEFFFFFF, 1.0f - f6 / (2.0f * f4)));
        int n2 = CaesarWidgets.c(CaesarWidgets.withAlpha(0xEFFFFFF, 1.0f - f6 / f4));
        int n3 = CaesarWidgets.c(0xFFFFFF);
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f6, n, f5, 48);
        imDrawList.addRectFilledMultiColor(f, f2 + f6, f + f3, f2 + f4, n2, n2, n3, n3);
    }

    private static void softRule(ImDrawList imDrawList, float f, float f2, float f3, int n) {
        float f4 = (f + f2) * 0.5f;
        int n2 = CaesarWidgets.c(n);
        int n3 = CaesarWidgets.c(n & 0xFFFFFF);
        imDrawList.addRectFilledMultiColor(f, f3, f4, f3 + 1.0f, n3, n2, n2, n3);
        imDrawList.addRectFilledMultiColor(f4, f3, f2, f3 + 1.0f, n2, n3, n3, n2);
    }

    private static void drawCategoryIcon(ImDrawList imDrawList, ModuleCategory moduleCategory, float f, float f2, float f3, int n) {
        switch (moduleCategory.icon()) {
            case CROSSHAIR: {
                CaesarWidgets.crosshair(imDrawList, f, f2, f3, n);
                break;
            }
            case CHEVRON: {
                CaesarWidgets.chevron(imDrawList, f, f2, f3, n, true);
                break;
            }
            case MOVE: {
                CaesarWidgets.move(imDrawList, f, f2, f3, n);
                break;
            }
            case GRID: {
                CaesarWidgets.grid(imDrawList, f, f2, f3, n);
                break;
            }
            case RING: {
                CaesarWidgets.ring(imDrawList, f, f2, f3, n);
                break;
            }
            case EYE: {
                CaesarWidgets.eye(imDrawList, f, f2, f3, n);
                break;
            }
            case MONITOR: {
                CaesarWidgets.monitor(imDrawList, f, f2, f3, n);
                break;
            }
            case HOUSE: {
                CaesarWidgets.house(imDrawList, f, f2, f3, n);
                break;
            }
            case PAPYRUS: {
                CaesarWidgets.papyrus(imDrawList, f, f2, f3, n);
                break;
            }
            case ANKH: {
                CaesarWidgets.ankh(imDrawList, f, f2, f3, n);
            }
        }
    }

    public static void drawShadow(float f, float f2, float f3, float f4, float f5, int n) {
        ImDrawList imDrawList = ImGui.getBackgroundDrawList();
        for (int i = 1; i <= n; ++i) {
            float f6 = CaesarWidgets.s(2.5f) * (float)i;
            imDrawList.addRectFilled(f - f6, f2 - f6 + CaesarWidgets.s(4.0f), f + f3 + f6, f2 + f4 + f6 + CaesarWidgets.s(4.0f), CaesarWidgets.c(0x14000000), f5 + f6);
        }
    }

    private static float rowListHeight(int n) {
        return (float)n * CaesarWidgets.s(32.0f) - CaesarWidgets.s(2.0f) + CaesarWidgets.s(6.0f);
    }

    private static float maxListHeight() {
        return Math.max(CaesarWidgets.s(120.0f), ImGui.getIO().getDisplaySizeY() * 0.62f - CaesarWidgets.s(42.0f));
    }

    private void renderRowList(String string2, List<ClientModule> list, float f, boolean bl, float f2) {
        if (ImGui.beginChild(string2, this.panelWidth(), Math.max(1.0f, f), false, 24)) {
            if (CaesarWidgets.localScale() != 1.0f) {
                ImGui.setWindowFontScale(CaesarWidgets.localScale());
            }
            Motion.Rows rows = this.rowMotion.computeIfAbsent(string2, string -> new Motion.Rows());
            rows.bind(list);
            this.rowDividers = ThemeStore.get().moduleDividers.get();
            for (int i = 0; i < list.size(); ++i) {
                this.renderModuleRow(list.get(i), bl, rows, i, f2);
            }
            ImGui.dummy(1.0f, CaesarWidgets.s(6.0f) - CaesarWidgets.s(2.0f));
            this.applySmoothScroll(string2, f2);
        }
        ImGui.endChild();
    }

    private void renderModuleRow(ClientModule clientModule, boolean bl, Motion.Rows rows, int n, float f) {
        float f2;
        ImGui.pushID(clientModule.id());
        float f3 = CaesarWidgets.s(6.0f);
        float f4 = CaesarWidgets.s(30.0f);
        float f5 = ImGui.getCursorPosY();
        ImGui.setCursorPosX(f3);
        float f6 = ImGui.getCursorScreenPosX();
        float f7 = ImGui.getCursorScreenPosY();
        float f8 = ImGui.getWindowWidth() - f3 * 2.0f;
        if (ImGui.invisibleButton("##row", f8, f4) && !this.inspectMode) {
            if (clientModule.isAction()) {
                clientModule.onClick();
            } else {
                clientModule.toggle();
            }
        }
        boolean bl2 = ImGui.isItemHovered();
        if (!this.inspectMode && ImGui.isItemClicked(1)) {
            this.openSettings(clientModule);
        }
        if (!this.inspectMode && ImGui.isItemHovered(65536)) {
            String string = clientModule.description();
            ClickGuiRenderer.showTooltip((String)(string == null || string.isBlank() ? "Right-click for settings" : string + "\nRight-click for settings"));
        }
        float f9 = rows.hover(n, bl2, f, 18.0f);
        float f10 = rows.on(n, clientModule.isEnabled(), f, 14.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        float f11 = Math.max(f9, f10);
        if (this.rowDividers && n > 0) {
            float f12;
            float f13 = 1.0f - Math.max(f11, this.rowAboveEmphasis);
            if (f12 > 0.01f) {
                f2 = (float)Math.floor(f7 - CaesarWidgets.s(2.0f) * 0.5f);
                ClickGuiRenderer.softRule(imDrawList, f6 + CaesarWidgets.s(8.0f), f6 + f8 - CaesarWidgets.s(8.0f), f2, CaesarWidgets.withAlpha(0x24FFFFFF, f13));
            }
        }
        this.rowAboveEmphasis = f11;
        f2 = CaesarWidgets.s(6.0f);
        if (f9 > 0.01f) {
            imDrawList.addRectFilled(f6, f7, f6 + f8, f7 + f4, CaesarWidgets.c(CaesarWidgets.withAlpha(0x12FFFFFF, f9)), f2);
        }
        if (f10 > 0.01f) {
            imDrawList.addRectFilled(f6, f7, f6 + f8, f7 + f4, CaesarWidgets.c(CaesarWidgets.withAlpha(CaesarTheme.lerpColor(GuiPalette.accent(), GuiPalette.accentHover(), f9 * 0.3f), f10)), f2);
        }
        ImFont imFont = ImGui.getFont();
        ImFont imFont2 = ImGuiManager.getInstance().smallFont();
        String string = bl ? clientModule.category().displayName() : (clientModule.keybind() == -1 ? null : this.keyLabel(clientModule.keybind()));
        float f14 = string == null ? 0.0f : CaesarWidgets.textWidth(imFont2, string);
        int n2 = CaesarTheme.lerpColor(CaesarTheme.lerpColor(-2042416, -461582, f9), -1, f10);
        float f15 = f8 - CaesarWidgets.s(string != null || clientModule.isAction() ? 28.0f : 20.0f) - f14;
        String string2 = CaesarWidgets.ellipsize(imFont, clientModule.name(), f15);
        CaesarWidgets.text(imDrawList, imFont, f6 + CaesarWidgets.s(10.0f), f7 + (f4 - CaesarWidgets.lineHeight(imFont)) * 0.5f, n2, string2, this.panelGuard);
        if (string != null) {
            int n3 = CaesarTheme.lerpColor(-4542808, -419430401, f10);
            CaesarWidgets.text(imDrawList, imFont2, f6 + f8 - CaesarWidgets.s(10.0f) - f14, f7 + (f4 - CaesarWidgets.lineHeight(imFont2)) * 0.5f, n3, string, this.panelGuard);
        } else if (clientModule.isAction()) {
            CaesarWidgets.chevronRight(imDrawList, f6 + f8 - CaesarWidgets.s(14.0f), f7 + f4 * 0.5f, CaesarWidgets.s(4.0f), CaesarTheme.lerpColor(-4542808, -461582, f9));
        }
        ImGui.setCursorPos(0.0f, f5 + f4 + CaesarWidgets.s(2.0f));
        ImGui.popID();
    }

    public static void showTooltip(String string) {
        ImGui.pushStyleVar(2, CaesarWidgets.s(10.0f), CaesarWidgets.s(8.0f));
        ImGui.beginTooltip();
        ImGui.pushTextWrapPos(CaesarWidgets.s(280.0f));
        ImGui.textUnformatted(string);
        ImGui.popTextWrapPos();
        ImGui.endTooltip();
        ImGui.popStyleVar();
    }

    private void applySmoothScroll(String string2, float f) {
        ClickGuiRenderer.smoothScroll(this.scroll.computeIfAbsent(string2, string -> new float[2]), f);
    }

    public static void smoothScroll(float[] fArray, float f) {
        float f2;
        float f3 = ImGui.getScrollMaxY();
        float f4 = ImGui.getWindowPosX();
        float f5 = ImGui.getWindowPosY();
        float f6 = ImGui.getWindowWidth();
        float f7 = ImGui.getWindowHeight();
        float f8 = Math.max(CaesarWidgets.s(24.0f), f7 * f7 / (f7 + f3));
        float f9 = Math.max(1.0f, f7 - f8);
        boolean bl = false;
        boolean bl2 = false;
        if (f3 > 0.5f) {
            int n = ImGui.getID("##scrollbar");
            imgui.internal.ImGui.keepAliveID(n);
            imgui.internal.ImGui.buttonBehavior(f4 + f6 - CaesarWidgets.s(8.0f), f5, f4 + f6, f5 + f7, n, SCROLLBAR_HOVERED, SCROLLBAR_HELD);
            bl = SCROLLBAR_HELD.get();
            bl2 = bl || SCROLLBAR_HOVERED.get();
            boolean bl3 = bl2;
            if (bl && ImGui.isMouseClicked(0)) {
                float f10 = f5 + f9 * (fArray[0] / f3);
                float f11 = ImGui.getMousePosY();
                fArray[1] = f11 >= f10 && f11 <= f10 + f8 ? fArray[0] : (f11 - f5 - f8 * 0.5f) / f9 * f3;
                scrollDragFrom = fArray[1];
            } else if (bl) {
                fArray[1] = scrollDragFrom + ImGui.getMouseDragDeltaY(0, 0.0f) * f3 / f9;
            }
        }
        if (!bl && ImGui.isWindowHovered() && (f2 = ImGui.getIO().getMouseWheel()) != 0.0f) {
            fArray[1] = fArray[1] - f2 * CaesarWidgets.s(56.0f);
        }
        fArray[1] = Math.max(0.0f, Math.min(f3, fArray[1]));
        fArray[0] = bl ? fArray[1] : ClickGuiRenderer.smooth(fArray[0], fArray[1], f, 16.0f);
        float f12 = fArray[0];
        if (Math.abs(fArray[0] - fArray[1]) < 0.3f) {
            fArray[0] = fArray[1];
        }
        ImGui.setScrollY(fArray[0]);
        if (f3 > 0.5f) {
            float f13 = f5 + f9 * (fArray[0] / f3);
            ImGui.getWindowDrawList().addRectFilled(f4 + f6 - (bl2 ? CaesarWidgets.s(6.0f) : CaesarWidgets.s(4.0f)), f13, f4 + f6 - CaesarWidgets.s(1.5f), f13 + f8, CaesarWidgets.c(bl2 ? 0x66FFFFFF : 0x33FFFFFF), CaesarWidgets.s(2.0f));
        }
    }

    /*
     * WARNING - void declaration
     */
    private void placeNewPanels(CategoryPanel[] categoryPanelArray) {
        void var9_16;
        int n;
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<String> arrayList2 = new ArrayList<String>();
        ArrayList<Float> arrayList3 = new ArrayList<Float>();
        PanelStateStore panelStateStore = PanelStateStore.getInstance();
        for (CategoryPanel object : categoryPanelArray) {
            arrayList.add(object.id());
            arrayList2.add(object.category().name());
            arrayList3.add(Float.valueOf(panelStateStore.isCollapsed(object.category()) ? ClickGuiRenderer.placementHeader() : ClickGuiRenderer.placementHeader() + Math.min(ClickGuiRenderer.rowListHeight(this.modulesFor(object.category()).size()) * ClickGuiRenderer.placementStyle().scale.get(), ClickGuiRenderer.maxListHeight())));
        }
        arrayList.add(SEARCH_PANEL_ID);
        arrayList2.add("search");
        arrayList3.add(Float.valueOf(ClickGuiRenderer.placementHeader() + (float)ImGui.getFontSize() + CaesarWidgets.s(18.0f) + ClickGuiRenderer.maxListHeight()));
        Map<String, float[]> map = ClickGuiRenderer.savedPanelSpots();
        ArrayList<float[]> arrayList4 = new ArrayList<float[]>();
        for (n = 0; n < arrayList.size(); ++n) {
            void var9_14;
            float[] fArray = this.panelSpots.get(arrayList.get(n));
            if (fArray == null && map.containsKey(arrayList.get(n))) {
                float[] fArray2 = (float[])map.get(arrayList.get(n));
                this.panelSpots.put((String)arrayList.get(n), fArray2);
            }
            if (var9_14 == null) continue;
            arrayList4.add(new float[]{var9_14[0], var9_14[1], ClickGuiRenderer.placementW(), ((Float)arrayList3.get(n)).floatValue()});
        }
        n = arrayList4.isEmpty() ? 1 : 0;
        boolean bl = false;
        while (var9_16 < arrayList.size()) {
            if (!this.panelSpots.containsKey(arrayList.get((int)var9_16))) {
                float f = ((Float)arrayList3.get((int)var9_16)).floatValue();
                float[] fArray = ClickGuiRenderer.bundledSpot((String)arrayList2.get((int)var9_16));
                if (fArray == null && n != 0) {
                    fArray = ClickGuiRenderer.panelPosFor((int)var9_16, arrayList.size());
                }
                if (fArray == null || ClickGuiRenderer.coveredArea(fArray[0], fArray[1], f, arrayList4) > 0.0f) {
                    fArray = ClickGuiRenderer.freeSpot(f, arrayList4);
                }
                this.panelSpots.put((String)arrayList.get((int)var9_16), fArray);
                arrayList4.add(new float[]{fArray[0], fArray[1], ClickGuiRenderer.placementW(), f});
            }
            ++var9_16;
        }
    }

    private static float[] bundledSpot(String string) {
        float f;
        float f2 = ImGui.getIO().getDisplaySizeX();
        float[] fArray = BundledDefaults.panelSpot(string, f2, f = ImGui.getIO().getDisplaySizeY());
        if (fArray == null) {
            return null;
        }
        fArray[0] = Math.max(0.0f, Math.min(fArray[0], f2 - ClickGuiRenderer.placementW() - ClickGuiRenderer.dockReserve()));
        fArray[1] = Math.max(0.0f, Math.min(fArray[1], f - ClickGuiRenderer.placementHeader()));
        return fArray;
    }

    private static float[] panelPosFor(int n, int n2) {
        float f = ImGui.getIO().getDisplaySizeX();
        float f2 = ImGui.getIO().getDisplaySizeY();
        float f3 = ClickGuiRenderer.placementW();
        float f4 = CaesarWidgets.s(14.0f);
        int n3 = Math.max(1, (int)((f - CaesarWidgets.s(40.0f) - ClickGuiRenderer.dockReserve() + f4) / (f3 + f4)));
        int n4 = Math.min(n3, n2);
        float f5 = (float)n4 * (f3 + f4) - f4;
        float f6 = Math.max(CaesarWidgets.s(20.0f), (f - ClickGuiRenderer.dockReserve() - f5) * 0.5f);
        return new float[]{f6 + (float)(n % n3) * (f3 + f4), CaesarWidgets.s(28.0f) + (float)(n / n3) * f2 * 0.45f};
    }

    private static float[] freeSpot(float f, List<float[]> list) {
        Object object;
        Object object2;
        Object object322;
        float f2 = ImGui.getIO().getDisplaySizeX();
        float f3 = ImGui.getIO().getDisplaySizeY();
        float f4 = ClickGuiRenderer.placementW();
        float f5 = CaesarWidgets.s(14.0f);
        float f6 = CaesarWidgets.s(20.0f);
        float f7 = f2 - f6 - ClickGuiRenderer.dockReserve();
        float f8 = f3 - CaesarWidgets.s(24.0f) - f5;
        float f9 = Float.MAX_VALUE;
        for (Object object322 : list) {
            f9 = Math.min(f9, (float)object322[1]);
        }
        Object object4 = null;
        object322 = list.iterator();
        while (object322.hasNext()) {
            object2 = (float[])object322.next();
            boolean bl = object2[1] < f9 + ClickGuiRenderer.placementHeader();
            if (!bl || object4 != null && !(object2[0] + object2[2] > object4[0] + object4[2])) continue;
            object4 = object2;
        }
        if (object4 == null) {
            object322 = new float[2];
            object322[0] = f6;
            object = object322;
            object322[1] = CaesarWidgets.s(28.0f);
        } else {
            object322 = new float[2];
            object322[0] = (float)(object4[0] + object4[2] + f5);
            object = object322;
            object322[1] = (float)object4[1];
        }
        object322 = object;
        object2 = new ArrayList();
        object2.add(new float[]{f6, CaesarWidgets.s(28.0f)});
        for (float[] fArray2 : list) {
            object2.add(new float[]{fArray2[0] + fArray2[2] + f5, fArray2[1]});
            object2.add(new float[]{fArray2[0], fArray2[1] + fArray2[3] + f5});
        }
        object2.sort(Comparator.comparingDouble(fArray -> fArray[1]).thenComparingDouble(fArray -> fArray[0]));
        object2.addFirst(object322);
        for (float[] fArray2 : object2) {
            boolean bl = fArray2[0] >= 0.0f && fArray2[1] >= 0.0f && fArray2[0] + f4 <= f7 && fArray2[1] + f <= f8;
            if (!bl || ClickGuiRenderer.coveredArea(fArray2[0], fArray2[1], f, list) != 0.0f) continue;
            return fArray2;
        }
        Object object5 = null;
        float f10 = Float.MAX_VALUE;
        for (float[] fArray3 : object2) {
            float f11;
            float f12 = Math.max(0.0f, Math.min(fArray3[0], f7 - f4));
            float f13 = ClickGuiRenderer.coveredArea(f12, f11 = Math.max(0.0f, Math.min(fArray3[1], f3 - f - f6)), f, list);
            if (!(f13 < f10)) continue;
            object5 = new float[]{f12, f11};
            f10 = f13;
        }
        return object5;
    }

    private static float coveredArea(float f, float f2, float f3, List<float[]> list) {
        float f4 = ClickGuiRenderer.placementW();
        float f5 = CaesarWidgets.s(14.0f) * 0.5f;
        float f6 = 0.0f;
        for (float[] fArray : list) {
            float f7 = Math.min(f + f4, fArray[0] + fArray[2]) + f5 - Math.max(f, fArray[0]);
            float f8 = Math.min(f2 + f3, fArray[1] + fArray[3]) + f5 - Math.max(f2, fArray[1]);
            if (!(f7 > 0.0f) || !(f8 > 0.0f)) continue;
            f6 += f7 * f8;
        }
        return f6;
    }

    private static Map<String, float[]> savedPanelSpots() {
        HashMap<String, float[]> hashMap = new HashMap<String, float[]>();
        String string = ImGui.getIO().getIniFilename();
        if (string == null || !Files.isRegularFile(Path.of(string, new String[0]), new LinkOption[0])) {
            return hashMap;
        }
        String string2 = "[Window][";
        try {
            String string3 = null;
            for (String string4 : Files.readAllLines(Path.of(string, new String[0]))) {
                if (string4.startsWith("[")) {
                    boolean bl = string4.startsWith(string2 + PANEL_ID_PREFIX) && string4.endsWith("]");
                    string3 = bl ? string4.substring(string2.length(), string4.length() - 1) : null;
                    continue;
                }
                if (string3 == null || !string4.startsWith("Pos=")) continue;
                String[] stringArray = string4.substring(4).split(",");
                hashMap.put(string3, new float[]{Float.parseFloat(stringArray[0]), Float.parseFloat(stringArray[1])});
            }
        }
        catch (IOException | RuntimeException exception) {
            hashMap.clear();
        }
        return hashMap;
    }

    private List<ClientModule> modulesFor(ModuleCategory moduleCategory) {
        return ModuleRegistry.inCategory(moduleCategory);
    }

    private List<ClientModule> searchModules(String string) {
        int n = ModuleRegistry.revision();
        if (n != this.cachedRegistryRevision) {
            this.cachedRegistryRevision = n;
            this.cachedGlobalSearch = "";
            this.cachedGlobalResults = List.of();
        }
        if (string.equals(this.cachedGlobalSearch)) {
            return this.cachedGlobalResults;
        }
        ArrayList<ClientModule> arrayList = new ArrayList<ClientModule>();
        for (ClientModule clientModule : ModuleRegistry.all()) {
            if (!clientModule.name().toLowerCase(Locale.ROOT).contains(string)) continue;
            arrayList.add(clientModule);
        }
        this.cachedGlobalSearch = string;
        this.cachedGlobalResults = List.copyOf(arrayList);
        return this.cachedGlobalResults;
    }

    private static String normalizeSearch(String string) {
        return string == null ? "" : string.toLowerCase(Locale.ROOT).trim();
    }

    private void renderDock(float f, float f2) {
        Tab[] tabArray = Tab.values();
        ThemeStore themeStore = ThemeStore.get();
        ImGuiManager imGuiManager = ImGuiManager.getInstance();
        float f3 = ImGui.getIO().getDisplaySizeX();
        float f4 = ImGui.getIO().getDisplaySizeY();
        float f5 = CaesarWidgets.s(58.0f);
        float f6 = CaesarWidgets.s(204.0f);
        float f7 = CaesarWidgets.s(8.0f);
        float f8 = CaesarWidgets.s(56.0f);
        float f9 = CaesarWidgets.s(48.0f);
        float f10 = CaesarWidgets.s(4.0f);
        float f11 = CaesarWidgets.s(34.0f);
        float f12 = f7 + f8 + CaesarWidgets.s(8.0f);
        float f13 = f12 + (float)tabArray.length * (f9 + f10) - f10 + CaesarWidgets.s(10.0f);
        float f14 = f13 + f11 + f7;
        float f15 = Math.max(CaesarWidgets.s(12.0f), (f4 - f14) * 0.5f);
        float f16 = f5 + (f6 - f5) * this.dockExpand;
        float f17 = f3 - f16 - CaesarWidgets.s(12.0f);
        float f18 = ImGui.getIO().getMousePosX();
        float f19 = ImGui.getIO().getMousePosY();
        boolean bl = !AndroidSystemPicker.blocksEditor() && f18 >= f17 - CaesarWidgets.s(4.0f) && f18 <= f3 && f19 >= f15 - CaesarWidgets.s(4.0f) && f19 <= f15 + f14 + CaesarWidgets.s(4.0f);
        float f20 = dockPinned || bl ? 1.0f : 0.0f;
        this.dockExpand = ClickGuiRenderer.smooth(this.dockExpand, f20, f, 14.0f);
        if (Math.abs(this.dockExpand - f20) < 0.002f) {
            this.dockExpand = f20;
        }
        float f21 = f5 + (f6 - f5) * this.dockExpand;
        float f22 = f3 - f21 - CaesarWidgets.s(12.0f) + CaesarWidgets.s(16.0f) * (1.0f - f2);
        float f23 = CaesarWidgets.s(18.0f);
        if (bl && !ImGui.isAnyItemActive() && !imGuiManager.typing() && !ImGui.isPopupOpen("", 3072)) {
            ImGui.setNextWindowFocus();
        }
        ImGui.setNextWindowPos(f22, f15, 1);
        ImGui.setNextWindowSize(f21, f14, 1);
        ImGui.pushStyleVar(0, Math.max(0.01f, f2));
        ImGui.pushStyleVar(2, 0.0f, 0.0f);
        ImGui.pushStyleVar(3, f23);
        ImGui.pushStyleColor(2, GuiPalette.tabBarBg());
        if (ImGui.begin("##dock", 319)) {
            float f24;
            float f25;
            this.tabBarRect = new float[]{f22, f15, f21, f14};
            if (this.tab == Tab.THEME) {
                this.outlineSurface(themeStore.tabBar, f22, f15, f21, f14, f23);
            }
            ClickGuiRenderer.drawShadow(f22, f15, f21, f14, f23, 4);
            ImDrawList imDrawList = ImGui.getWindowDrawList();
            SurfaceBackground.draw(imDrawList, themeStore.tabBar, f22, f15, f21, f14, f23);
            imDrawList.addRect(f22, f15, f22 + f21, f15 + f14, CaesarWidgets.c(1282984944), f23, 0, Math.max(1.0f, CaesarWidgets.s(1.0f)));
            float f26 = f22 + f5 * 0.5f;
            float f27 = Math.max(0.0f, Math.min(1.0f, (this.dockExpand - 0.35f) / 0.65f));
            ImFont imFont = imGuiManager.menuNameFont() != null ? imGuiManager.menuNameFont() : imGuiManager.categoryFont();
            ImFont imFont2 = imGuiManager.menuTagFont() != null ? imGuiManager.menuTagFont() : imGuiManager.moduleFont();
            ImFont imFont3 = imGuiManager.smallFont();
            float f28 = f15 + f7 + f8 * 0.5f;
            CaesarWidgets.laurel(imDrawList, f26, f28, CaesarWidgets.s(15.0f), CaesarWidgets.withAlpha(-8860688, 0.85f));
            String string = "C";
            CaesarWidgets.text(imDrawList, imFont2, f26 - CaesarWidgets.textWidth(imFont2, string) * 0.5f, f28 - CaesarWidgets.lineHeight(imFont2) * 0.5f, -8860688, string, this.tabBarGuard);
            if (f27 > 0.01f) {
                f25 = f22 + f5 + CaesarWidgets.s(2.0f);
                f24 = CaesarWidgets.lineHeight(imFont) + CaesarWidgets.lineHeight(imFont3);
                CaesarWidgets.text(imDrawList, imFont, f25, f28 - f24 * 0.5f, CaesarWidgets.withAlpha(-8860688, f27), "CAESAR", this.tabBarGuard);
                CaesarWidgets.text(imDrawList, imFont3, f25, f28 - f24 * 0.5f + CaesarWidgets.lineHeight(imFont), CaesarWidgets.withAlpha(-4542808, f27), "Client menu", this.tabBarGuard);
            }
            f25 = (float)Math.floor(f15 + f7 + f8 + CaesarWidgets.s(2.0f));
            ClickGuiRenderer.softRule(imDrawList, f22 + CaesarWidgets.s(10.0f), f22 + f21 - CaesarWidgets.s(10.0f), f25, -1938240528);
            CaesarWidgets.diamond(imDrawList, f22 + f21 * 0.5f, f25 + 0.5f, CaesarWidgets.s(3.0f), -8860688);
            f24 = f12 + (float)this.tab.ordinal() * (f9 + f10);
            if (this.dockIndicatorY < 0.0f) {
                this.dockIndicatorY = f24;
            }
            this.dockIndicatorY = ClickGuiRenderer.smooth(this.dockIndicatorY, f24, f, 18.0f);
            float f29 = f22 + CaesarWidgets.s(6.0f);
            float f30 = f22 + f21 - CaesarWidgets.s(6.0f);
            float f31 = f15 + this.dockIndicatorY;
            imDrawList.addRectFilled(f29, f31, f30, f31 + f9, CaesarWidgets.c(CaesarWidgets.withAlpha(GuiPalette.accent(), 0.24f)), CaesarWidgets.s(12.0f));
            imDrawList.addRectFilled(f22 + CaesarWidgets.s(2.0f), f31 + f9 * 0.24f, f22 + CaesarWidgets.s(5.0f), f31 + f9 * 0.76f, CaesarWidgets.c(GuiPalette.accent()), CaesarWidgets.s(1.5f));
            for (int i = 0; i < tabArray.length; ++i) {
                boolean bl2;
                Tab tab = tabArray[i];
                float f32 = f15 + f12 + (float)i * (f9 + f10);
                ImGui.setCursorScreenPos(f29, f32);
                if (ImGui.invisibleButton("##dock_" + tab.name(), f30 - f29, f9)) {
                    this.switchTab(tab);
                }
                boolean bl3 = ImGui.isItemHovered();
                float f33 = CaesarWidgets.animate(ImGui.getItemID(), bl3, 18.0f);
                boolean bl4 = bl2 = tab == this.tab;
                if (f33 > 0.01f && !bl2) {
                    imDrawList.addRectFilled(f29, f32, f30, f32 + f9, CaesarWidgets.c(CaesarWidgets.withAlpha(0x10FFFFFF, f33)), CaesarWidgets.s(12.0f));
                }
                int n = bl2 ? -8860688 : CaesarTheme.lerpColor(-4542808, -461582, f33);
                int n2 = bl2 ? GuiPalette.accent() : CaesarWidgets.withAlpha(GuiPalette.accent(), 0.55f + 0.45f * f33);
                ClickGuiRenderer.drawDockIcon(imDrawList, tab, f26, f32 + f9 * 0.5f, CaesarWidgets.s(9.5f), n, n2);
                if (!(f27 > 0.01f)) continue;
                float f34 = f22 + f5 - CaesarWidgets.s(2.0f);
                float f35 = CaesarWidgets.lineHeight(imFont2) + CaesarWidgets.s(2.0f) + CaesarWidgets.lineHeight(imFont3);
                float f36 = f32 + (f9 - f35) * 0.5f;
                int n3 = bl2 ? -1 : CaesarTheme.lerpColor(-2042416, -461582, f33);
                CaesarWidgets.text(imDrawList, imFont2, f34, f36, CaesarWidgets.withAlpha(n3, f27), tab.label.toUpperCase(Locale.ROOT), this.tabBarGuard);
                CaesarWidgets.text(imDrawList, imFont3, f34, f36 + CaesarWidgets.lineHeight(imFont2) + CaesarWidgets.s(2.0f), CaesarWidgets.withAlpha(-4542808, f27), tab.caption, this.tabBarGuard);
                if (tab != Tab.FRIENDS) continue;
                String string2 = Integer.toString(FriendStore.getInstance().all().size());
                float f37 = CaesarWidgets.textWidth(imFont3, string2);
                float f38 = Math.max(CaesarWidgets.s(20.0f), f37 + CaesarWidgets.s(10.0f));
                float f39 = CaesarWidgets.lineHeight(imFont3) + CaesarWidgets.s(4.0f);
                float f40 = f30 - CaesarWidgets.s(8.0f) - f38;
                float f41 = f32 + (f9 - f39) * 0.5f;
                imDrawList.addRectFilled(f40, f41, f40 + f38, f41 + f39, CaesarWidgets.c(CaesarWidgets.withAlpha(-8860688, 0.18f * f27)), f39 * 0.5f);
                CaesarWidgets.text(imDrawList, imFont3, f40 + (f38 - f37) * 0.5f, f41 + CaesarWidgets.s(2.0f), CaesarWidgets.withAlpha(-8860688, f27), string2, this.tabBarGuard);
            }
            float f42 = f15 + f13;
            ClickGuiRenderer.softRule(imDrawList, f22 + CaesarWidgets.s(10.0f), f22 + f21 - CaesarWidgets.s(10.0f), (float)Math.floor(f42 - CaesarWidgets.s(4.0f)), 0x24FFFFFF);
            ImGui.setCursorScreenPos(f29, f42);
            if (ImGui.invisibleButton("##dock_pin", f30 - f29, f11)) {
                dockPinned = !dockPinned;
            }
            float f43 = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 18.0f);
            int n = CaesarTheme.lerpColor(-4542808, -8860688, Math.max(f43, dockPinned ? 0.6f : 0.0f));
            float f44 = f42 + f11 * 0.5f;
            if (dockPinned) {
                CaesarWidgets.chevronRight(imDrawList, f26, f44, CaesarWidgets.s(4.5f), n);
            } else {
                CaesarWidgets.chevronLeft(imDrawList, f26, f44, CaesarWidgets.s(4.5f), n);
            }
            if (f27 > 0.01f) {
                String string3 = dockPinned ? "Collapse" : "Keep open";
                CaesarWidgets.text(imDrawList, imFont3, f22 + f5 - CaesarWidgets.s(2.0f), f44 - CaesarWidgets.lineHeight(imFont3) * 0.5f, CaesarWidgets.withAlpha(n, f27), string3, this.tabBarGuard);
            }
        }
        ImGui.end();
        ImGui.popStyleColor();
        ImGui.popStyleVar(3);
    }

    private static void drawDockIcon(ImDrawList imDrawList, Tab tab, float f, float f2, float f3, int n, int n2) {
        switch (tab.ordinal()) {
            case 0: {
                CaesarWidgets.tesserae(imDrawList, f, f2, f3, n, n2);
                break;
            }
            case 1: {
                CaesarWidgets.visor(imDrawList, f, f2, f3, n, n2);
                break;
            }
            case 2: {
                CaesarWidgets.palette(imDrawList, f, f2, f3, n, n2);
                break;
            }
            case 3: {
                CaesarWidgets.scroll(imDrawList, f, f2, f3, n, n2);
                break;
            }
            case 4: {
                CaesarWidgets.busts(imDrawList, f, f2, f3, n, n2);
            }
        }
    }

    private float[] beginCard(String string, float f, float f2) {
        return this.beginCard(string, f, f2, (ImGui.getIO().getDisplaySizeX() - ClickGuiRenderer.dockReserve()) * 0.5f);
    }

    private float[] beginCard(String string, float f, float f2, float f3) {
        float f4 = ImGui.getIO().getDisplaySizeX();
        float f5 = ImGui.getIO().getDisplaySizeY();
        float f6 = CaesarWidgets.s(24.0f);
        float f7 = Math.min(f4 - CaesarWidgets.s(32.0f) - ClickGuiRenderer.dockReserve(), CaesarWidgets.s(460.0f));
        float f8 = Math.min(f5 - f6 - CaesarWidgets.s(32.0f), CaesarWidgets.s(760.0f));
        float f9 = Math.max(CaesarWidgets.s(16.0f), f3 - f7 * 0.5f);
        float f10 = Math.max(CaesarWidgets.s(16.0f), (f5 - f8) * 0.5f) + CaesarWidgets.s(24.0f) * (1.0f - f2);
        ImGui.setNextWindowPos(f9, f10, 1);
        ImGui.setNextWindowSize(f7, f8, 1);
        ImGui.pushStyleVar(0, f);
        ImGui.pushStyleVar(2, 0.0f, 0.0f);
        ImGui.pushStyleVar(14, 0.0f, 0.0f);
        ImGui.pushStyleVar(3, ClickGuiRenderer.cardRounding());
        ImGui.pushStyleColor(2, GuiPalette.cardBg());
        if (this.cardTextLift) {
            ImGui.pushStyleColor(0, -1);
            ImGui.pushStyleColor(1, -2042416);
        }
        ImGui.begin(string, 8511);
        ClickGuiRenderer.drawShadow(f9, f10, f7, f8, ClickGuiRenderer.cardRounding(), 6);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        Surface surface = ThemeStore.get().cards;
        SurfaceBackground.draw(imDrawList, surface, f9, f10, f7, f8, ClickGuiRenderer.cardRounding());
        boolean bl = SurfaceBackground.hasImageBanner(surface);
        float f11 = bl ? Math.max(CaesarWidgets.s(22.0f), SurfaceBackground.bannerHeight(surface) - CaesarWidgets.s(44.0f)) : CaesarWidgets.s(22.0f);
        ClickGuiRenderer.drawCaesarFrame(imDrawList, f9, f10, f7, f8, ClickGuiRenderer.cardRounding(), f10 + f11 + CaesarWidgets.s(32.0f) + CaesarWidgets.s(5.0f), !bl);
        return new float[]{f7, f8, f11, f9, f10};
    }

    private float panelRounding() {
        if (this.curPanel != null && this.curPanel.customCorners.get()) {
            return CaesarWidgets.s(this.curPanel.radius.get());
        }
        return CaesarWidgets.s(GuiPalette.rounding());
    }

    public static float cardRounding() {
        return CaesarWidgets.s(Math.min(20.0f, GuiPalette.rounding() * 1.25f));
    }

    private static void drawCaesarFrame(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, float f6, boolean bl) {
        if (bl) {
            ClickGuiRenderer.drawHeaderBand(imDrawList, f, f2, f3, f6 - f2, f5);
        }
        float f7 = CaesarWidgets.s(18.0f);
        ClickGuiRenderer.softRule(imDrawList, f + f7, f + f3 - f7, (float)Math.floor(f6), -1938240528);
        CaesarWidgets.diamond(imDrawList, f + f3 * 0.5f, (float)Math.floor(f6) + 0.5f, CaesarWidgets.s(3.5f), -8860688);
        imDrawList.addRect(f, f2, f + f3, f2 + f4, CaesarWidgets.c(1282984944), f5, 0, Math.max(1.0f, CaesarWidgets.s(1.0f)));
        float f8 = CaesarWidgets.s(4.0f);
        imDrawList.addRect(f + f8, f2 + f8, f + f3 - f8, f2 + f4 - f8, CaesarWidgets.c(343460848), Math.max(0.0f, f5 - f8), 0, 1.0f);
    }

    private static void drawCaesarTitle(String string, float f, float f2, boolean bl) {
        ImFont imFont = ImGuiManager.getInstance().menuFont();
        if (imFont == null) {
            imFont = ImGuiManager.getInstance().titleFont();
        }
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        float f3 = ImGui.getWindowPosX();
        float f4 = ImGui.getWindowPosY();
        float f5 = CaesarWidgets.s(18.0f);
        float f6 = f3 + f;
        float f7 = f4 + f2;
        imDrawList.addRectFilled(f6, f7 - f5 * 0.5f, f6 + CaesarWidgets.s(3.0f), f7 + f5 * 0.5f, CaesarWidgets.c(GuiPalette.accent()), CaesarWidgets.s(1.5f));
        CaesarWidgets.text(imDrawList, imFont, f6 + CaesarWidgets.s(11.0f), f7 - CaesarWidgets.lineHeight(imFont) * 0.5f, -461582, string.toUpperCase(Locale.ROOT), bl);
    }

    private void endCard() {
        ImGui.end();
        ImGui.popStyleColor(this.cardTextLift ? 3 : 1);
        ImGui.popStyleVar(4);
    }

    public static void drawCardTitle(String string, float f, float f2) {
        ClickGuiRenderer.drawPlainCardTitle(string, f, f2, false);
    }

    private static void drawCardTitle(String string, float f, float f2, boolean bl) {
        ClickGuiRenderer.drawCaesarTitle(string, f, f2, bl);
    }

    private static void drawPlainCardTitle(String string, float f, float f2, boolean bl) {
        ImFont imFont = ImGuiManager.getInstance().titleFont();
        CaesarWidgets.text(ImGui.getWindowDrawList(), imFont, ImGui.getWindowPosX() + f, ImGui.getWindowPosY() + f2 - CaesarWidgets.lineHeight(imFont) * 0.5f, -461582, string, bl);
    }

    public static float mutedParagraph(String string, float f, float f2, float f3) {
        ImGui.setCursorPos(f, f2);
        ImGui.pushTextWrapPos(f3);
        ImGui.pushStyleColor(0, ImGui.getStyleColorVec4(1));
        ImGui.textUnformatted(string);
        ImGui.popStyleColor();
        ImGui.popTextWrapPos();
        return ImGui.getCursorPosY();
    }

    public static void cardDivider(float f, float f2, float f3) {
        float f4 = ImGui.getWindowPosX();
        float f5 = ImGui.getWindowPosY();
        ImGui.getWindowDrawList().addLine(f4 + f, f5 + f3, f4 + f2 - f, f5 + f3, CaesarWidgets.c(0xFFFFFFF), 1.0f);
    }

    private void renderModuleCard(ClientModule clientModule, float f, float f2, float f3) {
        this.renderModuleCard(clientModule, f, f2, f3, false);
    }

    private void renderModuleCard(ClientModule clientModule, float f, float f2, float f3, boolean bl) {
        this.renderModuleCard(clientModule, f, f2, f3, bl, !bl);
    }

    private void renderModuleCard(ClientModule clientModule, float f, float f2, float f3, boolean bl, boolean bl2) {
        float f4;
        float f5;
        float f6;
        float[] fArray;
        float f7 = ImGui.getIO().getDisplaySizeX();
        float f8 = ImGui.getIO().getDisplaySizeY();
        if (bl) {
            fArray = this.beginCard("##preview_card", f2, f3, (f7 - CaesarWidgets.s(408.0f) - ClickGuiRenderer.dockReserve()) * 0.5f);
            this.cardRect = new float[]{fArray[3], fArray[4], fArray[0], fArray[1]};
            this.outlineSurface(ThemeStore.get().cards, fArray[3], fArray[4], fArray[0], fArray[1], ClickGuiRenderer.cardRounding());
            ImGui.pushStyleVar(1, 1.0f);
            ImGui.beginDisabled();
        } else {
            ImGui.getBackgroundDrawList().addRectFilled(0.0f, 0.0f, f7, f8, CaesarWidgets.withAlpha(0x55000000, f3));
            fArray = this.beginCard("##module_card", f2, f3);
        }
        float f9 = fArray[0];
        float f10 = fArray[1];
        float f11 = CaesarWidgets.s(24.0f);
        float f12 = fArray[2];
        float f13 = CaesarWidgets.s(32.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        float f14 = ImGui.getWindowPosX();
        float f15 = ImGui.getWindowPosY();
        float f16 = f11;
        if (!bl && bl2) {
            ImGui.setCursorPos(f11 - CaesarWidgets.s(4.0f), f12);
            if (CaesarWidgets.iconButton("##back", f13)) {
                this.closeSettings();
            }
            CaesarWidgets.chevronLeft(imDrawList, f14 + f11 - CaesarWidgets.s(4.0f) + f13 * 0.5f - CaesarWidgets.s(1.0f), f15 + f12 + f13 * 0.5f, CaesarWidgets.s(5.0f), -461582);
            f16 = f11 + f13 + CaesarWidgets.s(8.0f);
        }
        ClickGuiRenderer.drawCardTitle(clientModule.name(), f16, f12 + f13 * 0.5f, this.cardGuard);
        if (clientModule.isAction()) {
            f6 = CaesarWidgets.s(72.0f);
            var20_20 = CaesarWidgets.s(30.0f);
            ImGui.setCursorPos(f9 - f11 - f6, f12 + (f13 - var20_20) * 0.5f);
            if (CaesarWidgets.chipButton("##open", "Open", f6, var20_20, true)) {
                clientModule.onClick();
            }
        } else {
            f6 = CaesarWidgets.s(46.0f);
            var20_20 = CaesarWidgets.s(26.0f);
            ImGui.setCursorPos(f9 - f11 - f6, f12 + (f13 - var20_20) * 0.5f);
            f5 = ImGui.getCursorScreenPosX();
            f4 = ImGui.getCursorScreenPosY();
            if (ImGui.invisibleButton("##enabled", f6, var20_20)) {
                clientModule.toggle();
            }
            CaesarWidgets.drawSwitch(imDrawList, f5, f4, f6, var20_20, CaesarWidgets.animate(ImGui.getItemID(), clientModule.isEnabled(), 14.0f));
        }
        f6 = f12 + f13 + CaesarWidgets.s(12.0f);
        String string = clientModule.description();
        if (string != null && !string.isBlank()) {
            f6 = ClickGuiRenderer.mutedParagraph(string, f11, f6, f9 - f11) + CaesarWidgets.s(4.0f);
        }
        ClickGuiRenderer.cardDivider(f11, f9, f6 += CaesarWidgets.s(12.0f));
        ImGui.setCursorPos(0.0f, f6 + 1.0f);
        if (ImGui.beginChild("##body", f9, Math.max(1.0f, f10 - f6 - 1.0f - CaesarWidgets.s(10.0f)), false, 24)) {
            f5 = f9 - f11 * 2.0f;
            f4 = ImGui.getCursorPosY() + CaesarWidgets.s(16.0f);
            this.sectionLabel("Settings", f11);
            if (!bl && clientModule.hasModifiedSettings()) {
                this.renderResetAllChip(clientModule, f11, f5, f4);
            }
            boolean bl3 = false;
            for (Setting setting : clientModule.settings()) {
                if (!setting.isVisible() || clientModule.isAction() && setting == clientModule.showInHud()) continue;
                bl3 = true;
                ImGui.pushID(setting.id());
                this.renderSetting(clientModule, setting, f11, f5);
                ImGui.popID();
            }
            if (!bl3) {
                ClickGuiRenderer.mutedParagraph("This module has no settings.", f11, ImGui.getCursorPosY() + CaesarWidgets.s(8.0f), f9 - f11);
            }
            this.sectionLabel("Keybind", f11);
            ImGui.pushID("##keybind_row");
            this.renderKeybindRow(clientModule, f11, f5);
            ImGui.popID();
            if (ClickGuiRenderer.isHudModule(clientModule)) {
                this.renderHudActions(f11, f5);
            }
            if (clientModule.inConfigs()) {
                this.sectionLabel("Config", f11);
                this.renderModuleConfigActions(clientModule, f11, f5);
            }
            ImGui.dummy(1.0f, CaesarWidgets.s(18.0f));
            this.applySmoothScroll("card_" + clientModule.id(), f);
        }
        ImGui.endChild();
        if (bl) {
            ImGui.endDisabled();
            ImGui.popStyleVar();
        }
        this.endCard();
    }

    private void renderResetAllChip(ClientModule clientModule, float f, float f2, float f3) {
        float f4 = ImGui.getCursorPosY();
        String string = "reset:" + clientModule.id();
        String string2 = this.isConfirming(string) ? "Confirm reset" : "Reset all";
        ImFont imFont = ImGuiManager.getInstance().smallFont();
        boolean bl = ClickGuiRenderer.pushFont(imFont);
        float f5 = CaesarWidgets.textWidth(imFont, string2) + CaesarWidgets.s(18.0f);
        float f6 = CaesarWidgets.lineHeight(imFont) + CaesarWidgets.s(8.0f);
        ImGui.setCursorPos(f + f2 - f5, f3 + (ImGui.getTextLineHeight() - f6) * 0.5f);
        if (CaesarWidgets.chipButton("##reset_all", string2, f5, f6, this.isConfirming(string)) && this.confirmClick(string)) {
            clientModule.resetSettings();
        }
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip("Restore every setting to its default");
        }
        if (bl) {
            ImGui.popFont();
        }
        ImGui.setCursorPosY(f4);
    }

    private boolean confirmClick(String string) {
        if (this.isConfirming(string)) {
            this.pendingConfirm = null;
            return true;
        }
        this.pendingConfirm = string;
        this.pendingConfirmAt = System.nanoTime();
        return false;
    }

    private boolean isConfirming(String string) {
        return string.equals(this.pendingConfirm) && System.nanoTime() - this.pendingConfirmAt < 3000000000L;
    }

    private void sectionLabel(String string, float f) {
        ImGui.setCursorPos(f, ImGui.getCursorPosY() + CaesarWidgets.s(16.0f));
        boolean bl = ClickGuiRenderer.pushFont(ImGuiManager.getInstance().smallFont());
        ImGui.pushStyleColor(0, ImGui.getStyleColorVec4(1));
        ImGui.textUnformatted(string);
        ImGui.popStyleColor();
        if (bl) {
            ImGui.popFont();
        }
        ImGui.setCursorPosY(ImGui.getCursorPosY() + CaesarWidgets.s(4.0f));
        this.dividerPending = false;
    }

    private float rowStart(float f, float f2) {
        float f3 = ImGui.getCursorPosY();
        if (this.dividerPending) {
            float f4 = ImGui.getWindowPosX();
            float f5 = ImGui.getCursorScreenPosY();
            ImGui.getWindowDrawList().addLine(f4 + f, f5, f4 + f + f2, f5, CaesarWidgets.c(0xFFFFFFF), 1.0f);
        }
        this.dividerPending = true;
        return f3;
    }

    public static void rowLabel(String string, float f, float f2, float f3) {
        ImGui.setCursorPos(f, f2 + (f3 - ImGui.getTextLineHeight()) * 0.5f);
        ImGui.textUnformatted(string);
    }

    private void openSettings(ClientModule clientModule) {
        this.settingsModule = clientModule;
        this.viewChangedAt = System.nanoTime();
        this.cardJustOpened = true;
    }

    private void closeSettings() {
        if (this.settingsModule != null) {
            this.viewChangedAt = System.nanoTime();
        }
        this.settingsModule = null;
        this.listeningModule = null;
        this.listeningKeySetting = null;
        this.activeColorModule = null;
        this.activeColorSetting = null;
        this.colorPickerOpen.set(false);
        this.blockLists.close();
        this.itemPickers.close();
        this.itemColorWindowOpen = false;
    }

    private void closeCardOnOutsideClick() {
        if (this.cardJustOpened) {
            this.cardJustOpened = false;
            return;
        }
        if (this.settingsModule == null || this.listeningModule != null || this.listeningKeySetting != null) {
            return;
        }
        if (ImGui.isMouseClicked(0) && !ImGui.isWindowHovered(4) && !ImGui.isAnyItemActive()) {
            this.closeSettings();
        }
    }

    private void renderFriendsCard(float f, float f2, float f3) {
        float[] fArray = this.beginCard("##friends_card", f2, f3);
        float f4 = fArray[0];
        float f5 = fArray[1];
        float f6 = CaesarWidgets.s(24.0f);
        float f7 = fArray[2];
        float f8 = CaesarWidgets.s(32.0f);
        FriendStore friendStore = FriendStore.getInstance();
        List<String> list = friendStore.all();
        ClickGuiRenderer.drawCardTitle("Friends", f6, f7 + f8 * 0.5f, this.cardGuard);
        String string = list.size() == 1 ? "1 player" : list.size() + " players";
        ImFont imFont = ImGuiManager.getInstance().smallFont();
        CaesarWidgets.text(ImGui.getWindowDrawList(), imFont, ImGui.getWindowPosX() + f4 - f6 - CaesarWidgets.textWidth(imFont, string), ImGui.getWindowPosY() + f7 + (f8 - CaesarWidgets.lineHeight(imFont)) * 0.5f, -4542808, string, this.cardGuard);
        float f9 = ClickGuiRenderer.mutedParagraph("Add players by their exact username.", f6, f7 + f8 + CaesarWidgets.s(12.0f), f4 - f6) + CaesarWidgets.s(14.0f);
        float f10 = CaesarWidgets.s(84.0f);
        float f11 = ImGui.getTextLineHeight() + CaesarWidgets.s(16.0f);
        ImGui.setCursorPos(f6, f9);
        ImGui.pushStyleVar(11, CaesarWidgets.s(12.0f), CaesarWidgets.s(8.0f));
        ImGui.setNextItemWidth(f4 - f6 * 2.0f - f10 - CaesarWidgets.s(8.0f));
        if (this.focusFriendInput) {
            ImGui.setKeyboardFocusHere();
            this.focusFriendInput = false;
        }
        ImGui.inputTextWithHint("##friend_input", "Username", this.friendInput, 16);
        boolean bl = CaesarWidgets.submittedWithEnter();
        ImGui.popStyleVar();
        ImGui.setCursorPos(f4 - f6 - f10, f9);
        if (CaesarWidgets.chipButton("##friend_add", "Add", f10, f11, true)) {
            bl = true;
        }
        if (bl) {
            this.tryAddFriend(friendStore);
        }
        f9 += f11 + CaesarWidgets.s(8.0f);
        if (this.friendMessage != null && ClickGuiRenderer.elapsed(this.friendMessageAt, 2500.0f) < 1.0f) {
            ImGui.setCursorPos(f6, f9);
            boolean bl2 = ClickGuiRenderer.pushFont(imFont);
            ImGui.pushStyleColor(0, -10856974);
            ImGui.textUnformatted(this.friendMessage);
            ImGui.popStyleColor();
            if (bl2) {
                ImGui.popFont();
            }
        }
        ClickGuiRenderer.cardDivider(f6, f4, f9 += CaesarWidgets.lineHeight(imFont) + CaesarWidgets.s(10.0f));
        ImGui.setCursorPos(0.0f, f9 + 1.0f);
        if (ImGui.beginChild("##friend_list", f4, Math.max(1.0f, f5 - f9 - 1.0f - CaesarWidgets.s(10.0f)), false, 24)) {
            if (list.isEmpty()) {
                String string2 = "No friends yet";
                ImGui.setCursorPos((f4 - ImGui.calcTextSize((String)string2).x) * 0.5f, CaesarWidgets.s(40.0f));
                ImGui.textDisabled(string2);
            } else {
                ImGui.dummy(1.0f, CaesarWidgets.s(8.0f));
                for (String string3 : list) {
                    this.renderFriendRow(friendStore, string3, f6, f4 - f6 * 2.0f);
                }
            }
            ImGui.dummy(1.0f, CaesarWidgets.s(12.0f));
            this.applySmoothScroll("friends", f);
        }
        ImGui.endChild();
        this.endCard();
    }

    private void renderFriendRow(FriendStore friendStore, String string, float f, float f2) {
        ImGui.pushID("friend_" + string);
        float f3 = CaesarWidgets.s(48.0f);
        float f4 = ImGui.getCursorPosY();
        ImGui.setCursorPos(f, f4);
        float f5 = ImGui.getCursorScreenPosX();
        float f6 = ImGui.getCursorScreenPosY();
        ImGui.setNextItemAllowOverlap();
        ImGui.invisibleButton("##row", f2, f3);
        boolean bl = ImGui.isMouseHoveringRect(f5, f6, f5 + f2, f6 + f3);
        float f7 = CaesarWidgets.animate(ImGui.getItemID(), bl, 18.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        if (f7 > 0.01f) {
            imDrawList.addRectFilled(f5 - CaesarWidgets.s(8.0f), f6, f5 + f2 + CaesarWidgets.s(8.0f), f6 + f3, CaesarWidgets.c(CaesarWidgets.withAlpha(0xCFFFFFF, f7)), CaesarWidgets.s(10.0f));
        }
        float f8 = CaesarWidgets.s(15.0f);
        float f9 = f5 + f8;
        float f10 = f6 + f3 * 0.5f;
        int n = AVATAR_COLORS[Math.floorMod(string.toLowerCase(Locale.ROOT).hashCode(), AVATAR_COLORS.length)];
        imDrawList.addCircleFilled(f9, f10, f8, CaesarWidgets.c(n), MobilePerformance.uiSegments(32, f8));
        ImFont imFont = ImGuiManager.getInstance().categoryFont();
        String string2 = string.substring(0, 1).toUpperCase(Locale.ROOT);
        CaesarWidgets.text(imDrawList, imFont, f9 - CaesarWidgets.textWidth(imFont, string2) * 0.5f, f10 - CaesarWidgets.lineHeight(imFont) * 0.5f, -1, string2);
        ImFont imFont2 = ImGui.getFont();
        CaesarWidgets.text(imDrawList, imFont2, f5 + f8 * 2.0f + CaesarWidgets.s(12.0f), f6 + (f3 - CaesarWidgets.lineHeight(imFont2)) * 0.5f, -461582, string);
        float f11 = CaesarWidgets.s(28.0f);
        ImGui.setCursorPos(f + f2 - f11, f4 + (f3 - f11) * 0.5f);
        float f12 = ImGui.getCursorScreenPosX();
        float f13 = ImGui.getCursorScreenPosY();
        if (ImGui.invisibleButton("##remove", f11, f11)) {
            friendStore.remove(string);
        }
        float f14 = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 18.0f);
        float f15 = f12 + f11 * 0.5f;
        float f16 = f13 + f11 * 0.5f;
        if (f14 > 0.01f) {
            imDrawList.addCircleFilled(f15, f16, f11 * 0.5f, CaesarWidgets.c(CaesarWidgets.withAlpha(-10856974, 0.18f * f14)), MobilePerformance.uiSegments(32, f11 * 0.5f));
        }
        CaesarWidgets.cross(imDrawList, f15, f16, CaesarWidgets.s(4.5f), CaesarTheme.lerpColor(CaesarWidgets.withAlpha(-4542808, 0.25f + 0.75f * f7), -10856974, f14));
        ImGui.setCursorPos(0.0f, f4 + f3 + CaesarWidgets.s(4.0f));
        ImGui.popID();
    }

    private void tryAddFriend(FriendStore friendStore) {
        String string = this.friendInput.get().trim();
        if (!FriendStore.isValidName(string)) {
            this.friendMessage = "Use 1-16 letters, digits or _ (Bedrock names start with .)";
        } else if (friendStore.isFriend(string)) {
            this.friendMessage = string + " is already on your list";
        } else {
            friendStore.add(string);
            this.friendInput.set("");
            this.friendMessage = null;
        }
        this.friendMessageAt = System.nanoTime();
        this.focusFriendInput = true;
    }

    private void renderConfigCard(float f, float f2, float f3) {
        float[] fArray = this.beginCard("##config_card", f2, f3);
        float f4 = fArray[0];
        float f5 = fArray[1];
        float f6 = CaesarWidgets.s(24.0f);
        float f7 = fArray[2];
        float f8 = CaesarWidgets.s(32.0f);
        float f9 = f4 - f6 * 2.0f;
        ModuleConfigStore moduleConfigStore = ModuleConfigStore.getInstance();
        ConfigProfiles configProfiles = ConfigProfiles.getInstance();
        ImFont imFont = ImGuiManager.getInstance().smallFont();
        ClickGuiRenderer.drawCardTitle("Config", f6, f7 + f8 * 0.5f, this.cardGuard);
        String string = moduleConfigStore.isReadOnly() ? "Read-only" : (moduleConfigStore.hasUnsavedChanges() ? "Saving..." : "Saved");
        int n = moduleConfigStore.isReadOnly() ? -10856974 : -4542808;
        CaesarWidgets.text(ImGui.getWindowDrawList(), imFont, ImGui.getWindowPosX() + f4 - f6 - CaesarWidgets.textWidth(imFont, string), ImGui.getWindowPosY() + f7 + (f8 - CaesarWidgets.lineHeight(imFont)) * 0.5f, n, string, this.cardGuard);
        if (moduleConfigStore.isReadOnly() && ImGui.isMouseHoveringRect(ImGui.getWindowPosX() + f4 - f6 - CaesarWidgets.s(80.0f), ImGui.getWindowPosY() + f7, ImGui.getWindowPosX() + f4 - f6, ImGui.getWindowPosY() + f7 + f8)) {
            ClickGuiRenderer.showTooltip("modules.json could not be read. Fix or delete it.");
        }
        float f10 = ClickGuiRenderer.mutedParagraph("Changes save automatically. Profiles can be shared with a code.", f6, f7 + f8 + CaesarWidgets.s(12.0f), f4 - f6) + CaesarWidgets.s(14.0f);
        float f11 = CaesarWidgets.s(8.0f);
        float f12 = ImGui.getTextLineHeight() + CaesarWidgets.s(16.0f);
        float f13 = (f9 - f11 * 2.0f) / 3.0f;
        ImGui.setCursorPos(f6, f10);
        if (CaesarWidgets.chipButton("##cfg_save", "Save all", f13, f12, true)) {
            this.saveAllConfigs(moduleConfigStore);
        }
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip("Save everything now");
        }
        ImGui.setCursorPos(f6 + f13 + f11, f10);
        if (CaesarWidgets.chipButton("##cfg_folder", "Open folder", f13, f12, false)) {
            this.openProfilesFolder(configProfiles);
        }
        ImGui.setCursorPos(f6 + (f13 + f11) * 2.0f, f10);
        boolean bl = this.isConfirming("reset-all-modules");
        if (CaesarWidgets.chipButton("##cfg_reset", bl ? "Confirm" : "Reset all", f13, f12, bl) && this.confirmClick("reset-all-modules")) {
            for (ClientModule clientModule : ModuleRegistry.all()) {
                clientModule.resetSettings();
            }
            this.setConfigMessage("Every module setting is back to default", false);
        }
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip("Reset all module settings. Keybinds stay.");
        }
        ClickGuiRenderer.cardDivider(f6, f4, f10 += f12 + CaesarWidgets.s(18.0f));
        float f14 = CaesarWidgets.s(84.0f);
        ImGui.setCursorPos(f6, f10 += CaesarWidgets.s(14.0f));
        ImGui.pushStyleVar(11, CaesarWidgets.s(12.0f), CaesarWidgets.s(8.0f));
        ImGui.setNextItemWidth(f9 - f14 - f11);
        if (this.focusProfileInput) {
            ImGui.setKeyboardFocusHere();
            this.focusProfileInput = false;
        }
        ImGui.inputTextWithHint("##profile_input", "New profile name", this.profileInput);
        boolean bl2 = CaesarWidgets.submittedWithEnter();
        ImGui.popStyleVar();
        ImGui.setCursorPos(f4 - f6 - f14, f10);
        if (CaesarWidgets.chipButton("##profile_create", "Create", f14, f12, true)) {
            bl2 = true;
        }
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip("Save your current modules as a new profile");
        }
        if (bl2) {
            this.tryCreateProfile(configProfiles);
        }
        float f15 = (f9 - f11) * 0.5f;
        ImGui.setCursorPos(f6, f10 += f12 + CaesarWidgets.s(8.0f));
        if (CaesarWidgets.chipButton("##profile_import", "Import file", f15, f12, false)) {
            this.importProfileFile();
        }
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip("Import a profile .json file. You can also drop it here.");
        }
        ImGui.setCursorPos(f6 + f15 + f11, f10);
        if (CaesarWidgets.chipButton("##profile_paste", "Paste code", f15, f12, false)) {
            this.pasteProfileCode();
        }
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip("Load a share code from your clipboard. Your current settings go to Auto backup.");
        }
        f10 += f12 + CaesarWidgets.s(8.0f);
        if (this.configMessage != null && ClickGuiRenderer.elapsed(this.configMessageAt, 2500.0f) < 1.0f) {
            ImGui.setCursorPos(f6, f10);
            boolean bl3 = ClickGuiRenderer.pushFont(imFont);
            ImGui.pushStyleColor(0, this.configMessageError ? -10856974 : -4542808);
            ImGui.textUnformatted(this.configMessage);
            ImGui.popStyleColor();
            if (bl3) {
                ImGui.popFont();
            }
        }
        ClickGuiRenderer.cardDivider(f6, f4, f10 += CaesarWidgets.lineHeight(imFont) + CaesarWidgets.s(10.0f));
        List<ConfigProfiles.Profile> list = configProfiles.list();
        ImGui.setCursorPos(0.0f, f10 + 1.0f);
        if (ImGui.beginChild("##profile_list", f4, Math.max(1.0f, f5 - f10 - 1.0f - CaesarWidgets.s(10.0f)), false, 24)) {
            if (list.isEmpty()) {
                String string2 = "No profiles yet";
                ImGui.setCursorPos((f4 - ImGui.calcTextSize((String)string2).x) * 0.5f, CaesarWidgets.s(40.0f));
                ImGui.textDisabled(string2);
            } else {
                ImGui.dummy(1.0f, CaesarWidgets.s(8.0f));
                this.profileList.render(configProfiles, list, moduleConfigStore.activeProfile(), f6, f9);
            }
            ImGui.dummy(1.0f, CaesarWidgets.s(12.0f));
            float f16 = this.profileList.takeScrollTarget();
            if (!Float.isNaN(f16)) {
                this.scroll.computeIfAbsent((String)"profiles", (Function<String, float[]>)LambdaMetafactory.metafactory(null, null, null, (Ljava/lang/Object;)Ljava/lang/Object;, lambda$renderConfigCard$5(java.lang.String ), (Ljava/lang/String;)[F)())[1] = f16;
            }
            this.applySmoothScroll("profiles", f);
        }
        ImGui.endChild();
        this.endCard();
    }

    private void tryCreateProfile(ConfigProfiles configProfiles) {
        try {
            String string = configProfiles.create(this.profileInput.get());
            this.profileInput.set("");
            this.profileList.open(string);
            this.setConfigMessage("Created " + string + " from the current modules", false);
        }
        catch (ProfileException profileException) {
            this.setConfigMessage(profileException.getMessage(), true);
        }
        this.focusProfileInput = true;
    }

    private void importProfileFile() {
        if (FileDialogs.busy()) {
            this.setConfigMessage("A file window is already open", true);
            return;
        }
        FileDialogs.openProfile("Import a Caesar profile", this::importProfile);
    }

    private void importProfile(Path path) {
        try {
            String string = ConfigProfiles.getInstance().importFile(path);
            this.profileList.open(string);
            this.setConfigMessage("Imported " + string + " - press Load to use it", false);
        }
        catch (ProfileException profileException) {
            this.setConfigMessage(profileException.getMessage(), true);
        }
    }

    private void pasteProfileCode() {
        ConfigProfiles configProfiles = ConfigProfiles.getInstance();
        try {
            String string = configProfiles.importCode(class_310.method_1551().field_1774.method_1460());
            ConfigProfiles.Profile profile = configProfiles.find(string);
            configProfiles.backup(profile == null ? Set.of(ConfigProfiles.Part.MODULES) : profile.parts());
            configProfiles.load(string);
            this.profileList.open(string);
            this.setConfigMessage("Loaded " + string + " - your previous settings are in Auto backup", false);
        }
        catch (ProfileException profileException) {
            this.setConfigMessage(profileException.getMessage(), true);
        }
    }

    private void saveAllConfigs(ModuleConfigStore moduleConfigStore) {
        moduleConfigStore.save();
        ThemeStore.get().save();
        HudTheme.get().save();
        HudLayoutStore.getInstance().save();
        FriendStore.getInstance().save();
        if (moduleConfigStore.isReadOnly()) {
            this.setConfigMessage("modules.json is unreadable, so it was left untouched", true);
        } else {
            this.setConfigMessage("Everything saved", false);
        }
    }

    private void openProfilesFolder(ConfigProfiles configProfiles) {
        try {
            Path path = configProfiles.directory();
            Files.createDirectories(path, new FileAttribute[0]);
            class_156.method_668().method_60932(path);
        }
        catch (IOException | RuntimeException exception) {
            this.setConfigMessage("Could not open the profiles folder", true);
        }
    }

    private void setConfigMessage(String string, boolean bl) {
        this.configMessage = string;
        this.configMessageError = bl;
        this.configMessageAt = System.nanoTime();
    }

    private void renderThemeStudio(float f, float f2, float f3) {
        ThemeStore themeStore = ThemeStore.get();
        float f4 = ClickGuiRenderer.easeOut(ClickGuiRenderer.elapsed(this.previewChangedAt, 260.0f));
        this.panelRects.clear();
        this.panelRectKeys.clear();
        this.cardRect = null;
        this.inspectMode = true;
        if (this.themeSurface == themeStore.cards) {
            ClientModule clientModule = ClickGuiRenderer.previewModule();
            if (clientModule != null) {
                this.renderModuleCard(clientModule, f, f2 * f4, Math.min(f3, f4), true);
            }
        } else {
            this.renderModulePanels(f, f2 * f4);
        }
        this.inspectMode = false;
        this.renderInspector(themeStore, f, f2);
        this.highlightSurfaces(themeStore);
    }

    private void renderInspector(ThemeStore themeStore, float f, float f2) {
        float f3 = ImGui.getIO().getDisplaySizeX();
        float f4 = ImGui.getIO().getDisplaySizeY();
        float f5 = CaesarWidgets.s(360.0f);
        float f6 = Math.min(f4 - CaesarWidgets.s(48.0f), CaesarWidgets.s(760.0f));
        ImGui.setNextWindowPos(f3 - f5 - CaesarWidgets.s(24.0f) - ClickGuiRenderer.dockReserve(), CaesarWidgets.s(24.0f), 4);
        ImGui.setNextWindowSize(f5, f6, 1);
        if (this.focusInspector) {
            ImGui.setNextWindowFocus();
            this.focusInspector = false;
        }
        ImGui.pushStyleVar(0, f2);
        ImGui.pushStyleVar(2, 0.0f, 0.0f);
        ImGui.pushStyleVar(14, 0.0f, 0.0f);
        ImGui.pushStyleVar(3, ClickGuiRenderer.cardRounding());
        ImGui.pushStyleColor(2, GuiPalette.abgr(themeStore.cards.color.argbWithAlpha(255)));
        int n = 59;
        if (ImGui.begin("##theme_inspector", n)) {
            ClickGuiRenderer.keepClearOfDock(f5);
            float f7 = ImGui.getWindowPosX();
            float f8 = ImGui.getWindowPosY();
            this.inspectorRect = new float[]{f7, f8, f5, f6};
            ClickGuiRenderer.drawShadow(f7, f8, f5, f6, ClickGuiRenderer.cardRounding(), 6);
            float f9 = CaesarWidgets.s(20.0f);
            float f10 = CaesarWidgets.s(20.0f);
            ClickGuiRenderer.drawCaesarFrame(ImGui.getWindowDrawList(), f7, f8, f5, f6, ClickGuiRenderer.cardRounding(), f8 + f10 + CaesarWidgets.s(30.0f), true);
            ClickGuiRenderer.drawCaesarTitle("Theme", f9, f10 + CaesarWidgets.s(14.0f), false);
            float f11 = f10 + CaesarWidgets.s(40.0f);
            if (this.themeMessage != null && System.nanoTime() - this.themeMessageAt < 3000000000L) {
                ImGui.setCursorPos(f9, f11);
                ImGui.pushTextWrapPos(f5 - f9);
                ImGui.pushStyleColor(0, this.themeMessageError ? -10856974 : -461582);
                ImGui.textUnformatted(this.themeMessage);
                ImGui.popStyleColor();
                ImGui.popTextWrapPos();
                f11 = ImGui.getCursorPosY();
            } else {
                f11 = ClickGuiRenderer.mutedParagraph("Click a panel or card on screen to edit it.", f9, f11, f5 - f9);
            }
            f11 = this.renderSurfaceTabs(themeStore, f9, f11 + CaesarWidgets.s(12.0f), f5 - f9 * 2.0f) + CaesarWidgets.s(14.0f);
            ClickGuiRenderer.cardDivider(f9, f5, f11);
            ImGui.setCursorPos(0.0f, f11 + 1.0f);
            if (ImGui.beginChild("##inspector_body", f5, Math.max(1.0f, f6 - f11 - 1.0f - CaesarWidgets.s(10.0f)), false, 24)) {
                float f12 = f5 - f9 * 2.0f;
                if (this.themeSurface == null) {
                    this.renderGlobalOptions(themeStore, f9, f12);
                } else if (this.themeSurface == themeStore.panels) {
                    this.renderPanelEditor(themeStore, f9, f12);
                } else {
                    this.renderSurfaceOptions(this.themeSurface, f9, f12);
                }
                ImGui.dummy(1.0f, CaesarWidgets.s(18.0f));
                this.applySmoothScroll("inspector", f);
            }
            ImGui.endChild();
        }
        ImGui.end();
        ImGui.popStyleColor();
        ImGui.popStyleVar(4);
    }

    private float renderSurfaceTabs(ThemeStore themeStore, float f, float f2, float f3) {
        String[] stringArray = new String[]{"Global", "Panels", "Cards", "Dock"};
        Surface[] surfaceArray = new Surface[]{null, themeStore.panels, themeStore.cards, themeStore.tabBar};
        int n = 0;
        for (int i = 1; i < surfaceArray.length; ++i) {
            if (surfaceArray[i] != this.themeSurface) continue;
            n = i;
        }
        float f4 = CaesarWidgets.s(32.0f);
        ImGui.setCursorPos(f, f2);
        int n2 = CaesarWidgets.segmented("##surface", stringArray, n, f3, f4);
        if (n2 >= 0) {
            this.selectSurface(surfaceArray[n2]);
        }
        return f2 + f4;
    }

    private void renderGlobalOptions(ThemeStore themeStore, float f, float f2) {
        this.sectionLabel("Presets", f);
        this.renderPresetRow(themeStore, f, f2);
        this.sectionLabel("Colors", f);
        this.settingRows(f, f2, themeStore.accent);
        this.sectionLabel("Layout", f);
        this.settingRows(f, f2, themeStore.rounding, themeStore.moduleDividers, themeStore.backgroundDim, themeStore.menuBlur);
        this.sectionLabel("Interface", f);
        this.settingRows(f, f2, themeStore.uiScale, themeStore.font, themeStore.animationSpeed, themeStore.animateLines, themeStore.customMainMenu, themeStore.communityPopup);
        this.sectionLabel("Share", f);
        this.renderThemeActions(themeStore, f, f2);
    }

    private void renderSurfaceOptions(Surface surface, float f, float f2) {
        this.sectionLabel("Fill", f);
        this.settingRows(f, f2, surface.color, surface.opacity);
        this.sectionLabel("Background", f);
        this.settingRows(f, f2, surface.background);
        if (surface.isImage()) {
            this.renderImageGallery(surface, f, f2);
        }
        this.settingRows(f, f2, surface.mapping, surface.coverage, surface.headerHeight, surface.imageOpacity, surface.imageScale, surface.imageX, surface.imageY, surface.lineOpacity);
        if (surface.isScreenMapped()) {
            ClickGuiRenderer.mutedParagraph("Screen mapping pins the background to the screen, so each surface is a window onto it. Drag a panel to see another part.", f, ImGui.getCursorPosY() + CaesarWidgets.s(12.0f), f + f2);
        }
    }

    private static void keepClearOfDock(float f) {
        float f2 = ImGui.getIO().getDisplaySizeX() - ClickGuiRenderer.dockReserve() - f;
        if (f2 > 0.0f && ImGui.getWindowPosX() > f2) {
            ImGui.setWindowPos(f2, ImGui.getWindowPosY());
        }
    }

    private void renderPanelEditor(ThemeStore themeStore, float f, float f2) {
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<String> arrayList2 = new ArrayList<String>();
        arrayList.add(null);
        arrayList2.add("All panels");
        for (CategoryPanel categoryPanel : this.visiblePanels()) {
            String string = ClickGuiRenderer.panelKey(categoryPanel.id());
            if (themeStore.panelStyleExact(string) == null) continue;
            arrayList.add(string);
            arrayList2.add(categoryPanel.category().displayName());
        }
        if (themeStore.panelStyleExact("search") != null) {
            arrayList.add("search");
            arrayList2.add("Search");
        }
        if (!arrayList.contains(this.panelEditKey)) {
            this.panelEditKey = null;
        }
        this.sectionLabel("Panel", f);
        float f3 = CaesarWidgets.s(46.0f);
        float f4 = this.rowStart(f, f2);
        ClickGuiRenderer.rowLabel("Editing", f, f4, f3);
        float f5 = f2 * 0.6f;
        float f6 = CaesarWidgets.s(30.0f);
        ImGui.setCursorPos(f + f2 - f5, f4 + (f3 - f6) * 0.5f);
        int n = CaesarWidgets.dropdown("##panel_target", (String)arrayList2.get(arrayList.indexOf(this.panelEditKey)), arrayList2, f5, f6);
        if (n >= 0 && n < arrayList.size()) {
            this.panelEditKey = (String)arrayList.get(n);
        }
        ImGui.setCursorPos(0.0f, f4 + f3);
        ThemeStore.PanelStyle panelStyle = themeStore.panelFrame;
        if (this.panelEditKey != null) {
            ThemeStore.PanelStyle panelStyle2 = themeStore.panelStyleExact(this.panelEditKey);
            boolean bl = panelStyle2.custom.get();
            this.settingRows(f, f2, panelStyle2.custom);
            if (!bl && panelStyle2.custom.get()) {
                panelStyle2.copyFrom(themeStore.panelFrame);
            }
            if (!panelStyle2.isCustom()) {
                ClickGuiRenderer.mutedParagraph("This panel follows All panels. Turn on Own style to give it its own colour, transparency, background, size and border.", f, ImGui.getCursorPosY() + CaesarWidgets.s(10.0f), f + f2);
                return;
            }
            panelStyle = panelStyle2;
            float f7 = ImGui.getCursorPosY() + CaesarWidgets.s(6.0f);
            float f8 = CaesarWidgets.s(32.0f);
            ImGui.setCursorPos(f, f7);
            if (CaesarWidgets.chipButton("##panel_copy_global", "Copy look from All panels", f2, f8, false)) {
                panelStyle2.copyFrom(themeStore.panelFrame);
                this.showThemeMessage(panelStyle2.label + " now matches All panels", false);
            }
            ImGui.setCursorPos(0.0f, f7 + f8);
        } else {
            ClickGuiRenderer.mutedParagraph("Applies to every panel without its own style. Click a panel on screen to style just that one.", f, ImGui.getCursorPosY() + CaesarWidgets.s(10.0f), f + f2);
        }
        this.renderSurfaceOptions(panelStyle.surface, f, f2);
        this.sectionLabel("Size", f);
        this.settingRows(f, f2, panelStyle.width, panelStyle.scale, panelStyle.titleHeight);
        this.sectionLabel("Corners & border", f);
        this.settingRows(f, f2, panelStyle.customCorners, panelStyle.radius, panelStyle.border, panelStyle.borderColor, panelStyle.shadow);
    }

    private Surface editedPanelSurface(ThemeStore themeStore) {
        ThemeStore.PanelStyle panelStyle = themeStore.panelStyleExact(this.panelEditKey);
        return panelStyle != null && panelStyle.isCustom() ? panelStyle.surface : themeStore.panels;
    }

    private void selectSurface(Surface surface) {
        if (surface == this.themeSurface) {
            return;
        }
        ThemeStore themeStore = ThemeStore.get();
        if (surface == themeStore.cards != (this.themeSurface == themeStore.cards)) {
            this.previewChangedAt = System.nanoTime();
        }
        this.themeSurface = surface;
        this.focusInspector = true;
    }

    private void highlightSurfaces(ThemeStore themeStore) {
        boolean bl;
        float f;
        if (AndroidSystemPicker.blocksEditor()) {
            return;
        }
        float f2 = ImGui.getIO().getMousePosX();
        boolean bl2 = ClickGuiRenderer.contains(this.inspectorRect, f2, f = ImGui.getIO().getMousePosY()) || ImGui.isPopupOpen("", 3072);
        Surface surface = null;
        String string = null;
        if (!bl2) {
            for (int i = 0; i < this.panelRects.size(); ++i) {
                if (!ClickGuiRenderer.contains(this.panelRects.get(i), f2, f)) continue;
                surface = themeStore.panels;
                string = i < this.panelRectKeys.size() ? this.panelRectKeys.get(i) : null;
            }
            if (ClickGuiRenderer.contains(this.cardRect, f2, f)) {
                surface = themeStore.cards;
                string = null;
            }
            if (ClickGuiRenderer.contains(this.tabBarRect, f2, f)) {
                surface = themeStore.tabBar;
                string = null;
            }
        }
        this.hoveredSurface = surface;
        this.hoveredPanelKey = string;
        if (surface == null) {
            return;
        }
        ImDrawList imDrawList = ImGui.getForegroundDrawList();
        boolean bl3 = surface == themeStore.tabBar;
        ThemeStore.PanelStyle panelStyle = themeStore.panelStyleExact(string);
        Object object = panelStyle != null ? panelStyle.label + " panel" : surface.label;
        String string2 = (String)object + (bl3 ? "  \u00b7  right-click to edit" : "  \u00b7  click to edit");
        ImFont imFont = ImGuiManager.getInstance().smallFont();
        float f3 = CaesarWidgets.textWidth(imFont, string2) + CaesarWidgets.s(18.0f);
        float f4 = CaesarWidgets.lineHeight(imFont) + CaesarWidgets.s(10.0f);
        float f5 = Math.min(f2 + CaesarWidgets.s(14.0f), ImGui.getIO().getDisplaySizeX() - f3 - CaesarWidgets.s(4.0f));
        float f6 = Math.min(f + CaesarWidgets.s(18.0f), ImGui.getIO().getDisplaySizeY() - f4 - CaesarWidgets.s(4.0f));
        imDrawList.addRectFilled(f5, f6, f5 + f3, f6 + f4, GuiPalette.accent(), f4 * 0.5f);
        CaesarWidgets.text(imDrawList, imFont, f5 + CaesarWidgets.s(9.0f), f6 + CaesarWidgets.s(5.0f), -1, string2);
        boolean bl4 = bl3 ? ImGui.isMouseClicked(1) : (bl = ImGui.isMouseClicked(0) || ImGui.isMouseClicked(1));
        if (bl) {
            this.selectSurface(surface);
            if (surface == themeStore.panels) {
                this.panelEditKey = panelStyle != null ? string : null;
            }
        }
    }

    private void outlineSurface(Surface surface, float f, float f2, float f3, float f4, float f5) {
        int n;
        if (surface == this.themeSurface) {
            n = CaesarWidgets.withAlpha(GuiPalette.accent(), 0.8f);
        } else if (surface == this.hoveredSurface) {
            n = -2130706433;
        } else {
            return;
        }
        float f6 = CaesarWidgets.s(3.0f);
        float f7 = f6 + CaesarWidgets.s(2.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        imDrawList.pushClipRect(f - f7, f2 - f7, f + f3 + f7, f2 + f4 + f7, false);
        imDrawList.addRect(f - f6, f2 - f6, f + f3 + f6, f2 + f4 + f6, n, f5 + f6, 0, CaesarWidgets.s(1.5f));
        imDrawList.popClipRect();
    }

    private void recordPanelRect() {
        int n;
        boolean bl;
        if (!this.inspectMode) {
            return;
        }
        float f = ImGui.getWindowPosX();
        float f2 = ImGui.getWindowPosY();
        float f3 = ImGui.getWindowWidth();
        float f4 = ImGui.getWindowHeight();
        this.panelRects.add(new float[]{f, f2, f3, f4});
        this.panelRectKeys.add(this.curPanelKey);
        ThemeStore themeStore = ThemeStore.get();
        boolean bl2 = bl = this.panelEditKey == null || themeStore.panelStyleExact(this.panelEditKey) == null;
        if (this.themeSurface == themeStore.panels && (bl || this.panelEditKey.equals(this.curPanelKey))) {
            n = CaesarWidgets.withAlpha(GuiPalette.accent(), 0.8f);
        } else if (this.hoveredSurface == themeStore.panels && Objects.equals(this.hoveredPanelKey, this.curPanelKey)) {
            n = -2130706433;
        } else {
            return;
        }
        float f5 = this.panelRounding();
        float f6 = CaesarWidgets.s(3.0f);
        float f7 = f6 + CaesarWidgets.s(2.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        imDrawList.pushClipRect(f - f7, f2 - f7, f + f3 + f7, f2 + f4 + f7, false);
        imDrawList.addRect(f - f6, f2 - f6, f + f3 + f6, f2 + f4 + f6, n, f5 + f6, 0, CaesarWidgets.s(1.5f));
        imDrawList.popClipRect();
    }

    private static boolean contains(float[] fArray, float f, float f2) {
        return fArray != null && f >= fArray[0] && f <= fArray[0] + fArray[2] && f2 >= fArray[1] && f2 <= fArray[1] + fArray[3];
    }

    private static ClientModule previewModule() {
        ClientModule clientModule = null;
        for (ClientModule clientModule2 : ModuleRegistry.all()) {
            if (clientModule == null) {
                clientModule = clientModule2;
            }
            if (clientModule2.settings().size() < 3) continue;
            return clientModule2;
        }
        return clientModule;
    }

    private void settingRows(float f, float f2, Setting ... settingArray) {
        for (Setting setting : settingArray) {
            if (!setting.isVisible()) continue;
            ImGui.pushID(setting.id());
            this.renderSetting(null, setting, f, f2);
            ImGui.popID();
        }
    }

    private void renderPresetRow(ThemeStore themeStore, float f, float f2) {
        float f3 = CaesarWidgets.s(46.0f) + CaesarWidgets.s(6.0f);
        float f4 = this.rowStart(f, f2);
        float f5 = CaesarWidgets.s(28.0f);
        float f6 = CaesarWidgets.s(12.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        for (int i = 0; i < ThemeStore.PRESETS.size(); ++i) {
            ThemeStore.Preset preset = ThemeStore.PRESETS.get(i);
            ImGui.setCursorPos(f + (float)i * (f5 + f6), f4 + (f3 - f5) * 0.5f);
            float f7 = ImGui.getCursorScreenPosX() + f5 * 0.5f;
            float f8 = ImGui.getCursorScreenPosY() + f5 * 0.5f;
            if (ImGui.invisibleButton("##preset" + i, f5, f5)) {
                themeStore.applyPreset(preset);
            }
            boolean bl = ImGui.isItemHovered();
            float f9 = CaesarWidgets.animate(ImGui.getItemID(), bl, 18.0f);
            boolean bl2 = themeStore.matchesPreset(preset);
            imDrawList.addCircleFilled(f7, f8, f5 * 0.5f - CaesarWidgets.s(3.0f), CaesarWidgets.c(GuiPalette.abgr(preset.accent())), MobilePerformance.uiSegments(32, f5 * 0.5f - CaesarWidgets.s(3.0f)));
            if (bl2) {
                imDrawList.addCircle(f7, f8, f5 * 0.5f, CaesarWidgets.c(-1), MobilePerformance.uiSegments(32, f5 * 0.5f), CaesarWidgets.s(1.5f));
            } else if (f9 > 0.01f) {
                imDrawList.addCircle(f7, f8, f5 * 0.5f, CaesarWidgets.c(CaesarWidgets.withAlpha(-1, 0.35f * f9)), MobilePerformance.uiSegments(32, f5 * 0.5f), CaesarWidgets.s(1.2f));
            }
            if (!bl) continue;
            ClickGuiRenderer.showTooltip(preset.name());
        }
        ImGui.setCursorPos(0.0f, f4 + f3);
    }

    private void renderImageGallery(Surface surface, float f, float f2) {
        float f3;
        float f4;
        float f5;
        String string;
        float f6;
        int n;
        List<String> list = ThemeImages.get().files();
        int n2 = 3;
        float f7 = CaesarWidgets.s(8.0f);
        float f8 = CaesarWidgets.s(8.0f);
        float f9 = (f2 - f7 * (float)(n2 - 1)) / (float)n2;
        float f10 = f9 * 0.6f;
        float f11 = ImGui.getCursorPosY() + CaesarWidgets.s(4.0f);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        ImFont imFont = ImGuiManager.getInstance().smallFont();
        String string2 = null;
        int n3 = list.size() + 1;
        for (n = 0; n < n3; ++n) {
            float f12;
            ImGui.setCursorPos(f + (float)(n % n2) * (f9 + f7), f11 + (float)(n / n2) * (f10 + f7));
            f6 = ImGui.getCursorScreenPosX();
            float f13 = ImGui.getCursorScreenPosY();
            string = n == 0 ? null : list.get(n - 1);
            String string3 = string == null ? null : "image-delete:" + string;
            boolean bl = string3 != null && this.isConfirming(string3);
            f5 = CaesarWidgets.s(20.0f);
            f4 = f6 + f9 - f5 - CaesarWidgets.s(5.0f);
            f3 = f13 + CaesarWidgets.s(5.0f);
            boolean bl2 = ImGui.isWindowHovered(128) && ImGui.isMouseHoveringRect(f6, f13, f6 + f9, f13 + f10);
            boolean bl3 = string3 != null && (bl || bl2);
            boolean bl4 = false;
            float f14 = 0.0f;
            if (bl3) {
                ImGui.setCursorScreenPos(f4, f3);
                if (ImGui.invisibleButton("##tiledel" + n, f5, f5) && this.confirmClick(string3)) {
                    string2 = string;
                }
                bl4 = ImGui.isItemHovered();
                f14 = CaesarWidgets.animate(ImGui.getItemID(), bl4, 18.0f);
                bl = this.isConfirming(string3);
                if (bl4) {
                    ClickGuiRenderer.showTooltip(bl ? "Click again to delete" : "Delete image");
                }
                ImGui.setCursorScreenPos(f6, f13);
            }
            boolean bl5 = ImGui.invisibleButton("##tile" + n, f9, f10);
            if (PerformanceModule.optimizationsEnabled() && !ImGui.isItemVisible()) continue;
            boolean bl6 = ImGui.isItemHovered() || bl4;
            float f15 = CaesarWidgets.animate(ImGui.getItemID(), bl6, 18.0f);
            if (n == 0) {
                imDrawList.addRectFilled(f6, f13, f6 + f9, f13 + f10, CaesarWidgets.c(CaesarTheme.lerpColor(-13226454, -12240588, f15)), f8);
                int n4 = CaesarTheme.lerpColor(-4542808, -461582, f15);
                float f16 = f6 + f9 * 0.5f;
                f12 = f13 + f10 * 0.5f - CaesarWidgets.s(8.0f);
                imDrawList.addLine(f16 - CaesarWidgets.s(7.0f), f12, f16 + CaesarWidgets.s(7.0f), f12, CaesarWidgets.c(n4), CaesarWidgets.s(1.8f));
                imDrawList.addLine(f16, f12 - CaesarWidgets.s(7.0f), f16, f12 + CaesarWidgets.s(7.0f), CaesarWidgets.c(n4), CaesarWidgets.s(1.8f));
                String string4 = "Add image";
                CaesarWidgets.text(imDrawList, imFont, f16 - CaesarWidgets.textWidth(imFont, string4) * 0.5f, f12 + CaesarWidgets.s(12.0f), n4, string4);
                if (!bl5) continue;
                ThemeImages.get().browseAsync();
                continue;
            }
            ThemeImages.Texture texture = ThemeImages.get().preview(string);
            boolean bl7 = texture == null && ThemeImages.get().isBroken(string);
            imDrawList.addRectFilled(f6, f13, f6 + f9, f13 + f10, CaesarWidgets.c(-13226454), f8);
            if (texture != null) {
                float[] fArray = SurfaceBackground.coverUv(texture.width(), texture.height(), f9, f10, 0.5f);
                imDrawList.addImageRounded(texture.id(), f6, f13, f6 + f9, f13 + f10, fArray[0], fArray[1], fArray[2], fArray[3], CaesarWidgets.c(-1), f8, 240);
            } else if (bl7 && !bl) {
                f12 = f6 + f9 * 0.5f;
                float f17 = f13 + f10 * 0.5f - CaesarWidgets.s(8.0f);
                CaesarWidgets.cross(imDrawList, f12, f17, CaesarWidgets.s(5.0f), -4542808);
                String string5 = "Can't load";
                CaesarWidgets.text(imDrawList, imFont, f12 - CaesarWidgets.textWidth(imFont, string5) * 0.5f, f17 + CaesarWidgets.s(10.0f), -4542808, string5);
            }
            if (ThemeImages.isGif(string)) {
                String string6 = "GIF";
                float f18 = CaesarWidgets.s(4.0f);
                float f19 = CaesarWidgets.lineHeight(imFont) + CaesarWidgets.s(2.0f);
                float f20 = CaesarWidgets.textWidth(imFont, string6) + f18 * 2.0f;
                float f21 = f6 + CaesarWidgets.s(5.0f);
                float f22 = f13 + f10 - f19 - CaesarWidgets.s(5.0f);
                imDrawList.addRectFilled(f21, f22, f21 + f20, f22 + f19, CaesarWidgets.c(CaesarWidgets.withAlpha(-16777216, 0.6f)), CaesarWidgets.s(4.0f));
                CaesarWidgets.text(imDrawList, imFont, f21 + f18, f22 + CaesarWidgets.s(1.0f), -1, string6);
            }
            if (bl) {
                String string7 = "Delete?";
                imDrawList.addRectFilled(f6, f13, f6 + f9, f13 + f10, CaesarWidgets.c(CaesarWidgets.withAlpha(-16777216, 0.6f)), f8);
                CaesarWidgets.text(imDrawList, imFont, f6 + (f9 - CaesarWidgets.textWidth(imFont, string7)) * 0.5f, f13 + (f10 - CaesarWidgets.lineHeight(imFont)) * 0.5f, -1, string7);
            }
            if (string.equals(surface.image.get())) {
                imDrawList.addRect(f6 - CaesarWidgets.s(1.0f), f13 - CaesarWidgets.s(1.0f), f6 + f9 + CaesarWidgets.s(1.0f), f13 + f10 + CaesarWidgets.s(1.0f), CaesarWidgets.c(GuiPalette.accent()), f8 + CaesarWidgets.s(1.0f), 0, CaesarWidgets.s(2.0f));
            } else if (f15 > 0.01f) {
                imDrawList.addRect(f6, f13, f6 + f9, f13 + f10, CaesarWidgets.c(CaesarWidgets.withAlpha(-1, 0.4f * f15)), f8, 0, 1.0f);
            }
            if (bl3) {
                float f23 = bl ? 1.0f : f15;
                float f24 = f4 + f5 * 0.5f;
                float f25 = f3 + f5 * 0.5f;
                int n5 = bl ? -10856974 : CaesarTheme.lerpColor(CaesarWidgets.withAlpha(-16777216, 0.55f), GuiPalette.accent(), f14);
                imDrawList.addCircleFilled(f24, f25, f5 * 0.5f, CaesarWidgets.c(CaesarWidgets.withAlpha(n5, f23)), MobilePerformance.uiSegments(32, f5 * 0.5f));
                CaesarWidgets.cross(imDrawList, f24, f25, CaesarWidgets.s(3.5f), CaesarWidgets.withAlpha(-1, f23));
            }
            if (bl5) {
                if (bl) {
                    this.pendingConfirm = null;
                } else {
                    surface.image.set(string);
                }
            }
            if (bl4 || !ImGui.isItemHovered(65536)) continue;
            ClickGuiRenderer.showTooltip((String)(bl7 ? string + "\nCouldn't load this image" : string));
        }
        if (string2 != null) {
            this.deleteImage(string2);
        }
        n = (n3 + n2 - 1) / n2;
        f6 = f11 + (float)n * (f10 + f7) - f7 + CaesarWidgets.s(10.0f);
        String string8 = "Drop an image on the screen or ";
        string = "choose an image";
        float f26 = CaesarWidgets.textWidth(imFont, string8);
        float f27 = CaesarWidgets.textWidth(imFont, string);
        f5 = CaesarWidgets.lineHeight(imFont);
        f4 = ImGui.getWindowPosX();
        f3 = ImGui.getWindowPosY() - ImGui.getScrollY();
        CaesarWidgets.text(imDrawList, imFont, f4 + f, f3 + f6, -4542808, string8);
        ImGui.setCursorPos(f + f26, f6);
        if (ImGui.invisibleButton("##openfolder", f27, f5)) {
            ThemeImages.get().openFolder();
        }
        float f28 = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 18.0f);
        CaesarWidgets.text(imDrawList, imFont, f4 + f + f26, f3 + f6, CaesarTheme.lerpColor(GuiPalette.accent(), GuiPalette.accentHover(), f28), string);
        ImGui.setCursorPos(0.0f, f6 + f5 + CaesarWidgets.s(8.0f));
    }

    private void renderThemeActions(ThemeStore themeStore, float f, float f2) {
        float f3 = CaesarWidgets.s(8.0f);
        float f4 = CaesarWidgets.s(34.0f);
        float f5 = (f2 - f3 * 2.0f) / 3.0f;
        float f6 = ImGui.getCursorPosY() + CaesarWidgets.s(6.0f);
        ImGui.setCursorPos(f, f6);
        if (CaesarWidgets.chipButton("##copytheme", "Copy theme", f5, f4, false)) {
            class_310.method_1551().field_1774.method_1455(themeStore.exportString());
            this.showThemeMessage("Theme copied to the clipboard", false);
        }
        ImGui.setCursorPos(f + f5 + f3, f6);
        if (CaesarWidgets.chipButton("##pastetheme", "Paste theme", f5, f4, false)) {
            boolean bl = themeStore.importString(class_310.method_1551().field_1774.method_1460());
            this.showThemeMessage(bl ? "Theme applied from the clipboard" : "The clipboard doesn't contain a Caesar theme", !bl);
        }
        ImGui.setCursorPos(f + (f5 + f3) * 2.0f, f6);
        if (CaesarWidgets.chipButton("##resettheme", "Reset", f5, f4, false)) {
            themeStore.resetToDefaults();
            this.showThemeMessage("Theme reset to the defaults", false);
        }
        ImGui.setCursorPos(0.0f, f6 + f4);
    }

    private void showThemeMessage(String string, boolean bl) {
        this.themeMessage = string;
        this.themeMessageError = bl;
        this.themeMessageAt = System.nanoTime();
    }

    public void onFilesDropped(List<Path> list) {
        if (list.isEmpty()) {
            return;
        }
        if (CharacterModule.importDropped(list)) {
            return;
        }
        if (this.tab == Tab.CONFIG) {
            for (Path path : list) {
                if (!path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json")) continue;
                this.importProfile(path);
                return;
            }
        }
        for (Path path : list) {
            if (!ThemeImages.isImage(path)) continue;
            if (this.tab == Tab.HUD) {
                this.importHudHeaderImage(path);
            } else {
                this.switchTab(Tab.THEME);
                this.importHeaderImage(path);
            }
            return;
        }
        if (this.tab == Tab.HUD) {
            this.showHudMessage("Only PNG, JPG and GIF images can be used", true);
        } else {
            this.switchTab(Tab.THEME);
            this.showThemeMessage("Only PNG, JPG and GIF images can be used", true);
        }
    }

    private void importHudHeaderImage(Path path) {
        String string = ThemeImages.get().importFile(path);
        if (string == null) {
            this.showHudMessage("Only PNG, JPG and GIF images can be used", true);
            return;
        }
        String string2 = this.hudElementId != null ? this.hudElementId : "info_bar";
        Surface surface = HudTheme.get().forElementId(string2);
        if (surface == null) {
            return;
        }
        surface.image.set(string);
        surface.background.set("Image");
        this.selectHudElement(string2);
        this.showHudMessage(string + " is now the " + surface.label.toLowerCase(Locale.ROOT) + " background", false);
    }

    private void importHeaderImage(Path path) {
        String string = ThemeImages.get().importFile(path);
        if (string == null) {
            this.showThemeMessage("Only PNG, JPG and GIF images can be used", true);
            return;
        }
        ThemeStore themeStore = ThemeStore.get();
        Surface surface = this.themeSurface == themeStore.panels ? this.editedPanelSurface(themeStore) : (this.themeSurface != null ? this.themeSurface : themeStore.cards);
        surface.image.set(string);
        surface.background.set("Image");
        this.showThemeMessage(string + " is now the " + surface.label.toLowerCase(Locale.ROOT) + " background", false);
    }

    private void deleteImage(String string) {
        boolean bl = ThemeImages.get().delete(string);
        String string2 = bl ? "Deleted " + string : "Couldn't delete " + string;
        String string3 = string2;
        if (this.tab == Tab.HUD) {
            this.showHudMessage(string2, !bl);
        } else {
            this.showThemeMessage(string2, !bl);
        }
    }

    private static void drawCheck(float f, float f2, float f3, int n) {
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        imDrawList.addRectFilled(f, f2, f + 16.0f, f2 + 16.0f, -13226454, 4.0f);
        imDrawList.addRect(f + 0.5f, f2 + 0.5f, f + 16.0f - 0.5f, f2 + 16.0f - 0.5f, CaesarTheme.lerpColor(0x1AFFFFFF, n, f3), 4.0f);
        if (f3 > 0.01f) {
            imDrawList.addLine(f + 4.0f, f2 + 8.0f, f + 7.0f, f2 + 11.0f, n, 2.0f * f3);
            imDrawList.addLine(f + 7.0f, f2 + 11.0f, f + 12.0f, f2 + 5.0f, n, 2.0f * f3);
        }
    }

    static float smooth(float f, float f2, float f3, float f4) {
        return f + (f2 - f) * (1.0f - (float)Math.exp(-f4 * Math.max(0.0f, f3)));
    }

    public static float animationDelta(float f) {
        float f2 = GuiPalette.animationSpeed();
        return f2 <= 0.0f ? 1.0f : f * f2;
    }

    public static float elapsed(long l, float f) {
        float f2 = GuiPalette.animationSpeed();
        if (f2 <= 0.0f) {
            return 1.0f;
        }
        return Math.min(1.0f, (float)(System.nanoTime() - l) * f2 / (f * 1000000.0f));
    }

    public static float easeOut(float f) {
        float f2 = 1.0f - f;
        return 1.0f - f2 * f2 * f2;
    }

    private void renderKeybindRow(ClientModule clientModule, float f, float f2) {
        float f3 = CaesarWidgets.s(46.0f);
        float f4 = this.rowStart(f, f2);
        boolean bl = this.listeningModule == clientModule;
        boolean bl2 = bl;
        if (bl) {
            if (this.listeningFirstFrame) {
                this.listeningFirstFrame = false;
            } else {
                int n = ClickGuiRenderer.scanPressedKey();
                if (n == 256) {
                    clientModule.setKeybind(-1);
                    this.listeningModule = null;
                    bl = false;
                } else if (n != -1) {
                    clientModule.setKeybind(n);
                    this.listeningModule = null;
                    bl = false;
                }
            }
        }
        ClickGuiRenderer.rowLabel("Key", f, f4, f3);
        float f5 = CaesarWidgets.s(30.0f);
        float f6 = CaesarWidgets.s(96.0f);
        float f7 = CaesarWidgets.s(76.0f);
        float f8 = CaesarWidgets.s(8.0f);
        float f9 = f4 + (f3 - f5) * 0.5f;
        if (!clientModule.isAction()) {
            ImGui.setCursorPos(f + f2 - f6 - f8 - f7, f9);
            if (CaesarWidgets.chipButton("##bindmode", clientModule.isHoldMode() ? "Hold" : "Toggle", f7, f5, false)) {
                clientModule.setHoldMode(!clientModule.isHoldMode());
            }
        }
        String string = bl ? "Press a key..." : (clientModule.keybind() == -1 ? "None" : ClickGuiRenderer.keyName(clientModule.keybind()));
        ImGui.setCursorPos(f + f2 - f6, f9);
        if (CaesarWidgets.chipButton("##bind", string, f6, f5, bl)) {
            if (bl) {
                this.listeningModule = null;
            } else {
                this.listeningModule = clientModule;
                this.listeningFirstFrame = true;
                this.listeningKeySetting = null;
                this.listeningKeyFirstFrame = false;
            }
        }
        ImGui.setCursorPos(0.0f, f4 + f3);
    }

    public boolean capturesKeys() {
        return this.listeningModule != null || this.listeningKeySetting != null || ImGuiManager.getInstance().typing();
    }

    public boolean handleEscape() {
        if (AndroidSystemPicker.handleEscape()) {
            return true;
        }
        if (this.listeningKeySetting != null) {
            this.listeningKeySetting.setValue(-1);
            this.listeningKeySetting = null;
            this.listeningKeyFirstFrame = false;
            return true;
        }
        if (this.listeningModule != null) {
            this.listeningModule.setKeybind(-1);
            this.listeningModule = null;
            this.listeningFirstFrame = false;
            return true;
        }
        if (this.blockLists.closePicker()) {
            return true;
        }
        if (this.itemPickers.closeWindow()) {
            return true;
        }
        if (this.settingsModule != null) {
            this.closeSettings();
            return true;
        }
        return false;
    }

    public static int scanPressedKey() {
        int n;
        long l = class_310.method_1551().method_22683().method_4490();
        for (n = 32; n <= 348; ++n) {
            if (CaesarKeys.getKey(l, n) != 1) continue;
            return n;
        }
        for (n = 0; n <= 7; ++n) {
            if (GLFW.glfwGetMouseButton(l, n) != 1) continue;
            return 1000 + n;
        }
        return -1;
    }

    private String keyLabel(int n) {
        String string = this.keyLabels.get(n);
        if (string == null) {
            string = ClickGuiRenderer.keyName(n);
            this.keyLabels.put(n, string);
        }
        return string;
    }

    public static String keyName(int n) {
        String string;
        if (n >= 1000) {
            int n2 = n - 1000;
            return switch (n2) {
                case 0 -> "LMB";
                case 1 -> "RMB";
                case 2 -> "MMB";
                default -> "MB" + (n2 + 1);
            };
        }
        if ((n >= 39 && n <= 96 || n >= 161 && n <= 162) && (string = GLFW.glfwGetKeyName(n, -1)) != null && !string.isBlank()) {
            return string.toUpperCase(Locale.ROOT);
        }
        return switch (n) {
            case 256 -> "ESC";
            case 257 -> "ENTER";
            case 335 -> "NUM ENTER";
            case 32 -> "SPACE";
            case 259 -> "BKSP";
            case 258 -> "TAB";
            case 340 -> "L SHIFT";
            case 344 -> "R SHIFT";
            case 341 -> "L CTRL";
            case 345 -> "R CTRL";
            case 342 -> "L ALT";
            case 346 -> "R ALT";
            case 265 -> "UP";
            case 264 -> "DOWN";
            case 263 -> "LEFT";
            case 262 -> "RIGHT";
            case 260 -> "INS";
            case 261 -> "DEL";
            case 268 -> "HOME";
            case 269 -> "END";
            case 266 -> "PGUP";
            case 267 -> "PGDN";
            case 290 -> "F1";
            case 291 -> "F2";
            case 292 -> "F3";
            case 293 -> "F4";
            case 294 -> "F5";
            case 295 -> "F6";
            case 296 -> "F7";
            case 297 -> "F8";
            case 298 -> "F9";
            case 299 -> "F10";
            case 300 -> "F11";
            case 301 -> "F12";
            default -> "K" + n;
        };
    }

    private void renderModuleConfigActions(ClientModule clientModule, float f, float f2) {
        float f3 = CaesarWidgets.s(8.0f);
        float f4 = CaesarWidgets.s(36.0f);
        float f5 = (f2 - f3) * 0.5f;
        float f6 = ImGui.getCursorPosY() + CaesarWidgets.s(6.0f);
        ImGui.setCursorPos(f, f6);
        if (CaesarWidgets.chipButton("##copy_config", "Copy Config", f5, f4, true)) {
            this.copyModuleConfig(clientModule);
        }
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip("Copy this module's settings as a short code");
        }
        String string = "paste:" + clientModule.id();
        boolean bl = this.isConfirming(string);
        ImGui.setCursorPos(f + f5 + f3, f6);
        if (CaesarWidgets.chipButton("##paste_config", bl ? "Confirm paste" : "Paste Config", f5, f4, bl) && this.confirmClick(string)) {
            this.pasteModuleConfig(clientModule);
        }
        if (ImGui.isItemHovered(65536)) {
            ClickGuiRenderer.showTooltip("Replace this module's settings with a code from your clipboard");
        }
        f6 += f4 + CaesarWidgets.s(8.0f);
        ImFont imFont = ImGuiManager.getInstance().smallFont();
        if (clientModule.id().equals(this.moduleCodeFor) && this.moduleCodeMessage != null && ClickGuiRenderer.elapsed(this.moduleCodeAt, 2500.0f) < 1.0f) {
            ImGui.setCursorPos(f, f6);
            boolean bl2 = ClickGuiRenderer.pushFont(imFont);
            ImGui.pushStyleColor(0, this.moduleCodeError ? -10856974 : -4542808);
            ImGui.textUnformatted(this.moduleCodeMessage);
            ImGui.popStyleColor();
            if (bl2) {
                ImGui.popFont();
            }
        }
        ImGui.setCursorPos(0.0f, f6 + CaesarWidgets.lineHeight(imFont));
    }

    private void copyModuleConfig(ClientModule clientModule) {
        String string = ModuleCodes.copy(clientModule);
        class_310.method_1551().field_1774.method_1455(string);
        this.setModuleCodeMessage(clientModule, "Copied, " + string.length() + " characters", false);
    }

    private void pasteModuleConfig(ClientModule clientModule) {
        try {
            ModuleCodes.paste(clientModule, class_310.method_1551().field_1774.method_1460());
            this.setModuleCodeMessage(clientModule, "Config pasted", false);
        }
        catch (ProfileException profileException) {
            this.setModuleCodeMessage(clientModule, profileException.getMessage(), true);
        }
    }

    private void setModuleCodeMessage(ClientModule clientModule, String string, boolean bl) {
        this.moduleCodeFor = clientModule.id();
        this.moduleCodeMessage = string;
        this.moduleCodeError = bl;
        this.moduleCodeAt = System.nanoTime();
    }

    private void renderHudActions(float f, float f2) {
        float f3 = CaesarWidgets.s(8.0f);
        float f4 = CaesarWidgets.s(36.0f);
        float f5 = (f2 - f3) * 0.5f;
        float f6 = ImGui.getCursorPosY() + CaesarWidgets.s(14.0f);
        ImGui.setCursorPos(f, f6);
        if (CaesarWidgets.chipButton("##editlayout", "Edit Layout", f5, f4, true)) {
            class_310.method_1551().method_1507(new HudEditorScreen());
        }
        ImGui.setCursorPos(f + f5 + f3, f6);
        if (CaesarWidgets.chipButton("##resetlayout", "Reset Layout", f5, f4, false)) {
            HudLayoutStore.getInstance().resetToDefaults(ImGui.getIO().getDisplaySizeX(), ImGui.getIO().getDisplaySizeY());
        }
        ImGui.setCursorPos(0.0f, f6 + f4);
    }

    private static boolean isHudModule(ClientModule clientModule) {
        return clientModule.category() == ModuleCategory.CLIENT && "HUD".equals(clientModule.name());
    }

    private static ClientModule hudModule() {
        for (ClientModule clientModule : ModuleRegistry.all()) {
            if (!ClickGuiRenderer.isHudModule(clientModule)) continue;
            return clientModule;
        }
        return null;
    }

    private void renderHudStudio(float f, float f2, float f3) {
        this.renderHudInspector(f, f2);
        this.highlightHudElements();
        float f4 = ImGui.getIO().getDisplaySizeX();
        float f5 = ImGui.getIO().getDisplaySizeY();
        HudRenderer.getInstance().studioInput(f4, f5, ClickGuiRenderer.hudStudioBlocked());
    }

    private static boolean hudStudioBlocked() {
        return ImGui.isWindowHovered(4) || ImGui.isAnyItemActive() || ImGui.isPopupOpen("", 3072);
    }

    private void renderHudInspector(float f, float f2) {
        float f3 = ImGui.getIO().getDisplaySizeX();
        float f4 = ImGui.getIO().getDisplaySizeY();
        float f5 = CaesarWidgets.s(360.0f);
        float f6 = Math.min(f4 - CaesarWidgets.s(48.0f), CaesarWidgets.s(760.0f));
        ImGui.setNextWindowPos(f3 - f5 - CaesarWidgets.s(24.0f) - ClickGuiRenderer.dockReserve(), CaesarWidgets.s(24.0f), 4);
        ImGui.setNextWindowSize(f5, f6, 1);
        if (this.focusHudInspector) {
            ImGui.setNextWindowFocus();
            this.focusHudInspector = false;
        }
        ImGui.pushStyleVar(0, f2);
        ImGui.pushStyleVar(2, 0.0f, 0.0f);
        ImGui.pushStyleVar(14, 0.0f, 0.0f);
        ImGui.pushStyleVar(3, ClickGuiRenderer.cardRounding());
        ImGui.pushStyleColor(2, GuiPalette.abgr(ThemeStore.get().cards.color.argbWithAlpha(255)));
        int n = 59;
        if (ImGui.begin("##hud_inspector", n)) {
            ClickGuiRenderer.keepClearOfDock(f5);
            float f7 = ImGui.getWindowPosX();
            float f8 = ImGui.getWindowPosY();
            ClickGuiRenderer.drawShadow(f7, f8, f5, f6, ClickGuiRenderer.cardRounding(), 6);
            float f9 = CaesarWidgets.s(20.0f);
            float f10 = CaesarWidgets.s(20.0f);
            ClickGuiRenderer.drawCaesarFrame(ImGui.getWindowDrawList(), f7, f8, f5, f6, ClickGuiRenderer.cardRounding(), f8 + f10 + CaesarWidgets.s(30.0f), true);
            ClickGuiRenderer.drawCaesarTitle("HUD", f9, f10 + CaesarWidgets.s(14.0f), false);
            float f11 = f10 + CaesarWidgets.s(40.0f);
            if (this.hudMessage != null && System.nanoTime() - this.hudMessageAt < 3000000000L) {
                ImGui.setCursorPos(f9, f11);
                ImGui.pushTextWrapPos(f5 - f9);
                ImGui.pushStyleColor(0, this.hudMessageError ? -10856974 : -461582);
                ImGui.textUnformatted(this.hudMessage);
                ImGui.popStyleColor();
                ImGui.popTextWrapPos();
                f11 = ImGui.getCursorPosY();
            } else {
                f11 = ClickGuiRenderer.mutedParagraph("Click an element on screen to edit it.", f9, f11, f5 - f9);
            }
            f11 = this.renderHudElementTabs(f9, f11 + CaesarWidgets.s(12.0f), f5 - f9 * 2.0f, f) + CaesarWidgets.s(14.0f);
            ClickGuiRenderer.cardDivider(f9, f5, f11);
            ImGui.setCursorPos(0.0f, f11 + 1.0f);
            if (ImGui.beginChild("##hud_inspector_body", f5, Math.max(1.0f, f6 - f11 - 1.0f - CaesarWidgets.s(10.0f)), false, 24)) {
                float f12 = f5 - f9 * 2.0f;
                this.dividerPending = false;
                if (this.hudElementId == null) {
                    this.renderHudGeneralOptions(f9, f12);
                } else {
                    this.renderHudElementOptions(this.hudElementId, f9, f12);
                }
                ImGui.dummy(1.0f, CaesarWidgets.s(18.0f));
                this.applySmoothScroll("hud_inspector", f);
            }
            ImGui.endChild();
        }
        ImGui.end();
        ImGui.popStyleColor();
        ImGui.popStyleVar(4);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private float renderHudElementTabs(float f, float f2, float f3, float f4) {
        @Environment(value=EnvType.CLIENT)
        record Item(String id, String label) {
        }
        List<Item> list = List.of(new Item(null, "General"), new Item("info_bar", HudTheme.get().infoBar.label), new Item("coordinates", HudTheme.get().coordinates.label), new Item("module_list", HudTheme.get().moduleList.label), new Item("potion_tracker", HudTheme.get().potions.label), new Item("region_map", HudTheme.get().regionMap.label), new Item("anti_vanish", HudTheme.get().antiVanish.label), new Item("staff_list", HudTheme.get().staffList.label), new Item("spotify", HudTheme.get().spotify.label), new Item("hotkeys", HudTheme.get().hotkeys.label), new Item("radar", HudRenderer.editorLabel("radar")), new Item("target_card", HudTheme.get().targetCard.label), new Item("armor_status", HudTheme.get().armorStatus.label), new Item("item_cooldowns", HudTheme.get().itemCooldowns.label), new Item("toggle_toasts", HudTheme.get().toasts.label));
        ImFont imFont = ImGuiManager.getInstance().smallFont();
        boolean bl = ClickGuiRenderer.pushFont(imFont);
        float f5 = CaesarWidgets.s(24.0f);
        float f6 = CaesarWidgets.s(6.0f);
        float f7 = CaesarWidgets.s(6.0f);
        float f8 = f;
        float f9 = f2;
        try {
            for (Item item : list) {
                boolean bl2 = Objects.equals(item.id(), this.hudElementId);
                float f10 = CaesarWidgets.textWidth(imFont, item.label()) + CaesarWidgets.s(18.0f);
                if (f8 + f10 > f + f3 && f8 > f) {
                    f8 = f;
                    f9 += f5 + f7;
                }
                ImGui.setCursorPos(f8, f9);
                if (CaesarWidgets.chipButton("##hudel_" + (item.id() == null ? "general" : item.id()), item.label(), f10, f5, bl2)) {
                    this.selectHudElement(item.id());
                }
                f8 += f10 + f6;
            }
        }
        finally {
            if (bl) {
                ImGui.popFont();
            }
        }
        return f9 + f5;
    }

    private void renderHudGeneralOptions(float f, float f2) {
        ClientModule clientModule = ClickGuiRenderer.hudModule();
        if (clientModule != null) {
            this.sectionLabel("Settings", f);
            this.settingRows(f, f2, clientModule.settings().toArray(new Setting[0]));
        }
        this.sectionLabel("Layout", f);
        this.settingRows(f, f2, HudTheme.get().font, HudTheme.get().rounding);
        float f3 = ImGui.getCursorPosY() + CaesarWidgets.s(6.0f);
        float f4 = CaesarWidgets.s(34.0f);
        ImGui.setCursorPos(f, f3);
        if (CaesarWidgets.chipButton("##resethudlayout", "Reset positions & sizes", f2, f4, false)) {
            HudLayoutStore.getInstance().resetToDefaults(ImGui.getIO().getDisplaySizeX(), ImGui.getIO().getDisplaySizeY());
            this.showHudMessage("HUD layout reset", false);
        }
        ImGui.setCursorPos(0.0f, f3 + f4);
        this.sectionLabel("Share", f);
        this.renderHudThemeActions(f, f2);
    }

    private void renderHudElementOptions(String string, float f, float f2) {
        Surface surface;
        RadarModule radarModule;
        RegionMapModule regionMapModule;
        HudModule hudModule;
        List<Setting> list;
        ClientModule clientModule = ClickGuiRenderer.hudModule();
        if (clientModule instanceof HudModule && !(list = (hudModule = (HudModule)clientModule).elementSettings(string)).isEmpty()) {
            this.sectionLabel(ClickGuiRenderer.hudOptionsTitle(string), f);
            this.settingRows(f, f2, list.toArray(new Setting[0]));
        }
        if ("region_map".equals(string) && (regionMapModule = ModuleRegistry.get(RegionMapModule.class)) != null) {
            this.renderInlineModuleToggle(regionMapModule, f, f2);
            this.sectionLabel("Settings", f);
            this.settingRows(f, f2, regionMapModule.settings().toArray(new Setting[0]));
        }
        ClientModule clientModule2 = "radar".equals(string) ? ModuleRegistry.get(RadarModule.class) : (radarModule = "hotkeys".equals(string) ? ModuleRegistry.get(HotkeysModule.class) : null);
        if (radarModule != null) {
            this.renderInlineModuleToggle(radarModule, f, f2);
            if (!radarModule.settings().isEmpty()) {
                this.sectionLabel("Settings", f);
                this.settingRows(f, f2, radarModule.settings().toArray(new Setting[0]));
            }
        }
        if ((surface = HudTheme.get().forElementId(string)) != null) {
            this.renderSurfaceOptions(surface, f, f2);
        }
    }

    private static String hudOptionsTitle(String string) {
        return switch (string) {
            case "toggle_toasts" -> "Style";
            case "target_card", "armor_status", "item_cooldowns" -> "Options";
            default -> "Show";
        };
    }

    private void renderInlineModuleToggle(ClientModule clientModule, float f, float f2) {
        float f3 = CaesarWidgets.s(46.0f);
        float f4 = this.rowStart(f, f2);
        ClickGuiRenderer.rowLabel("Active", f, f4, f3);
        float f5 = CaesarWidgets.s(40.0f);
        float f6 = CaesarWidgets.s(22.0f);
        ImGui.setCursorPos(f + f2 - f5, f4 + (f3 - f6) * 0.5f);
        float f7 = ImGui.getCursorScreenPosX();
        float f8 = ImGui.getCursorScreenPosY();
        if (ImGui.invisibleButton("##active", f5, f6)) {
            clientModule.toggle();
        }
        CaesarWidgets.drawSwitch(ImGui.getWindowDrawList(), f7, f8, f5, f6, CaesarWidgets.animate(ImGui.getItemID(), clientModule.isEnabled(), 16.0f));
        ImGui.setCursorPos(0.0f, f4 + f3);
    }

    private void renderHudThemeActions(float f, float f2) {
        HudTheme hudTheme = HudTheme.get();
        float f3 = CaesarWidgets.s(8.0f);
        float f4 = CaesarWidgets.s(34.0f);
        float f5 = (f2 - f3 * 2.0f) / 3.0f;
        float f6 = ImGui.getCursorPosY() + CaesarWidgets.s(6.0f);
        ImGui.setCursorPos(f, f6);
        if (CaesarWidgets.chipButton("##copyhudtheme", "Copy theme", f5, f4, false)) {
            class_310.method_1551().field_1774.method_1455(hudTheme.exportString());
            this.showHudMessage("HUD theme copied to the clipboard", false);
        }
        ImGui.setCursorPos(f + f5 + f3, f6);
        if (CaesarWidgets.chipButton("##pastehudtheme", "Paste theme", f5, f4, false)) {
            boolean bl = hudTheme.importString(class_310.method_1551().field_1774.method_1460());
            this.showHudMessage(bl ? "HUD theme applied from the clipboard" : "The clipboard doesn't contain a Caesar HUD theme", !bl);
        }
        ImGui.setCursorPos(f + (f5 + f3) * 2.0f, f6);
        if (CaesarWidgets.chipButton("##resethudtheme", "Reset", f5, f4, false)) {
            hudTheme.resetToDefaults();
            this.showHudMessage("HUD theme reset to the defaults", false);
        }
        ImGui.setCursorPos(0.0f, f6 + f4);
    }

    private void showHudMessage(String string, boolean bl) {
        this.hudMessage = string;
        this.hudMessageError = bl;
        this.hudMessageAt = System.nanoTime();
    }

    private void selectHudElement(String string) {
        if (Objects.equals(string, this.hudElementId)) {
            return;
        }
        this.hudElementId = string;
        this.focusHudInspector = true;
    }

    private void highlightHudElements() {
        HudLayoutStore.HudElementState hudElementState;
        if (AndroidSystemPicker.blocksEditor()) {
            return;
        }
        float f = ImGui.getIO().getMousePosX();
        float f2 = ImGui.getIO().getMousePosY();
        boolean bl = HudRenderer.getInstance().isDragging();
        HudLayoutStore.HudElementState object2 = null;
        if (!bl && !ClickGuiRenderer.hudStudioBlocked()) {
            for (HudLayoutStore.HudElementState object3 : HudLayoutStore.getInstance().orderedElements()) {
                if (!object3.positioned || !ClickGuiRenderer.contains(new float[]{object3.x, object3.y, object3.width, object3.height}, f, f2)) continue;
                object2 = object3;
            }
        }
        ImDrawList imDrawList = ImGui.getBackgroundDrawList();
        if (this.hudElementId != null && (hudElementState = ClickGuiRenderer.findHudElementState(this.hudElementId)) != null) {
            this.outlineHudElement(imDrawList, hudElementState, CaesarWidgets.withAlpha(GuiPalette.accent(), 0.8f));
        }
        if (object2 == null) {
            return;
        }
        if (!object2.id.equals(this.hudElementId)) {
            this.outlineHudElement(imDrawList, object2, -2130706433);
        }
        ImDrawList imDrawList2 = ImGui.getForegroundDrawList();
        Surface surface = HudTheme.get().forElementId(object2.id);
        String string = surface != null ? surface.label : HudRenderer.editorLabel(object2.id);
        String string2 = string + "  \u00b7  click to edit, drag to move, scroll to resize";
        ImFont imFont = ImGuiManager.getInstance().smallFont();
        float f3 = CaesarWidgets.textWidth(imFont, string2) + CaesarWidgets.s(18.0f);
        float f4 = CaesarWidgets.lineHeight(imFont) + CaesarWidgets.s(10.0f);
        float f5 = Math.min(f + CaesarWidgets.s(14.0f), ImGui.getIO().getDisplaySizeX() - f3 - CaesarWidgets.s(4.0f));
        float f6 = Math.min(f2 + CaesarWidgets.s(18.0f), ImGui.getIO().getDisplaySizeY() - f4 - CaesarWidgets.s(4.0f));
        imDrawList2.addRectFilled(f5, f6, f5 + f3, f6 + f4, GuiPalette.accent(), f4 * 0.5f);
        CaesarWidgets.text(imDrawList2, imFont, f5 + CaesarWidgets.s(9.0f), f6 + CaesarWidgets.s(5.0f), -1, string2);
        if (ImGui.isMouseClicked(0) || ImGui.isMouseClicked(1)) {
            this.selectHudElement(object2.id);
        }
    }

    private void outlineHudElement(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, int n) {
        float f = CaesarWidgets.s(3.0f);
        float f2 = HudRenderer.hudRounding() * HudRenderer.scaleOf(hudElementState);
        imDrawList.addRect(hudElementState.x - f, hudElementState.y - f, hudElementState.x + hudElementState.width + f, hudElementState.y + hudElementState.height + f, n, f2 + f, 0, CaesarWidgets.s(1.5f));
    }

    private static HudLayoutStore.HudElementState findHudElementState(String string) {
        for (HudLayoutStore.HudElementState hudElementState : HudLayoutStore.getInstance().orderedElements()) {
            if (!hudElementState.id.equals(string)) continue;
            return hudElementState;
        }
        return null;
    }

    private void openColorPicker(ClientModule clientModule, ColorSetting colorSetting) {
        this.activeColorModule = clientModule;
        this.activeColorSetting = colorSetting;
        this.colorPickerOpen.set(true);
    }

    private void renderColorPickerWindow() {
        if (this.activeColorSetting == null) {
            return;
        }
        if (!this.colorPickerOpen.get()) {
            this.activeColorSetting = null;
            this.activeColorModule = null;
            return;
        }
        ImGui.setNextWindowSize(270.0f, 330.0f, 4);
        ImGui.setNextWindowPos(260.0f, 90.0f, 4);
        int n = 352;
        String string = this.activeColorModule != null ? this.activeColorModule.name() + " / " : "";
        String string2 = string;
        if (ImGui.begin("Color - " + string + this.activeColorSetting.name() + "##color_picker", this.colorPickerOpen, n)) {
            int n2 = 135593984;
            if (ImGui.colorPicker4("##picker", this.activeColorSetting.value(), n2)) {
                this.activeColorSetting.notifyChanged();
            }
            ImGui.setNextItemWidth(240.0f);
            if (ImGui.colorEdit4("RGBA", this.activeColorSetting.value(), n2)) {
                this.activeColorSetting.notifyChanged();
            }
            if (ImGui.button("Close", 80.0f, 22.0f)) {
                this.activeColorSetting.notifyChanged();
                this.colorPickerOpen.set(false);
            }
        }
        ImGui.end();
        if (!this.colorPickerOpen.get()) {
            this.activeColorSetting = null;
            this.activeColorModule = null;
        }
    }

    private void renderItemColorPaletteWindow() {
        if (!this.itemColorWindowOpen || this.activeItemColorPalette == null) {
            return;
        }
        float f = Math.max(ImGui.getIO().getDeltaTime(), 0.001f);
        ImGui.setNextWindowSize(340.0f, 500.0f, 4);
        ImGui.setNextWindowPos(340.0f, 100.0f, 4);
        int n = 288;
        boolean bl = ImGui.begin("Item Colors##icpalette", n);
        if (!bl) {
            ImGui.end();
            if (this.activeItemColorPalette != null) {
                this.activeItemColorPalette.notifyChanged();
            }
            this.itemColorWindowOpen = false;
            return;
        }
        ImGui.text("Default:");
        ImGui.sameLine();
        int n2 = 131648;
        if (ImGui.colorButton("##icdefcol", this.activeItemColorPalette.defaultColor(), n2, 42.0f, 16.0f)) {
            this.editingItemDefaultColor = true;
            this.activeItemColorEntry = null;
            this.itemColorPickerOpen.set(true);
        }
        ImGui.separator();
        ImGui.text("Search:");
        ImGui.sameLine();
        ImGui.setNextItemWidth(200.0f);
        ImGui.inputText("##icsearch", this.itemSearchBuf);
        String string = this.itemSearchBuf.get().toLowerCase().trim();
        ImGui.separator();
        ImGui.beginChild("##iclist", 0.0f, 360.0f, false, 0);
        for (ItemColorListSetting.ItemEntry itemEntry : this.activeItemColorPalette.entries()) {
            boolean bl2 = string.isEmpty() || itemEntry.displayName().toLowerCase().contains(string) || itemEntry.id().toLowerCase().contains(string);
            boolean bl3 = bl2;
            if (!bl2) continue;
            float f2 = ImGui.getCursorPosY();
            float f3 = 22.0f;
            float f4 = ImGui.getContentRegionAvailX();
            ImGui.setCursorPos(4.0f, f2 + (f3 - 16.0f) * 0.5f);
            ImGui.pushID(itemEntry.id() + "_ictog");
            this.renderItemEntryToggle(this.activeItemColorPalette, itemEntry, f);
            ImGui.popID();
            float f5 = ImGui.getTextLineHeight();
            ImGui.setCursorPos(24.0f, f2 + (f3 - f5) * 0.5f);
            ImGui.textUnformatted(itemEntry.displayName());
            float f6 = f4 - 46.0f;
            if (f6 < 96.0f) {
                f6 = 96.0f;
            }
            ImGui.setCursorPos(f6, f2 + (f3 - 16.0f) * 0.5f);
            int n3 = 131648;
            ImGui.pushID(itemEntry.id() + "_iccol");
            if (ImGui.colorButton("##ic", itemEntry.color(), n3, 42.0f, 16.0f)) {
                this.activeItemColorEntry = itemEntry;
                this.editingItemDefaultColor = false;
                this.itemColorPickerOpen.set(true);
            }
            ImGui.popID();
            ImGui.setCursorPosY(f2 + f3 + 2.0f);
        }
        ImGui.endChild();
        ImGui.separator();
        if (ImGui.button("Close##icclose", 80.0f, 22.0f)) {
            this.activeItemColorPalette.notifyChanged();
            this.itemColorWindowOpen = false;
            this.activeItemColorPalette = null;
        }
        ImGui.end();
        this.renderItemColorPicker();
    }

    private void renderItemColorPicker() {
        String string;
        float[] fArray;
        if (!this.itemColorPickerOpen.get()) {
            this.activeItemColorEntry = null;
            this.editingItemDefaultColor = false;
            return;
        }
        if (this.activeItemColorEntry == null && !this.editingItemDefaultColor) {
            this.itemColorPickerOpen.set(false);
            return;
        }
        if (this.editingItemDefaultColor && this.activeItemColorPalette != null) {
            fArray = this.activeItemColorPalette.defaultColor();
            string = "Default Color";
        } else {
            fArray = this.activeItemColorEntry.color();
            string = this.activeItemColorEntry.displayName();
        }
        ImGui.setNextWindowSize(270.0f, 330.0f, 4);
        ImGui.setNextWindowPos(700.0f, 100.0f, 4);
        int n = 352;
        if (ImGui.begin("Item Color - " + string, this.itemColorPickerOpen, n)) {
            int n2 = 135593984;
            ImGui.colorPicker4("##icpicker", fArray, n2);
            ImGui.setNextItemWidth(240.0f);
            if (ImGui.colorEdit4("RGBA##icce", fArray, n2) && this.activeItemColorPalette != null) {
                this.activeItemColorPalette.notifyChanged();
            }
            if (ImGui.button("Close##iccp", 80.0f, 22.0f)) {
                if (this.activeItemColorPalette != null) {
                    this.activeItemColorPalette.notifyChanged();
                }
                this.itemColorPickerOpen.set(false);
                this.activeItemColorEntry = null;
                this.editingItemDefaultColor = false;
            }
        }
        ImGui.end();
        if (!this.itemColorPickerOpen.get()) {
            this.activeItemColorEntry = null;
            this.editingItemDefaultColor = false;
        }
    }

    private void renderItemEntryToggle(ItemColorListSetting itemColorListSetting, ItemColorListSetting.ItemEntry itemEntry, float f) {
        float f2 = 16.0f;
        float f3 = 16.0f;
        float f4 = ImGui.getCursorScreenPosX();
        float f5 = ImGui.getCursorScreenPosY();
        if (ImGui.invisibleButton("##ietog", 16.0f, 16.0f)) {
            itemEntry.enabled().set(!itemEntry.enabled().get());
            itemColorListSetting.notifyChanged();
        }
        float f6 = itemEntry.enabled().get() ? 1.0f : 0.0f;
        float f7 = this.itemEntryTogAnim.getOrDefault(itemEntry, Float.valueOf(f6)).floatValue();
        f7 = ClickGuiRenderer.smooth(f7, f6, f, 14.0f);
        this.itemEntryTogAnim.put(itemEntry, Float.valueOf(f7));
        ClickGuiRenderer.drawCheck(f4, f5, f7, GuiPalette.accent());
    }

    private void renderSetting(ClientModule clientModule, Setting setting, float f, float f2) {
        StringListSetting stringListSetting;
        StringSetting stringSetting;
        StringSetting stringSetting2;
        StringSetting stringSetting3;
        float f3 = CaesarWidgets.s(46.0f);
        float f4 = this.rowStart(f, f2);
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        if (setting instanceof BooleanSetting) {
            float f5;
            BooleanSetting booleanSetting = (BooleanSetting)setting;
            ImGui.setCursorPos(f, f4);
            float f6 = ImGui.getCursorScreenPosX();
            float f7 = ImGui.getCursorScreenPosY();
            if (ImGui.invisibleButton("##row", f2, f3)) {
                booleanSetting.set(!booleanSetting.get());
            }
            float f8 = CaesarWidgets.animate(ImGui.getItemID(), ImGui.isItemHovered(), 18.0f);
            if (f5 > 0.01f) {
                imDrawList.addRectFilled(f6 - CaesarWidgets.s(10.0f), f7 + CaesarWidgets.s(3.0f), f6 + f2 + CaesarWidgets.s(10.0f), f7 + f3 - CaesarWidgets.s(3.0f), CaesarWidgets.c(CaesarWidgets.withAlpha(0xAFFFFFF, f8)), CaesarWidgets.s(10.0f));
            }
            ClickGuiRenderer.rowLabel(setting.name(), f, f4, f3);
            float f9 = CaesarWidgets.s(40.0f);
            float f10 = CaesarWidgets.s(22.0f);
            CaesarWidgets.drawSwitch(imDrawList, f6 + f2 - f9, f7 + (f3 - f10) * 0.5f, f9, f10, CaesarWidgets.animate(ImGui.getID("##switch"), booleanSetting.get(), 16.0f));
        } else if (setting instanceof NumberSetting) {
            NumberSetting numberSetting = (NumberSetting)setting;
            f3 = CaesarWidgets.s(64.0f);
            ImGui.setCursorPos(f, f4 + CaesarWidgets.s(10.0f));
            ImGui.textUnformatted(setting.name());
            ImFont imFont = ImGuiManager.getInstance().smallFont();
            String string = numberSetting.formatted();
            float f11 = CaesarWidgets.textWidth(imFont, string);
            float f12 = f11 + CaesarWidgets.s(16.0f);
            float f13 = CaesarWidgets.lineHeight(imFont) + CaesarWidgets.s(8.0f);
            float f14 = ImGui.getWindowPosX();
            float f15 = ImGui.getWindowPosY() - ImGui.getScrollY();
            float f16 = f14 + f + f2 - f12;
            float f17 = f15 + f4 + CaesarWidgets.s(8.0f);
            imDrawList.addRectFilled(f16, f17, f16 + f12, f17 + f13, CaesarWidgets.c(-13226454), f13 * 0.5f);
            CaesarWidgets.text(imDrawList, imFont, f16 + CaesarWidgets.s(8.0f), f17 + CaesarWidgets.s(4.0f), -461582, string);
            ImGui.setCursorPos(f - CaesarWidgets.s(7.0f), f4 + CaesarWidgets.s(36.0f));
            if (CaesarWidgets.sliderFloat("##v", numberSetting.value(), numberSetting.min(), numberSetting.max(), f2 + CaesarWidgets.s(14.0f), numberSetting::snap)) {
                numberSetting.notifyChanged();
            }
        } else if (setting instanceof ModeSetting) {
            ModeSetting modeSetting = (ModeSetting)setting;
            ClickGuiRenderer.rowLabel(setting.name(), f, f4, f3);
            float f18 = 0.0f;
            for (String string : modeSetting.modes()) {
                f18 = Math.max(f18, ImGui.calcTextSize((String)string).x);
            }
            float f19 = Math.min(f2 * 0.6f, Math.max(CaesarWidgets.s(120.0f), f18 + CaesarWidgets.s(44.0f)));
            float f20 = CaesarWidgets.s(30.0f);
            ImGui.setCursorPos(f + f2 - f19, f4 + (f3 - f20) * 0.5f);
            int n = CaesarWidgets.dropdown("##mode", modeSetting.get(), modeSetting.modes(), f19, f20);
            if (n >= 0) {
                modeSetting.set(modeSetting.modes().get(n));
            }
        } else if (setting instanceof ColorSetting) {
            ColorSetting colorSetting = (ColorSetting)setting;
            ClickGuiRenderer.rowLabel(setting.name(), f, f4, f3);
            float f21 = CaesarWidgets.s(44.0f);
            float f22 = CaesarWidgets.s(24.0f);
            ImGui.setCursorPos(f + f2 - f21, f4 + (f3 - f22) * 0.5f);
            float f23 = ImGui.getCursorScreenPosX();
            float f24 = ImGui.getCursorScreenPosY();
            if (ImGui.invisibleButton("##color", f21, f22)) {
                this.openColorPicker(clientModule, colorSetting);
            }
            boolean bl = ImGui.isItemHovered();
            float[] fArray = colorSetting.value();
            int n = (int)(fArray[0] * 255.0f) & 0xFF;
            int n2 = (int)(fArray[1] * 255.0f) & 0xFF;
            int n3 = (int)(fArray[2] * 255.0f) & 0xFF;
            int n4 = fArray.length > 3 ? (int)(fArray[3] * 255.0f) & 0xFF : 255;
            imDrawList.addRectFilled(f23, f24, f23 + f21, f24 + f22, CaesarWidgets.c(-13226454), CaesarWidgets.s(7.0f));
            imDrawList.addRectFilled(f23, f24, f23 + f21, f24 + f22, CaesarWidgets.c(n4 << 24 | n3 << 16 | n2 << 8 | n), CaesarWidgets.s(7.0f));
            imDrawList.addRect(f23, f24, f23 + f21, f24 + f22, CaesarWidgets.c(bl ? 0x66FFFFFF : 0x26FFFFFF), CaesarWidgets.s(7.0f), 0, 1.0f);
            if (bl) {
                ClickGuiRenderer.showTooltip(String.format("#%02X%02X%02X", n, n2, n3));
            }
        } else if (setting instanceof KeySetting) {
            KeySetting keySetting = (KeySetting)setting;
            boolean bl = this.listeningKeySetting == keySetting;
            boolean bl2 = bl;
            if (bl) {
                if (this.listeningKeyFirstFrame) {
                    this.listeningKeyFirstFrame = false;
                } else {
                    int n = ClickGuiRenderer.scanPressedKey();
                    if (n == 256) {
                        keySetting.setValue(-1);
                        this.listeningKeySetting = null;
                        bl = false;
                    } else if (n != -1) {
                        keySetting.setValue(n);
                        this.listeningKeySetting = null;
                        bl = false;
                    }
                }
            }
            ClickGuiRenderer.rowLabel(setting.name(), f, f4, f3);
            float f25 = CaesarWidgets.s(96.0f);
            float f26 = CaesarWidgets.s(30.0f);
            String string = bl ? "Press a key..." : (keySetting.value() == -1 ? "None" : ClickGuiRenderer.keyName(keySetting.value()));
            ImGui.setCursorPos(f + f2 - f25, f4 + (f3 - f26) * 0.5f);
            if (CaesarWidgets.chipButton("##keyval", string, f25, f26, bl)) {
                if (bl) {
                    this.listeningKeySetting = null;
                } else {
                    this.listeningKeySetting = keySetting;
                    this.listeningKeyFirstFrame = true;
                    this.listeningModule = null;
                    this.listeningFirstFrame = false;
                }
            }
        } else if (setting instanceof StringSetting && !(stringSetting3 = (StringSetting)setting).presets().isEmpty()) {
            f3 = this.itemPickers.renderPresets(clientModule, stringSetting3, f, f2, f4);
        } else if (setting instanceof StringSetting && (stringSetting2 = (StringSetting)setting).isItemPicker()) {
            f3 = this.itemPickers.renderItem(clientModule, stringSetting2, f, f2, f4);
        } else if (setting instanceof StringSetting && (stringSetting = (StringSetting)setting).enchantItem() != null) {
            f3 = this.itemPickers.renderEnchants(clientModule, stringSetting, f, f2, f4);
        } else if (setting instanceof StringSetting) {
            StringSetting stringSetting4 = (StringSetting)setting;
            ImGui.setCursorPos(f, f4 + CaesarWidgets.s(10.0f));
            ImGui.textUnformatted(setting.name());
            ImGui.setCursorPos(f, f4 + CaesarWidgets.s(34.0f));
            ImGui.pushStyleVar(11, CaesarWidgets.s(12.0f), CaesarWidgets.s(8.0f));
            ImGui.setNextItemWidth(f2);
            boolean bl = stringSetting4.hint() != null ? ImGui.inputTextWithHint("##str", stringSetting4.hint(), stringSetting4.getImString()) : ImGui.inputText("##str", stringSetting4.getImString());
            boolean bl3 = bl;
            if (bl) {
                stringSetting4.notifyChanged();
            }
            ImGui.popStyleVar();
            f3 = CaesarWidgets.s(34.0f) + ImGui.getTextLineHeight() + CaesarWidgets.s(16.0f) + CaesarWidgets.s(12.0f);
        } else if (setting instanceof StringListSetting && (stringListSetting = (StringListSetting)setting).isItemPicker()) {
            f3 = this.itemPickers.renderList(clientModule, stringListSetting, f, f2, f4);
        } else if (setting instanceof StringListSetting) {
            StringListSetting stringListSetting2 = (StringListSetting)setting;
            f3 = ClickGuiRenderer.renderStringList(stringListSetting2, f, f2, f4);
        } else if (setting instanceof ActionSetting) {
            ActionSetting actionSetting = (ActionSetting)setting;
            float f27 = CaesarWidgets.s(36.0f);
            ImGui.setCursorPos(f, f4 + (f3 + CaesarWidgets.s(6.0f) - f27) * 0.5f);
            if (CaesarWidgets.chipButton("##action", setting.name(), f2, f27, false)) {
                actionSetting.run();
            }
            f3 += CaesarWidgets.s(6.0f);
        } else if (setting instanceof BlockColorListSetting) {
            BlockColorListSetting blockColorListSetting = (BlockColorListSetting)setting;
            f3 = this.blockLists.render(clientModule, blockColorListSetting, f, f2, f4);
        } else if (setting instanceof ItemColorListSetting) {
            ItemColorListSetting itemColorListSetting = (ItemColorListSetting)setting;
            long l = itemColorListSetting.entries().stream().filter(itemEntry -> itemEntry.enabled().get()).count();
            if (ClickGuiRenderer.listChip(setting.name(), "Edit (" + l + ")", f, f2, f4, f3)) {
                this.activeItemColorPalette = itemColorListSetting;
                this.itemColorWindowOpen = true;
                this.activeItemColorEntry = null;
                this.editingItemDefaultColor = false;
            }
        }
        if (!(setting instanceof ActionSetting)) {
            this.renderResetAffordance(setting, f, f2, f4, f3);
        }
        ImGui.setCursorPos(0.0f, f4 + f3);
    }

    private void renderResetAffordance(Setting setting, float f, float f2, float f3, float f4) {
        float f5;
        float f6;
        if (this.tab == Tab.THEME) {
            return;
        }
        boolean bl = !setting.isDefault();
        float f7 = ImGui.getWindowPosX();
        float f8 = ImGui.getWindowPosY() - ImGui.getScrollY();
        boolean bl2 = setting instanceof NumberSetting || setting instanceof StringSetting || setting instanceof StringListSetting || setting instanceof BlockColorListSetting;
        float f9 = bl2 ? f3 + CaesarWidgets.s(10.0f) + ImGui.getTextLineHeight() * 0.5f : f3 + f4 * 0.5f;
        float f10 = f9;
        if (bl) {
            f6 = f7 + f - CaesarWidgets.s(11.0f);
            f5 = f8 + f9;
            float f11 = CaesarWidgets.s(3.0f);
            ImGui.getWindowDrawList().addCircleFilled(f6, f5, f11, CaesarWidgets.c(GuiPalette.accent()), 12);
            if (ImGui.isMouseHoveringRect(f6 - f11 * 2.0f, f5 - f11 * 2.0f, f6 + f11 * 2.0f, f5 + f11 * 2.0f)) {
                ClickGuiRenderer.showTooltip("Modified - right-click the row to reset");
            }
        }
        f6 = f7 + f - CaesarWidgets.s(10.0f);
        f5 = f8 + f3;
        if (ImGui.isWindowHovered() && ImGui.isMouseClicked(1) && ImGui.isMouseHoveringRect(f6, f5, f6 + f2 + CaesarWidgets.s(20.0f), f5 + f4)) {
            ImGui.openPopup("##setting_ctx");
        }
        ImGui.pushStyleVar(2, CaesarWidgets.s(6.0f), CaesarWidgets.s(6.0f));
        if (ImGui.beginPopup("##setting_ctx")) {
            ImGui.textDisabled(setting.name());
            ImGui.separator();
            if (bl) {
                if (ImGui.selectable("Reset to default")) {
                    setting.resetToDefault();
                }
            } else {
                ImGui.textDisabled("Already at default");
            }
            ImGui.endPopup();
        }
        ImGui.popStyleVar();
    }

    private static float renderStringList(StringListSetting stringListSetting, float f, float f2, float f3) {
        float f4;
        ImGui.setCursorPos(f, f3 + CaesarWidgets.s(10.0f));
        ImGui.textUnformatted(stringListSetting.name());
        float f5 = f3 + CaesarWidgets.s(34.0f);
        float f6 = CaesarWidgets.s(6.0f);
        float f7 = f4 = ImGui.getTextLineHeight() + CaesarWidgets.s(16.0f);
        int n = -1;
        ImGui.pushStyleVar(11, CaesarWidgets.s(12.0f), CaesarWidgets.s(8.0f));
        for (int i = 0; i < stringListSetting.size(); ++i) {
            ImGui.pushID(i);
            ImGui.setCursorPos(f, f5);
            ImGui.setNextItemWidth(f2 - f7 - f6);
            if (ImGui.inputText("##entry", stringListSetting.entry(i))) {
                stringListSetting.edited();
            }
            ImGui.setCursorPos(f + f2 - f7, f5);
            if (CaesarWidgets.chipButton("##remove", "x", f7, f4, false)) {
                n = i;
            }
            ImGui.popID();
            f5 += f4 + f6;
        }
        ImGui.popStyleVar();
        if (n >= 0) {
            stringListSetting.remove(n);
        }
        if (stringListSetting.canAdd()) {
            float f8 = CaesarWidgets.s(30.0f);
            ImGui.setCursorPos(f, f5);
            if (CaesarWidgets.chipButton("##add", "+ Add", f2, f8, false)) {
                stringListSetting.add();
            }
            f5 += f8;
        }
        return f5 - f3 + CaesarWidgets.s(12.0f);
    }

    private static boolean listChip(String string, String string2, float f, float f2, float f3, float f4) {
        ClickGuiRenderer.rowLabel(string, f, f3, f4);
        float f5 = Math.max(CaesarWidgets.s(96.0f), ImGui.calcTextSize((String)string2).x + CaesarWidgets.s(28.0f));
        float f6 = CaesarWidgets.s(30.0f);
        ImGui.setCursorPos(f + f2 - f5, f3 + (f4 - f6) * 0.5f);
        return CaesarWidgets.chipButton("##listedit", string2, f5, f6, false);
    }

    public static void applyTheme() {
        int n;
        ImGui.pushStyleVar(3, CaesarWidgets.s(10.0f));
        ImGui.pushStyleVar(12, CaesarWidgets.s(8.0f));
        ImGui.pushStyleVar(9, CaesarWidgets.s(10.0f));
        ImGui.pushStyleVar(21, CaesarWidgets.s(6.0f));
        ImGui.pushStyleVar(2, CaesarWidgets.s(10.0f), CaesarWidgets.s(10.0f));
        ImGui.pushStyleVar(11, CaesarWidgets.s(10.0f), CaesarWidgets.s(6.0f));
        ImGui.pushStyleVar(14, CaesarWidgets.s(8.0f), CaesarWidgets.s(6.0f));
        ImGui.pushStyleVar(4, 0.0f);
        ImGui.pushStyleVar(10, 1.0f);
        ImGui.pushStyleVar(18, CaesarWidgets.s(6.0f));
        ImGui.pushStyleVar(19, CaesarWidgets.s(3.0f));
        for (n = 0; n < THEME_COLORS.length; n += 2) {
            ImGui.pushStyleColor(THEME_COLORS[n], THEME_COLORS[n + 1]);
        }
        n = GuiPalette.accent();
        int n2 = GuiPalette.cardBg();
        ImGui.pushStyleColor(2, GuiPalette.panelBg());
        ImGui.pushStyleColor(10, n2);
        ImGui.pushStyleColor(11, n2);
        ImGui.pushStyleColor(12, n2);
        ImGui.pushStyleColor(18, n);
        ImGui.pushStyleColor(19, n);
        ImGui.pushStyleColor(20, n);
        ImGui.pushStyleColor(23, n);
        ImGui.pushStyleColor(26, n);
        ImGui.pushStyleColor(51, CaesarWidgets.withAlpha(n, 0.4f));
    }

    public static void removeTheme() {
        ImGui.popStyleColor(THEME_COLORS.length / 2 + 10);
        ImGui.popStyleVar(11);
    }

    public static boolean pushFont(ImFont imFont) {
        if (imFont == null) {
            return false;
        }
        ImGui.pushFont(imFont);
        return true;
    }

    private static /* synthetic */ float[] lambda$renderConfigCard$5(String string) {
        return new float[2];
    }

    static {
        SCROLLBAR_HOVERED = new ImBoolean();
        SCROLLBAR_HELD = new ImBoolean();
    }

    @Environment(value=EnvType.CLIENT)
    private static enum Tab {
        MODULES("Modules", "Toggle and tune"),
        HUD("HUD", "Overlay studio"),
        THEME("Theme", "Colours and panels"),
        CONFIG("Config", "Profiles and codes"),
        FRIENDS("Friends", "Your allies");

        final String label;
        final String caption;

        private Tab(String string2, String string3) {
            this.label = string2;
            this.caption = string3;
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record CategoryPanel(ModuleCategory category, String id, String rowsId) {
    }
}
