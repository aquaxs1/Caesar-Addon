package net.caesar.addon.advanced.modules;

/** Entry point of SoftFontMixin (mixins need a public class). */
public final class SoftFonts {
    private SoftFonts() {
    }

    public static void load() {
        SoftUi.loadFonts();
    }
}
