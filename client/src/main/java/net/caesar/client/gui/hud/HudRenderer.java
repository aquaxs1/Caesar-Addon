/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.hud;

import com.mojang.blaze3d.textures.GpuTexture;
import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImFontGlyph;
import imgui.ImGui;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.nio.ByteBuffer;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import net.caesar.client.config.HudTheme;
import net.caesar.client.config.Surface;
import net.caesar.client.gui.clickgui.CaesarTheme;
import net.caesar.client.gui.clickgui.CaesarWidgets;
import net.caesar.client.gui.clickgui.ClickGuiRenderer;
import net.caesar.client.gui.clickgui.GuiPalette;
import net.caesar.client.gui.clickgui.StableWidth;
import net.caesar.client.gui.clickgui.SurfaceBackground;
import net.caesar.client.gui.clickgui.ThemeImages;
import net.caesar.client.gui.hud.ArmorStatus;
import net.caesar.client.gui.hud.CooldownTray;
import net.caesar.client.gui.hud.HudChrome;
import net.caesar.client.gui.hud.HudEditorScreen;
import net.caesar.client.gui.hud.HudEmblem;
import net.caesar.client.gui.hud.HudLayoutStore;
import net.caesar.client.gui.hud.ModuleListRows;
import net.caesar.client.gui.hud.RegionMapRenderer;
import net.caesar.client.gui.hud.TargetCard;
import net.caesar.client.gui.icons.GameIcons;
import net.caesar.client.gui.screen.ImGuiScreen;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.mixin.AccessorHudToastInstance;
import net.caesar.client.mixin.AccessorHudToastManager;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.HudOverlayProvider;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.ModuleRevision;
import net.caesar.client.module.impl.client.HotkeysModule;
import net.caesar.client.module.impl.client.HudModule;
import net.caesar.client.module.impl.client.RadarModule;
import net.caesar.client.module.impl.client.RegionMapModule;
import net.caesar.client.module.impl.client.SpotifyHudModule;
import net.caesar.client.module.impl.misc.client.NameProtectModule;
import net.caesar.client.module.impl.misc.donut.AntiVanishModule;
import net.caesar.client.module.impl.misc.donut.StaffListModule;
import net.caesar.client.util.spotify.AlbumArt;
import net.caesar.client.util.spotify.DisplayText;
import net.caesar.client.util.spotify.Lyrics;
import net.caesar.client.util.spotify.NowPlaying;
import net.caesar.client.util.spotify.PlaybackClock;
import net.caesar.client.util.spotify.SpotifyWindow;
import net.caesar.client.util.spotify.SyncedLyrics;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1041;
import net.minecraft.class_1068;
import net.minecraft.class_1074;
import net.minecraft.class_10868;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1937;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_368;
import net.minecraft.class_408;
import net.minecraft.class_634;
import net.minecraft.class_640;
import net.minecraft.class_642;
import net.minecraft.class_6880;
import net.minecraft.class_742;
import net.minecraft.class_746;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

@Environment(value=EnvType.CLIENT)
public final class HudRenderer {
    private static final HudRenderer INSTANCE = new HudRenderer();
    private static final float CAP_H = 28.0f;
    private static final float PAD_X = 12.0f;
    private static final float GAP_UNIT = 4.0f;
    private static final float GAP_DIV = 10.0f;
    private static final float DIV_H = 12.0f;
    private static final float EMBLEM_H = 24.0f;
    static final float ANIM_SPEED = 12.0f;
    private static final float WIDTH_SPEED = 16.0f;
    private static final float INTRO_DURATION = 0.36f;
    private static final float INTRO_STAGGER = 0.04f;
    private static final float INTRO_SLIDE = 6.0f;
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String MINUS = "\u2212";
    private static final String INFINITY = "\u221e";
    private static final String[] SECONDS = (String[])IntStream.range(0, 60).mapToObj(n -> String.format(":%02d", n)).toArray(String[]::new);
    private final HudLayoutStore layout = HudLayoutStore.getInstance();
    private final ModuleListRows moduleRows = new ModuleListRows();
    private final TargetCard targetCard = new TargetCard();
    private final ArmorStatus armorStatus = new ArmorStatus();
    private final CooldownTray cooldownTray = new CooldownTray();
    private final Map<String, Int2ObjectOpenHashMap<StableWidth>> slots = new HashMap<String, Int2ObjectOpenHashMap<StableWidth>>();
    private int slotCount;
    private float moduleListW;
    private float toastShift;
    private boolean layoutDirty;
    private long lastWheelNanos;
    private final HudModule hudModule;
    private final RegionMapModule regionMapModule;
    private final RadarModule radarModule;
    private float introTime;
    private boolean hudVisibleLastFrame;
    private String draggingId;
    private float dragOffsetX;
    private static final SpotifyWindow.MediaKey[] SPOTIFY_BUTTONS = new SpotifyWindow.MediaKey[]{SpotifyWindow.MediaKey.PREVIOUS, SpotifyWindow.MediaKey.PLAY_PAUSE, SpotifyWindow.MediaKey.NEXT};
    private final float[] spotifyButtons = new float[12];
    private boolean spotifyButtonsShown;
    private boolean spotifyButtonsDrawn;
    private boolean chatInput;
    private float dragOffsetY;
    private Float snapGuideX;
    private Float snapGuideY;
    private static int studioFrame = -2;
    private static final float HIDDEN_ALPHA = 0.35f;
    private long infoSecond = Long.MIN_VALUE;
    private int infoFps = -1;
    private int infoPing = -1;
    private List<InfoItem> infoItems = List.of();
    private static final float ROWS_RADIUS = 6.0f;
    private static final int ROWS_SHADOW_LAYERS = 3;
    private static final int ROWS_TEXT = -1;
    private static final float COORD_ROW_H = 20.0f;
    private static final float COORD_PAD = 7.0f;
    private static final float COORD_ICON = 16.0f;
    private static final float COORD_GAP_ICON = 8.0f;
    private static final float COORD_GAP = 12.0f;
    private static final float COORD_ELSEWHERE_ALPHA = 0.62f;
    private static final String[] COORD_SLOTS = new String[]{"coords.0", "coords.1", "coords.2"};
    private final Map<String, Float> coordAnim = new HashMap<String, Float>();
    private static final float LIST_ROW_H = 18.0f;
    private static final float LIST_PAD = 6.0f;
    private static final String NO_MODULES = "No active modules";
    private static final float TOAST_GAP = 10.0f;
    private static final float POTION_ROW_H = 22.0f;
    private static final float POTION_PAD = 6.0f;
    private static final float ICON = 18.0f;
    private static final float GAP_ICON = 6.0f;
    private static final float GAP_DURATION = 14.0f;
    private static final String NO_EFFECTS = "No active effects";
    private static final float VANISH_ROW_H = 22.0f;
    private static final float VANISH_PAD = 8.0f;
    private static final float GAP_TAG = 8.0f;
    private static final String NO_VANISH = "No vanish alerts";
    private static final float STAFF_ROW_H = 22.0f;
    private static final float STAFF_HEADER_H = 20.0f;
    private static final float STAFF_PAD = 8.0f;
    private static final float STAFF_FACE = 16.0f;
    private static final float GAP_FACE = 6.0f;
    private static final float GAP_COUNT = 5.0f;
    private static final float GAP_STATE = 14.0f;
    private static final String NO_STAFF = "No staff online";
    private static final String STAFF_HEADER = "STAFF";
    private static final String WATCHING_YOU = "WATCHING YOU";
    private static final float SKIN_FACE_U = 0.125f;
    private static final float SKIN_HAT_U = 0.625f;
    private static final float SKIN_TOP_V = 0.125f;
    private static final float SKIN_PART = 0.125f;
    private final Map<UUID, class_2960> staffSkins = new HashMap<UUID, class_2960>();
    private final Set<GpuTexture> nearestSkins = Collections.newSetFromMap(new WeakHashMap());
    private static final float RADAR_DEFAULT_SIZE = 150.0f;
    private static final float[] RADAR_RINGS = new float[]{0.33333334f, 0.6666667f};
    private static final float RADAR_LETTER_INSET = 10.0f;
    private static final float RADAR_LETTER_CLEAR = 4.0f;
    private static final float RADAR_EDGE = 5.0f;
    private static final float RADAR_SELF = 3.0f;
    private static final float RADAR_MARKER_INSET = 1.5f;
    private static final float RADAR_MARKER_H = 5.0f;
    private static final float RADAR_MARKER_W = 3.5f;
    private static final float RADAR_DOT = 3.2f;
    private static final String[] RADAR_LETTERS = new String[]{"N", "E", "S", "W"};
    private static final String[] RADAR_POINTS = new String[]{"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private boolean radarDegreeGlyph = true;
    private static final int[] RADAR_LETTER_DX = new int[]{0, 1, 0, -1};
    private static final int[] RADAR_LETTER_DZ = new int[]{-1, 0, 1, 0};
    private static final int RADAR_DOT_EDGE = -1946157056;
    private final float[] radarLetterW = new float[4];
    private float radarLetterMid;
    private float radarLetterHalf;
    private ImFont radarLetterFont;
    private int radarLetterPx = -1;
    private static final float HOTKEY_ROW_H = 22.0f;
    private static final float HOTKEY_HEADER_H = 20.0f;
    private static final float HOTKEY_PAD = 8.0f;
    private static final float GAP_HOTKEY = 16.0f;
    private static final float KEYCAP_H = 16.0f;
    private static final float KEYCAP_PAD = 5.0f;
    private static final float KEYCAP_RADIUS = 4.0f;
    private static final String HOTKEYS_HEADER = "HOTKEYS";
    private static final String NO_HOTKEYS = "No keys bound";
    private List<HotkeyLine> hotkeyLines = List.of();
    private long hotkeyRevision = Long.MIN_VALUE;
    private ImFont hotkeyFont;
    private int hotkeyTextPx = -1;
    private int hotkeyKeyPx = -1;
    private float hotkeyNameColumn;
    private float hotkeyKeyColumn;
    private float hotkeyHeaderW;
    private float hotkeyCapMid;
    private static final float SPOTIFY_PAD_Y = 8.0f;
    private static final float SPOTIFY_LINE_GAP = 2.0f;
    private static final float SPOTIFY_GLYPH = 10.0f;
    private static final float SPOTIFY_GLYPH_GAP = 10.0f;
    private static final float SPOTIFY_PAUSED = 0.62f;
    private static final float MARQUEE_SPEED = 30.0f;
    private static final float MARQUEE_HOLD = 2.4f;
    private static final float MARQUEE_GAP = 40.0f;
    private static final String ELLIPSIS = "...";
    private static final float CARD_PAD = 10.0f;
    private static final float CARD_MIN_WIDTH = 200.0f;
    private static final float CARD_DEFAULT_WIDTH = 320.0f;
    private static final float ART_GAP = 10.0f;
    private static final float ART_MIN_COLUMN = 128.0f;
    private static final float ART_RADIUS = 4.0f;
    private static final int ART_PLACEHOLDER = 0x12FFFFFF;
    private static final float LABEL_GAP = 3.0f;
    private static final float ARTIST_GAP = 1.0f;
    private static final float TRANSPORT_GAP = 7.0f;
    private static final float PROGRESS_GAP = 6.0f;
    private static final float PROGRESS_H = 2.0f;
    private static final float SKIP_GLYPH = 8.0f;
    private static final float PLAY_GLYPH = 10.0f;
    private static final float GLYPH_SPACING = 14.0f;
    private static final float GLYPH_MARGIN = 8.0f;
    private static final float LYRICS_GAP = 12.0f;
    private static final float LYRIC_ROW_GAP = 6.0f;
    private static final float LYRIC_LINE_GAP = 6.0f;
    private static final float LYRIC_SPRING = 13.0f;
    private static final float LYRIC_SETTLE_TIME = 1.1f;
    private static final float LYRIC_STAGGER = 0.045f;
    private static final int LYRIC_MAX_STAGGERED = 6;
    private static final int LYRIC_MAX_SHIFTS = 8;
    private static final float LYRIC_GLOW_TIME = 0.35f;
    private static final float LYRIC_ARRIVE_TIME = 0.3f;
    private static final float LYRIC_FADE_TIME = 0.32f;
    private static final float LYRIC_RISE = 8.0f;
    private static final int LYRIC_MAX_ROWS = 4;
    private static final float LYRIC_GROW_SPEED = 14.0f;
    private static final float LYRIC_SHRINK_SPEED = 9.0f;
    private static final float LYRIC_FAR_ALPHA = 0.6f;
    private static final float LYRIC_PAUSED_ALPHA = 0.7f;
    private static final float LYRIC_PAUSE_SPEED = 8.0f;
    private static final float LYRIC_BREATH_PERIOD = 1.6f;
    private static final long LYRIC_LEAD_MS = 200L;
    private static final long LYRIC_SWEEP_MS = 180L;
    private static final float LYRIC_SLOW_PACE = 2.0f;
    private static final float LYRIC_CHAR_MS = 90.0f;
    private static final float LYRIC_LIT_ALL = Float.POSITIVE_INFINITY;
    private static final long LYRIC_QUIET_MS = 700L;
    private static final float LYRIC_MIN_COVERAGE = 0.75f;
    private static final String[] NO_ROWS = new String[0];
    private static final NowPlaying SAMPLE_TRACK = new NowPlaying(NowPlaying.Status.PLAYING, "Golden Hour Drive", "Sample Artist", "", NowPlaying.Source.SESSION, 214000L, 84000L, 0L, 1.0, null);
    private static final Lyrics SAMPLE_LYRICS = new Lyrics(Lyrics.Status.SYNCED, SyncedLyrics.parse("[01:21.00]Every light in the city knows my name\n[01:27.40]We keep on driving till the morning comes\n[01:33.80]Nothing but the radio and you\n"), List.of(), 0L);
    private float marqueeTime;
    private String marqueeTitle = "";
    private String marqueeArtist = "";
    private final PlaybackClock spotifyClock = new PlaybackClock();
    private NowPlaying spotifyFolded;
    private String spotifyTitle = "";
    private String spotifyArtist = "";
    private AlbumArt spotifyArt;
    private ThemeImages.Texture spotifyArtTexture;
    private final Map<Long, Float> capTops = new HashMap<Long, Float>();
    private Lyrics lyricPrepared;
    private String[] lyricTexts = NO_ROWS;
    private String[][] lyricRows = new String[0][];
    private int lyricRowsPx;
    private int lyricRowsWidth;
    private LyricWords[] lyricWords = new LyricWords[0];
    private float lyricCharMs = 90.0f;
    private boolean lyricReadable = true;
    private float lyricViewH = -1.0f;
    private int lyricViewLines;
    private float lyricViewScale;
    private SyncedLyrics lyricSource;
    private int lyricStart;
    private final List<LyricShift> lyricShifts = new ArrayList<LyricShift>(8);
    private float lyricClock;
    private List<LyricItem> lyricFadeItems;
    private float lyricFade = 1.0f;
    private List<LyricItem> lyricLastItems = List.of();
    private List<LyricItem> lyricLeaveItems;
    private float lyricLeave;
    private float[] lyricShown = new float[0];
    private float lyricBreath;
    private float lyricPlaying = 1.0f;
    private int lyricCurrentFirst = -1;
    private int lyricCurrentLast = -1;
    private float[] lyricBright = new float[0];
    private int lyricBrightLo;
    private int lyricBrightHi = -1;
    private float lyricBlockH;
    private long lyricLoadingSince;
    private ImFont glyphFont;
    private final Map<Integer, Boolean> glyphs = new HashMap<Integer, Boolean>();
    private static final float SNAP_THRESHOLD = 6.0f;

    private HudRenderer() {
        this.hudModule = ModuleRegistry.get(HudModule.class);
        this.regionMapModule = ModuleRegistry.get(RegionMapModule.class);
        this.radarModule = ModuleRegistry.get(RadarModule.class);
    }

    public static HudRenderer getInstance() {
        return INSTANCE;
    }

    static void markStudioPreview() {
        studioFrame = ImGuiManager.getInstance().frameCount();
    }

    static boolean studioPreview() {
        int n = ImGuiManager.getInstance().frameCount() - studioFrame;
        return n == 0 || n == 1;
    }

    public boolean isDragging() {
        return this.draggingId != null;
    }

    public void studioInput(float f, float f2, boolean bl) {
        HudRenderer.markStudioPreview();
        if (bl && this.draggingId == null) {
            return;
        }
        this.updateEditorInput(f, f2);
    }

    public void render() {
        DrawTransform drawTransform;
        boolean bl;
        class_310 class_3102 = class_310.method_1551();
        if (class_3102.field_1687 == null) {
            this.releaseSpotifyArt();
            this.resetCombatElements();
            return;
        }
        boolean bl2 = class_3102.field_1755 instanceof HudEditorScreen;
        boolean bl3 = HudRenderer.studioPreview();
        boolean bl4 = bl2 || bl3;
        boolean bl5 = bl4;
        if (class_3102.field_1755 instanceof ImGuiScreen && !bl3) {
            if (this.draggingId != null || this.layoutDirty) {
                this.saveLayout();
            }
            this.draggingId = null;
            this.snapGuideX = null;
            this.snapGuideY = null;
            this.hudVisibleLastFrame = false;
            return;
        }
        boolean bl6 = class_3102.field_1755 instanceof class_408;
        boolean bl7 = bl2 || bl6;
        this.chatInput = bl6;
        this.spotifyButtonsShown = this.spotifyButtonsDrawn;
        this.spotifyButtonsDrawn = false;
        boolean bl8 = HudRenderer.shouldRenderHudOverlays(class_3102);
        float f = Math.max(ImGui.getIO().getDeltaTime(), 0.001f);
        float f2 = ImGui.getIO().getDisplaySizeX();
        float f3 = ImGui.getIO().getDisplaySizeY();
        this.flushLayoutIfIdle();
        boolean bl9 = HudRenderer.computeHudOverlays();
        boolean bl10 = this.isRegionMapEnabled();
        HudLayoutStore.HudElementState hudElementState = this.layout.element("region_map");
        boolean bl11 = bl10 && hudElementState.visible;
        boolean bl12 = this.hudModule != null && (bl4 || this.hudModule.isEnabled());
        boolean bl13 = bl12;
        if (!bl12) {
            this.hudVisibleLastFrame = false;
            this.introTime = 0.0f;
            this.clearSlots();
            this.moduleListW = 0.0f;
            this.toastShift = 0.0f;
            this.releaseSpotifyArt();
            this.resetCombatElements();
            if ((bl9 || bl11) && bl8) {
                this.drawOverlayOnly(f2, f3, bl6, bl11);
            }
            return;
        }
        boolean bl14 = bl4 || this.hudModule.ping();
        boolean bl15 = bl4 || this.hudModule.fps();
        boolean bl16 = bl4 || this.hudModule.clock();
        boolean bl17 = this.hudModule.shadow();
        this.updateIntro(bl4, f);
        this.moduleRows.update(ModuleRegistry.enabled(), bl4, f);
        if (this.slotCount > 256) {
            this.clearSlots();
        }
        HudLayoutStore.HudElementState hudElementState2 = this.layout.element("info_bar");
        HudLayoutStore.HudElementState hudElementState3 = this.layout.element("coordinates");
        HudLayoutStore.HudElementState hudElementState4 = this.layout.element("module_list");
        HudLayoutStore.HudElementState hudElementState5 = this.layout.element("potion_tracker");
        HudLayoutStore.HudElementState hudElementState6 = this.layout.element("anti_vanish");
        HudLayoutStore.HudElementState hudElementState7 = this.layout.element("staff_list");
        HudLayoutStore.HudElementState hudElementState8 = this.layout.element("spotify");
        HudLayoutStore.HudElementState hudElementState9 = this.layout.element("radar");
        HudLayoutStore.HudElementState hudElementState10 = this.layout.element("hotkeys");
        HudLayoutStore.HudElementState hudElementState11 = this.layout.element("target_card");
        HudLayoutStore.HudElementState hudElementState12 = this.layout.element("armor_status");
        HudLayoutStore.HudElementState hudElementState13 = this.layout.element("item_cooldowns");
        InfoPlan infoPlan = this.planInfoBar(hudElementState2, this.buildInfoItems(bl15, bl16, bl14, class_3102), f);
        this.layout.updateBounds(hudElementState2.id, infoPlan.width(), infoPlan.height(), f2, f3);
        CoordPlan coordPlan = this.planCoordinates(hudElementState3, this.coordinateRows(class_3102, bl4, f), bl4, f);
        this.layout.updateBounds(hudElementState3.id, coordPlan.width(), coordPlan.height(), f2, f3);
        ListPlan listPlan = this.planModuleList(hudElementState4, bl4, f);
        this.layout.updateBounds(hudElementState4.id, listPlan.width(), listPlan.height(), f2, f3);
        PotionPlan potionPlan = this.planPotions(hudElementState5, this.buildPotionRows(class_3102), bl4, f);
        this.layout.updateBounds(hudElementState5.id, potionPlan.width(), potionPlan.height(), f2, f3);
        VanishPlan vanishPlan = this.planVanish(hudElementState6, bl4, f);
        this.layout.updateBounds(hudElementState6.id, vanishPlan.width(), vanishPlan.height(), f2, f3);
        StaffPlan staffPlan = this.planStaff(hudElementState7, bl4, f);
        this.layout.updateBounds(hudElementState7.id, staffPlan.width(), staffPlan.height(), f2, f3);
        SpotifyPlan spotifyPlan = this.planSpotify(hudElementState8, bl4, f);
        this.layout.updateBounds(hudElementState8.id, spotifyPlan.width(), spotifyPlan.height(), f2, f3);
        float f4 = this.planRadar(hudElementState9, bl4);
        this.layout.updateBounds(hudElementState9.id, f4, f4, f2, f3);
        HotkeyPlan hotkeyPlan = this.planHotkeys(hudElementState10, bl4, f);
        this.layout.updateBounds(hudElementState10.id, hotkeyPlan.width(), hotkeyPlan.height(), f2, f3);
        boolean bl18 = this.hudModule.isEnabled() && !class_3102.field_1690.field_1842;
        boolean bl19 = bl18 && hudElementState11.visible && this.hudModule.targetCard();
        boolean bl20 = bl18 && hudElementState12.visible && this.hudModule.armorStatus();
        boolean bl21 = bl18 && hudElementState13.visible && this.hudModule.itemCooldowns();
        float f5 = HudRenderer.scaleOf(hudElementState11);
        float f6 = HudRenderer.scaleOf(hudElementState12);
        float f7 = HudRenderer.scaleOf(hudElementState13);
        this.targetCard.update(class_3102, this.hudModule, bl19, bl4, f);
        this.layout.updateBounds(hudElementState11.id, this.targetCard.planWidth(f5), this.targetCard.planHeight(f5), f2, f3);
        this.armorStatus.update(class_3102, this.hudModule, bl20, bl4, f);
        this.layout.updateBounds(hudElementState12.id, this.armorStatus.planWidth(f6), this.armorStatus.planHeight(f6), f2, f3);
        this.cooldownTray.update(class_3102, this.hudModule, bl21, bl4, f);
        this.layout.updateBounds(hudElementState13.id, this.cooldownTray.planWidth(f7), this.cooldownTray.planHeight(f7), f2, f3);
        if (bl10 || bl4) {
            this.updateRegionMapBounds(f2, f3);
        }
        if (bl7) {
            this.updateEditorInput(f2, f3);
        } else if (!bl3) {
            if (this.draggingId != null || this.layoutDirty) {
                this.saveLayout();
            }
            this.draggingId = null;
            this.snapGuideX = null;
            this.snapGuideY = null;
        }
        float f8 = this.updateToastShift(class_3102, hudElementState4, bl4, f);
        ImGui.setNextWindowPos(0.0f, 0.0f, 1);
        ImGui.setNextWindowSize(f2, f3);
        int n = 205215;
        if (!bl7) {
            n |= 0x30200;
        }
        ImGui.pushStyleVar(4, 0.0f);
        if (!ImGui.begin("##hud_overlay", n)) {
            ImGui.end();
            ImGui.popStyleVar();
            return;
        }
        ImGui.popStyleVar();
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        if (bl8) {
            HudRenderer.drawHudOverlays(imDrawList, f2, f3);
        }
        boolean bl22 = (bl = this.hudModule.isEnabled()) && hudElementState2.visible && (this.hudModule.fps() || this.hudModule.clock() || this.hudModule.ping());
        boolean bl23 = bl && hudElementState3.visible;
        boolean bl24 = bl && hudElementState4.visible && this.hudModule.moduleList();
        boolean bl25 = bl && hudElementState5.visible && this.hudModule.potions();
        boolean bl26 = bl && hudElementState6.visible && AntiVanishModule.shouldShowHud();
        boolean bl27 = bl && hudElementState7.visible && StaffListModule.shouldShowHud();
        boolean bl28 = bl && hudElementState8.visible && SpotifyHudModule.shouldShowHud();
        boolean bl29 = HudRenderer.gameHidesHud(class_3102);
        boolean bl30 = bl && hudElementState9.visible && RadarModule.shouldShowHud() && !bl29;
        boolean bl31 = bl && hudElementState10.visible && HotkeysModule.shouldShowHud() && !bl29;
        boolean bl32 = bl31;
        if (bl22 && !infoPlan.segments().isEmpty() || bl4) {
            this.drawInfoBar(imDrawList, hudElementState2, infoPlan, bl17, this.transform(hudElementState2, bl4, bl22));
        }
        if (bl23 && !coordPlan.rows().isEmpty() || bl4) {
            this.drawCoordinates(imDrawList, hudElementState3, coordPlan, bl17, this.transform(hudElementState3, bl4, bl23), f2);
        }
        if (bl24 && !listPlan.rows().isEmpty() || bl4) {
            this.drawModuleList(imDrawList, hudElementState4, listPlan, bl17, this.transform(hudElementState4, bl4, bl24).down(f8), f2);
        }
        if (bl25 && !potionPlan.lines().isEmpty() || bl4) {
            this.drawPotions(imDrawList, hudElementState5, potionPlan, bl17, this.transform(hudElementState5, bl4, bl25));
        }
        if (bl26 && !vanishPlan.lines().isEmpty() || bl4) {
            this.drawVanish(imDrawList, hudElementState6, vanishPlan, bl17, this.transform(hudElementState6, bl4, bl26));
        }
        if (bl27 || bl4) {
            this.drawStaff(imDrawList, hudElementState7, staffPlan, bl17, this.transform(hudElementState7, bl4, bl27));
        }
        if (bl28 || bl4) {
            this.drawSpotify(imDrawList, hudElementState8, spotifyPlan, bl17, this.transform(hudElementState8, bl4, bl28));
        }
        if (bl30 || bl4) {
            this.drawRadar(imDrawList, hudElementState9, f4, class_3102, bl17, this.transform(hudElementState9, bl4, bl30));
        }
        if (bl31 && !hotkeyPlan.lines().isEmpty() || bl4) {
            this.drawHotkeys(imDrawList, hudElementState10, hotkeyPlan, bl17, this.transform(hudElementState10, bl4, bl31));
        }
        if (this.targetCard.visible()) {
            drawTransform = this.transform(hudElementState11, bl4, bl19);
            this.targetCard.draw(imDrawList, hudElementState11, Math.round(hudElementState11.x + drawTransform.xOffset()), Math.round(hudElementState11.y + drawTransform.yOffset()), drawTransform.alpha(), bl17, this.hudModule);
        }
        if (this.armorStatus.visible()) {
            drawTransform = this.transform(hudElementState12, bl4, bl20);
            this.armorStatus.draw(imDrawList, hudElementState12, Math.round(hudElementState12.x + drawTransform.xOffset()), Math.round(hudElementState12.y + drawTransform.yOffset()), drawTransform.alpha(), bl17, class_3102);
        }
        if (this.cooldownTray.visible()) {
            drawTransform = this.transform(hudElementState13, bl4, bl21);
            this.cooldownTray.draw(imDrawList, hudElementState13, Math.round(hudElementState13.x + drawTransform.xOffset()), Math.round(hudElementState13.y + drawTransform.yOffset()), drawTransform.alpha(), bl17, this.hudAccent());
        }
        if (bl11 || bl4) {
            RegionMapRenderer.render(imDrawList, this.regionMapModule, hudElementState, bl4 && !bl11 ? 0.35f : 1.0f);
        }
        if (bl2) {
            this.drawEditorChrome(imDrawList, f2, f3);
        } else if (bl3) {
            this.drawSnapGuides(imDrawList, f2, f3);
        }
        ImGui.end();
    }

    private DrawTransform transform(HudLayoutStore.HudElementState hudElementState, boolean bl, boolean bl2) {
        DrawTransform drawTransform = this.introTransform(hudElementState, bl);
        if (bl && !bl2) {
            return new DrawTransform(drawTransform.xOffset(), drawTransform.yOffset(), drawTransform.alpha() * 0.35f);
        }
        return drawTransform;
    }

    private void resetCombatElements() {
        this.targetCard.reset();
        this.armorStatus.reset();
        this.cooldownTray.reset();
    }

    private void saveLayout() {
        this.layout.save();
        this.layoutDirty = false;
    }

    private void flushLayoutIfIdle() {
        if (this.layoutDirty && System.nanoTime() - this.lastWheelNanos > 400000000L) {
            this.saveLayout();
        }
    }

    private void drawOverlayOnly(float f, float f2, boolean bl, boolean bl2) {
        if (bl2) {
            this.updateRegionMapBounds(f, f2);
        }
        ImGui.setNextWindowPos(0.0f, 0.0f, 1);
        ImGui.setNextWindowSize(f, f2);
        int n = 205215;
        if (!bl) {
            n |= 0x30200;
        }
        ImGui.pushStyleVar(4, 0.0f);
        if (!ImGui.begin("##caesar_overlay_only", n)) {
            ImGui.end();
            ImGui.popStyleVar();
            return;
        }
        ImGui.popStyleVar();
        if (bl) {
            this.updateEditorInput(f, f2);
        } else {
            if (this.draggingId != null || this.layoutDirty) {
                this.saveLayout();
            }
            this.draggingId = null;
        }
        ImDrawList imDrawList = ImGui.getWindowDrawList();
        HudRenderer.drawHudOverlays(imDrawList, f, f2);
        if (bl2 && this.regionMapModule != null) {
            RegionMapRenderer.render(imDrawList, this.regionMapModule, this.layout.element("region_map"));
        }
        ImGui.end();
    }

    private boolean isRegionMapEnabled() {
        return this.regionMapModule != null && this.regionMapModule.isEnabled();
    }

    private void updateRegionMapBounds(float f, float f2) {
        if (this.regionMapModule == null) {
            return;
        }
        HudLayoutStore.HudElementState hudElementState = this.layout.element("region_map");
        RegionMapRenderer.Size size = RegionMapRenderer.measureSize(this.regionMapModule, HudRenderer.scaleOf(hudElementState));
        this.layout.updateBounds("region_map", size.width(), size.height(), f, f2);
    }

    public boolean hasWork() {
        class_310 class_3102 = class_310.method_1551();
        if (class_3102.field_1687 == null) {
            this.resetCombatElements();
            return false;
        }
        return class_3102.field_1755 instanceof HudEditorScreen || HudRenderer.studioPreview() || this.hudModule != null && (this.hudModule.isEnabled() || this.hudVisibleLastFrame) || this.isRegionMapEnabled() || HudRenderer.computeHudOverlays();
    }

    private static boolean shouldRenderHudOverlays(class_310 class_3102) {
        return class_3102.field_1755 == null || class_3102.field_1755 instanceof class_408;
    }

    private static boolean gameHidesHud(class_310 class_3102) {
        return class_3102.field_1690.field_1842 || class_3102.field_61504.method_72776();
    }

    private static boolean computeHudOverlays() {
        for (HudOverlayProvider hudOverlayProvider : ModuleRegistry.instancesOf(HudOverlayProvider.class)) {
            if (!hudOverlayProvider.isHudOverlayEnabled()) continue;
            return true;
        }
        return false;
    }

    private static void drawHudOverlays(ImDrawList imDrawList, float f, float f2) {
        for (HudOverlayProvider hudOverlayProvider : ModuleRegistry.instancesOf(HudOverlayProvider.class)) {
            if (!hudOverlayProvider.isHudOverlayEnabled()) continue;
            hudOverlayProvider.renderHudOverlay(imDrawList, f, f2);
        }
    }

    private void updateIntro(boolean bl, float f) {
        float f2 = 0.56f;
        if (bl) {
            this.introTime = f2;
            this.hudVisibleLastFrame = true;
            return;
        }
        if (!this.hudVisibleLastFrame) {
            this.introTime = 0.0f;
            this.hudVisibleLastFrame = true;
            return;
        }
        this.introTime = Math.min(this.introTime + f, f2);
    }

    private DrawTransform introTransform(HudLayoutStore.HudElementState hudElementState, boolean bl) {
        if (bl) {
            return DrawTransform.identity();
        }
        float f = HudRenderer.clamp01((this.introTime - HudRenderer.introDelay(hudElementState.id)) / 0.36f);
        float f2 = HudRenderer.easeOutCubic(f);
        float f3 = 6.0f * HudRenderer.scaleOf(hudElementState) * (1.0f - f2);
        return switch (hudElementState.anchorX) {
            case 1 -> new DrawTransform(0.0f, -f3, f2);
            case 2 -> new DrawTransform(f3, 0.0f, f2);
            default -> new DrawTransform(-f3, 0.0f, f2);
        };
    }

    private static float introDelay(String string) {
        return switch (string) {
            case "info_bar" -> 0.04f;
            case "coordinates" -> 0.08f;
            case "anti_vanish" -> 0.12f;
            case "spotify" -> 0.12f;
            case "module_list" -> 0.16f;
            case "staff_list" -> 0.16f;
            case "hotkeys" -> 0.16f;
            case "radar" -> 0.19999999f;
            case "potion_tracker" -> 0.19999999f;
            case "armor_status" -> 0.16f;
            case "item_cooldowns" -> 0.12f;
            case "target_card" -> 0.08f;
            default -> 0.0f;
        };
    }

    private float slot(String string2, int n, float f, float f2) {
        Int2ObjectOpenHashMap int2ObjectOpenHashMap = this.slots.computeIfAbsent(string2, string -> new Int2ObjectOpenHashMap());
        StableWidth stableWidth = (StableWidth)int2ObjectOpenHashMap.get(n);
        if (stableWidth == null) {
            stableWidth = new StableWidth();
            int2ObjectOpenHashMap.put(n, stableWidth);
            ++this.slotCount;
        }
        return stableWidth.update(f, f2);
    }

    private void removeSlot(String string, int n) {
        Int2ObjectOpenHashMap<StableWidth> int2ObjectOpenHashMap = this.slots.get(string);
        if (int2ObjectOpenHashMap != null && int2ObjectOpenHashMap.remove(n) != null) {
            --this.slotCount;
        }
    }

    private void clearSlots() {
        this.slots.clear();
        this.slotCount = 0;
    }

    private static String number(long l) {
        return l < 0L ? MINUS + -l : Long.toString(l);
    }

    private List<InfoItem> buildInfoItems(boolean bl, boolean bl2, boolean bl3, class_310 class_3102) {
        Object object;
        long l = bl2 ? System.currentTimeMillis() / 1000L : -1L;
        int n = bl ? Math.max(0, class_3102.method_47599()) : -1;
        int n2 = -1;
        if (bl3) {
            object = class_3102.method_1562();
            int n3 = 0;
            if (object != null && class_3102.field_1724 != null && (n3 = HudRenderer.readTabLatency(class_3102, (class_634)object)) <= 0) {
                n3 = HudRenderer.readServerPing((class_634)object);
            }
            n2 = Math.max(0, n3);
        }
        if (l == this.infoSecond && n == this.infoFps && n2 == this.infoPing) {
            return this.infoItems;
        }
        this.infoSecond = l;
        this.infoFps = n;
        this.infoPing = n2;
        object = new ArrayList(3);
        if (bl2) {
            LocalTime localTime = LocalTime.now();
            ((ArrayList)object).add(new InfoItem("info.time", localTime.format(CLOCK_FORMAT), SECONDS[localTime.getSecond()], null));
        }
        if (bl) {
            ((ArrayList)object).add(new InfoItem("info.fps", String.valueOf(n), null, "fps"));
        }
        if (bl3) {
            ((ArrayList)object).add(new InfoItem("info.ping", String.valueOf(n2), null, "ms"));
        }
        this.infoItems = List.copyOf(object);
        return this.infoItems;
    }

    private InfoPlan planInfoBar(HudLayoutStore.HudElementState hudElementState, List<InfoItem> list, float f) {
        InfoItem infoItem;
        float f2 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f2);
        ArrayList<Segment> arrayList = new ArrayList<Segment>(list.size());
        float f3 = 12.0f * f2 * 2.0f;
        for (int i = 0; i < list.size(); ++i) {
            infoItem = list.get(i);
            float f4 = HudChrome.tabularWidth(type.value(), type.valuePx(), infoItem.value());
            float f5 = infoItem.dim() != null ? HudChrome.tabularWidth(type.value(), type.valuePx(), infoItem.dim()) : 0.0f;
            float f6 = f4 + f5;
            if (infoItem.unit() != null) {
                f6 += 4.0f * f2 + HudChrome.width(type.label(), type.labelPx(), infoItem.unit());
            }
            float f7 = this.slot(infoItem.slot(), type.valuePx(), (float)Math.ceil(f6), f);
            arrayList.add(new Segment(infoItem, f4, f5, f6, f7));
            f3 += f7;
        }
        if (arrayList.size() > 1) {
            f3 += (float)(arrayList.size() - 1) * (10.0f * f2 * 2.0f + 1.0f);
        }
        float f8 = 0.0f;
        ThemeImages.Texture texture = this.hudModule != null && this.hudModule.logo() && !arrayList.isEmpty() ? HudEmblem.forHeight(Math.round(24.0f * f2)) : null;
        infoItem = texture;
        if (texture != null) {
            f8 = texture.width();
            f3 += f8 + 10.0f * f2 * 2.0f + 1.0f;
        }
        return new InfoPlan(arrayList, type, Math.round(f3), Math.round(28.0f * f2), f8);
    }

    private void drawInfoBar(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, InfoPlan infoPlan, boolean bl, DrawTransform drawTransform) {
        float f = drawTransform.alpha();
        if (f <= 0.001f) {
            return;
        }
        float f2 = HudRenderer.scaleOf(hudElementState);
        float f3 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f4 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f5 = hudElementState.width;
        float f6 = hudElementState.height;
        Surface surface = HudRenderer.hudSurface(hudElementState);
        boolean bl2 = HudChrome.needsTextGuard(surface);
        HudChrome.card(imDrawList, surface, f3, f4, f5, f6, HudRenderer.hudRounding() * f2, f, bl, f2);
        Type type = infoPlan.type();
        float f7 = f4 + (float)Math.floor((f6 - (float)type.valuePx()) * 0.5f);
        float f8 = f7 + HudChrome.baselineOffset(type.value(), type.valuePx(), type.label(), type.labelPx());
        float f9 = f3 + 12.0f * f2;
        ThemeImages.Texture texture = infoPlan.emblemW() > 0.0f ? HudEmblem.forHeight(Math.round(24.0f * f2)) : null;
        ThemeImages.Texture texture2 = texture;
        if (texture != null) {
            float f10 = Math.round(f9);
            float f11 = Math.round(f4 + (f6 - (float)texture.height()) * 0.5f);
            imDrawList.addImage(texture.id(), f10, f11, f10 + (float)texture.width(), f11 + (float)texture.height(), 0.0f, 0.0f, 1.0f, 1.0f, HudChrome.scaleAlpha(this.hudAccent(), f));
            HudChrome.divider(imDrawList, (f9 += infoPlan.emblemW()) + 10.0f * f2, f4 + f6 * 0.5f, 12.0f * f2, f);
            f9 += 10.0f * f2 * 2.0f + 1.0f;
        }
        List<Segment> list = infoPlan.segments();
        for (int i = 0; i < list.size(); ++i) {
            Segment segment = list.get(i);
            InfoItem infoItem = segment.item();
            float f12 = infoItem.unit() != null ? f9 + segment.slotW() - segment.contentW() : f9;
            HudChrome.tabular(imDrawList, type.value(), type.valuePx(), f12, f7, HudChrome.scaleAlpha(HudChrome.TEXT_VALUE, f), infoItem.value(), bl2);
            f12 += segment.valueW();
            if (infoItem.dim() != null) {
                HudChrome.tabular(imDrawList, type.value(), type.valuePx(), f12, f7, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f), infoItem.dim(), bl2);
                f12 += segment.dimW();
            }
            if (infoItem.unit() != null) {
                HudChrome.text(imDrawList, type.label(), type.labelPx(), f12 + 4.0f * f2, f8, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f), infoItem.unit(), bl2);
            }
            f9 += segment.slotW();
            if (i >= list.size() - 1) continue;
            HudChrome.divider(imDrawList, f9 + 10.0f * f2, f4 + f6 * 0.5f, 12.0f * f2, f);
            f9 += 10.0f * f2 * 2.0f + 1.0f;
        }
    }

    private static float rowsRadius(float f) {
        return Math.min(HudRenderer.hudRounding(), 6.0f) * f;
    }

    private void drawRows(ImDrawList imDrawList, List<Step> list, Surface surface, float f, float f2, float f3, float f4, float f5, float f6, boolean bl) {
        if (bl) {
            HudRenderer.drawRowsShadow(imDrawList, list, f5, f6);
        }
        int n = GuiPalette.fill(surface);
        for (int i = 0; i < list.size(); ++i) {
            Step step = list.get(i);
            Step step2 = i > 0 ? list.get(i - 1) : null;
            Step step3 = i < list.size() - 1 ? list.get(i + 1) : null;
            int n2 = HudRenderer.convexCorners(step, step2, step3);
            int n3 = HudChrome.scaleAlpha(n, step.alpha());
            if (n2 == 256) {
                imDrawList.addRectFilled(step.l(), step.t(), step.r(), step.b(), n3);
            } else {
                imDrawList.addRectFilled(step.l(), step.t(), step.r(), step.b(), n3, f5, n2);
            }
            SurfaceBackground.drawPart(imDrawList, surface, f, f2, f3, f4, step.l(), step.t(), step.r() - step.l(), step.b() - step.t(), step.alpha(), f5, n2);
            float f7 = step.b() - step.t();
            if (step2 != null && step2.l() < step.l() - 0.5f) {
                HudRenderer.fillet(imDrawList, step.l(), step.t(), -1, 1, Math.min(f5, Math.min(step.l() - step2.l(), f7)), n3);
            }
            if (step2 != null && step2.r() > step.r() + 0.5f) {
                HudRenderer.fillet(imDrawList, step.r(), step.t(), 1, 1, Math.min(f5, Math.min(step2.r() - step.r(), f7)), n3);
            }
            if (step3 != null && step3.l() < step.l() - 0.5f) {
                HudRenderer.fillet(imDrawList, step.l(), step.b(), -1, -1, Math.min(f5, Math.min(step.l() - step3.l(), f7)), n3);
            }
            if (step3 == null || !(step3.r() > step.r() + 0.5f)) continue;
            HudRenderer.fillet(imDrawList, step.r(), step.b(), 1, -1, Math.min(f5, Math.min(step3.r() - step.r(), f7)), n3);
        }
        HudRenderer.drawRowsAccent(imDrawList, list, f + f3 * 0.5f >= ImGui.getIO().getDisplaySizeX() * 0.5f, f5, f6);
    }

    private static void drawRowsAccent(ImDrawList imDrawList, List<Step> list, boolean bl, float f, float f2) {
        if (list.isEmpty()) {
            return;
        }
        Step step = list.get(0);
        float f3 = Math.max(f, 2.0f * f2);
        for (int i = 0; i < list.size(); ++i) {
            Step step2 = list.get(i);
            float f4 = step2.t() + (i == 0 ? f3 : 0.0f);
            float f5 = step2.b() - (i == list.size() - 1 ? f3 : 0.0f);
            HudChrome.sideAccent(imDrawList, bl ? step2.r() : step2.l(), bl, f4, f5, step2.alpha(), f2);
        }
        HudChrome.goldRule(imDrawList, step.l(), step.t(), step.r() - step.l(), f, step.alpha(), f2);
    }

    private static int convexCorners(Step step, Step step2, Step step3) {
        int n = 0;
        if (step2 == null || step2.l() > step.l() + 0.5f) {
            n |= 0x10;
        }
        if (step2 == null || step2.r() < step.r() - 0.5f) {
            n |= 0x20;
        }
        if (step3 == null || step3.l() > step.l() + 0.5f) {
            n |= 0x40;
        }
        if (step3 == null || step3.r() < step.r() - 0.5f) {
            n |= 0x80;
        }
        return n == 0 ? 256 : n;
    }

    private static void fillet(ImDrawList imDrawList, float f, float f2, int n, int n2, float f3, int n3) {
        if (f3 < 1.0f) {
            return;
        }
        float f4 = f + (float)n * f3;
        float f5 = f2 + (float)n2 * f3;
        float f6 = n < 0 ? 0.0f : (float)Math.PI;
        float f7 = f6;
        float f8 = n2 > 0 ? (n < 0 ? -1.5707964f : 4.712389f) : 1.5707964f;
        imDrawList.pathClear();
        imDrawList.pathLineTo(f, f2);
        imDrawList.pathArcTo(f4, f5, f3, f6, f8, 8);
        imDrawList.pathFillConcave(n3);
    }

    private static void drawRowsShadow(ImDrawList imDrawList, List<Step> list, float f, float f2) {
        for (int i = 3; i >= 1; --i) {
            float f3 = (float)i * Math.max(1.0f, f2);
            for (int j = 0; j < list.size(); ++j) {
                Step step = list.get(j);
                boolean bl = j == 0;
                boolean bl2 = j == list.size() - 1;
                int n = HudRenderer.convexCorners(step, bl ? null : list.get(j - 1), bl2 ? null : list.get(j + 1));
                float f4 = step.t() - (bl ? f3 : 0.0f);
                float f5 = step.b() + (bl2 ? f3 + Math.max(1.0f, f2) : 0.0f);
                int n2 = HudChrome.scaleAlpha(0xD000000, step.alpha());
                if (n == 256) {
                    imDrawList.addRectFilled(step.l() - f3, f4, step.r() + f3, f5, n2);
                    continue;
                }
                imDrawList.addRectFilled(step.l() - f3, f4, step.r() + f3, f5, n2, f + f3, n);
            }
        }
    }

    private static boolean alignsRight(HudLayoutStore.HudElementState hudElementState, float f) {
        return switch (hudElementState.anchorX) {
            case 2 -> true;
            case 0 -> false;
            default -> hudElementState.x + hudElementState.width * 0.5f >= f * 0.5f;
        };
    }

    private List<CoordRow> coordinateRows(class_310 class_3102, boolean bl, float f) {
        long l = 0L;
        long l2 = 0L;
        long l3 = 0L;
        if (class_3102.field_1724 != null) {
            l = (long)Math.floor(class_3102.field_1724.method_23317());
            l2 = (long)Math.floor(class_3102.field_1724.method_23318());
            l3 = (long)Math.floor(class_3102.field_1724.method_23321());
        }
        boolean bl2 = class_3102.field_1687 != null && class_3102.field_1687.method_27983() == class_1937.field_25180;
        boolean bl3 = class_3102.field_1687 != null && class_3102.field_1687.method_27983() == class_1937.field_25181;
        boolean bl4 = this.hudModule.coordinates();
        boolean bl5 = this.hudModule.netherCoordinates();
        float f2 = 1.0f - (float)Math.exp(-12.0f * f);
        ArrayList<CoordRow> arrayList = new ArrayList<CoordRow>(2);
        if (bl3) {
            this.addCoordRow(arrayList, "end", "end_stone", true, bl4 || bl5, bl, new long[]{l, l2, l3}, f2);
        } else {
            long[] lArray;
            long[] lArray2;
            long[] lArray3;
            long[] lArray4;
            if (bl2) {
                lArray4 = new long[3];
                lArray4[0] = l * 8L;
                lArray4[1] = l2;
                lArray3 = lArray4;
                lArray4[2] = l3 * 8L;
            } else {
                lArray4 = new long[3];
                lArray4[0] = l;
                lArray4[1] = l2;
                lArray3 = lArray4;
                lArray4[2] = l3;
            }
            lArray4 = lArray3;
            if (bl2) {
                lArray2 = new long[3];
                lArray2[0] = l;
                lArray2[1] = l2;
                lArray = lArray2;
                lArray2[2] = l3;
            } else {
                lArray2 = new long[3];
                lArray2[0] = Math.floorDiv(l, 8);
                lArray2[1] = l2;
                lArray = lArray2;
                lArray2[2] = Math.floorDiv(l3, 8);
            }
            lArray2 = lArray;
            this.addCoordRow(arrayList, "overworld", "grass_block_side", !bl2, bl4, bl, lArray4, f2);
            this.addCoordRow(arrayList, "nether", "netherrack", bl2, bl5, bl, lArray2, f2);
        }
        return arrayList;
    }

    private void addCoordRow(List<CoordRow> list, String string, String string2, boolean bl, boolean bl2, boolean bl3, long[] lArray, float f) {
        float f2;
        float f3 = bl2 || bl3 ? 1.0f : 0.0f;
        float f4 = this.coordAnim.getOrDefault(string, Float.valueOf(f3)).floatValue();
        f4 += (f3 - f4) * f;
        if (Math.abs(f2 - f3) < 0.005f) {
            f4 = f3;
        }
        this.coordAnim.put(string, Float.valueOf(f4));
        if (f4 <= 0.005f) {
            return;
        }
        list.add(new CoordRow(string2, bl, bl2, new String[]{HudRenderer.number(lArray[0]), HudRenderer.number(lArray[1]), HudRenderer.number(lArray[2])}, f4));
    }

    private static float coordIconSize(float f) {
        return f >= 1.0f ? 16.0f * Math.max(1.0f, (float)Math.floor(f + 0.25f)) : (float)Math.round(16.0f * f);
    }

    private CoordPlan planCoordinates(HudLayoutStore.HudElementState hudElementState, List<CoordRow> list, boolean bl, float f) {
        int n;
        float f2 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f2);
        float f3 = 20.0f * f2;
        float[] fArray = new float[3];
        float f4 = 0.0f;
        for (CoordRow coordRow : list) {
            for (n = 0; n < 3; ++n) {
                fArray[n] = Math.max(fArray[n], HudChrome.tabularWidth(type.text(), type.textPx(), coordRow.values()[n]));
            }
            f4 += f3 * HudRenderer.smooth(coordRow.anim());
        }
        Object object = new float[3];
        float f5 = 7.0f * f2 * 2.0f + Math.min(HudRenderer.coordIconSize(f2), f3 - 2.0f) + 8.0f * f2 + 12.0f * f2 * 2.0f;
        for (n = 0; n < 3; ++n) {
            object[n] = this.slot(COORD_SLOTS[n], type.textPx(), (float)Math.ceil(fArray[n]), f);
            f5 += object[n];
        }
        if (bl) {
            f4 = Math.max(f4, f3);
        }
        return new CoordPlan(list, type, (float[])object, Math.round(f5), Math.max(1, Math.round(f4)));
    }

    private void drawCoordinates(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, CoordPlan coordPlan, boolean bl, DrawTransform drawTransform, float f) {
        float f2;
        float f3;
        float f4;
        float f5 = drawTransform.alpha();
        if (f5 <= 0.001f || coordPlan.rows().isEmpty()) {
            return;
        }
        float f6 = HudRenderer.scaleOf(hudElementState);
        float f7 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f8 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f9 = hudElementState.width;
        float f10 = hudElementState.height;
        Type type = coordPlan.type();
        boolean bl2 = HudRenderer.alignsRight(hudElementState, f);
        float f11 = 20.0f * f6;
        ArrayList<Step> arrayList = new ArrayList<Step>(coordPlan.rows().size());
        float f12 = f8;
        for (int i = 0; i < coordPlan.rows().size(); ++i) {
            CoordRow coordRow = coordPlan.rows().get(i);
            f4 = HudRenderer.smooth(coordRow.anim());
            float f13 = f11 * f4;
            float f14 = Math.round(f12);
            float f15 = Math.round(f12 + f13);
            f12 += f13;
            if (f15 <= f14) continue;
            float f16 = Math.round(f9 * (1.0f - f4));
            f3 = bl2 ? f7 + f16 : f7 - f16;
            f2 = f5 * (coordRow.enabled() ? 1.0f : 0.35f) * Math.min(1.0f, coordRow.anim() * 1.5f);
            arrayList.add(new Step(i, f3, f14, f3 + f9, f15, f2));
        }
        this.drawRows(imDrawList, arrayList, HudRenderer.hudSurface(hudElementState), f7, f8, f9, f10, HudRenderer.rowsRadius(f6), f6, bl);
        float f17 = Math.min(HudRenderer.coordIconSize(f6), f11 - 2.0f);
        float f18 = 2.5f * f6;
        f4 = (float)Math.floor((f11 - (float)type.textPx()) * 0.5f);
        for (Step step : arrayList) {
            CoordRow coordRow = coordPlan.rows().get(step.item());
            f3 = step.b() - step.t();
            f2 = (f11 - f3) * 0.5f;
            float f19 = step.alpha() * coordRow.anim();
            boolean bl3 = f3 < f11 - 0.5f;
            boolean bl4 = bl3;
            if (bl3) {
                imDrawList.pushClipRect(step.l(), step.t(), step.r(), step.b(), true);
            }
            float f20 = Math.round(step.l() + 7.0f * f6);
            float f21 = Math.round(step.t() + (f11 - f17) * 0.5f - f2);
            ThemeImages.Texture texture = GameIcons.block(coordRow.block());
            if (texture != null) {
                imDrawList.addImageRounded(texture.id(), f20, f21, f20 + f17, f21 + f17, 0.0f, 0.0f, 1.0f, 1.0f, HudChrome.scaleAlpha(-1, f19), f18, 240);
            }
            float f22 = f20 + f17 + 8.0f * f6;
            float f23 = Math.round(step.t() + f4 - f2);
            int n = HudChrome.scaleAlpha(-1, f19 * (coordRow.here() ? 1.0f : 0.62f));
            for (int i = 0; i < 3; ++i) {
                HudChrome.tabular(imDrawList, type.text(), type.textPx(), f22, f23, n, coordRow.values()[i], true);
                f22 += coordPlan.slotW()[i] + 12.0f * f6;
            }
            if (!bl3) continue;
            imDrawList.popClipRect();
        }
    }

    private static float rowWidth(float f, float f2) {
        return Math.round(12.0f * f2 + f);
    }

    private ListPlan planModuleList(HudLayoutStore.HudElementState hudElementState, boolean bl, float f) {
        float f2;
        float f3 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f3);
        float f4 = 18.0f * f3;
        List<ModuleListRows.Row> list = this.moduleRows.ordered(type.text(), type.textPx(), HudChrome::width, hudElementState.anchorBottom);
        float f5 = 0.0f;
        float f6 = 0.0f;
        for (int i = 0; i < list.size(); ++i) {
            ModuleListRows.Row row = list.get(i);
            f5 = Math.max(f5, row.nameW());
            f6 += f4 * HudRenderer.smooth(row.anim());
        }
        if (list.isEmpty()) {
            this.moduleListW = bl ? HudRenderer.rowWidth(HudChrome.width(type.label(), type.labelPx(), NO_MODULES), f3) : 0.0f;
            return new ListPlan(list, type, Math.max(1, Math.round(this.moduleListW)), Math.round(f4));
        }
        if (bl) {
            f6 = Math.max(f6, f4);
        }
        this.moduleListW = (f2 = HudRenderer.rowWidth(f5, f3)) >= this.moduleListW || Math.abs(f2 - this.moduleListW) < 0.5f ? f2 : (this.moduleListW = this.moduleListW + (f2 - this.moduleListW) * (1.0f - (float)Math.exp(-16.0f * f)));
        return new ListPlan(list, type, Math.round(this.moduleListW), Math.max(1, Math.round(f6)));
    }

    private void drawModuleList(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, ListPlan listPlan, boolean bl, DrawTransform drawTransform, float f) {
        float f2;
        float f3;
        float f4;
        float f5;
        float f6;
        float f7 = drawTransform.alpha();
        if (f7 <= 0.001f) {
            return;
        }
        float f8 = HudRenderer.scaleOf(hudElementState);
        float f9 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f10 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f11 = hudElementState.width;
        float f12 = hudElementState.height;
        Type type = listPlan.type();
        boolean bl2 = HudRenderer.alignsRight(hudElementState, f);
        float f13 = 18.0f * f8;
        ArrayList<Step> arrayList = new ArrayList<Step>(Math.max(1, listPlan.rows().size()));
        if (listPlan.rows().isEmpty()) {
            f6 = HudRenderer.rowWidth(HudChrome.width(type.label(), type.labelPx(), NO_MODULES), f8);
            f5 = bl2 ? f9 + f11 - f6 : f9;
            arrayList.add(new Step(-1, f5, f10, f5 + f6, Math.round(f10 + f13), f7));
        } else {
            f6 = f10;
            for (int i = 0; i < listPlan.rows().size(); ++i) {
                ModuleListRows.Row row = listPlan.rows().get(i);
                float f14 = HudRenderer.smooth(row.anim());
                float f15 = f13 * f14;
                float f16 = Math.round(f6);
                f4 = Math.round(f6 + f15);
                f6 += f15;
                if (f4 <= f16) continue;
                f3 = HudRenderer.rowWidth(row.nameW(), f8);
                f2 = Math.round(f3 * (1.0f - f14));
                float f17 = bl2 ? f9 + f11 - f3 + f2 : f9 - f2;
                arrayList.add(new Step(i, f17, f16, f17 + f3, f4, f7 * Math.min(1.0f, row.anim() * 1.5f)));
            }
        }
        this.drawRows(imDrawList, arrayList, HudRenderer.hudSurface(hudElementState), f9, f10, f11, f12, HudRenderer.rowsRadius(f8), f8, bl);
        f6 = (float)Math.floor((f13 - (float)type.textPx()) * 0.5f);
        f5 = 6.0f * f8;
        for (Step step : arrayList) {
            if (step.item() < 0) {
                float f18 = HudChrome.width(type.label(), type.labelPx(), NO_MODULES);
                f4 = bl2 ? step.r() - f5 - f18 : step.l() + f5;
                HudChrome.text(imDrawList, type.label(), type.labelPx(), f4, step.t() + (float)Math.floor((f13 - (float)type.labelPx()) * 0.5f), HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f7), NO_MODULES, true);
                continue;
            }
            ModuleListRows.Row row = listPlan.rows().get(step.item());
            f4 = step.b() - step.t();
            f3 = bl2 ? step.r() - f5 - row.nameW() : step.l() + f5;
            f2 = step.t() + f6 - (f13 - f4) * 0.5f;
            boolean bl3 = f4 < f13 - 0.5f;
            boolean bl4 = bl3;
            if (bl3) {
                imDrawList.pushClipRect(step.l(), step.t(), step.r(), step.b(), true);
            }
            HudChrome.text(imDrawList, type.text(), type.textPx(), Math.round(f3), Math.round(f2), HudChrome.scaleAlpha(-1, f7 * row.anim() * row.anim()), row.module().name(), true);
            if (!bl3) continue;
            imDrawList.popClipRect();
        }
    }

    private float updateToastShift(class_310 class_3102, HudLayoutStore.HudElementState hudElementState, boolean bl, float f) {
        float f2 = bl || this.draggingId != null ? 0.0f : HudRenderer.toastClearance(class_3102, hudElementState);
        float f3 = f2;
        this.toastShift = bl || Math.abs(f2 - this.toastShift) < 0.5f ? f2 : (this.toastShift = this.toastShift + (f2 - this.toastShift) * (1.0f - (float)Math.exp(-12.0f * f)));
        return this.toastShift;
    }

    private static float toastClearance(class_310 class_3102, HudLayoutStore.HudElementState hudElementState) {
        if (hudElementState.anchorX != 2 || hudElementState.anchorBottom || class_3102.field_1690.field_1842) {
            return 0.0f;
        }
        class_1041 class_10412 = class_3102.method_22683();
        int n = class_10412.method_4495();
        int n2 = class_10412.method_4486();
        float f = 0.0f;
        for (Object obj : ((AccessorHudToastManager)((Object)class_3102.method_1566())).caesar$hudVisibleToasts()) {
            AccessorHudToastInstance accessorHudToastInstance = (AccessorHudToastInstance)obj;
            class_368 class_3683 = accessorHudToastInstance.caesar$hudToast();
            float f2 = accessorHudToastInstance.caesar$hudVisibility() == class_368.class_369.field_2209 ? accessorHudToastInstance.caesar$hudVisiblePortion() : 1.0f;
            float f3 = class_3683.method_71809(n2, f2) * (float)n;
            if (f3 >= hudElementState.x + hudElementState.width || f3 + (float)(class_3683.method_29049() * n) <= hudElementState.x) continue;
            f = Math.max(f, (class_3683.method_71808(accessorHudToastInstance.caesar$hudFirstSlot()) + (float)class_3683.method_29050()) * (float)n);
        }
        if (f <= 0.0f) {
            return 0.0f;
        }
        return class_3532.method_15363(f + 10.0f * ImGuiManager.getInstance().uiScale() - hudElementState.y, 0.0f, f);
    }

    private static float iconSize(float f) {
        return f >= 1.0f ? 18.0f * Math.max(1.0f, (float)Math.floor(f + 0.25f)) : (float)Math.round(18.0f * f);
    }

    private PotionPlan planPotions(HudLayoutStore.HudElementState hudElementState, List<PotionRow> list, boolean bl, float f) {
        float f2 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f2);
        float f3 = 22.0f * f2;
        ArrayList<PotionRow> arrayList = new ArrayList<PotionRow>(list);
        arrayList.sort(Comparator.comparingInt(PotionRow::ticks).thenComparing(PotionRow::name));
        if (hudElementState.anchorBottom) {
            Collections.reverse(arrayList);
        }
        ArrayList<PotionLine> arrayList2 = new ArrayList<PotionLine>(arrayList.size());
        float f4 = 0.0f;
        float f5 = 6.0f * f2 * 2.0f + Math.min(HudRenderer.iconSize(f2), f3 - 2.0f) + 6.0f * f2 + 14.0f * f2;
        for (PotionRow potionRow : arrayList) {
            float f6 = HudChrome.width(type.text(), type.textPx(), potionRow.name());
            float f7 = potionRow.amplifier().isEmpty() ? 0.0f : HudChrome.width(type.text(), type.textPx(), potionRow.amplifier());
            float f8 = potionRow.infinite() ? HudChrome.width(type.text(), type.textPx(), INFINITY) : HudChrome.tabularWidth(type.text(), type.textPx(), potionRow.duration());
            arrayList2.add(new PotionLine(potionRow, f6, f7, f8));
            f4 = Math.max(f4, f5 + f6 + (f7 > 0.0f ? 4.0f * f2 + f7 : 0.0f) + f8);
        }
        if (arrayList2.isEmpty()) {
            this.removeSlot("potions", type.textPx());
            float f9 = bl ? 6.0f * f2 * 2.0f + HudChrome.width(type.label(), type.labelPx(), NO_EFFECTS) : 1.0f;
            return new PotionPlan(arrayList2, type, Math.round(f9), Math.round(f3));
        }
        float f10 = this.slot("potions", type.textPx(), (float)Math.ceil(f4), f);
        return new PotionPlan(arrayList2, type, Math.round(f10), Math.round(f3 * (float)arrayList2.size()));
    }

    private void drawPotions(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, PotionPlan potionPlan, boolean bl, DrawTransform drawTransform) {
        float f = drawTransform.alpha();
        if (f <= 0.001f) {
            return;
        }
        float f2 = HudRenderer.scaleOf(hudElementState);
        float f3 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f4 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f5 = hudElementState.width;
        float f6 = hudElementState.height;
        Type type = potionPlan.type();
        float f7 = 22.0f * f2;
        float f8 = 6.0f * f2;
        int n = Math.max(1, potionPlan.lines().size());
        ArrayList<Step> arrayList = new ArrayList<Step>(n);
        for (int i = 0; i < n; ++i) {
            arrayList.add(new Step(potionPlan.lines().isEmpty() ? -1 : i, f3, Math.round(f4 + f7 * (float)i), f3 + f5, Math.round(f4 + f7 * (float)(i + 1)), f));
        }
        this.drawRows(imDrawList, arrayList, HudRenderer.hudSurface(hudElementState), f3, f4, f5, f6, HudRenderer.rowsRadius(f2), f2, bl);
        if (potionPlan.lines().isEmpty()) {
            HudChrome.text(imDrawList, type.label(), type.labelPx(), f3 + f8, f4 + (float)Math.floor((f7 - (float)type.labelPx()) * 0.5f), HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f), NO_EFFECTS, true);
            return;
        }
        float f9 = Math.min(HudRenderer.iconSize(f2), f7 - 2.0f);
        float f10 = (float)Math.floor((f7 - (float)type.textPx()) * 0.5f);
        for (Step step : arrayList) {
            ThemeImages.Texture texture;
            PotionLine potionLine = potionPlan.lines().get(step.item());
            PotionRow potionRow = potionLine.row();
            float f11 = Math.round(step.l() + f8);
            float f12 = Math.round(step.t() + (f7 - f9) * 0.5f);
            float f13 = f;
            if (!potionRow.infinite() && potionRow.ticks() <= 200) {
                f13 *= 0.55f + 0.45f * Math.abs((float)Math.cos((double)potionRow.ticks() * Math.PI / 10.0));
            }
            if ((texture = GameIcons.effect(potionRow.effect())) != null) {
                imDrawList.addImage(texture.id(), f11, f12, f11 + f9, f12 + f9, 0.0f, 0.0f, 1.0f, 1.0f, HudChrome.scaleAlpha(-1, f13));
            } else {
                int n2 = GuiPalette.abgr(0xFF000000 | potionRow.effect().comp_349().method_5556());
                imDrawList.addCircleFilled(f11 + f9 * 0.5f, f12 + f9 * 0.5f, f9 * 0.3f, HudChrome.scaleAlpha(n2, f13), 16);
            }
            float f14 = step.t() + f10;
            float f15 = f11 + f9 + 6.0f * f2;
            HudChrome.text(imDrawList, type.text(), type.textPx(), f15, f14, HudChrome.scaleAlpha(-1, f), potionRow.name(), true);
            if (potionLine.ampW() > 0.0f) {
                HudChrome.text(imDrawList, type.text(), type.textPx(), f15 + potionLine.nameW() + 4.0f * f2, f14, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f), potionRow.amplifier(), true);
            }
            float f16 = step.r() - f8 - potionLine.durationW();
            if (potionRow.infinite()) {
                HudChrome.text(imDrawList, type.text(), type.textPx(), f16, f14, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f), INFINITY, true);
                continue;
            }
            int n3 = potionRow.expiringSoon() ? HudChrome.WARN : HudChrome.TEXT_LABEL;
            HudChrome.tabular(imDrawList, type.text(), type.textPx(), f16, f14, HudChrome.scaleAlpha(n3, f), potionRow.duration(), true);
        }
    }

    private VanishPlan planVanish(HudLayoutStore.HudElementState hudElementState, boolean bl, float f) {
        float f2 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f2);
        float f3 = 22.0f * f2;
        ArrayList<VanishLine> arrayList = new ArrayList<VanishLine>();
        for (AntiVanishModule.HudEntry hudEntry : AntiVanishModule.hudEntries()) {
            String string = AntiVanishModule.hudTag(hudEntry);
            String object = AntiVanishModule.hudValue(hudEntry);
            boolean bl2 = "ALERT".equals(string) || "VANISH".equals(string);
            arrayList.add(new VanishLine(string, object, bl2, HudChrome.width(type.label(), type.labelPx(), string), HudChrome.width(type.text(), type.textPx(), object)));
        }
        if (hudElementState.anchorBottom) {
            Collections.reverse(arrayList);
        }
        if (arrayList.isEmpty()) {
            this.removeSlot("vanish", type.textPx());
            float f4 = bl ? 8.0f * f2 * 2.0f + HudChrome.width(type.label(), type.labelPx(), NO_VANISH) : 1.0f;
            return new VanishPlan(arrayList, type, 0.0f, Math.round(f4), Math.round(f3));
        }
        float f5 = 0.0f;
        float f6 = 0.0f;
        for (VanishLine vanishLine : arrayList) {
            f5 = Math.max(f5, vanishLine.tagW());
            f6 = Math.max(f6, vanishLine.valueW());
        }
        float f7 = 8.0f * f2 * 2.0f + f5 + 8.0f * f2 + f6;
        float f4 = this.slot("vanish", type.textPx(), (float)Math.ceil(f7), f);
        return new VanishPlan(arrayList, type, f5, Math.round(f4), Math.round(f3 * (float)arrayList.size()));
    }

    private void drawVanish(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, VanishPlan vanishPlan, boolean bl, DrawTransform drawTransform) {
        float f = drawTransform.alpha();
        if (f <= 0.001f) {
            return;
        }
        float f2 = HudRenderer.scaleOf(hudElementState);
        float f3 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f4 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f5 = hudElementState.width;
        float f6 = hudElementState.height;
        Type type = vanishPlan.type();
        float f7 = 22.0f * f2;
        float f8 = 8.0f * f2;
        int n = Math.max(1, vanishPlan.lines().size());
        ArrayList<Step> arrayList = new ArrayList<Step>(n);
        for (int i = 0; i < n; ++i) {
            arrayList.add(new Step(vanishPlan.lines().isEmpty() ? -1 : i, f3, Math.round(f4 + f7 * (float)i), f3 + f5, Math.round(f4 + f7 * (float)(i + 1)), f));
        }
        this.drawRows(imDrawList, arrayList, HudRenderer.hudSurface(hudElementState), f3, f4, f5, f6, HudRenderer.rowsRadius(f2), f2, bl);
        if (vanishPlan.lines().isEmpty()) {
            HudChrome.text(imDrawList, type.label(), type.labelPx(), f3 + f8, f4 + (float)Math.floor((f7 - (float)type.labelPx()) * 0.5f), HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f), NO_VANISH, true);
            return;
        }
        float f9 = (float)Math.floor((f7 - (float)type.textPx()) * 0.5f);
        for (Step step : arrayList) {
            VanishLine vanishLine = vanishPlan.lines().get(step.item());
            float f10 = step.t() + f9;
            float f11 = f10 + HudChrome.baselineOffset(type.text(), type.textPx(), type.label(), type.labelPx());
            float f12 = step.l() + f8;
            HudChrome.text(imDrawList, type.label(), type.labelPx(), f12, f11, HudChrome.scaleAlpha(vanishLine.urgent() ? HudChrome.WARN : HudChrome.TEXT_LABEL, f), vanishLine.tag(), true);
            HudChrome.text(imDrawList, type.text(), type.textPx(), f12 + vanishPlan.tagColumn() + 8.0f * f2, f10, HudChrome.scaleAlpha(-1, f), vanishLine.value(), true);
        }
    }

    private StaffPlan planStaff(HudLayoutStore.HudElementState hudElementState, boolean bl, float f) {
        Object object;
        float f2;
        float f3 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f3);
        float f4 = 22.0f * f3;
        StaffListModule.HudList hudList = StaffListModule.hudRows();
        ArrayList<StaffLine> arrayList = new ArrayList<StaffLine>(hudList.rows().size() + 1);
        for (StaffListModule.HudRow hudRow : hudList.rows()) {
            int n = this.staffFace(hudRow.id(), hudRow.nameHidden());
            String string = hudRow.presence() == StaffListModule.Presence.VANISHED ? "VANISHED" : (hudRow.presence() == StaffListModule.Presence.SPECTATOR ? "SPECTATOR" : "");
            f2 = string.isEmpty() ? 0.0f : HudChrome.width(type.label(), type.labelPx(), string);
            float f5 = f2;
            if (hudRow.watching()) {
                String string2 = hudRow.nearby() ? hudRow.distanceLabel() : hudRow.watchingFor();
                float f6 = HudChrome.tabularWidth(type.text(), type.textPx(), string2);
                float f7 = HudChrome.width(type.label(), type.labelPx(), WATCHING_YOU);
                float f8 = HudChrome.width(type.text(), type.textPx(), hudRow.name()) + (string.isEmpty() ? 0.0f : 8.0f * f3 + f2);
                arrayList.add(new StaffLine(hudRow.name(), n, WATCHING_YOU, false, f8, f7 + 4.0f * f3 + f6, true, hudRow.nearby(), hudRow.alertLevel(), string, f2, string2, f6, f7));
                continue;
            }
            arrayList.add(StaffLine.plain(hudRow.name(), n, string, false, HudChrome.width(type.text(), type.textPx(), hudRow.name()), f2));
        }
        if (hudList.more() > 0) {
            object = "+" + hudList.more() + " more";
            arrayList.add(StaffLine.plain((String)object, 0, "", true, HudChrome.width(type.label(), type.labelPx(), (String)object), 0.0f));
        }
        if (hudElementState.anchorBottom) {
            Collections.reverse(arrayList);
        }
        if (arrayList.isEmpty()) {
            this.removeSlot("staff", type.textPx());
            boolean bl2 = bl || StaffListModule.shouldShowHud();
            float f9 = bl2 ? 8.0f * f3 * 2.0f + HudChrome.width(type.label(), type.labelPx(), NO_STAFF) : 1.0f;
            return new StaffPlan(arrayList, type, "", Math.round(f9), Math.round(f4));
        }
        object = Integer.toString(hudList.rows().size() + hudList.more());
        float f10 = HudChrome.width(type.label(), type.labelPx(), STAFF_HEADER) + 5.0f * f3 + HudChrome.tabularWidth(type.text(), type.textPx(), (String)object);
        f2 = 0.0f;
        float f11 = 0.0f;
        for (StaffLine staffLine : arrayList) {
            f2 = Math.max(f2, staffLine.nameW());
            f11 = Math.max(f11, staffLine.stateW());
        }
        float f12 = HudRenderer.faceSize(f3) + 6.0f * f3 + f2 + (f11 > 0.0f ? 14.0f * f3 + f11 : 0.0f);
        float f13 = 8.0f * f3 * 2.0f + Math.max(f10, f12);
        float f14 = this.slot("staff", type.textPx(), (float)Math.ceil(f13), f);
        return new StaffPlan(arrayList, type, (String)object, Math.round(f14), Math.round(20.0f * f3 + f4 * (float)arrayList.size()));
    }

    private void drawStaff(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, StaffPlan staffPlan, boolean bl, DrawTransform drawTransform) {
        float f;
        Step step;
        int n;
        float f2 = drawTransform.alpha();
        if (f2 <= 0.001f) {
            return;
        }
        float f3 = HudRenderer.scaleOf(hudElementState);
        float f4 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f5 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f6 = hudElementState.width;
        float f7 = hudElementState.height;
        Type type = staffPlan.type();
        float f8 = 22.0f * f3;
        float f9 = 8.0f * f3;
        float f10 = (float)Math.floor((f8 - (float)type.labelPx()) * 0.5f);
        if (staffPlan.lines().isEmpty()) {
            List<Step> list = List.of(new Step(-1, f4, f5, f4 + f6, Math.round(f5 + f8), f2));
            this.drawRows(imDrawList, list, HudRenderer.hudSurface(hudElementState), f4, f5, f6, f7, HudRenderer.rowsRadius(f3), f3, bl);
            HudChrome.text(imDrawList, type.label(), type.labelPx(), f4 + f9, f5 + f10, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f2), NO_STAFF, true);
            return;
        }
        float f11 = 20.0f * f3;
        ArrayList<Step> arrayList = new ArrayList<Step>(staffPlan.lines().size() + 1);
        arrayList.add(new Step(-1, f4, f5, f4 + f6, Math.round(f5 + f11), f2));
        for (n = 0; n < staffPlan.lines().size(); ++n) {
            arrayList.add(new Step(n, f4, Math.round(f5 + f11 + f8 * (float)n), f4 + f6, Math.round(f5 + f11 + f8 * (float)(n + 1)), f2));
        }
        this.drawRows(imDrawList, arrayList, HudRenderer.hudSurface(hudElementState), f4, f5, f6, f7, HudRenderer.rowsRadius(f3), f3, bl);
        for (n = 1; n < arrayList.size(); ++n) {
            step = arrayList.get(n);
            StaffLine staffLine = staffPlan.lines().get(step.item());
            if (!staffLine.server()) continue;
            int n2 = HudRenderer.convexCorners(step, arrayList.get(n - 1), n < arrayList.size() - 1 ? arrayList.get(n + 1) : null);
            f = 0.14f;
            if (staffLine.alert() > 0.0f) {
                float f12 = (1.0f - staffLine.alert()) * 4000.0f;
                float f13 = 0.5f + 0.5f * (float)Math.cos((double)f12 * 2.0 * Math.PI / 500.0);
                f += 0.24f * staffLine.alert() * f13;
            }
            int n3 = HudChrome.scaleAlpha(HudChrome.WARN, f2 * f);
            if (n2 == 256) {
                imDrawList.addRectFilled(step.l(), step.t(), step.r(), step.b(), n3);
            } else {
                imDrawList.addRectFilled(step.l(), step.t(), step.r(), step.b(), n3, HudRenderer.rowsRadius(f3), n2);
            }
            imDrawList.addRectFilled(step.l() + 3.0f * f3, step.t() + 4.0f * f3, step.l() + 5.0f * f3, step.b() - 4.0f * f3, HudChrome.scaleAlpha(HudChrome.WARN, f2), 1.0f * f3);
        }
        step = arrayList.get(0);
        float f14 = step.t() + (float)Math.floor((step.b() - step.t() - (float)type.textPx()) * 0.5f);
        HudChrome.text(imDrawList, type.label(), type.labelPx(), f4 + f9, f14 + HudChrome.baselineOffset(type.text(), type.textPx(), type.label(), type.labelPx()), HudChrome.scaleAlpha(HudChrome.HEADER, f2), STAFF_HEADER, true);
        HudChrome.headerRule(imDrawList, f4 + f9, (float)Math.round(f5 + 20.0f * f3) - 1.0f, f6 - f9 * 2.0f, f2);
        HudChrome.tabular(imDrawList, type.text(), type.textPx(), f4 + f9 + HudChrome.width(type.label(), type.labelPx(), STAFF_HEADER) + 5.0f * f3, f14, HudChrome.scaleAlpha(-1, f2), staffPlan.count(), true);
        float f15 = HudRenderer.faceSize(f3);
        f = (float)Math.floor((f8 - (float)type.textPx()) * 0.5f);
        float f16 = f9 + f15 + 6.0f * f3;
        for (int i = 1; i < arrayList.size(); ++i) {
            Step step2 = arrayList.get(i);
            StaffLine staffLine = staffPlan.lines().get(step2.item());
            if (staffLine.more()) {
                HudChrome.text(imDrawList, type.label(), type.labelPx(), step2.l() + f16, step2.t() + f10, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f2), staffLine.name(), true);
                continue;
            }
            if (staffLine.face() != 0) {
                HudRenderer.drawFace(imDrawList, staffLine.face(), Math.round(step2.l() + f9), Math.round(step2.t() + (step2.b() - step2.t() - f15) * 0.5f), f15, f3, f2);
            }
            float f17 = step2.t() + f;
            float f18 = f17 + HudChrome.baselineOffset(type.text(), type.textPx(), type.label(), type.labelPx());
            HudChrome.text(imDrawList, type.text(), type.textPx(), step2.l() + f16, f17, HudChrome.scaleAlpha(-1, f2), staffLine.name(), true);
            if (staffLine.server()) {
                if (!staffLine.note().isEmpty()) {
                    HudChrome.text(imDrawList, type.label(), type.labelPx(), step2.l() + f16 + staffLine.nameW() - staffLine.noteW(), f18, HudChrome.scaleAlpha(HudChrome.WARN, f2), staffLine.note(), true);
                }
                float f19 = step2.r() - f9 - staffLine.stateW();
                HudChrome.text(imDrawList, type.label(), type.labelPx(), f19, f18, HudChrome.scaleAlpha(HudChrome.WARN, f2), staffLine.state(), true);
                HudChrome.tabular(imDrawList, type.text(), type.textPx(), f19 + staffLine.serverTagW() + 4.0f * f3, f17, HudChrome.scaleAlpha(staffLine.nearby() ? -1 : HudChrome.TEXT_LABEL, f2), staffLine.value(), true);
                continue;
            }
            if (staffLine.state().isEmpty()) continue;
            HudChrome.text(imDrawList, type.label(), type.labelPx(), step2.r() - f9 - staffLine.stateW(), f18, HudChrome.scaleAlpha(HudChrome.WARN, f2), staffLine.state(), true);
        }
    }

    private static float faceSize(float f) {
        int n = Math.round((float)Math.round(16.0f * f) / 8.0f) * 8;
        if ((float)n > 22.0f * f - 4.0f * f) {
            n -= 8;
        }
        return Math.max(8, n);
    }

    private static void drawFace(ImDrawList imDrawList, int n, float f, float f2, float f3, float f4, float f5) {
        float f6 = Math.max(1.0f, (float)Math.round(2.0f * f4));
        int n2 = HudChrome.scaleAlpha(-1, f5);
        imDrawList.addImageRounded(n, f, f2, f + f3, f2 + f3, 0.125f, 0.125f, 0.25f, 0.25f, n2, f6, 240);
        imDrawList.addImageRounded(n, f, f2, f + f3, f2 + f3, 0.625f, 0.125f, 0.75f, 0.25f, n2, f6, 240);
        imDrawList.addRect(f, f2, f + f3, f2 + f3, HudChrome.scaleAlpha(0x17FFFFFF, f5), f6, 0, 1.0f);
    }

    int staffFace(UUID uUID, boolean bl) {
        class_10868 class_108682;
        GpuTexture gpuTexture;
        class_2960 class_29602;
        class_310 class_3102 = class_310.method_1551();
        class_634 class_6342 = class_3102.method_1562();
        class_640 class_6402 = class_6342 == null ? null : class_6342.method_2871(uUID);
        class_640 class_6403 = class_6402;
        if (class_6402 != null) {
            class_29602 = class_6402.method_52810().comp_1626().comp_3627();
            this.staffSkins.put(uUID, class_29602);
            if (bl) {
                class_29602 = NameProtectModule.hiddenHead(uUID, class_6402.method_52810()).comp_1626().comp_3627();
            }
        } else if (bl) {
            class_29602 = NameProtectModule.hiddenHead(uUID, class_1068.method_4648(uUID)).comp_1626().comp_3627();
        } else {
            class_29602 = this.staffSkins.get(uUID);
            if (class_29602 == null) {
                class_29602 = class_1068.method_4648(uUID).comp_1626().comp_3627();
            }
        }
        try {
            gpuTexture = class_3102.method_1531().method_4619(class_29602).method_68004();
        }
        catch (IllegalStateException illegalStateException) {
            return 0;
        }
        if (!(gpuTexture instanceof class_10868) || (class_108682 = (class_10868)gpuTexture).isClosed()) {
            return 0;
        }
        if (this.nearestSkins.add(gpuTexture)) {
            int n = GL11.glGetInteger(32873);
            GL11.glBindTexture(3553, class_108682.method_68427());
            GL11.glTexParameteri(3553, 10241, 9728);
            GL11.glTexParameteri(3553, 10240, 9728);
            GL11.glBindTexture(3553, n);
        }
        return class_108682.method_68427();
    }

    private float planRadar(HudLayoutStore.HudElementState hudElementState, boolean bl) {
        if (!bl && !RadarModule.shouldShowHud()) {
            return 1.0f;
        }
        float f = this.radarModule != null ? this.radarModule.size() : 150.0f;
        return Math.max(2.0f, (float)Math.round(f * HudRenderer.scaleOf(hudElementState)));
    }

    private void drawRadar(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, float f, class_310 class_3102, boolean bl, DrawTransform drawTransform) {
        float f2;
        float f3;
        int n;
        float f4 = drawTransform.alpha();
        if (f4 <= 0.001f || f <= 1.0f) {
            return;
        }
        float f5 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f5);
        float f6 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f7 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f8 = f * 0.5f;
        float f9 = f6 + f8;
        float f10 = f7 + f8;
        int n2 = this.hudAccent();
        Surface surface = HudRenderer.hudSurface(hudElementState);
        if (bl) {
            HudRenderer.drawDiscShadow(imDrawList, f9, f10, f8, f5, f4);
        }
        imDrawList.addCircleFilled(f9, f10, f8, HudChrome.scaleAlpha(GuiPalette.fill(surface), f4), 0);
        SurfaceBackground.drawDisc(imDrawList, surface, f9, f10, f8, f4);
        this.measureRadarLetters(type.label(), type.labelPx());
        float f11 = Math.min(f8 * 0.42f, this.radarLetterHalf * 2.0f + 8.0f * f5);
        float f12 = f8 - f11;
        imDrawList.addCircle(f9, f10, f8 - f11 * 0.5f, HudChrome.scaleAlpha(HudChrome.INK, f4 * 0.4f), 0, f11);
        imDrawList.addCircle(f9, f10, f8 - 0.5f, HudChrome.scaleAlpha(HudChrome.GOLD, f4 * 0.6f), 0, Math.max(1.0f, f5));
        imDrawList.addCircle(f9, f10, f12, HudChrome.scaleAlpha(HudChrome.GOLD, f4 * 0.35f), 0, 1.0f);
        class_746 class_7462 = class_3102.field_1724;
        boolean bl2 = this.radarModule == null || this.radarModule.rotate();
        float f13 = class_3102.method_61966().method_60637(false);
        float f14 = class_7462 != null ? class_7462.method_5705(f13) : 180.0f;
        double d = Math.toRadians(f14);
        float f15 = (float)Math.sin(d);
        float f16 = (float)Math.cos(d);
        float f17 = f12 - 3.0f * f5;
        int n3 = HudChrome.scaleAlpha(0x1FFFFFFF, f4);
        int n4 = HudChrome.scaleAlpha(HudChrome.GOLD, f4 * 0.14f);
        for (float f18 : RADAR_RINGS) {
            imDrawList.addCircle(f9, f10, f17 * f18, n4, 0, 1.0f);
        }
        float f19 = (float)Math.floor(f9) + 0.5f;
        float f20 = (float)Math.floor(f10) + 0.5f;
        imDrawList.addLine(f19, f10 - f17, f19, f10 + f17, n3, 1.0f);
        imDrawList.addLine(f9 - f17, f20, f9 + f17, f20, n3, 1.0f);
        float f21 = f8 - 2.0f * f5;
        for (int i = 0; i < 360; i += 15) {
            if (i % 90 == 0) continue;
            n = i % 45 == 0 ? 1 : 0;
            double d2 = Math.toRadians(i);
            f3 = (float)Math.sin(d2);
            f2 = (float)(-Math.cos(d2));
            float f22 = bl2 ? -f3 * f16 - f2 * f15 : f3;
            float f23 = bl2 ? f3 * f15 - f2 * f16 : f2;
            float f24 = n != 0 ? f11 * 0.42f : f11 * 0.24f;
            int n5 = n != 0 ? HudChrome.scaleAlpha(HudChrome.GOLD, f4 * 0.85f) : HudChrome.scaleAlpha(HudChrome.MARBLE, f4 * 0.38f);
            imDrawList.addLine(f9 + f22 * f21, f10 + f23 * f21, f9 + f22 * (f21 - f24), f10 + f23 * (f21 - f24), n5, n != 0 ? Math.max(1.0f, 1.5f * f5) : 1.0f);
        }
        float f25 = f8 - f11 * 0.5f;
        for (n = 0; n < RADAR_LETTERS.length; ++n) {
            int n6 = RADAR_LETTER_DX[n];
            int n7 = RADAR_LETTER_DZ[n];
            f3 = bl2 ? (float)(-n6) * f16 - (float)n7 * f15 : (float)n6;
            f2 = bl2 ? (float)n6 * f15 - (float)n7 * f16 : (float)n7;
            int n8 = n == 0 ? HudChrome.CRIMSON : HudChrome.MARBLE;
            HudChrome.text(imDrawList, type.label(), type.labelPx(), Math.round(f9 + f3 * f25 - this.radarLetterW[n] * 0.5f), Math.round(f10 + f2 * f25 - this.radarLetterMid), HudChrome.scaleAlpha(n8, n == 0 ? f4 : f4 * 0.85f), RADAR_LETTERS[n], true);
        }
        if (this.radarModule != null && class_7462 != null && class_3102.field_1687 != null) {
            float f26 = Math.max(1.0f, this.radarModule.range());
            double d3 = (double)f26 * (double)f26;
            f3 = f17 / f26;
            double d4 = class_3532.method_16436(f13, class_7462.field_6014, class_7462.method_23317());
            double d5 = class_3532.method_16436(f13, class_7462.field_5969, class_7462.method_23321());
            float f27 = 3.2f * f5;
            float f28 = Math.max(1.0f, 0.75f * f5);
            int n9 = HudChrome.scaleAlpha(-1946157056, f4);
            int n10 = HudChrome.scaleAlpha(GuiPalette.abgr(this.radarModule.dotColor()), f4);
            for (class_742 class_7423 : class_3102.field_1687.method_18456()) {
                double d6;
                double d7;
                double d8;
                double d9;
                if (class_7423 == class_7462 || !this.radarModule.shows(class_7423) || d9 * (d8 = class_3532.method_16436(f13, class_7423.field_6014, class_7423.method_23317()) - d4) + d7 * (d6 = class_3532.method_16436(f13, class_7423.field_5969, class_7423.method_23321()) - d5) > d3) continue;
                float f29 = bl2 ? (float)(-d8 * (double)f16 - d6 * (double)f15) : (float)d8;
                float f30 = bl2 ? (float)(d8 * (double)f15 - d6 * (double)f16) : (float)d6;
                float f31 = f9 + f29 * f3;
                float f32 = f10 + f30 * f3;
                imDrawList.addCircleFilled(f31, f32, f27 + f28, n9, 12);
                imDrawList.addCircleFilled(f31, f32, f27, n10, 12);
            }
        }
        imDrawList.addCircleFilled(f9, f10, 6.0f * f5, HudChrome.scaleAlpha(n2, f4 * 0.25f), 0);
        imDrawList.addCircle(f9, f10, 4.5f * f5, HudChrome.scaleAlpha(HudChrome.GOLD, f4 * 0.7f), 0, 1.0f);
        imDrawList.addCircleFilled(f9, f10, 3.0f * f5, HudChrome.scaleAlpha(n2, f4), 0);
        float f33 = bl2 ? 0.0f : -f15;
        float f34 = bl2 ? -1.0f : f16;
        float f35 = f12 + 1.0f * f5;
        f3 = f12 - 5.0f * f5;
        float f36 = 3.5f * f5;
        imDrawList.addTriangleFilled(f9 + f33 * f35, f10 + f34 * f35, f9 + f33 * f3 - f34 * f36, f10 + f34 * f3 + f33 * f36, f9 + f33 * f3 + f34 * f36, f10 + f34 * f3 - f33 * f36, HudChrome.scaleAlpha(HudChrome.CRIMSON, f4));
        if (f12 >= 30.0f * f5) {
            this.drawRadarHeading(imDrawList, type, f9, f10 - f12 + 8.0f * f5, f14, f5, f4);
        }
    }

    private void drawRadarHeading(ImDrawList imDrawList, Type type, float f, float f2, float f3, float f4, float f5) {
        int n = Math.round(((f3 + 180.0f) % 360.0f + 360.0f) % 360.0f) % 360;
        String string = RADAR_POINTS[Math.round((float)n / 45.0f) % 8];
        String string2 = n + (this.radarDegreeGlyph ? "\u00b0" : "");
        ImFont imFont = type.label();
        int n2 = type.labelPx();
        float f6 = HudChrome.width(imFont, n2, string);
        float f7 = 4.0f * f4;
        float f8 = HudChrome.tabularWidth(imFont, n2, string2);
        float f9 = 5.0f * f4;
        float f10 = Math.round(f6 + f7 + f8 + f9 * 2.0f);
        float f11 = Math.round((float)n2 + 4.0f * f4);
        float f12 = Math.round(f - f10 * 0.5f);
        float f13 = Math.round(f2);
        imDrawList.addRectFilled(f12, f13, f12 + f10, f13 + f11, HudChrome.scaleAlpha(HudChrome.INK, f5 * 0.72f), f11 * 0.5f);
        imDrawList.addRect(f12, f13, f12 + f10, f13 + f11, HudChrome.scaleAlpha(HudChrome.GOLD, f5 * 0.4f), f11 * 0.5f, 0, 1.0f);
        float f14 = Math.round(f13 + (f11 - (float)n2) * 0.5f);
        HudChrome.text(imDrawList, imFont, n2, f12 + f9, f14, HudChrome.scaleAlpha(HudChrome.GOLD, f5), string, false);
        HudChrome.tabular(imDrawList, imFont, n2, f12 + f9 + f6 + f7, f14, HudChrome.scaleAlpha(HudChrome.MARBLE, f5), string2, false);
    }

    private static void drawDiscShadow(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5) {
        float f6 = Math.max(1.0f, f4);
        int n = HudChrome.scaleAlpha(0xD000000, f5);
        for (int i = 3; i >= 1; --i) {
            imDrawList.addCircleFilled(f, f2 + f6 * 0.5f, f3 + ((float)i + 0.5f) * f6, n, 0);
        }
    }

    private void measureRadarLetters(ImFont imFont, int n) {
        if (imFont == this.radarLetterFont && n == this.radarLetterPx) {
            return;
        }
        this.radarLetterFont = imFont;
        this.radarLetterPx = n;
        this.radarDegreeGlyph = imFont == null || imFont.findGlyphNoFallback(176).isValidPtr();
        for (int i = 0; i < RADAR_LETTERS.length; ++i) {
            this.radarLetterW[i] = HudChrome.width(imFont, n, RADAR_LETTERS[i]);
        }
        float f = this.capTop(imFont, n);
        float f2 = HudChrome.ascent(imFont, n);
        this.radarLetterMid = (f + f2) * 0.5f;
        this.radarLetterHalf = (f2 - f) * 0.5f;
    }

    private HotkeyPlan planHotkeys(HudLayoutStore.HudElementState hudElementState, boolean bl, float f) {
        List<Object> list;
        float f2 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f2);
        float f3 = 22.0f * f2;
        List<Object> list2 = list = bl || HotkeysModule.shouldShowHud() ? this.hotkeyLinesFor(type) : List.of();
        if (list.isEmpty()) {
            this.removeSlot("hotkeys", type.textPx());
            float f4 = bl ? 8.0f * f2 * 2.0f + HudChrome.width(type.label(), type.labelPx(), NO_HOTKEYS) : 1.0f;
            return new HotkeyPlan(list, type, Math.round(f4), Math.round(f3));
        }
        float f5 = this.hotkeyNameColumn + 16.0f * f2 + HudRenderer.keycapWidth(this.hotkeyKeyColumn, f2);
        float f6 = 8.0f * f2 * 2.0f + Math.max(this.hotkeyHeaderW, f5);
        float f7 = this.slot("hotkeys", type.textPx(), (float)Math.ceil(f6), f);
        return new HotkeyPlan(list, type, Math.round(f7), Math.round(20.0f * f2 + f3 * (float)list.size()));
    }

    private List<HotkeyLine> hotkeyLinesFor(Type type) {
        long l = ModuleRevision.current();
        if (l == this.hotkeyRevision && type.text() == this.hotkeyFont && type.textPx() == this.hotkeyTextPx && type.labelPx() == this.hotkeyKeyPx) {
            return this.hotkeyLines;
        }
        this.hotkeyRevision = l;
        this.hotkeyFont = type.text();
        this.hotkeyTextPx = type.textPx();
        this.hotkeyKeyPx = type.labelPx();
        ArrayList<HotkeyLine> arrayList = new ArrayList<HotkeyLine>();
        float f = 0.0f;
        float f2 = 0.0f;
        for (ClientModule clientModule : ModuleRegistry.all()) {
            int n = clientModule.keybind();
            if (n == -1) continue;
            String string = ClickGuiRenderer.keyName(n).toUpperCase(Locale.ROOT);
            float f3 = HudChrome.width(type.text(), type.textPx(), clientModule.name());
            float f4 = HudChrome.width(type.text(), type.labelPx(), string);
            arrayList.add(new HotkeyLine(clientModule.name(), string, clientModule.isEnabled(), f3, f4));
            f = Math.max(f, f3);
            f2 = Math.max(f2, f4);
        }
        this.hotkeyNameColumn = f;
        this.hotkeyKeyColumn = f2;
        this.hotkeyHeaderW = HudChrome.width(type.label(), type.labelPx(), HOTKEYS_HEADER);
        this.hotkeyCapMid = (this.capTop(type.text(), type.labelPx()) + HudChrome.ascent(type.text(), type.labelPx())) * 0.5f;
        this.hotkeyLines = List.copyOf(arrayList);
        return this.hotkeyLines;
    }

    private void drawHotkeys(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, HotkeyPlan hotkeyPlan, boolean bl, DrawTransform drawTransform) {
        float f = drawTransform.alpha();
        if (f <= 0.001f) {
            return;
        }
        float f2 = HudRenderer.scaleOf(hudElementState);
        float f3 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f4 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f5 = hudElementState.width;
        float f6 = hudElementState.height;
        Type type = hotkeyPlan.type();
        float f7 = 22.0f * f2;
        float f8 = 8.0f * f2;
        if (hotkeyPlan.lines().isEmpty()) {
            List<Step> list = List.of(new Step(-1, f3, f4, f3 + f5, Math.round(f4 + f7), f));
            this.drawRows(imDrawList, list, HudRenderer.hudSurface(hudElementState), f3, f4, f5, f6, HudRenderer.rowsRadius(f2), f2, bl);
            HudChrome.text(imDrawList, type.label(), type.labelPx(), f3 + f8, f4 + (float)Math.floor((f7 - (float)type.labelPx()) * 0.5f), HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f), NO_HOTKEYS, true);
            return;
        }
        float f9 = 20.0f * f2;
        ArrayList<Step> arrayList = new ArrayList<Step>(hotkeyPlan.lines().size() + 1);
        arrayList.add(new Step(-1, f3, f4, f3 + f5, Math.round(f4 + f9), f));
        for (int i = 0; i < hotkeyPlan.lines().size(); ++i) {
            arrayList.add(new Step(i, f3, Math.round(f4 + f9 + f7 * (float)i), f3 + f5, Math.round(f4 + f9 + f7 * (float)(i + 1)), f));
        }
        this.drawRows(imDrawList, arrayList, HudRenderer.hudSurface(hudElementState), f3, f4, f5, f6, HudRenderer.rowsRadius(f2), f2, bl);
        Step step = arrayList.get(0);
        float f10 = step.t() + (float)Math.floor((step.b() - step.t() - (float)type.textPx()) * 0.5f);
        float f11 = f10 + HudChrome.baselineOffset(type.text(), type.textPx(), type.label(), type.labelPx());
        HudChrome.text(imDrawList, type.label(), type.labelPx(), f3 + f8, f11, HudChrome.scaleAlpha(HudChrome.HEADER, f), HOTKEYS_HEADER, true);
        HudChrome.headerRule(imDrawList, f3 + f8, step.b() - 1.0f, f5 - f8 * 2.0f, f);
        float f12 = HudRenderer.keycapWidth(this.hotkeyKeyColumn, f2);
        float f13 = (float)Math.floor((f7 - (float)type.textPx()) * 0.5f);
        for (int i = 1; i < arrayList.size(); ++i) {
            Step step2 = arrayList.get(i);
            HotkeyLine hotkeyLine = hotkeyPlan.lines().get(step2.item());
            HudChrome.text(imDrawList, type.text(), type.textPx(), step2.l() + f8, step2.t() + f13, HudChrome.scaleAlpha(hotkeyLine.on() ? -1 : HudChrome.TEXT_LABEL, f), hotkeyLine.name(), true);
            this.drawKeycap(imDrawList, type, hotkeyLine, step2.r() - f8, (step2.t() + step2.b()) * 0.5f, f12, f2, f);
        }
    }

    private void drawKeycap(ImDrawList imDrawList, Type type, HotkeyLine hotkeyLine, float f, float f2, float f3, float f4, float f5) {
        float f6 = HudRenderer.keycapHeight(f4);
        float f7 = Math.round(f - f3);
        float f8 = Math.round(f2 - f6 * 0.5f);
        float f9 = Math.min(HudRenderer.hudRounding(), 4.0f) * f4;
        imDrawList.addRectFilled(f7, f8, f7 + f3, f8 + f6, HudChrome.scaleAlpha(0x1AFFFFFF, f5), f9);
        imDrawList.addRect(f7, f8, f7 + f3, f8 + f6, HudChrome.scaleAlpha(HudChrome.GOLD, f5 * 0.3f), f9, 0, 1.0f);
        HudChrome.text(imDrawList, type.text(), type.labelPx(), Math.round(f7 + (f3 - hotkeyLine.keyW()) * 0.5f), Math.round(f8 + f6 * 0.5f - this.hotkeyCapMid), HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f5), hotkeyLine.key(), true);
    }

    private static float keycapHeight(float f) {
        return Math.round(16.0f * f);
    }

    private static float keycapWidth(float f, float f2) {
        return Math.max(HudRenderer.keycapHeight(f2), (float)Math.ceil(f + 5.0f * f2 * 2.0f));
    }

    private SpotifyPlan planSpotify(HudLayoutStore.HudElementState hudElementState, boolean bl, float f) {
        float f2 = HudRenderer.scaleOf(hudElementState);
        Type type = Type.of(f2);
        if (!bl && !SpotifyHudModule.shouldShowHud()) {
            this.removeSlot("spotify", type.textPx());
            this.releaseSpotifyArt();
            this.lyricBlockH = 0.0f;
            return new SpotifyPlan(type, SpotifyLook.HIDDEN, SpotifyGlyph.NONE, "", "", 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, false, null, SpotifyColors.DEFAULT, 1.0f, Math.round(28.0f * f2));
        }
        SpotifyHudModule spotifyHudModule = SpotifyHudModule.get();
        SpotifyHudModule spotifyHudModule2 = SpotifyHudModule.active();
        NowPlaying nowPlaying = spotifyHudModule2 != null ? spotifyHudModule2.nowPlaying() : NowPlaying.WAITING;
        boolean bl2 = nowPlaying.active() && nowPlaying.hasTrack();
        boolean bl3 = bl || hudElementState.visible;
        boolean bl4 = bl3;
        if (bl2 && nowPlaying.source() == NowPlaying.Source.SESSION) {
            return this.planSpotifyCard(spotifyHudModule, nowPlaying, false, bl3, type, f2, bl, f);
        }
        if (bl && !bl2) {
            return this.planSpotifyCard(spotifyHudModule, SAMPLE_TRACK, true, true, type, f2, true, f);
        }
        this.releaseSpotifyArt();
        this.lyricBlockH = 0.0f;
        return this.planSpotifyCompact(spotifyHudModule, nowPlaying, type, f2, bl, f);
    }

    private SpotifyPlan planSpotifyCompact(SpotifyHudModule spotifyHudModule, NowPlaying nowPlaying, Type type, float f, boolean bl, float f2) {
        Object object;
        String string;
        boolean bl2 = spotifyHudModule == null || spotifyHudModule.showArtist();
        String string2 = "";
        SpotifyGlyph spotifyGlyph = SpotifyGlyph.NONE;
        boolean bl3 = false;
        switch (nowPlaying.status()) {
            case PLAYING: 
            case PAUSED: {
                spotifyGlyph = nowPlaying.playing() ? SpotifyGlyph.PLAYING : SpotifyGlyph.PAUSED;
                this.foldTrack(nowPlaying, type.text());
                string = nowPlaying.hasTrack() ? this.spotifyTitle : "Not playing";
                object = string;
                if (!bl2) break;
                string2 = this.spotifyArtist;
                break;
            }
            case NOT_RUNNING: {
                string = "Spotify is not open";
                bl3 = true;
                break;
            }
            case UNSUPPORTED: {
                string = "Spotify \u00b7 Windows only";
                bl3 = true;
                break;
            }
            default: {
                string = "Nothing playing";
                bl3 = true;
            }
        }
        object = bl3 ? type.label() : type.text();
        int n = bl3 ? type.labelPx() : type.textPx();
        float f3 = HudChrome.width((ImFont)object, n, string);
        float f4 = string2.isEmpty() ? 0.0f : HudChrome.width(type.label(), type.labelPx(), string2);
        float f5 = spotifyGlyph == SpotifyGlyph.NONE ? 0.0f : 20.0f * f;
        float f6 = 12.0f * f * 2.0f + f5;
        float f7 = Math.max(40.0f * f, (spotifyHudModule != null ? spotifyHudModule.cardWidth() : 320.0f) * f - f6);
        float f8 = Math.min(Math.max(f3, f4), f7);
        float f9 = this.slot("spotify", type.textPx(), (float)Math.ceil(f6 + f8), f2);
        float f10 = string2.isEmpty() ? 28.0f * f : 8.0f * f * 2.0f + (float)type.textPx() + 2.0f * f + (float)type.labelPx();
        float f11 = Math.max(1.0f, f9 - f6);
        boolean bl4 = spotifyHudModule == null || spotifyHudModule.scrollTitles();
        float f12 = 40.0f * f;
        float[] fArray = this.marquee(string, string2, f3, f4, f11, bl4, nowPlaying.playing() || bl, f12, f, f2);
        return new SpotifyPlan(type, bl3 ? SpotifyLook.IDLE : SpotifyLook.COMPACT, spotifyGlyph, string, string2, f3, f4, fArray[0], fArray[1], f12, bl4, null, SpotifyColors.of(spotifyHudModule), Math.round(f9), Math.round(f10));
    }

    private void drawSpotify(ImDrawList imDrawList, HudLayoutStore.HudElementState hudElementState, SpotifyPlan spotifyPlan, boolean bl, DrawTransform drawTransform) {
        float f = drawTransform.alpha();
        if (f <= 0.001f || spotifyPlan.look() == SpotifyLook.HIDDEN) {
            return;
        }
        float f2 = HudRenderer.scaleOf(hudElementState);
        float f3 = Math.round(hudElementState.x + drawTransform.xOffset());
        float f4 = Math.round(hudElementState.y + drawTransform.yOffset());
        float f5 = hudElementState.width;
        float f6 = hudElementState.height;
        Surface surface = HudRenderer.hudSurface(hudElementState);
        boolean bl2 = HudChrome.needsTextGuard(surface);
        HudChrome.card(imDrawList, surface, f3, f4, f5, f6, HudRenderer.hudRounding() * f2, f, bl, f2);
        if (spotifyPlan.look() == SpotifyLook.CARD) {
            this.drawSpotifyCard(imDrawList, spotifyPlan, f3, f4, f5, f6, f2, f, bl2);
        } else {
            this.drawSpotifyCompact(imDrawList, spotifyPlan, f3, f4, f5, f6, f2, f, bl2);
        }
    }

    private void drawSpotifyCompact(ImDrawList imDrawList, SpotifyPlan spotifyPlan, float f, float f2, float f3, float f4, float f5, float f6, boolean bl) {
        Type type = spotifyPlan.type();
        float f7 = f + 12.0f * f5;
        if (spotifyPlan.glyph() != SpotifyGlyph.NONE) {
            this.drawPlayState(imDrawList, f7, f2 + f4 * 0.5f, 10.0f * f5, spotifyPlan.glyph() == SpotifyGlyph.PLAYING, f6);
            f7 += 20.0f * f5;
        }
        float f8 = Math.max(1.0f, f + f3 - 12.0f * f5 - f7);
        if (spotifyPlan.look() == SpotifyLook.IDLE) {
            float f9 = f2 + (float)Math.floor((f4 - (float)type.labelPx()) * 0.5f);
            HudRenderer.marqueeLine(imDrawList, type.label(), type.labelPx(), f7, f9, f8, spotifyPlan.titleW(), 0.0f, spotifyPlan.loopGap(), false, spotifyPlan.title(), HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f6), bl);
            return;
        }
        float f10 = spotifyPlan.glyph() == SpotifyGlyph.PAUSED ? 0.62f : 1.0f;
        boolean bl2 = !spotifyPlan.artist().isEmpty();
        float f11 = bl2 ? (float)type.textPx() + 2.0f * f5 + (float)type.labelPx() : (float)type.textPx();
        float f12 = f2 + (float)Math.floor((f4 - f11) * 0.5f);
        HudRenderer.marqueeLine(imDrawList, type.text(), type.textPx(), f7, f12, f8, spotifyPlan.titleW(), spotifyPlan.titleOffset(), spotifyPlan.loopGap(), spotifyPlan.scroll(), spotifyPlan.title(), HudChrome.scaleAlpha(spotifyPlan.colors().title(), f6 * f10), bl);
        if (bl2) {
            float f13 = f12 + (float)type.textPx() + 2.0f * f5;
            HudRenderer.marqueeLine(imDrawList, type.label(), type.labelPx(), f7, f13, f8, spotifyPlan.artistW(), spotifyPlan.artistOffset(), spotifyPlan.loopGap(), spotifyPlan.scroll(), spotifyPlan.artist(), HudChrome.scaleAlpha(spotifyPlan.colors().artist(), f6), bl);
        }
    }

    private void drawPlayState(ImDrawList imDrawList, float f, float f2, float f3, boolean bl, float f4) {
        float f5 = Math.round(f2 - f3 * 0.5f);
        float f6 = f5 + (float)Math.round(f3);
        if (bl) {
            imDrawList.addTriangleFilled(f, f5, f + f3 * 0.9f, (f5 + f6) * 0.5f, f, f6, HudChrome.scaleAlpha(this.hudAccent(), f4));
            return;
        }
        float f7 = Math.max(2.0f, (float)Math.round(f3 * 0.3f));
        float f8 = Math.max(2.0f, (float)Math.round(f3 * 0.25f));
        int n = HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f4);
        float f9 = Math.round(f + (f3 - f7 * 2.0f - f8) * 0.5f);
        imDrawList.addRectFilled(f9, f5, f9 + f7, f6, n, 1.0f);
        imDrawList.addRectFilled(f9 + f7 + f8, f5, f9 + f7 * 2.0f + f8, f6, n, 1.0f);
    }

    private SpotifyPlan planSpotifyCard(SpotifyHudModule spotifyHudModule, NowPlaying nowPlaying, boolean bl, boolean bl2, Type type, float f, boolean bl3, float f2) {
        boolean bl4;
        boolean bl5 = spotifyHudModule == null || spotifyHudModule.showArtist();
        boolean bl6 = spotifyHudModule == null || spotifyHudModule.showAlbumArt();
        boolean bl7 = spotifyHudModule == null || spotifyHudModule.showProgress();
        boolean bl8 = spotifyHudModule == null || spotifyHudModule.showLyrics();
        boolean bl9 = spotifyHudModule == null || spotifyHudModule.scrollTitles();
        long l = System.currentTimeMillis();
        this.foldTrack(nowPlaying, type.text());
        String string = this.spotifyTitle;
        String string2 = bl5 ? this.spotifyArtist : "";
        boolean bl10 = nowPlaying.hasTimeline();
        long l2 = nowPlaying.positionMs();
        if (!bl) {
            this.spotifyClock.update(nowPlaying, l);
            l2 = this.spotifyClock.positionAt(l);
        }
        float f3 = this.capTop(type.label(), type.labelPx());
        float f4 = (float)type.labelPx() + 3.0f * f + (float)type.textPx() + (string2.isEmpty() ? 0.0f : 1.0f * f + (float)type.labelPx()) + 7.0f * f;
        boolean bl11 = bl7 && bl10;
        float f5 = bl11 ? f4 + (float)type.labelPx() + 6.0f * f + HudRenderer.progressHeight(f) : f4 + HudChrome.ascent(type.label(), type.labelPx());
        float f6 = Math.round(f5 - f3);
        float f7 = 10.0f * f;
        float f8 = Math.round(Math.max(200.0f, spotifyHudModule != null ? spotifyHudModule.cardWidth() : 320.0f) * f);
        boolean bl12 = bl6 && f8 - f7 * 2.0f - f6 - 10.0f * f >= 128.0f * f;
        float f9 = f8 - f7 * 2.0f - (bl12 ? f6 + 10.0f * f : 0.0f);
        String string3 = "";
        Object object = "";
        float f10 = 0.0f;
        if (bl10) {
            long l3 = l2 / 1000L;
            long l4 = (nowPlaying.durationMs() + 500L) / 1000L;
            string3 = HudRenderer.formatSeconds(l3);
            object = MINUS + HudRenderer.formatSeconds(Math.max(0L, l4 - l3));
            f10 = HudRenderer.clamp01((float)l2 / (float)nowPlaying.durationMs());
        }
        float f11 = HudChrome.width(type.text(), type.textPx(), string);
        float f12 = string2.isEmpty() ? 0.0f : HudChrome.width(type.label(), type.labelPx(), string2);
        float f13 = 40.0f * f;
        float[] fArray = this.marquee(string, string2, f11, f12, f9, bl9, nowPlaying.playing() || bl3, f13, f, f2);
        boolean bl13 = bl ? bl8 && bl10 : (bl4 = bl2 && spotifyHudModule != null && spotifyHudModule.wantsLyrics(nowPlaying));
        Lyrics lyrics = !bl4 ? null : (bl ? SAMPLE_LYRICS : spotifyHudModule.lyricsFor(nowPlaying));
        boolean bl14 = spotifyHudModule == null || spotifyHudModule.lyricsOnline();
        int n = spotifyHudModule == null ? 2 : spotifyHudModule.lyricLines();
        SpotifyHudModule.LyricMotion lyricMotion = spotifyHudModule == null ? SpotifyHudModule.LyricMotion.WAVE : spotifyHudModule.lyricMotion();
        SpotifyHudModule.LyricHighlight lyricHighlight = spotifyHudModule == null ? SpotifyHudModule.LyricHighlight.OFF : spotifyHudModule.lyricHighlight();
        LyricView lyricView = this.planLyrics(lyrics, bl4, bl14, l2, n, lyricMotion, lyricHighlight, type, f8 - f7 * 2.0f, f, f2, l);
        float f14 = nowPlaying.playing() ? 1.0f : 0.0f;
        this.lyricPlaying += (f14 - this.lyricPlaying) * (1.0f - (float)Math.exp(-8.0f * f2));
        float f15 = 0.7f + 0.3f * this.lyricPlaying;
        SpotifyCard spotifyCard = new SpotifyCard(nowPlaying, bl, bl12, f6, f7 - f3, f9, bl10, string3, (String)object, f10, bl11, lyricView, f15);
        float f16 = f7 * 2.0f + f6 + lyricView.height();
        return new SpotifyPlan(type, SpotifyLook.CARD, SpotifyGlyph.NONE, string, string2, f11, f12, fArray[0], fArray[1], f13, bl9, spotifyCard, SpotifyColors.of(spotifyHudModule), f8, Math.round(f16));
    }

    private void drawSpotifyCard(ImDrawList imDrawList, SpotifyPlan spotifyPlan, float f, float f2, float f3, float f4, float f5, float f6, boolean bl) {
        LyricView lyricView;
        float f7;
        SpotifyCard spotifyCard = spotifyPlan.card();
        Type type = spotifyPlan.type();
        float f8 = 10.0f * f5;
        boolean bl2 = spotifyCard.track().playing();
        float f9 = f + f8;
        if (spotifyCard.art()) {
            this.drawAlbumArt(imDrawList, spotifyCard, f9, f2 + f8, spotifyCard.header(), f5, f6);
            f9 += spotifyCard.header() + 10.0f * f5;
        } else {
            this.releaseSpotifyArt();
        }
        float f10 = spotifyCard.column();
        float f11 = f2 + spotifyCard.textTop();
        HudChrome.text(imDrawList, type.label(), type.labelPx(), f9, Math.round(f11), HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f6), bl2 ? "NOW PLAYING" : "PAUSED", bl);
        HudRenderer.marqueeLine(imDrawList, type.text(), type.textPx(), f9, Math.round(f11 += (float)type.labelPx() + 3.0f * f5), f10, spotifyPlan.titleW(), spotifyPlan.titleOffset(), spotifyPlan.loopGap(), spotifyPlan.scroll(), spotifyPlan.title(), HudChrome.scaleAlpha(spotifyPlan.colors().title(), f6), bl);
        f11 += (float)type.textPx();
        if (!spotifyPlan.artist().isEmpty()) {
            HudRenderer.marqueeLine(imDrawList, type.label(), type.labelPx(), f9, Math.round(f11 += 1.0f * f5), f10, spotifyPlan.artistW(), spotifyPlan.artistOffset(), spotifyPlan.loopGap(), spotifyPlan.scroll(), spotifyPlan.artist(), HudChrome.scaleAlpha(spotifyPlan.colors().artist(), f6), bl);
            f11 += (float)type.labelPx();
        }
        f11 = Math.round(f11 + 7.0f * f5);
        this.drawTransport(imDrawList, type, spotifyCard, f9, f11, f10, f5, f6, bl);
        if (spotifyCard.progressBar()) {
            f7 = Math.round(f11 + (float)type.labelPx() + 6.0f * f5);
            this.drawProgress(imDrawList, f9, f7, f10, HudRenderer.progressHeight(f5), spotifyCard.progress(), bl2, f6);
        }
        LyricView lyricView2 = spotifyCard.lyrics();
        if (lyricView.height() > 0.5f) {
            f7 = Math.round(f2 + f8 + spotifyCard.header() + 12.0f * f5);
            this.drawLyrics(imDrawList, type, lyricView2, spotifyPlan.colors(), f + f8, f7, f3 - f8 * 2.0f, f2 + f4 - Math.max(1.0f, f5), f5, f6 * spotifyCard.lyricAlpha(), bl);
        }
    }

    private void drawAlbumArt(ImDrawList imDrawList, SpotifyCard spotifyCard, float f, float f2, float f3, float f4, float f5) {
        float f6 = Math.min(HudRenderer.hudRounding() * 0.5f, 4.0f) * f4;
        if (spotifyCard.sample()) {
            this.releaseSpotifyArt();
        }
        ThemeImages.Texture texture = spotifyCard.sample() ? null : this.spotifyArtTexture(spotifyCard.track().art());
        ThemeImages.Texture texture2 = texture;
        if (texture != null) {
            imDrawList.addImageRounded(texture.id(), f, f2, f + f3, f2 + f3, 0.0f, 0.0f, 1.0f, 1.0f, HudChrome.scaleAlpha(-1, f5), f6, 240);
        } else {
            imDrawList.addRectFilled(f, f2, f + f3, f2 + f3, HudChrome.scaleAlpha(0x12FFFFFF, f5), f6);
            float f7 = Math.max(2.0f, (float)Math.round(f3 * 0.07f));
            float f8 = Math.max(2.0f, (float)Math.round(f7 * 0.8f));
            float f9 = Math.round(f2 + f3 * 0.62f);
            float f10 = Math.round(f + (f3 - f7 * 3.0f - f8 * 2.0f) * 0.5f);
            int n = HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f5 * 0.45f);
            float[] fArray = new float[]{0.2f, 0.34f, 0.26f};
            for (int i = 0; i < fArray.length; ++i) {
                float f11 = f10 + (float)i * (f7 + f8);
                imDrawList.addRectFilled(f11, f9 - (float)Math.round(f3 * fArray[i]), f11 + f7, f9, n, 1.0f);
            }
        }
        imDrawList.addRect(f, f2, f + f3, f2 + f3, HudChrome.scaleAlpha(0x17FFFFFF, f5), f6, 0, 1.0f);
    }

    private void drawTransport(ImDrawList imDrawList, Type type, SpotifyCard spotifyCard, float f, float f2, float f3, float f4, float f5, boolean bl) {
        float f6;
        float f7;
        float f8;
        float f9;
        float f10;
        float f11;
        float f12 = 0.0f;
        float f13 = 0.0f;
        if (spotifyCard.timeline()) {
            f12 = HudChrome.tabularWidth(type.label(), type.labelPx(), spotifyCard.elapsed());
            f13 = HudChrome.tabularWidth(type.label(), type.labelPx(), spotifyCard.remaining());
            int n = HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f5);
            HudChrome.tabular(imDrawList, type.label(), type.labelPx(), f, f2, n, spotifyCard.elapsed(), bl);
            HudChrome.tabular(imDrawList, type.label(), type.labelPx(), Math.round(f + f3 - f13), f2, n, spotifyCard.remaining(), bl);
        }
        if ((f11 = f + f3 * 0.5f) - (f10 = (f9 = Math.max(4.0f, (float)Math.round(8.0f * f4))) * 2.0f + (f8 = Math.max(5.0f, (float)Math.round(10.0f * f4))) + (f7 = (float)Math.round(14.0f * f4)) * 2.0f) * 0.5f < f + f12 + (f6 = 8.0f * f4) || f11 + f10 * 0.5f > f + f3 - f13 - f6) {
            return;
        }
        float f14 = f2 + (this.capTop(type.label(), type.labelPx()) + HudChrome.ascent(type.label(), type.labelPx())) * 0.5f;
        float f15 = Math.round(f11 - f8 * 0.5f);
        float[] fArray = new float[]{f15 - f7 - f9, f15, f15 + f8 + f7};
        float[] fArray2 = new float[]{f9, f8, f9};
        float f16 = Math.round(3.0f * f4);
        float f17 = ImGui.getMousePosX();
        float f18 = ImGui.getMousePosY();
        for (int i = 0; i < 3; ++i) {
            float f19 = fArray[i] - f16;
            float f20 = fArray[i] + fArray2[i] + f16;
            float f21 = (float)Math.round(f14 - fArray2[i] * 0.5f) - f16;
            float f22 = (float)Math.round(f14 + fArray2[i] * 0.5f) + f16;
            this.spotifyButtons[i * 4] = f19;
            this.spotifyButtons[i * 4 + 1] = f21;
            this.spotifyButtons[i * 4 + 2] = f20;
            this.spotifyButtons[i * 4 + 3] = f22;
            boolean bl2 = this.chatInput && f17 >= f19 && f17 <= f20 && f18 >= f21 && f18 <= f22;
            boolean bl3 = bl2;
            if (bl2) {
                imDrawList.addRectFilled(f19, f21, f20, f22, HudChrome.scaleAlpha(0x26FFFFFF, f5), (f20 - f19) * 0.5f);
            }
            int n = HudChrome.scaleAlpha(bl2 || i == 1 ? HudChrome.TEXT_NAME : HudChrome.TEXT_LABEL, f5);
            if (i == 1) {
                HudRenderer.drawPlayPauseGlyph(imDrawList, fArray[i], f14, f8, spotifyCard.track().playing(), n);
                continue;
            }
            HudRenderer.drawSkipGlyph(imDrawList, fArray[i], f14, f9, i == 2, n);
        }
        this.spotifyButtonsDrawn = true;
    }

    private int spotifyButtonAt(float f, float f2) {
        for (int i = 0; i < SPOTIFY_BUTTONS.length; ++i) {
            if (!(f >= this.spotifyButtons[i * 4] && f <= this.spotifyButtons[i * 4 + 2] && f2 >= this.spotifyButtons[i * 4 + 1] && f2 <= this.spotifyButtons[i * 4 + 3])) continue;
            return i;
        }
        return -1;
    }

    private static void drawSkipGlyph(ImDrawList imDrawList, float f, float f2, float f3, boolean bl, int n) {
        float f4 = Math.round(f2 - f3 * 0.5f);
        float f5 = f4 + f3;
        float f6 = (f4 + f5) * 0.5f;
        float f7 = Math.max(1.0f, (float)Math.round(f3 * 0.2f));
        if (bl) {
            imDrawList.addTriangleFilled(f, f4, f + f3 - f7, f6, f, f5, n);
            imDrawList.addRectFilled(f + f3 - f7, f4, f + f3, f5, n);
        } else {
            imDrawList.addRectFilled(f, f4, f + f7, f5, n);
            imDrawList.addTriangleFilled(f + f3, f4, f + f3, f5, f + f7, f6, n);
        }
    }

    private static void drawPlayPauseGlyph(ImDrawList imDrawList, float f, float f2, float f3, boolean bl, int n) {
        float f4 = Math.round(f2 - f3 * 0.5f);
        float f5 = f4 + f3;
        if (bl) {
            float f6 = Math.max(2.0f, (float)Math.round(f3 * 0.3f));
            float f7 = Math.max(2.0f, (float)Math.round(f3 * 0.24f));
            float f8 = Math.round(f + (f3 - f6 * 2.0f - f7) * 0.5f);
            imDrawList.addRectFilled(f8, f4, f8 + f6, f5, n, 1.0f);
            imDrawList.addRectFilled(f8 + f6 + f7, f4, f8 + f6 * 2.0f + f7, f5, n, 1.0f);
            return;
        }
        float f9 = Math.round(f3 * 0.08f);
        imDrawList.addTriangleFilled(f + f9, f4, f + f9 + f3 * 0.86f, (f4 + f5) * 0.5f, f + f9, f5, n);
    }

    private void drawProgress(ImDrawList imDrawList, float f, float f2, float f3, float f4, float f5, boolean bl, float f6) {
        float f7 = f4 * 0.5f;
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, HudChrome.scaleAlpha(0x1AFFFFFF, f6), f7);
        float f8 = Math.round(f3 * HudRenderer.clamp01(f5));
        if (f8 < 1.0f) {
            return;
        }
        imDrawList.addRectFilled(f, f2, f + f8, f2 + f4, HudChrome.scaleAlpha(bl ? this.hudAccent() : HudChrome.TEXT_LABEL, f6), f7);
    }

    private static float progressHeight(float f) {
        return Math.max(1.0f, (float)Math.round(2.0f * f));
    }

    private LyricView planLyrics(Lyrics lyrics, boolean bl, boolean bl2, long l, int n, SpotifyHudModule.LyricMotion lyricMotion, SpotifyHudModule.LyricHighlight lyricHighlight, Type type, float f, float f2, float f3, long l2) {
        float f4;
        List<LyricItem> list = List.of();
        String string = null;
        float f5 = -1.0f;
        boolean bl3 = false;
        if (!bl) {
            this.lyricLoadingSince = 0L;
            f5 = 0.0f;
        } else {
            if (lyrics == null || lyrics.status() != Lyrics.Status.LOADING) {
                this.lyricLoadingSince = 0L;
            } else if (this.lyricLoadingSince == 0L) {
                this.lyricLoadingSince = l2;
            }
            if (lyrics != null) {
                switch (lyrics.status()) {
                    case LOADING: {
                        string = l2 - this.lyricLoadingSince < 700L ? null : "Loading lyrics";
                        break;
                    }
                    case SYNCED: {
                        this.prepareLyrics(lyrics, type.text());
                        if (this.lyricReadable) {
                            list = new ArrayList(16);
                            f4 = this.lyricViewHeight(lyrics.synced(), n, type, f, f2);
                            this.syncedItems(list, lyrics.synced(), l, f4, lyricMotion, lyricHighlight, type, f, f2, f3);
                            f5 = f4 - ((float)type.textPx() - HudChrome.ascent(type.text(), type.textPx()));
                            bl3 = true;
                            break;
                        }
                        string = "Lyrics in a script the HUD font lacks";
                        break;
                    }
                    case PLAIN: {
                        string = "No synced lyrics";
                        break;
                    }
                    case INSTRUMENTAL: {
                        string = "Instrumental";
                        break;
                    }
                    case NOT_FOUND: {
                        string = bl2 ? "No lyrics found" : "No saved lyrics";
                        break;
                    }
                    case UNAVAILABLE: {
                        string = "Lyrics unavailable";
                    }
                }
            }
        }
        if (string != null) {
            f5 = (float)Math.round((float)(type.textPx() - type.labelPx()) * 0.5f) + HudChrome.ascent(type.label(), type.labelPx());
        }
        if (bl3) {
            this.lyricLastItems = list;
            this.lyricLeaveItems = null;
        } else {
            list = this.leavingItems(string == null, type, f2, f3);
        }
        f4 = f5 < 0.0f ? this.lyricBlockH : (f5 > 0.0f ? 12.0f * f2 + (float)Math.round(f5) : 0.0f);
        return new LyricView(list, string, this.easeLyricBlock(f4, f3));
    }

    private List<LyricItem> leavingItems(boolean bl, Type type, float f, float f2) {
        this.lyricSource = null;
        if (!this.lyricLastItems.isEmpty()) {
            this.lyricLeaveItems = this.lyricLastItems;
            this.lyricLeave = 0.0f;
            this.lyricLastItems = List.of();
        }
        if (this.lyricLeaveItems == null) {
            return List.of();
        }
        this.lyricLeave = Math.min(1.0f, this.lyricLeave + f2 / 0.32f);
        if (!bl || this.lyricLeave >= 1.0f) {
            this.lyricLeaveItems = null;
            return List.of();
        }
        ArrayList<LyricItem> arrayList = new ArrayList<LyricItem>(this.lyricLeaveItems.size());
        HudRenderer.addFaded(arrayList, this.lyricLeaveItems, HudRenderer.smooth(this.lyricLeave), 8.0f * f);
        return arrayList;
    }

    private static void addFaded(List<LyricItem> list, List<LyricItem> list2, float f, float f2) {
        for (LyricItem lyricItem : list2) {
            float f3 = lyricItem.alpha() * (1.0f - f);
            if (f3 <= 0.004f) continue;
            list.add(new LyricItem(lyricItem.text(), lyricItem.top() - f2 * f, lyricItem.highlight(), f3, lyricItem.progress(), lyricItem.fill()));
        }
    }

    private void syncedItems(List<LyricItem> list, SyncedLyrics syncedLyrics, long l, float f, SpotifyHudModule.LyricMotion lyricMotion, SpotifyHudModule.LyricHighlight lyricHighlight, Type type, float f2, float f3, float f4) {
        float f5;
        float f6;
        float f7 = 6.0f * f3;
        int n = syncedLyrics.indexAt(l + 200L);
        int n2 = syncedLyrics.firstWithTimeOf(n);
        int n3 = Math.max(0, n2);
        if (syncedLyrics != this.lyricSource) {
            this.lyricSource = syncedLyrics;
            this.lyricStart = n3;
            this.lyricShifts.clear();
            this.lyricClock = 0.0f;
            this.lyricFadeItems = null;
            this.lyricFade = 1.0f;
            this.lyricShown = new float[syncedLyrics.size() * 2];
            this.lyricBright = new float[syncedLyrics.size()];
            this.lyricBrightLo = 0;
            this.lyricBrightHi = -1;
            for (int i = Math.max(0, n2); i <= n; ++i) {
                this.lyricBright[i] = 1.0f;
            }
            if (n >= 0) {
                this.lyricBrightLo = Math.max(0, n2);
                this.lyricBrightHi = n;
            }
        }
        this.lyricClock += f4;
        this.lyricBreath = (this.lyricBreath + f4) % 1.6f;
        this.lyricCurrentFirst = n2;
        this.lyricCurrentLast = n;
        float f8 = lyricMotion == SpotifyHudModule.LyricMotion.WAVE ? 0.045f : 0.0f;
        float f9 = f8;
        if (n3 != this.lyricStart) {
            f6 = n3 > this.lyricStart ? this.restDistance(this.lyricStart, n3, type, f2, f3) : -1.0f;
            f5 = f6;
            if (lyricMotion != SpotifyHudModule.LyricMotion.FADE && f6 > 0.0f && f6 <= f + f7 + 0.5f) {
                if (this.lyricShifts.size() == 8) {
                    this.lyricShifts.remove(0);
                }
                this.lyricShifts.add(new LyricShift(f6, this.lyricClock, n3, f8));
            } else {
                this.lyricFadeItems = this.lyricLastItems;
                this.lyricFade = 0.0f;
                this.lyricShifts.clear();
                this.showView(syncedLyrics, n3, f, type, f2, f3);
            }
            this.lyricStart = n3;
        }
        this.updateBrightness(n2, n, f4);
        this.lyricFade = Math.min(1.0f, this.lyricFade + f4 / 0.32f);
        if (this.lyricFade >= 1.0f) {
            this.lyricFadeItems = null;
        }
        f6 = 1.37f;
        this.lyricShifts.removeIf(lyricShift -> this.lyricClock - lyricShift.at() > f6);
        if (this.lyricShifts.isEmpty()) {
            this.lyricClock = 0.0f;
        }
        f5 = 8.0f * f3;
        if (this.lyricFadeItems != null) {
            float f10 = HudRenderer.smooth(this.lyricFade);
            HudRenderer.addFaded(list, this.lyricFadeItems, f10, f5);
            this.addLyricView(list, syncedLyrics, this.lyricStart, f10, f5 * (1.0f - f10), f, l, lyricHighlight, type, f2, f3, f4);
        } else {
            this.addLyricView(list, syncedLyrics, this.lyricStart, 1.0f, 0.0f, f, l, lyricHighlight, type, f2, f3, f4);
        }
    }

    private void addLyricView(List<LyricItem> list, SyncedLyrics syncedLyrics, int n, float f, float f2, float f3, long l, SpotifyHudModule.LyricHighlight lyricHighlight, Type type, float f4, float f5, float f6) {
        float f7;
        float f8;
        float f9;
        float f10;
        int n2;
        float f11;
        float f12;
        int n3;
        String[] stringArray;
        ImFont imFont = type.text();
        int n4 = type.textPx();
        float f13 = 6.0f * f5;
        float f14 = 6.0f * f5;
        float f15 = (float)n4 + f14;
        boolean bl = lyricHighlight == SpotifyHudModule.LyricHighlight.KARAOKE;
        float f16 = 0.0f;
        for (int i = n; i < syncedLyrics.size() && f16 <= f3 + f15 * 2.0f; f16 += HudRenderer.lineHeight(stringArray, n4, f13) + f14, ++i) {
            stringArray = this.rowsFor(i, imFont, n4, f4);
            n3 = Math.max(1, stringArray.length);
            float f17 = f16 + this.lyricOffset(i) + f2;
            float f18 = 1.0f - 0.39999998f * HudRenderer.clamp01(f17 / f15 - 1.0f);
            f12 = this.lyricGlow(i, lyricHighlight);
            f11 = stringArray.length == 0 ? this.breakProgress(syncedLyrics, i, l) : 1.0f;
            for (n2 = 0; n2 < n3; ++n2) {
                f10 = f16 + (float)n2 * ((float)n4 + f13);
                f9 = this.updateShown(i, n2, f10 + (float)n4 <= f3 + 0.5f, f6);
                f8 = f17 + (float)n2 * ((float)n4 + f13);
                f7 = f * f18 * HudRenderer.smooth(f9) * HudRenderer.topFade(f8, f5) * HudRenderer.bottomFade(f8 + (float)n4 - f3, n4);
                if (f7 <= 0.004f) continue;
                float f19 = bl && stringArray.length > 0 ? this.rowFill(syncedLyrics, i, stringArray, n2, imFont, n4, l) : 0.0f;
                list.add(new LyricItem(stringArray.length == 0 ? null : stringArray[n2], f8, f12, f7, f11, f19));
            }
        }
        float f20 = 0.0f;
        for (n3 = n - 1; n3 >= 0; --n3) {
            String[] stringArray2 = this.rowsFor(n3, imFont, n4, f4);
            int n5 = Math.max(1, stringArray2.length);
            f10 = (f20 -= HudRenderer.lineHeight(stringArray2, n4, f13) + f14) + this.lyricOffset(n3) + f2;
            if (HudRenderer.topFade(f10 + (float)(n5 - 1) * ((float)n4 + f13), f5) <= 0.0f) break;
            f12 = this.lyricGlow(n3, lyricHighlight);
            f11 = stringArray2.length == 0 ? this.breakProgress(syncedLyrics, n3, l) : 1.0f;
            for (n2 = 0; n2 < n5; ++n2) {
                f9 = f10 + (float)n2 * ((float)n4 + f13);
                f8 = f * HudRenderer.smooth(this.lyricShown[n3 * 2 + n2]) * HudRenderer.topFade(f9, f5);
                if (f8 <= 0.004f) continue;
                f7 = bl && stringArray2.length > 0 ? this.rowFill(syncedLyrics, n3, stringArray2, n2, imFont, n4, l) : 0.0f;
                list.add(new LyricItem(stringArray2.length == 0 ? null : stringArray2[n2], f9, f12, f8, f11, f7));
            }
        }
    }

    private float lyricOffset(int n) {
        float f = 0.0f;
        for (int i = 0; i < this.lyricShifts.size(); ++i) {
            LyricShift lyricShift = this.lyricShifts.get(i);
            float f2 = (float)Math.max(0, Math.min(6, n - lyricShift.start())) * lyricShift.stagger();
            float f3 = this.lyricClock - lyricShift.at() - f2;
            f += f3 <= 0.0f ? lyricShift.distance() : lyricShift.distance() * HudRenderer.springLeft(f3);
        }
        return f;
    }

    private static float springLeft(float f) {
        float f2 = 13.0f * f;
        return (1.0f + f2) * (float)Math.exp(-f2);
    }

    private static float topFade(float f, float f2) {
        return f >= 0.0f ? 1.0f : HudRenderer.smooth(1.0f + f / (12.0f * f2 * 0.75f));
    }

    private static float bottomFade(float f, int n) {
        return f <= 0.5f ? 1.0f : HudRenderer.smooth(1.0f - f / ((float)n * 0.6f));
    }

    private float updateShown(int n, int n2, boolean bl, float f) {
        int n3 = n * 2 + n2;
        float f2 = f / 0.3f;
        float f3 = bl ? Math.min(1.0f, this.lyricShown[n3] + f2) : Math.max(0.0f, this.lyricShown[n3] - f2);
        this.lyricShown[n3] = f3;
        return f3;
    }

    private void showView(SyncedLyrics syncedLyrics, int n, float f, Type type, float f2, float f3) {
        String[] stringArray;
        Arrays.fill(this.lyricShown, 0.0f);
        int n2 = type.textPx();
        float f4 = 6.0f * f3;
        float f5 = 0.0f;
        for (int i = n; i < syncedLyrics.size() && f5 < f; f5 += HudRenderer.lineHeight(stringArray, n2, f4) + 6.0f * f3, ++i) {
            stringArray = this.rowsFor(i, type.text(), n2, f2);
            int n3 = Math.max(1, stringArray.length);
            for (int j = 0; j < n3; ++j) {
                if (!(f5 + (float)j * ((float)n2 + f4) + (float)n2 <= f + 0.5f)) continue;
                this.lyricShown[i * 2 + j] = 1.0f;
            }
        }
    }

    private float restDistance(int n, int n2, Type type, float f, float f2) {
        float f3 = 6.0f * f2;
        float f4 = 0.0f;
        for (int i = n; i < n2; ++i) {
            f4 += HudRenderer.lineHeight(this.rowsFor(i, type.text(), type.textPx(), f), type.textPx(), f3) + 6.0f * f2;
        }
        return f4;
    }

    private void updateBrightness(int n, int n2, float f) {
        int n3 = this.lyricBrightHi >= 0 ? this.lyricBrightLo : Integer.MAX_VALUE;
        int n4 = this.lyricBrightHi;
        if (n2 >= 0) {
            n3 = Math.min(n3, Math.max(0, n));
            n4 = Math.max(n4, n2);
        }
        float f2 = f / 0.35f;
        int n5 = Integer.MAX_VALUE;
        int n6 = -1;
        for (int i = Math.max(0, n3); i <= n4 && i < this.lyricBright.length; ++i) {
            boolean bl = i >= n && i <= n2;
            float f3 = bl ? Math.min(1.0f, this.lyricBright[i] + f2) : Math.max(0.0f, this.lyricBright[i] - f2);
            this.lyricBright[i] = f3;
            if (!(f3 > 0.0f)) continue;
            n5 = Math.min(n5, i);
            n6 = i;
        }
        this.lyricBrightLo = n6 < 0 ? 0 : n5;
        this.lyricBrightHi = n6;
    }

    private float lyricGlow(int n, SpotifyHudModule.LyricHighlight lyricHighlight) {
        if (lyricHighlight != SpotifyHudModule.LyricHighlight.OFF && n >= 0 && n < this.lyricCurrentFirst) {
            return 1.0f;
        }
        return n >= 0 && n < this.lyricBright.length ? HudRenderer.smooth(this.lyricBright[n]) : 0.0f;
    }

    private float breakProgress(SyncedLyrics syncedLyrics, int n, long l) {
        if (n < this.lyricCurrentFirst || n > this.lyricCurrentLast) {
            return 1.0f;
        }
        int n2 = syncedLyrics.lastWithTimeOf(n) + 1;
        if (n2 >= syncedLyrics.size()) {
            return 1.0f;
        }
        long l2 = syncedLyrics.line(n).timeMs();
        long l3 = syncedLyrics.line(n2).timeMs() - 200L;
        return l3 <= l2 ? 1.0f : HudRenderer.clamp01((float)(l - l2) / (float)(l3 - l2));
    }

    private float rowFill(SyncedLyrics syncedLyrics, int n, String[] stringArray, int n2, ImFont imFont, int n3, long l) {
        float f;
        if (n < this.lyricCurrentFirst) {
            return Float.POSITIVE_INFINITY;
        }
        if (n > this.lyricCurrentLast) {
            return 0.0f;
        }
        String string = stringArray[n2];
        int n4 = 0;
        if (n2 > 0) {
            String string2 = this.lyricTexts[n];
            for (n4 = stringArray[0].length(); n4 < string2.length() && string2.charAt(n4) == ' '; ++n4) {
            }
        }
        float f2 = this.litChars(syncedLyrics, n, l) - (float)n4;
        if (f <= 0.0f) {
            return 0.0f;
        }
        if (f2 >= (float)string.length()) {
            return Float.POSITIVE_INFINITY;
        }
        int n5 = (int)f2;
        if (n5 > 0 && Character.isLowSurrogate(string.charAt(n5))) {
            --n5;
        }
        int n6 = n5 + Character.charCount(string.codePointAt(n5));
        float f3 = HudChrome.width(imFont, n3, string.substring(0, n5));
        float f4 = HudChrome.width(imFont, n3, string.substring(0, n6));
        return f3 + (f4 - f3) * HudRenderer.clamp01((f2 - (float)n5) / (float)(n6 - n5));
    }

    private float litChars(SyncedLyrics syncedLyrics, int n, long l) {
        LyricWords lyricWords = this.lyricWords[n];
        if (lyricWords == null) {
            this.timeWords(syncedLyrics, syncedLyrics.firstWithTimeOf(n));
            lyricWords = this.lyricWords[n];
        }
        float f = 0.0f;
        long[] lArray = lyricWords.start();
        for (int i = 0; i < lArray.length && l >= lArray[i]; ++i) {
            float f2 = HudRenderer.smooth((float)(l - lArray[i]) / (float)lyricWords.sweep()[i]);
            f = (float)lyricWords.from()[i] + (float)(lyricWords.to()[i] - lyricWords.from()[i]) * f2;
        }
        return f;
    }

    private void timeWords(SyncedLyrics syncedLyrics, int n) {
        int n2 = syncedLyrics.lastWithTimeOf(n);
        int n3 = n2 + 1;
        long l = syncedLyrics.line(n).timeMs();
        long l2 = n3 < syncedLyrics.size() ? syncedLyrics.line(n3).timeMs() - 200L : Long.MAX_VALUE;
        int n4 = 0;
        for (int i = n; i <= n2; ++i) {
            n4 += HudRenderer.letterCount(this.lyricTexts[i]);
        }
        long l3 = n3 < syncedLyrics.size() ? Math.min(l2 - l, (long)Math.round((float)n4 * this.lyricCharMs * 2.0f)) : (long)Math.round((float)n4 * this.lyricCharMs);
        l3 = Math.max(0L, l3);
        int n5 = 0;
        for (int i = n; i <= n2; ++i) {
            String string = this.lyricTexts[i];
            int n6 = string.isEmpty() ? 0 : string.length() - HudRenderer.letterCount(string) + 1;
            int[] nArray = new int[n6];
            int[] nArray2 = new int[n6];
            long[] lArray = new long[n6];
            long[] lArray2 = new long[n6];
            List<Long> list = syncedLyrics.line(i).wordTimes();
            boolean bl = list.size() == n6;
            int n7 = 0;
            for (int j = 0; j < n6; ++j) {
                long l4;
                nArray[j] = n7;
                if ((n7 = string.indexOf(32, n7)) < 0) {
                    n7 = string.length();
                }
                nArray2[j] = n7++;
                long l5 = l4 = bl ? list.get(j) : l + l3 * (long)n5 / (long)n4;
                long l6 = bl ? (j + 1 < n6 ? list.get(j + 1) : Math.min(l2, l4 + 180L)) : l + l3 * (long)(n5 += nArray2[j] - nArray[j]) / (long)n4;
                lArray[j] = l4;
                lArray2[j] = Math.max(1L, Math.min(180L, l6 - l4));
            }
            this.lyricWords[i] = new LyricWords(nArray, nArray2, lArray, lArray2);
        }
    }

    private float lyricPace(SyncedLyrics syncedLyrics) {
        float[] fArray = new float[syncedLyrics.size()];
        int n = 0;
        int n2 = 0;
        while (n2 < syncedLyrics.size()) {
            int n3 = syncedLyrics.lastWithTimeOf(n2);
            int n4 = 0;
            for (int i = n2; i <= n3; ++i) {
                n4 += HudRenderer.letterCount(this.lyricTexts[i]);
            }
            if (n4 > 0 && n3 + 1 < syncedLyrics.size()) {
                fArray[n++] = (float)(syncedLyrics.line(n3 + 1).timeMs() - syncedLyrics.line(n2).timeMs()) / (float)n4;
            }
            n2 = n3 + 1;
        }
        if (n == 0) {
            return 90.0f;
        }
        Arrays.sort(fArray, 0, n);
        return fArray[n / 2];
    }

    private static int letterCount(String string) {
        int n = string.length();
        for (int i = 0; i < string.length(); ++i) {
            if (string.charAt(i) != ' ') continue;
            --n;
        }
        return n;
    }

    private float lyricViewHeight(SyncedLyrics syncedLyrics, int n, Type type, float f, float f2) {
        int n2 = type.textPx();
        this.prepareRows(n2, f);
        if (this.lyricViewH >= 0.0f && this.lyricViewLines == n && this.lyricViewScale == f2) {
            return this.lyricViewH;
        }
        int n3 = n;
        int n4 = 0;
        while (n4 < syncedLyrics.size()) {
            int n5 = 0;
            int n6 = syncedLyrics.lastWithTimeOf(n4);
            for (int i = n4; i <= n6; ++i) {
                n5 += Math.max(1, this.rowsFor(i, type.text(), n2, f).length);
            }
            n3 = Math.max(n3, Math.min(4, n5));
            n4 = syncedLyrics.lastWithTimeOf(n4) + 1;
        }
        this.lyricViewH = (float)(n3 * n2) + (float)(n3 - 1) * 6.0f * f2;
        this.lyricViewLines = n;
        this.lyricViewScale = f2;
        return this.lyricViewH;
    }

    private static float lineHeight(String[] stringArray, int n, float f) {
        return stringArray.length <= 1 ? (float)n : (float)(stringArray.length * n) + (float)(stringArray.length - 1) * f;
    }

    private float easeLyricBlock(float f, float f2) {
        float f3 = f - this.lyricBlockH;
        if (Math.abs(f3) < 0.5f) {
            this.lyricBlockH = f;
        } else {
            float f4 = f3 > 0.0f ? 14.0f : 9.0f;
            this.lyricBlockH += f3 * (1.0f - (float)Math.exp(-f4 * f2));
        }
        return this.lyricBlockH;
    }

    private void prepareLyrics(Lyrics lyrics, ImFont imFont) {
        if (lyrics == this.lyricPrepared) {
            return;
        }
        this.lyricPrepared = lyrics;
        this.lyricViewH = -1.0f;
        SyncedLyrics syncedLyrics = lyrics.synced();
        this.lyricTexts = new String[syncedLyrics.size()];
        this.lyricRows = new String[syncedLyrics.size()][];
        this.lyricWords = new LyricWords[syncedLyrics.size()];
        int n2 = 0;
        int n3 = 0;
        IntPredicate intPredicate = n -> this.hudHasGlyph(imFont, n);
        for (int i = 0; i < syncedLyrics.size(); ++i) {
            int n4;
            String string;
            this.lyricTexts[i] = string = DisplayText.fold(syncedLyrics.line(i).text(), intPredicate);
            for (int j = 0; j < string.length(); j += Character.charCount(n4)) {
                n4 = string.codePointAt(j);
                if (!Character.isLetter(n4)) continue;
                ++n2;
                if (n4 < 128 || this.hudHasGlyph(imFont, n4)) continue;
                ++n3;
            }
        }
        this.lyricReadable = (float)n3 <= (float)n2 * 0.25f;
        this.lyricCharMs = this.lyricPace(syncedLyrics);
    }

    private boolean hudHasGlyph(ImFont imFont, int n) {
        Boolean bl;
        if (n < 128 || imFont == null) {
            return true;
        }
        if (n > 65535) {
            return false;
        }
        if (imFont != this.glyphFont) {
            this.glyphFont = imFont;
            this.glyphs.clear();
        }
        if ((bl = this.glyphs.get(n)) == null) {
            if (this.glyphs.size() > 1024) {
                this.glyphs.clear();
            }
            bl = imFont.findGlyphNoFallback(n).isValidPtr();
            this.glyphs.put(n, bl);
        }
        return bl;
    }

    private void prepareRows(int n, float f) {
        int n2 = (int)f;
        if (n == this.lyricRowsPx && n2 == this.lyricRowsWidth) {
            return;
        }
        Arrays.fill((Object[])this.lyricRows, null);
        this.lyricRowsPx = n;
        this.lyricRowsWidth = n2;
        this.lyricViewH = -1.0f;
    }

    private String[] rowsFor(int n, ImFont imFont, int n2, float f) {
        this.prepareRows(n2, f);
        String[] stringArray = this.lyricRows[n];
        if (stringArray == null) {
            stringArray = HudRenderer.wrapLyric(imFont, n2, this.lyricTexts[n], this.lyricRowsWidth);
            this.lyricRows[n] = stringArray;
        }
        return stringArray;
    }

    private static String[] wrapLyric(ImFont imFont, int n, String string, float f) {
        float f2;
        if (string.isEmpty()) {
            return NO_ROWS;
        }
        if (HudChrome.width(imFont, n, string) <= f) {
            return new String[]{string};
        }
        int n2 = -1;
        float f3 = Float.MAX_VALUE;
        int n3 = string.indexOf(32);
        while (n3 > 0 && !((f2 = HudChrome.width(imFont, n, string.substring(0, n3).stripTrailing())) > f)) {
            float f4 = HudChrome.width(imFont, n, string.substring(n3 + 1).stripLeading());
            if (f4 <= f && Math.max(f2, f4) < f3) {
                f3 = Math.max(f2, f4);
                n2 = n3;
            }
            n3 = string.indexOf(32, n3 + 1);
        }
        if (n2 > 0) {
            return new String[]{string.substring(0, n2).stripTrailing(), string.substring(n2 + 1).stripLeading()};
        }
        int n4 = HudRenderer.fitPrefix(imFont, n, string, f);
        String string2 = string.substring(0, n4).stripTrailing();
        String string3 = string.substring(n4).stripLeading();
        if (string3.isEmpty()) {
            return new String[]{string2};
        }
        return new String[]{string2, HudChrome.width(imFont, n, string3) <= f ? string3 : HudRenderer.ellipsize(imFont, n, string3, f)};
    }

    private static int fitPrefix(ImFont imFont, int n, String string, float f) {
        int n2 = -1;
        int n3 = string.indexOf(32);
        while (n3 > 0 && !(HudChrome.width(imFont, n, string.substring(0, n3)) > f)) {
            n2 = n3;
            n3 = string.indexOf(32, n3 + 1);
        }
        if (n2 > 0) {
            return n2 + 1;
        }
        int n4 = 1;
        int n5 = string.length();
        while (n4 < n5) {
            int n6 = n4 + n5 + 1 >>> 1;
            if (HudChrome.width(imFont, n, string.substring(0, n6)) <= f) {
                n4 = n6;
                continue;
            }
            n5 = n6 - 1;
        }
        if (n4 > 1 && n4 < string.length() && Character.isHighSurrogate(string.charAt(n4 - 1))) {
            --n4;
        }
        return n4;
    }

    private void drawLyrics(ImDrawList imDrawList, Type type, LyricView lyricView, SpotifyColors spotifyColors, float f, float f2, float f3, float f4, float f5, float f6, boolean bl) {
        float f7 = f2 - 12.0f * f5 + Math.max(1.0f, 2.0f * f5);
        if (f4 <= f7 || f6 <= 0.001f) {
            return;
        }
        float f8 = (float)Math.floor(f - 2.0f);
        float f9 = (float)Math.ceil(f + f3 + 2.0f);
        imDrawList.pushClipRect(f8, f7, f9, f4, true);
        if (lyricView.status() != null) {
            float f10 = Math.round(f2 + (float)(type.textPx() - type.labelPx()) * 0.5f);
            HudChrome.text(imDrawList, type.label(), type.labelPx(), f, f10, HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, f6 * 0.85f), lyricView.status(), bl);
        }
        for (LyricItem lyricItem : lyricView.items()) {
            float f11 = f6 * lyricItem.alpha();
            if (f11 <= 0.004f) continue;
            float f12 = f2 + lyricItem.top();
            if (lyricItem.text() == null) {
                float f13 = f12 + (this.capTop(type.text(), type.textPx()) + HudChrome.ascent(type.text(), type.textPx())) * 0.5f;
                this.drawLyricBreak(imDrawList, spotifyColors, f, f13, f5, lyricItem.highlight(), lyricItem.progress(), f11);
                continue;
            }
            int n = HudChrome.scaleAlpha(CaesarTheme.lerpColor(spotifyColors.upcoming(), spotifyColors.lyric(), lyricItem.highlight()), f11);
            int n2 = HudChrome.scaleAlpha(spotifyColors.lit(), f11);
            float f14 = Math.min(f9, (float)Math.floor(f) + (float)Math.round(lyricItem.fill()));
            if (lyricItem.fill() <= 0.0f) {
                HudChrome.text(imDrawList, type.text(), type.textPx(), f, Math.round(f12), n, lyricItem.text(), bl);
                continue;
            }
            if (f14 >= f9) {
                HudChrome.text(imDrawList, type.text(), type.textPx(), f, Math.round(f12), n2, lyricItem.text(), bl);
                continue;
            }
            imDrawList.pushClipRect(f8, f7, f14, f4, true);
            HudChrome.text(imDrawList, type.text(), type.textPx(), f, Math.round(f12), n2, lyricItem.text(), bl);
            imDrawList.popClipRect();
            imDrawList.pushClipRect(f14, f7, f9, f4, true);
            HudChrome.text(imDrawList, type.text(), type.textPx(), f, Math.round(f12), n, lyricItem.text(), bl);
            imDrawList.popClipRect();
        }
        imDrawList.popClipRect();
    }

    private void drawLyricBreak(ImDrawList imDrawList, SpotifyColors spotifyColors, float f, float f2, float f3, float f4, float f5, float f6) {
        float f7 = Math.max(1.0f, 1.6f * f3);
        float f8 = Math.max(4.0f, (float)Math.round(6.0f * f3));
        float f9 = 0.5f - 0.5f * (float)Math.cos((double)(this.lyricBreath / 1.6f) * 2.0 * Math.PI);
        for (int i = 0; i < 3; ++i) {
            float f10 = HudRenderer.smooth(f5 * 3.0f - (float)i) * f4;
            int n = HudChrome.scaleAlpha(CaesarTheme.lerpColor(spotifyColors.upcoming(), spotifyColors.lit(), f10), f6);
            float f11 = f7 * (1.0f + 0.3f * f10 + 0.12f * f9 * f4);
            imDrawList.addCircleFilled(f + f7 + (float)i * f8, f2, f11, n, 12);
        }
    }

    private void foldTrack(NowPlaying nowPlaying, ImFont imFont) {
        if (nowPlaying == this.spotifyFolded) {
            return;
        }
        this.spotifyFolded = nowPlaying;
        IntPredicate intPredicate = n -> this.hudHasGlyph(imFont, n);
        String string = DisplayText.fold(nowPlaying.title(), intPredicate);
        this.spotifyTitle = string.isEmpty() ? nowPlaying.title() : string;
        this.spotifyArtist = DisplayText.fold(nowPlaying.artist(), intPredicate);
    }

    private float[] marquee(String string, String string2, float f, float f2, float f3, boolean bl, boolean bl2, float f4, float f5, float f6) {
        if (!string.equals(this.marqueeTitle) || !string2.equals(this.marqueeArtist)) {
            this.marqueeTitle = string;
            this.marqueeArtist = string2;
            this.marqueeTime = 0.0f;
        }
        float f7 = 0.0f;
        float f8 = 0.0f;
        float f9 = Math.max(f > f3 ? f : 0.0f, f2 > f3 ? f2 : 0.0f);
        if (bl && f9 > 0.0f) {
            float f10 = 30.0f * f5;
            float f11 = 2.4f + (f9 + f4) / f10;
            this.marqueeTime %= f11;
            if (bl2 || this.marqueeTime > 2.4f) {
                this.marqueeTime = (this.marqueeTime + f6) % f11;
            }
            float f12 = Math.max(0.0f, this.marqueeTime - 2.4f) * f10;
            if (f > f3) {
                f7 = Math.min(f12, f + f4);
            }
            if (f2 > f3) {
                f8 = Math.min(f12, f2 + f4);
            }
        } else {
            this.marqueeTime = 0.0f;
        }
        return new float[]{f7, f8};
    }

    private static void marqueeLine(ImDrawList imDrawList, ImFont imFont, int n, float f, float f2, float f3, float f4, float f5, float f6, boolean bl, String string, int n2, boolean bl2) {
        if (f4 <= f3 + 0.5f) {
            HudChrome.text(imDrawList, imFont, n, f, f2, n2, string, bl2);
            return;
        }
        if (!bl) {
            HudChrome.text(imDrawList, imFont, n, f, f2, n2, HudRenderer.ellipsize(imFont, n, string, f3), bl2);
            return;
        }
        imDrawList.pushClipRect(f, f2 - 2.0f, f + f3, f2 + (float)n + 3.0f, true);
        HudChrome.text(imDrawList, imFont, n, f - f5, f2, n2, string, bl2);
        if (f5 > 0.0f) {
            HudChrome.text(imDrawList, imFont, n, f - f5 + f4 + f6, f2, n2, string, bl2);
        }
        imDrawList.popClipRect();
    }

    private static String ellipsize(ImFont imFont, int n, String string, float f) {
        float f2 = f - HudChrome.width(imFont, n, ELLIPSIS);
        int n2 = 0;
        int n3 = string.length();
        while (n2 < n3) {
            int n4 = n2 + n3 + 1 >>> 1;
            if (HudChrome.width(imFont, n, string.substring(0, n4)) <= f2) {
                n2 = n4;
                continue;
            }
            n3 = n4 - 1;
        }
        return string.substring(0, n2).stripTrailing() + ELLIPSIS;
    }

    private static String formatSeconds(long l) {
        long l2 = Math.max(0L, l);
        long l3 = l2 / 3600L;
        long l4 = l2 / 60L % 60L;
        StringBuilder stringBuilder = new StringBuilder(8);
        if (l3 > 0L) {
            stringBuilder.append(l3).append(':').append(l4 < 10L ? "0" : "");
        }
        stringBuilder.append(l4).append(':');
        if (l2 % 60L < 10L) {
            stringBuilder.append('0');
        }
        return stringBuilder.append(l2 % 60L).toString();
    }

    private float capTop(ImFont imFont, int n) {
        if (imFont == null || imFont.getFontSize() <= 0.0f) {
            return Math.round((float)n * 0.2f);
        }
        long l = (long)System.identityHashCode(imFont) << 16 ^ (long)n;
        Float f = this.capTops.get(l);
        if (f != null) {
            return f.floatValue();
        }
        ImFontGlyph imFontGlyph = imFont.findGlyphNoFallback(72);
        float f2 = imFontGlyph.isValidPtr() ? imFontGlyph.getY0() * (float)n / imFont.getFontSize() : (float)n * 0.2f;
        float f3 = Math.max(0.0f, (float)Math.round(f2));
        if (this.capTops.size() > 64) {
            this.capTops.clear();
        }
        this.capTops.put(l, Float.valueOf(f3));
        return f3;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private ThemeImages.Texture spotifyArtTexture(AlbumArt albumArt) {
        if (albumArt == this.spotifyArt) {
            return this.spotifyArtTexture;
        }
        this.releaseSpotifyArt();
        if (albumArt == null) {
            return null;
        }
        this.spotifyArt = albumArt;
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(albumArt.byteSize());
        try {
            albumArt.copyTo(byteBuffer);
            byteBuffer.flip();
            this.spotifyArtTexture = ThemeImages.fromPixels(byteBuffer, albumArt.size(), albumArt.size(), false);
        }
        catch (RuntimeException runtimeException) {
            this.spotifyArtTexture = null;
        }
        finally {
            MemoryUtil.memFree(byteBuffer);
        }
        return this.spotifyArtTexture;
    }

    private void releaseSpotifyArt() {
        if (this.spotifyArtTexture != null) {
            GL11.glDeleteTextures(this.spotifyArtTexture.id());
        }
        this.spotifyArtTexture = null;
        this.spotifyArt = null;
    }

    private List<PotionRow> buildPotionRows(class_310 class_3102) {
        if (class_3102.field_1724 == null) {
            return List.of();
        }
        ArrayList<PotionRow> arrayList = new ArrayList<PotionRow>();
        for (class_1293 class_12932 : class_3102.field_1724.method_6026()) {
            class_6880<class_1291> class_68802 = class_12932.method_5579();
            String string = class_1074.method_4662(class_68802.comp_349().method_5567(), new Object[0]);
            int n = class_12932.method_5578();
            String string2 = n > 0 ? HudRenderer.toRomanNumeral(n + 1) : "";
            int n2 = class_12932.method_5584();
            if (n2 < 0 || n2 == Integer.MAX_VALUE || class_12932.method_48559()) {
                arrayList.add(new PotionRow(class_68802, string, string2, "", true, false, Integer.MAX_VALUE));
                continue;
            }
            int n3 = Math.max(0, n2 / 20);
            String string3 = n3 / 60 + ":" + String.format("%02d", n3 % 60);
            arrayList.add(new PotionRow(class_68802, string, string2, string3, false, n3 < 30, n2));
        }
        return arrayList;
    }

    private static String toRomanNumeral(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> String.valueOf(n);
        };
    }

    private int hudAccent() {
        return this.hudModule != null && this.hudModule.customAccent() ? GuiPalette.abgr(this.hudModule.accentArgb()) : GuiPalette.accent();
    }

    static Surface hudSurface(HudLayoutStore.HudElementState hudElementState) {
        return HudTheme.get().forElementId(hudElementState.id);
    }

    public static float hudRounding() {
        return HudTheme.get().rounding.get();
    }

    private void updateEditorInput(float f, float f2) {
        HudLayoutStore.HudElementState hudElementState;
        int n;
        List<HudLayoutStore.HudElementState> list;
        int n2;
        float f3 = ImGui.getMousePosX();
        float f4 = ImGui.getMousePosY();
        if (this.draggingId != null) {
            if (ImGui.isMouseDown(0)) {
                HudLayoutStore.HudElementState hudElementState2 = this.layout.element(this.draggingId);
                float f5 = f3 - this.dragOffsetX;
                float f6 = f4 - this.dragOffsetY;
                Snap snap = HudRenderer.bestSnap(f5, hudElementState2.width, this.snapAnchorsX(this.draggingId, f));
                Snap snap2 = HudRenderer.bestSnap(f6, hudElementState2.height, this.snapAnchorsY(this.draggingId, f2));
                this.snapGuideX = snap != null ? Float.valueOf(snap.guideAt()) : null;
                this.snapGuideY = snap2 != null ? Float.valueOf(snap2.guideAt()) : null;
                this.layout.moveTo(this.draggingId, snap != null ? snap.position() : f5, snap2 != null ? snap2.position() : f6, f, f2);
            } else {
                this.draggingId = null;
                this.snapGuideX = null;
                this.snapGuideY = null;
                this.saveLayout();
            }
            return;
        }
        if (this.chatInput && this.spotifyButtonsShown && ImGui.isMouseClicked(0) && (n2 = this.spotifyButtonAt(f3, f4)) >= 0) {
            SpotifyHudModule.hudButton(SPOTIFY_BUTTONS[n2]);
            return;
        }
        if (ImGui.isMouseClicked(0) && RegionMapRenderer.toggleAt(f3, f4)) {
            return;
        }
        if (ImGui.isAnyItemHovered()) {
            return;
        }
        float f7 = ImGui.getIO().getMouseWheel();
        if (f7 != 0.0f) {
            list = this.layout.orderedElements();
            for (n = list.size() - 1; n >= 0; --n) {
                hudElementState = list.get(n);
                if (!HudRenderer.contains(hudElementState, f3, f4)) continue;
                float f8 = Math.max(0.5f, Math.min(3.0f, hudElementState.scale + f7 * 0.05f));
                if (f8 == hudElementState.scale) break;
                hudElementState.scale = f8;
                this.layoutDirty = true;
                this.lastWheelNanos = System.nanoTime();
                break;
            }
        }
        if (!ImGui.isMouseClicked(0)) {
            return;
        }
        list = this.layout.orderedElements();
        for (n = list.size() - 1; n >= 0; --n) {
            hudElementState = list.get(n);
            if (!HudRenderer.contains(hudElementState, f3, f4)) continue;
            this.draggingId = hudElementState.id;
            this.dragOffsetX = f3 - hudElementState.x;
            this.dragOffsetY = f4 - hudElementState.y;
            break;
        }
    }

    private List<Float> snapAnchorsX(String string, float f) {
        ArrayList<Float> arrayList = new ArrayList<Float>(List.of(Float.valueOf(0.0f), Float.valueOf(f), Float.valueOf(f * 0.5f)));
        for (HudLayoutStore.HudElementState hudElementState : this.layout.orderedElements()) {
            if (hudElementState.id.equals(string) || !hudElementState.positioned) continue;
            arrayList.add(Float.valueOf(hudElementState.x));
            arrayList.add(Float.valueOf(hudElementState.x + hudElementState.width));
            arrayList.add(Float.valueOf(hudElementState.x + hudElementState.width * 0.5f));
        }
        return arrayList;
    }

    private List<Float> snapAnchorsY(String string, float f) {
        ArrayList<Float> arrayList = new ArrayList<Float>(List.of(Float.valueOf(0.0f), Float.valueOf(f), Float.valueOf(f * 0.5f)));
        for (HudLayoutStore.HudElementState hudElementState : this.layout.orderedElements()) {
            if (hudElementState.id.equals(string) || !hudElementState.positioned) continue;
            arrayList.add(Float.valueOf(hudElementState.y));
            arrayList.add(Float.valueOf(hudElementState.y + hudElementState.height));
            arrayList.add(Float.valueOf(hudElementState.y + hudElementState.height * 0.5f));
        }
        return arrayList;
    }

    private static Snap bestSnap(float f, float f2, List<Float> list) {
        float[] fArray = new float[]{0.0f, f2 * 0.5f, f2};
        float f3 = 6.0f;
        Snap snap = null;
        for (float f4 : list) {
            for (float f5 : fArray) {
                float f6 = Math.abs(f + f5 - f4);
                if (!(f6 < f3)) continue;
                f3 = f6;
                snap = new Snap(f4 - f5, f4);
            }
        }
        return snap;
    }

    private void drawSnapGuides(ImDrawList imDrawList, float f, float f2) {
        if (this.draggingId == null) {
            return;
        }
        int n = HudChrome.scaleAlpha(this.hudAccent(), 0.8f);
        if (this.snapGuideX != null) {
            imDrawList.addLine(this.snapGuideX.floatValue(), 0.0f, this.snapGuideX.floatValue(), f2, n, 1.0f);
        }
        if (this.snapGuideY != null) {
            imDrawList.addLine(0.0f, this.snapGuideY.floatValue(), f, this.snapGuideY.floatValue(), n, 1.0f);
        }
    }

    private void drawEditorChrome(ImDrawList imDrawList, float f, float f2) {
        float f3 = ImGui.getMousePosX();
        float f4 = ImGui.getMousePosY();
        float f5 = ImGuiManager.getInstance().uiScale();
        ImFont imFont = ImGuiManager.getInstance().hudLabelFont();
        int n = HudChrome.px(14.0f, f5);
        this.drawSnapGuides(imDrawList, f, f2);
        float f6 = Math.round(Math.max(2.0f, 3.0f * f5));
        List<HudLayoutStore.HudElementState> list = this.layout.orderedElements();
        ArrayList<float[]> arrayList = new ArrayList<float[]>(list.size());
        for (HudLayoutStore.HudElementState hudElementState : list) {
            boolean bl = hudElementState.id.equals(this.draggingId);
            boolean bl2 = HudRenderer.contains(hudElementState, f3, f4);
            float f7 = bl ? 1.0f : (bl2 ? 0.85f : 0.4f);
            float f8 = Math.round(hudElementState.x);
            float f9 = Math.round(hudElementState.y);
            imDrawList.addRect(f8 - f6, f9 - f6, f8 + hudElementState.width + f6, f9 + hudElementState.height + f6, HudChrome.scaleAlpha(this.hudAccent(), f7), HudRenderer.hudRounding() * HudRenderer.scaleOf(hudElementState) + f6, 0, bl ? 1.5f : 1.0f);
            this.drawEditorLabel(imDrawList, imFont, n, f5, hudElementState, bl || bl2, list, arrayList, f, f2);
        }
        HudRenderer.drawEditorHint(imDrawList, imFont, n, f5, f, f2);
    }

    private static void drawEditorHint(ImDrawList imDrawList, ImFont imFont, int n, float f, float f2, float f3) {
        String string = "Drag to move  \u00b7  Scroll to resize  \u00b7  Click the eye to hide";
        float f4 = Math.round(HudChrome.width(imFont, n, string) + 12.0f * f * 2.0f);
        float f5 = Math.round(28.0f * f);
        float f6 = Math.round((f2 - f4) * 0.5f);
        float f7 = Math.round(f3 - f5 - 96.0f * f);
        float f8 = HudRenderer.hudRounding() * f;
        imDrawList.addRectFilled(f6, f7, f6 + f4, f7 + f5, HudChrome.CHIP_FILL, f8);
        imDrawList.addRect(f6, f7, f6 + f4, f7 + f5, 0x17FFFFFF, f8, 0, 1.0f);
        HudChrome.text(imDrawList, imFont, n, f6 + 12.0f * f, f7 + (float)Math.floor((f5 - (float)n) * 0.5f), HudChrome.TEXT_LABEL, string, false);
    }

    private void drawEditorLabel(ImDrawList imDrawList, ImFont imFont, int n, float f, HudLayoutStore.HudElementState hudElementState, boolean bl, List<HudLayoutStore.HudElementState> list, List<float[]> list2, float f2, float f3) {
        String string = HudRenderer.editorLabel(hudElementState.id);
        float f4 = bl ? 1.0f : 0.6f;
        float f5 = 8.0f * f;
        float f6 = 12.0f * f;
        float f7 = Math.round(20.0f * f);
        float f8 = HudChrome.width(imFont, n, string);
        float f9 = Math.round(f5 + f8 + 8.0f * f + f6 + f5);
        float[] fArray = HudRenderer.placeChip(hudElementState, f9, f7, 7.0f * f, list, list2, f2, f3);
        list2.add(fArray);
        float f10 = fArray[0];
        float f11 = fArray[1];
        float f12 = 6.0f * f;
        imDrawList.addRectFilled(f10, f11, f10 + f9, f11 + f7, HudChrome.scaleAlpha(HudChrome.CHIP_FILL, f4), f12);
        imDrawList.addRect(f10, f11, f10 + f9, f11 + f7, HudChrome.scaleAlpha(0x17FFFFFF, f4), f12, 0, 1.0f);
        int n2 = HudChrome.scaleAlpha(HudChrome.TEXT_VALUE, f4);
        HudChrome.text(imDrawList, imFont, n, f10 + f5, f11 + (float)Math.floor((f7 - (float)n) * 0.5f), n2, string, false);
        float f13 = f10 + f5 + f8 + 8.0f * f;
        float f14 = f11 + (f7 - f6) * 0.5f;
        ImGui.setCursorPos(f13, f14);
        if (ImGui.invisibleButton("##vis_" + hudElementState.id, f6, f6)) {
            hudElementState.visible = !hudElementState.visible;
            this.saveLayout();
        }
        boolean bl2 = ImGui.isItemHovered();
        float f15 = f13 + f6 * 0.5f;
        float f16 = f14 + f6 * 0.5f;
        float f17 = f6 * 0.34f;
        int n3 = bl2 ? HudChrome.TEXT_VALUE : HudChrome.scaleAlpha(HudChrome.TEXT_LABEL, hudElementState.visible ? f4 : f4 * 0.6f);
        CaesarWidgets.eye(imDrawList, f15, f16, f17, n3);
        if (!hudElementState.visible) {
            imDrawList.addLine(f15 - f17, f16 - f17, f15 + f17, f16 + f17, n3, Math.max(1.0f, 1.4f * f));
        }
    }

    private static float[] placeChip(HudLayoutStore.HudElementState hudElementState, float f, float f2, float f3, List<HudLayoutStore.HudElementState> list, List<float[]> list2, float f4, float f5) {
        float f6 = 4.0f;
        float f7 = hudElementState.x;
        float f8 = hudElementState.x + hudElementState.width - f;
        float f9 = HudRenderer.alignsRight(hudElementState, f4) ? f8 : f7;
        float f10 = hudElementState.y + (hudElementState.height - f2) * 0.5f;
        float[][] fArrayArray = new float[][]{{f9, hudElementState.y - f3 - f2}, {f9, hudElementState.y + hudElementState.height + f3}, {hudElementState.x + hudElementState.width + f3, Math.min(f10, hudElementState.y)}, {hudElementState.x - f3 - f, Math.min(f10, hudElementState.y)}};
        for (float[] fArray : fArrayArray) {
            float f11 = Math.round(fArray[0]);
            float f12 = Math.round(fArray[1]);
            if (f11 < f6 || f12 < f6 || f11 + f > f4 - f6 || f12 + f2 > f5 - f6 || HudRenderer.overlapsAny(f11, f12, f, f2, hudElementState, list, list2, f3)) continue;
            return new float[]{f11, f12, f, f2};
        }
        float f13 = Math.round(Math.max(f6, Math.min(f9, f4 - f6 - f)));
        float f14 = fArrayArray[0][1] >= f6 ? fArrayArray[0][1] : fArrayArray[1][1];
        return new float[]{f13, Math.round(Math.max(f6, Math.min(f14, f5 - f6 - f2))), f, f2};
    }

    private static boolean overlapsAny(float f, float f2, float f3, float f4, HudLayoutStore.HudElementState hudElementState, List<HudLayoutStore.HudElementState> list, List<float[]> list2, float f5) {
        for (HudLayoutStore.HudElementState object : list) {
            if (object == hudElementState || !object.positioned || !HudRenderer.overlaps(f, f2, f3, f4, object.x - f5 * 0.5f, object.y - f5 * 0.5f, object.width + f5, object.height + f5)) continue;
            return true;
        }
        for (float[] fArray : list2) {
            if (!HudRenderer.overlaps(f, f2, f3, f4, fArray[0], fArray[1], fArray[2], fArray[3])) continue;
            return true;
        }
        return false;
    }

    private static boolean overlaps(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8) {
        return f < f5 + f7 && f5 < f + f3 && f2 < f6 + f8 && f6 < f2 + f4;
    }

    private static boolean contains(HudLayoutStore.HudElementState hudElementState, float f, float f2) {
        if (!hudElementState.positioned) {
            return false;
        }
        return f >= hudElementState.x && f <= hudElementState.x + hudElementState.width && f2 >= hudElementState.y && f2 <= hudElementState.y + hudElementState.height;
    }

    public static String editorLabel(String string) {
        return switch (string) {
            case "info_bar" -> "Info Bar";
            case "coordinates" -> "Coordinates";
            case "module_list" -> "Module List";
            case "potion_tracker" -> "Potions";
            case "region_map" -> "Region Map";
            case "anti_vanish" -> "Anti Vanish";
            case "staff_list" -> "Staff List";
            case "spotify" -> "Spotify";
            case "radar" -> "Radar";
            case "hotkeys" -> "Hotkeys";
            case "target_card" -> "Target HUD";
            case "armor_status" -> "Armor HUD";
            case "item_cooldowns" -> "Cooldown";
            default -> string;
        };
    }

    private static int readTabLatency(class_310 class_3102, class_634 class_6342) {
        class_640 class_6402 = class_6342.method_2871(class_6342.method_2879().id());
        if (class_6402 == null) {
            class_6402 = class_6342.method_2871(class_3102.field_1724.method_5667());
        }
        if (class_6402 == null) {
            class_6402 = class_6342.method_73471(class_6342.method_2879().name());
        }
        if (class_6402 == null) {
            class_6402 = class_6342.method_73471(class_3102.field_1724.method_5477().getString());
        }
        return class_6402 == null ? 0 : Math.max(0, class_6402.method_2959());
    }

    private static int readServerPing(class_634 class_6342) {
        class_642 class_6422 = class_6342.method_45734();
        if (class_6422 == null || class_6422.field_3758 <= 0L || class_6422.field_3758 > 60000L) {
            return 0;
        }
        return (int)class_6422.field_3758;
    }

    private static float easeOutCubic(float f) {
        float f2 = HudRenderer.clamp01(f);
        float f3 = 1.0f - f2;
        return 1.0f - f3 * f3 * f3;
    }

    private static float smooth(float f) {
        float f2 = HudRenderer.clamp01(f);
        return f2 * f2 * (3.0f - 2.0f * f2);
    }

    private static float clamp01(float f) {
        return Math.max(0.0f, Math.min(1.0f, f));
    }

    private static float elementScale(HudLayoutStore.HudElementState hudElementState) {
        if (Float.isNaN(hudElementState.scale) || Float.isInfinite(hudElementState.scale)) {
            return 1.0f;
        }
        return Math.max(0.5f, Math.min(3.0f, hudElementState.scale));
    }

    public static float scaleOf(HudLayoutStore.HudElementState hudElementState) {
        return HudRenderer.elementScale(hudElementState) * ImGuiManager.getInstance().uiScale();
    }

    @Environment(value=EnvType.CLIENT)
    private record LyricWords(int[] from, int[] to, long[] start, long[] sweep) {
    }

    @Environment(value=EnvType.CLIENT)
    private record InfoPlan(List<Segment> segments, Type type, float width, float height, float emblemW) {
    }

    @Environment(value=EnvType.CLIENT)
    private record CoordPlan(List<CoordRow> rows, Type type, float[] slotW, float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record ListPlan(List<ModuleListRows.Row> rows, Type type, float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record PotionPlan(List<PotionLine> lines, Type type, float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record VanishPlan(List<VanishLine> lines, Type type, float tagColumn, float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record StaffPlan(List<StaffLine> lines, Type type, String count, float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record SpotifyPlan(Type type, SpotifyLook look, SpotifyGlyph glyph, String title, String artist, float titleW, float artistW, float titleOffset, float artistOffset, float loopGap, boolean scroll, SpotifyCard card, SpotifyColors colors, float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record HotkeyPlan(List<HotkeyLine> lines, Type type, float width, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record DrawTransform(float xOffset, float yOffset, float alpha) {
        private static DrawTransform identity() {
            return new DrawTransform(0.0f, 0.0f, 1.0f);
        }

        private DrawTransform down(float f) {
            return f == 0.0f ? this : new DrawTransform(this.xOffset, this.yOffset + f, this.alpha);
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record InfoItem(String slot, String value, String dim, String unit) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Type(ImFont value, int valuePx, ImFont text, int textPx, ImFont label, int labelPx) {
        static Type of(float f) {
            ImGuiManager imGuiManager = ImGuiManager.getInstance();
            return new Type(imGuiManager.hudValueFont(), HudChrome.px(18.0f, f), imGuiManager.hudTextFont(), HudChrome.px(17.0f, f), imGuiManager.hudLabelFont(), HudChrome.px(14.0f, f));
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record Segment(InfoItem item, float valueW, float dimW, float contentW, float slotW) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Step(int item, float l, float t, float r, float b, float alpha) {
    }

    @Environment(value=EnvType.CLIENT)
    private record CoordRow(String block, boolean here, boolean enabled, String[] values, float anim) {
    }

    @Environment(value=EnvType.CLIENT)
    private record PotionRow(class_6880<class_1291> effect, String name, String amplifier, String duration, boolean infinite, boolean expiringSoon, int ticks) {
    }

    @Environment(value=EnvType.CLIENT)
    private record PotionLine(PotionRow row, float nameW, float ampW, float durationW) {
    }

    @Environment(value=EnvType.CLIENT)
    private record VanishLine(String tag, String value, boolean urgent, float tagW, float valueW) {
    }

    @Environment(value=EnvType.CLIENT)
    private record StaffLine(String name, int face, String state, boolean more, float nameW, float stateW, boolean server, boolean nearby, float alert, String note, float noteW, String value, float valueW, float serverTagW) {
        static StaffLine plain(String string, int n, String string2, boolean bl, float f, float f2) {
            return new StaffLine(string, n, string2, bl, f, f2, false, false, 0.0f, "", 0.0f, "", 0.0f, 0.0f);
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record HotkeyLine(String name, String key, boolean on, float nameW, float keyW) {
    }

    @Environment(value=EnvType.CLIENT)
    private static enum SpotifyLook {
        HIDDEN,
        IDLE,
        COMPACT,
        CARD;

    }

    @Environment(value=EnvType.CLIENT)
    private static enum SpotifyGlyph {
        NONE,
        PLAYING,
        PAUSED;

    }

    @Environment(value=EnvType.CLIENT)
    private record SpotifyColors(int title, int artist, int lyric, int upcoming, int lit) {
        static final SpotifyColors DEFAULT = new SpotifyColors(HudChrome.TEXT_NAME, HudChrome.TEXT_LABEL, HudChrome.TEXT_VALUE, HudChrome.TEXT_LABEL, HudChrome.TEXT_VALUE);

        static SpotifyColors of(SpotifyHudModule spotifyHudModule) {
            if (spotifyHudModule == null) {
                return DEFAULT;
            }
            SpotifyHudModule.LyricHighlight lyricHighlight = spotifyHudModule.lyricHighlight();
            int n = GuiPalette.abgr(spotifyHudModule.lyricsColor());
            int n2 = GuiPalette.abgr(spotifyHudModule.highlightColor());
            return new SpotifyColors(GuiPalette.abgr(spotifyHudModule.titleColor()), GuiPalette.abgr(spotifyHudModule.artistColor()), lyricHighlight == SpotifyHudModule.LyricHighlight.LINE ? n2 : n, GuiPalette.abgr(spotifyHudModule.upcomingLyricsColor()), lyricHighlight == SpotifyHudModule.LyricHighlight.OFF ? n : n2);
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record SpotifyCard(NowPlaying track, boolean sample, boolean art, float header, float textTop, float column, boolean timeline, String elapsed, String remaining, float progress, boolean progressBar, LyricView lyrics, float lyricAlpha) {
    }

    @Environment(value=EnvType.CLIENT)
    private record LyricView(List<LyricItem> items, String status, float height) {
    }

    @Environment(value=EnvType.CLIENT)
    private record LyricItem(String text, float top, float highlight, float alpha, float progress, float fill) {
    }

    @Environment(value=EnvType.CLIENT)
    private record LyricShift(float distance, float at, int start, float stagger) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Snap(float position, float guideAt) {
    }
}
