package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;

/**
 * Picks the title screen. Every style except "Forum (Picture)" is drawn completely in code by {@link TitleScreens}
 * (no pictures): Saturnalia, Imperium, Villa, Mare Nostrum and Classic. Snowy Forest, Vanilla Plus, Sakura Home and
 * Island are ports of the SoberClient title screens by Violet (GPL-3.0), see {@link TitleSober}.
 */
public final class TitleScreenModule extends ClientModule {
    public static final String SATURNALIA = "Saturnalia", IMPERIUM = "Imperium", VILLA = "Villa", MARE = "Mare Nostrum",
        CLASSIC = "Classic", PICTURE = "Forum (Picture)", SNOWY = "Snowy Forest", VANILLA_PLUS = "Vanilla Plus", SAKURA = "Sakura Home",
        ISLAND = "Island";
    private static TitleScreenModule instance;

    final ModeSetting style = this.addSetting("style", new ModeSetting("Style", SATURNALIA, SATURNALIA, IMPERIUM, VILLA, MARE, CLASSIC,
        SNOWY, VANILLA_PLUS, SAKURA, ISLAND, PICTURE));
    final BooleanSetting widgets = this.addSetting("widgets", new BooleanSetting("Glass Widgets", true));
    final BooleanSetting weather = this.addSetting("weather", new BooleanSetting("Snow and Particles", true));
    final BooleanSetting quickJoin = this.addSetting("quick-join", new BooleanSetting("DonutSMP Quick Join", true));

    public TitleScreenModule() {
        super("title-screen", "Title Screen", "How the title screen looks. Saturnalia, Imperium, Villa, Mare Nostrum and Classic are drawn by the client itself, Snowy Forest, Vanilla Plus, Sakura Home and Island come from SoberClient by Violet; Forum (Picture) is the old picture background.", ModuleCategory.CLIENT);
        this.weather.visibleWhen(() -> !this.style.is(PICTURE));
        this.quickJoin.visibleWhen(() -> this.style.is(VILLA) || this.style.is(SAKURA));
        this.widgets.visibleWhen(() -> !this.style.is(PICTURE));
        instance = this;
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

    public static TitleScreenModule instance() {
        return instance;
    }
}
