package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.StringSetting;

/**
 * Picks the title screen. Every style except "Forum (Picture)" is drawn completely in code by {@link TitleScreens}
 * (no pictures): Saturnalia, Imperium, Villa, Mare Nostrum and Classic. Snowy Forest, Vanilla Plus, Sakura Home and
 * Island are ports of the SoberClient title screens by Violet (GPL-3.0), see {@link TitleSober}.
 */
public final class TitleScreenModule extends ClientModule {
    public static final String SATURNALIA = "Saturnalia", IMPERIUM = "Imperium", VILLA = "Villa", MARE = "Mare Nostrum",
        CLASSIC = "Classic", PICTURE = "Forum (Picture)", SNOWY = "Snowy Forest", VANILLA_PLUS = "Vanilla Plus", SAKURA = "Sakura Home",
        ISLAND = "Island", LARP = "Larp Nebula";
    public static final String SCENE_NEBULA = "Nebula", SCENE_AURORA = "Aurora", SCENE_GRADIENT = "Gradient", SCENE_WAVES = "Waves", SCENE_NONE = "None";
    private static TitleScreenModule instance;

    final ModeSetting style = this.addSetting("style", new ModeSetting("Style", SATURNALIA, SATURNALIA, IMPERIUM, VILLA, MARE, CLASSIC,
        SNOWY, VANILLA_PLUS, SAKURA, ISLAND, LARP, PICTURE));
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

    public TitleScreenModule() {
        super("title-screen", "Title Screen", "How the title screen looks. Saturnalia, Imperium, Villa, Mare Nostrum and Classic are drawn by the client itself, Snowy Forest, Vanilla Plus, Sakura Home and Island come from SoberClient by Violet; Forum (Picture) is the old picture background. Palette recolours the backgrounds (Classic = Caesar red and orange), and the same background is shown behind the Caesar menu, Singleplayer and Multiplayer. Glass Widgets add a smooth clock, music player with visualizer, weather, system monitor and a rotating block.", ModuleCategory.CLIENT);
        this.weather.visibleWhen(() -> !this.style.is(PICTURE));
        this.quickJoin.visibleWhen(() -> this.style.is(VILLA) || this.style.is(SAKURA));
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
        instance = this;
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

    public static TitleScreenModule instance() {
        return instance;
    }
}
