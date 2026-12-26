package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;

/**
 * Picks the title screen. Every style except "Forum (Picture)" is drawn completely in code by {@link TitleScreens}
 * (no pictures): Saturnalia, Imperium, Villa, Mare Nostrum and Classic. Snowy Forest, Vanilla Plus, Sakura Home and
 * Island are ports of the SoberClient title screens by Violet (GPL-3.0), see {@link TitleSober}.
 */
public final class TitleScreenModule extends ClientModule {
    public static final String SATURNALIA = "Saturnalia", IMPERIUM = "Imperium", VILLA = "Villa", MARE = "Mare Nostrum",
        CLASSIC = "Classic", PICTURE = "Forum (Picture)", SNOWY = "Snowy Forest", VANILLA_PLUS = "Vanilla Plus", SAKURA = "Sakura Home",
        ISLAND = "Island", LARP = "Larp Nebula", ECLIPSE = "Eclipse", VALLEY = "Silver Valley", LIQUID = "Liquid Glass";
    public static final String SCENE_NEBULA = "Nebula", SCENE_AURORA = "Aurora", SCENE_GRADIENT = "Gradient", SCENE_WAVES = "Waves", SCENE_NONE = "None";
    private static TitleScreenModule instance;

    final ModeSetting style = this.addSetting("style", new ModeSetting("Style", GuiStyleModule.PLAIN ? PICTURE : LIQUID, LIQUID, SATURNALIA, IMPERIUM, VILLA, MARE, CLASSIC,
        SNOWY, VANILLA_PLUS, SAKURA, ISLAND, ECLIPSE, VALLEY, LARP, PICTURE));
    final ModeSetting live = this.addSetting("live-background", new ModeSetting("Live Background", LiveScenes.OFF, LiveScenes.names()));
    final ModeSetting liveQuality = this.addSetting("live-quality", new ModeSetting("Live Quality", LiveScenes.AUTO, LiveScenes.AUTO, LiveScenes.HIGH, LiveScenes.MEDIUM, LiveScenes.LOW));
    final BooleanSetting glide = this.addSetting("camera-glide", new BooleanSetting("Camera Glide", true));
    final BooleanSetting larpGate = this.addSetting("larp-gate", new BooleanSetting("Press To Enter", true));
    final ModeSetting larpScene = this.addSetting("larp-scene", new ModeSetting("Larp Atmosphere", SCENE_NEBULA, SCENE_NEBULA, SCENE_AURORA, SCENE_GRADIENT, SCENE_WAVES, SCENE_NONE));
    final BooleanSetting widgets = this.addSetting("widgets", new BooleanSetting("Glass Widgets", true));
    final BooleanSetting weather = this.addSetting("weather", new BooleanSetting("Snow and Particles", true));
    final BooleanSetting quickJoin = this.addSetting("quick-join", new BooleanSetting("DonutSMP Quick Join", true));
    final ModeSetting palette = this.addSetting("palette", new ModeSetting("Palette", TitlePalette.CLASSIC, TitlePalette.NAMES));
    final BooleanSetting menuBackdrop = this.addSetting("menu-backdrop", new BooleanSetting("Background In Menus", true));
    final BooleanSetting wClock = this.addSetting("w-smooth-clock", new BooleanSetting("Smooth Clock", true));
    final BooleanSetting wMusic = this.addSetting("w-music", new BooleanSetting("Music Player", true));
    final BooleanSetting wVisualizer = this.addSetting("w-visualizer", new BooleanSetting("Music Visualizer", true));
    final BooleanSetting wWeather = this.addSetting("w-weather", new BooleanSetting("Weather", true));
    final StringSetting weatherCity = this.addSetting("weather-city", new StringSetting("Weather City", "").hint("empty = automatic"));
    final BooleanSetting wSystem = this.addSetting("w-system", new BooleanSetting("System Monitor", true));
    final BooleanSetting wBlock = this.addSetting("w-block", new BooleanSetting("Rotating Block", true));
    final ModeSetting block = this.addSetting("block", new ModeSetting("Block", TitleWidgets.BLOCKS[0], TitleWidgets.BLOCKS));
    // widget look and layout
    final ColorSetting widgetColor = this.addSetting("widget-color", new ColorSetting("Widget Color", 0xFFFFFFFF));
    final NumberSetting widgetOpacity = this.addSetting("widget-opacity", new NumberSetting("Widget Opacity", 0.18f, 0.0f, 0.9f).step(0.01f));
    final NumberSetting widgetBorder = this.addSetting("widget-border", new NumberSetting("Widget Border", 0.33f, 0.0f, 1.0f).step(0.01f));
    final ColorSetting widgetAccent = this.addSetting("widget-accent", new ColorSetting("Widget Accent", 0xFFFFD27A));
    final StringSetting widgetLayout = this.addSetting("widget-layout", new StringSetting("Widget Layout", ""));
    final net.anubis.client.module.setting.ActionSetting moveWidgets = this.addSetting("move-widgets", new net.anubis.client.module.setting.ActionSetting("Move Widgets On The Title Screen", TitleScreenModule::startMoving));
    final net.anubis.client.module.setting.ActionSetting resetWidgets = this.addSetting("reset-widgets", new net.anubis.client.module.setting.ActionSetting("Reset Widget Positions", TitleKit::resetLayout));
    // own background picture
    final BooleanSetting customBackground = this.addSetting("custom-background", new BooleanSetting("Own Background", false));
    final ModeSetting backgroundImage = this.addSetting("background-image", new ModeSetting("Background Image", TitleBackgrounds.NONE, TitleBackgrounds.names()));
    final net.anubis.client.module.setting.ActionSetting chooseImage = this.addSetting("choose-image", new net.anubis.client.module.setting.ActionSetting("Choose Image...",
        () -> TitleBackgrounds.choose(TitleScreenModule::backgroundImage)));
    final net.anubis.client.module.setting.ActionSetting openBackgrounds = this.addSetting("open-backgrounds", new net.anubis.client.module.setting.ActionSetting("Open Background Folder", TitleBackgrounds::openFolder));
    final net.anubis.client.module.setting.ActionSetting reloadBackgrounds = this.addSetting("reload-backgrounds", new net.anubis.client.module.setting.ActionSetting("Reload Pictures",
        () -> this.backgroundImage.setModes(java.util.List.of(TitleBackgrounds.names()))));
    final NumberSetting backgroundDim = this.addSetting("background-dim", new NumberSetting("Background Dim", 0.2f, 0.0f, 0.85f).step(0.01f));
    final BooleanSetting backgroundMotion = this.addSetting("background-motion", new BooleanSetting("Background Parallax", true));
    // menu buttons
    final BooleanSetting customButtons = this.addSetting("custom-buttons", new BooleanSetting("Own Button Colors", false));
    final ColorSetting buttonColor = this.addSetting("button-color", new ColorSetting("Button Color", 0xFFB0302A));
    final ColorSetting buttonHover = this.addSetting("button-hover", new ColorSetting("Button Hover", 0xFFE8742C));
    final ColorSetting buttonText = this.addSetting("button-text", new ColorSetting("Button Text", 0xFFFFFFFF));
    final ColorSetting buttonBorder = this.addSetting("button-border", new ColorSetting("Button Border", 0x00FFFFFF));
    final NumberSetting buttonOpacity = this.addSetting("button-opacity", new NumberSetting("Button Opacity", 0.85f, 0.1f, 1.0f).step(0.01f));
    final NumberSetting buttonRound = this.addSetting("button-round", new NumberSetting("Button Roundness", 0.5f, 0.0f, 1.0f).step(0.01f));

    public TitleScreenModule() {
        super("title-screen", "Title Screen", "How the title screen looks. Saturnalia, Imperium, Villa, Mare Nostrum and Classic are drawn by the client itself, Snowy Forest, Vanilla Plus, Sakura Home and Island come from SoberClient by Violet; Forum (Picture) is the old picture background. Palette recolours the backgrounds (Classic = Caesar red and orange), and the same background is shown behind the Caesar menu, Singleplayer and Multiplayer. Glass Widgets add a smooth clock, music player with visualizer, weather, system monitor and a rotating block.", ModuleCategory.CLIENT);
        this.weather.visibleWhen(() -> !this.style.is(PICTURE));
        this.quickJoin.visibleWhen(() -> this.style.is(VILLA) || this.style.is(SAKURA) || this.style.is(LIQUID));
        this.live.visibleWhen(() -> !this.style.is(PICTURE));
        this.liveQuality.visibleWhen(() -> !this.style.is(PICTURE) && !LiveScenes.OFF.equals(live()));
        this.glide.visibleWhen(() -> !this.style.is(PICTURE) && this.menuBackdrop.get());
        this.widgets.visibleWhen(() -> !this.style.is(PICTURE) && !this.style.is(LARP));
        this.larpGate.visibleWhen(() -> this.style.is(LARP));
        this.larpScene.visibleWhen(() -> this.style.is(LARP));
        this.palette.visibleWhen(() -> !this.style.is(PICTURE));
        this.menuBackdrop.visibleWhen(() -> !this.style.is(PICTURE));
        for (BooleanSetting w : new BooleanSetting[]{this.wClock, this.wMusic, this.wVisualizer, this.wWeather, this.wSystem, this.wBlock}) {
            w.visibleWhen(() -> this.widgets.get() && !this.style.is(PICTURE) && !this.style.is(LARP));
        }
        this.weatherCity.visibleWhen(() -> this.widgets.get() && this.wWeather.get() && !this.style.is(PICTURE) && !this.style.is(LARP));
        this.block.visibleWhen(() -> this.widgets.get() && this.wBlock.get() && !this.style.is(PICTURE) && !this.style.is(LARP));
        this.widgetLayout.visibleWhen(() -> false);
        this.backgroundImage.visibleWhen(() -> this.customBackground.get());
        this.openBackgrounds.visibleWhen(() -> this.customBackground.get());
        this.reloadBackgrounds.visibleWhen(() -> this.customBackground.get());
        this.backgroundDim.visibleWhen(() -> this.customBackground.get());
        this.backgroundMotion.visibleWhen(() -> this.customBackground.get());
        for (net.anubis.client.module.setting.Setting b : new net.anubis.client.module.setting.Setting[]{this.buttonColor, this.buttonHover, this.buttonText, this.buttonBorder, this.buttonOpacity, this.buttonRound}) {
            b.visibleWhen(() -> this.customButtons.get());
        }
        instance = this;
    }

    /** The animated background to show, "Off" for the style's own scene. Liquid Glass has none of its own and shows silk. */
    static String live() {
        TitleScreenModule m = instance;
        if (m == null) {
            return LiveScenes.OFF;
        }
        return m.live.is(LiveScenes.OFF) && m.style.is(LIQUID) ? LiveScenes.SILK : m.live.get();
    }

    static String liveQuality() {
        TitleScreenModule m = instance;
        return m == null ? LiveScenes.AUTO : m.liveQuality.get();
    }

    static boolean glide() {
        TitleScreenModule m = instance;
        return m == null || m.glide.get();
    }

    static boolean larpGate() {
        TitleScreenModule m = instance;
        return m == null || m.larpGate.get();
    }

    static String larpScene() {
        TitleScreenModule m = instance;
        return m == null ? SCENE_NEBULA : m.larpScene.get();
    }

    public static String style() {
        TitleScreenModule m = instance;
        return m == null ? SATURNALIA : m.style.get();
    }

    static boolean weather() {
        TitleScreenModule m = instance;
        return m == null || m.weather.get();
    }

    static boolean quickJoin() {
        TitleScreenModule m = instance;
        return m == null || m.quickJoin.get();
    }

    /** Gradient stops of the chosen palette, null for "Original". */
    static int[] palette() {
        TitleScreenModule m = instance;
        return TitlePalette.stops(m == null ? TitlePalette.CLASSIC : m.palette.get());
    }

    static boolean menuBackdrop() {
        TitleScreenModule m = instance;
        return m == null || m.menuBackdrop.get();
    }

    /** Whether the extra title widget {@code kind} (see {@link TitleWidgets}) is switched on. */
    static boolean widget(String kind) {
        TitleScreenModule m = instance;
        if (m == null) return true;
        return switch (kind) {
            case "smoothclock" -> m.wClock.get();
            case "music" -> m.wMusic.get();
            case "visualizer" -> m.wVisualizer.get();
            case "weather" -> m.wWeather.get();
            case "system" -> m.wSystem.get();
            case "block" -> m.wBlock.get();
            default -> true;
        };
    }

    static String weatherCity() {
        TitleScreenModule m = instance;
        String c = m == null ? null : m.weatherCity.get();
        return c == null ? "" : c.trim();
    }

    static String block() {
        TitleScreenModule m = instance;
        return m == null ? TitleWidgets.BLOCKS[0] : m.block.get();
    }

    /** Closes the menu (back to the title screen) and lets the player drag the widgets around. */
    static void startMoving() {
        TitleKit.editing = true;
        net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
        mc.method_63588(() -> {
            if (mc.field_1755 != null && !(mc.field_1755 instanceof net.minecraft.class_442) && mc.field_1687 == null) {
                mc.field_1755.method_25419();
            }
        });
    }

    /** Fill and border colour (ARGB) of the glass cards and widgets, alpha already applied. */
    static int glassFill() {
        TitleScreenModule m = instance;
        return m == null ? 0x2EFFFFFF : alpha(m.widgetColor.argb(), m.widgetOpacity.get());
    }

    static int glassBorder() {
        TitleScreenModule m = instance;
        return m == null ? 0x55FFFFFF : alpha(m.widgetColor.argb(), m.widgetBorder.get());
    }

    static int widgetAccent() {
        TitleScreenModule m = instance;
        return m == null ? 0xFFFFD27A : m.widgetAccent.argb() | 0xFF000000;
    }

    static String widgetLayout() {
        TitleScreenModule m = instance;
        String v = m == null ? null : m.widgetLayout.get();
        return v == null ? "" : v;
    }

    static void widgetLayout(String v) {
        TitleScreenModule m = instance;
        if (m != null) {
            m.widgetLayout.set(v);
            m.widgetLayout.notifyChanged();
        }
    }

    /** File name (in config/caesar/backgrounds) of the own background picture, or null when switched off. */
    static String backgroundImage() {
        TitleScreenModule m = instance;
        if (m == null || !m.customBackground.get()) {
            return null;
        }
        String v = m.backgroundImage.get();
        return v == null || v.isBlank() || TitleBackgrounds.NONE.equals(v) ? null : v;
    }

    static void backgroundImage(String name) {
        TitleScreenModule m = instance;
        if (m != null) {
            m.backgroundImage.setModes(java.util.List.of(TitleBackgrounds.names()));
            m.backgroundImage.set(name == null ? TitleBackgrounds.NONE : name);
            m.backgroundImage.notifyChanged();
            if (name != null && !name.isBlank()) {
                m.customBackground.set(true);
                m.customBackground.notifyChanged();
            }
        }
    }

    static float backgroundDim() {
        TitleScreenModule m = instance;
        return m == null ? 0.2f : m.backgroundDim.get();
    }

    static boolean backgroundMotion() {
        TitleScreenModule m = instance;
        return m == null || m.backgroundMotion.get();
    }

    /** Own button colours: {fill, hover, text, border} ARGB with opacity applied, or null for the style's colours. */
    static int[] buttons() {
        TitleScreenModule m = instance;
        if (m == null || !m.customButtons.get()) {
            return null;
        }
        float o = m.buttonOpacity.get();
        return new int[]{alpha(m.buttonColor.argb(), o), alpha(m.buttonHover.argb(), Math.min(1, o + 0.1f)), m.buttonText.argb() | 0xFF000000,
            m.buttonBorder.argb()};
    }

    static float buttonRound() {
        TitleScreenModule m = instance;
        return m == null ? 0.5f : m.buttonRound.get();
    }

    private static int alpha(int argb, float a) {
        return (Math.round(Math.max(0, Math.min(1, a)) * 255) << 24) | (argb & 0xFFFFFF);
    }

    public static TitleScreenModule instance() {
        return instance;
    }
}
