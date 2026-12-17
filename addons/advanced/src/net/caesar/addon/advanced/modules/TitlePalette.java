package net.caesar.addon.advanced.modules;

/**
 * Colour palettes for the title screen backgrounds (Title Screen module, setting "Palette"). A palette is a gradient
 * map: every scene colour keeps its alpha and brightness but takes the palette's hue for that brightness, mixed 85 %
 * over the original so a little of the scene's own colour stays. Menus, buttons, text and logos are not tinted.
 * "Classic" is Caesar's red and orange; "Original" leaves every style in its own colours.
 */
final class TitlePalette {
    static final String CLASSIC = "Classic", ORIGINAL = "Original", GOLD = "Gold", PURPLE = "Purple", OCEAN = "Ocean",
        EMERALD = "Emerald", ROSE = "Rose", MONO = "Mono";
    static final String[] NAMES = {CLASSIC, ORIGINAL, GOLD, PURPLE, OCEAN, EMERALD, ROSE, MONO};
    private static final float STRENGTH = 0.85f;

    private TitlePalette() {
    }

    /** Five RGB stops from dark to light, or null for "Original". */
    static int[] stops(String name) {
        return switch (name == null ? CLASSIC : name) {
            case ORIGINAL -> null;
            case GOLD -> new int[]{0x120E06, 0x4A3510, 0x9C7424, 0xD9A84A, 0xFFF0C8};
            case PURPLE -> new int[]{0x0C0716, 0x2A1A52, 0x5B3BA6, 0x8B5CF6, 0xE6DCFF};
            case OCEAN -> new int[]{0x050C18, 0x0F2E57, 0x1F6FB0, 0x4FB2E8, 0xE0F4FF};
            case EMERALD -> new int[]{0x04100C, 0x0E3B2A, 0x1F7A55, 0x3CC98A, 0xE2FFF0};
            case ROSE -> new int[]{0x16070F, 0x4E1632, 0xA8326A, 0xF06EA0, 0xFFE4EF};
            case MONO -> new int[]{0x0A0A0C, 0x2C2C30, 0x6A6A70, 0xB4B4BA, 0xF4F4F6};
            // Caesar: near-black crimson, Caesar red, warm red, orange, pale gold
            default -> new int[]{0x14070A, 0x5A1420, 0xB0302A, 0xE8742C, 0xFFD9A0};
        };
    }

    /** ARGB in, ARGB out. */
    static int map(int argb, int[] stops) {
        if (stops == null) {
            return argb;
        }
        int r = argb >> 16 & 0xFF, g = argb >> 8 & 0xFF, b = argb & 0xFF;
        int m = ramp(stops, (0.299f * r + 0.587f * g + 0.114f * b) / 255.0f);
        int mr = Math.round(r + ((m >> 16 & 0xFF) - r) * STRENGTH);
        int mg = Math.round(g + ((m >> 8 & 0xFF) - g) * STRENGTH);
        int mb = Math.round(b + ((m & 0xFF) - b) * STRENGTH);
        return argb & 0xFF000000 | mr << 16 | mg << 8 | mb;
    }

    /** ImGui ABGR in, ImGui ABGR out (for colours that do not pass through TitleScreens.c). */
    static int mapAbgr(int abgr, int[] stops) {
        if (stops == null) {
            return abgr;
        }
        int argb = abgr & 0xFF000000 | (abgr & 0xFF) << 16 | (abgr & 0xFF00) | (abgr >> 16 & 0xFF);
        int o = map(argb, stops);
        return o & 0xFF000000 | (o & 0xFF) << 16 | (o & 0xFF00) | (o >> 16 & 0xFF);
    }

    /** Middle colour (ARGB, opaque) for the light wash over background pictures. */
    static int wash(int[] stops) {
        return 0xFF000000 | stops[2];
    }

    private static int ramp(int[] s, float l) {
        float p = Math.max(0.0f, Math.min(1.0f, l)) * (s.length - 1);
        int i = Math.min(s.length - 2, (int) p);
        float k = p - i;
        int a = s[i], b = s[i + 1];
        int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * k);
        int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * k);
        int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * k);
        return r << 16 | g << 8 | bl;
    }
}
