package net.caesar.addon.advanced.modules;

import java.util.List;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringListSetting;
import net.minecraft.class_310;

/**
 * Picks the look of the module menu (Right Shift). Window, Sidebar and Compact are drawn by {@link GuiStyles};
 * Classic Panels keeps the original floating category panels.
 */
public final class GuiStyleModule extends ClientModule {
    public static final String WINDOW = "Window", SIDEBAR = "Sidebar", COMPACT = "Compact", CLASSIC = "Classic Panels",
        FLOATING = "Floating Panels", RAIL = "Rail Groups", WORKSPACE = "Workspace",
        SOBER = "Smooth Sober", CLARITY = "Transparent Clarity", WHEEL = "Spin Wheel";
    private static GuiStyleModule instance;

    private final ModeSetting style = this.addSetting("style", new ModeSetting("Style", WINDOW, WINDOW, SIDEBAR, COMPACT, FLOATING, RAIL, WORKSPACE, SOBER, CLARITY, WHEEL, CLASSIC));
    private final ModeSetting background = this.addSetting("background", new ModeSetting("Background", "Style Default", "Style Default", "Dots", "Gradient", "Plain", "None"));
    private final NumberSetting size = this.addSetting("size", new NumberSetting("Menu Size", 1.0f, 0.75f, 1.3f).step(0.05f));
    private final BooleanSetting clientTab = this.addSetting("client-tab", new BooleanSetting("Client Settings Tab", true));
    private final BooleanSetting descriptions = this.addSetting("descriptions", new BooleanSetting("Show Descriptions", true));
    private final BooleanSetting rememberTab = this.addSetting("remember-tab", new BooleanSetting("Remember Last Tab", true));
    private final NumberSetting soberOpacity = this.addSetting("sober-opacity", new NumberSetting("Panel Opacity", 0.44f, 0.0f, 1.0f).step(0.02f));
    private final NumberSetting clarityOpacity = this.addSetting("clarity-opacity", new NumberSetting("Panel Tint", 0.14f, 0.0f, 1.0f).step(0.02f));
    private final NumberSetting wheelOpacity = this.addSetting("wheel-opacity", new NumberSetting("Wheel Opacity", 0.72f, 0.1f, 1.0f).step(0.02f));
    private final BooleanSetting frost = this.addSetting("frost", new BooleanSetting("Blur Behind Panel", true));
    private final BooleanSetting panelSky = this.addSetting("panel-sky", new BooleanSetting("Animated Panel Sky", true));
    private final BooleanSetting sounds = this.addSetting("sounds", new BooleanSetting("Menu Sounds", true));
    private final NumberSetting soundVolume = this.addSetting("sound-volume", new NumberSetting("Sound Volume", 0.7f, 0.05f, 1.0f).step(0.05f));
    private final BooleanSetting glass = this.addSetting("glass", new BooleanSetting("Glass Look", true));
    private final NumberSetting glassOpacity = this.addSetting("glass-opacity", new NumberSetting("Glass Opacity", 0.55f, 0.15f, 1.0f).step(0.05f));
    private final NumberSetting gloss = this.addSetting("gloss", new NumberSetting("Gloss", 0.6f, 0.0f, 1.0f).step(0.05f));
    private final StringListSetting favorites = this.addSetting("favorites", new StringListSetting("Favorites"));
    private final StringListSetting lastTab = this.addSetting("last-tab", new StringListSetting("Last Tab"));

    public GuiStyleModule() {
        super("gui-style", "GUI Style", "How the module menu looks: Window, Sidebar, Compact, Floating Panels (67Client layout), Rail Groups (Goobaa layout), Workspace (Larp layout), Smooth Sober (SoberClient panel), Transparent Clarity (see-through), Spin Wheel (modules on a wheel) or the Classic Panels. Client Settings Tab puts the Caesar Client modules into their own tab.", ModuleCategory.CLIENT);
        this.background.visibleWhen(() -> !this.style.is(CLASSIC));
        this.size.visibleWhen(() -> !this.style.is(CLASSIC));
        this.clientTab.visibleWhen(() -> !this.style.is(CLASSIC));
        this.descriptions.visibleWhen(() -> !this.style.is(CLASSIC));
        this.rememberTab.visibleWhen(() -> !this.style.is(CLASSIC));
        this.soberOpacity.visibleWhen(() -> this.style.is(SOBER));
        this.clarityOpacity.visibleWhen(() -> this.style.is(CLARITY));
        this.wheelOpacity.visibleWhen(() -> this.style.is(WHEEL));
        this.frost.visibleWhen(GuiStyleModule::soft);
        this.panelSky.visibleWhen(() -> this.style.is(SOBER));
        this.sounds.visibleWhen(GuiStyleModule::soft);
        this.soundVolume.visibleWhen(() -> soft() && this.sounds.get());
        this.glass.visibleWhen(() -> !soft());
        this.glassOpacity.visibleWhen(() -> !soft() && this.glass.get());
        this.gloss.visibleWhen(() -> !soft() && this.glass.get());
        this.favorites.visibleWhen(() -> false);
        this.lastTab.visibleWhen(() -> false);
        instance = this;
    }

    public static GuiStyleModule instance() {
        return instance;
    }

    /** The active style; Window when the module is missing (it is always registered, so only during start-up). */
    public static String style() {
        GuiStyleModule m = instance;
        return m == null ? WINDOW : m.style.get();
    }

    public static boolean custom() {
        return !CLASSIC.equals(style());
    }

    /** Dots, Gradient, Plain or None, with Style Default resolved for the active style. */
    public static String background() {
        GuiStyleModule m = instance;
        String b = m == null ? "Style Default" : m.background.get();
        if (!"Style Default".equals(b)) {
            return b;
        }
        return switch (style()) {
            case SIDEBAR, WORKSPACE -> "Gradient";
            case COMPACT, FLOATING -> "Plain";
            case SOBER, CLARITY, WHEEL -> "None";
            default -> "Dots";
        };
    }

    /** The styles drawn with SoftUi (own font, sounds and opening motion). */
    public static boolean soft() {
        String s = style();
        return s.equals(SOBER) || s.equals(CLARITY) || s.equals(WHEEL);
    }

    /** Tint strength of the active soft style's panel. */
    public static float panelOpacity() {
        GuiStyleModule m = instance;
        return m == null ? 0.44f : switch (style()) {
            case CLARITY -> m.clarityOpacity.get();
            case WHEEL -> m.wheelOpacity.get();
            default -> m.soberOpacity.get();
        };
    }

    public static boolean frost() {
        return instance == null || instance.frost.get();
    }

    public static boolean panelSky() {
        return instance == null || instance.panelSky.get();
    }

    public static float soundVolume() {
        return instance == null || !instance.sounds.get() || !soft() ? 0.0f : instance.soundVolume.get();
    }

    /** Glass Look: glossy see-through menus (all styles, cards, classic panels). */
    public static boolean glass() {
        return instance != null && instance.glass.get();
    }

    public static float glassOpacity() {
        return instance == null ? 1.0f : instance.glassOpacity.get();
    }

    public static float gloss() {
        return instance == null ? 0.6f : instance.gloss.get();
    }

    public static float size() {
        return instance == null ? 1.0f : instance.size.get();
    }

    public static boolean clientTab() {
        return instance == null || instance.clientTab.get();
    }

    public static boolean descriptions() {
        return instance == null || instance.descriptions.get();
    }

    public static boolean isFavorite(ClientModule m) {
        return instance != null && instance.favorites.get().contains(m.id());
    }

    public static void toggleFavorite(ClientModule m) {
        if (instance == null) {
            return;
        }
        if (!instance.favorites.removeValue(m.id())) {
            instance.favorites.addValue(m.id());
        }
    }

    public static List<String> favorites() {
        return instance == null ? List.of() : instance.favorites.get();
    }

    public static String lastTab() {
        return instance == null || !instance.rememberTab.get() || instance.lastTab.size() == 0 ? "" : instance.lastTab.get().get(0);
    }

    public static void rememberTab(String tab) {
        if (instance == null || instance.lastTab.get().equals(List.of(tab))) {
            return;
        }
        instance.lastTab.clear();
        instance.lastTab.addValue(tab);
    }

    @Override
    public boolean isAction() {
        return true;
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    public void onClick() {
        CaesarPanelModule.openSettingsCard(class_310.method_1551(), this);
    }
}
