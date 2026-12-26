package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImFontConfig;
import imgui.ImGui;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.anubis.client.gui.GuiPalette;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.imgui.ImGuiManager;
import net.minecraft.class_1109;
import net.minecraft.class_1113;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3419;

/**
 * Drawing kit of the menu styles Smooth Sober, Transparent Clarity, Spin Wheel and Liquid Glass: the Inter font, soft light dots,
 * pictures, eased values, the opening zoom and the menu sounds. Easing, the soft dots and the "glass" sounds come from
 * SoberClient by Violet (GPL-3.0). Colours are given as ARGB here and turned into ImGui's ABGR when drawn.
 */
final class SoftUi {
    static final float ASCENT = 0.96875f, LINE = 1.21f; // Inter: ascent and line height per em
    private static final short[] RANGES = {0x20, 0xFF, 0x100, 0x17F, 0x2010, 0x2026, 0x20AC, 0x20AC, 0x2122, 0x2122, 0};
    private static final float[] EMS = {5.6f, 6.9f, 9.0f, 12.5f}, GLASS_EMS = {12.2f, 15.3f, 28.0f}; // Liquid Glass has another scale
    private static final float[] TAB_PX = {13, 16}; // sizes of the client's small and normal font, for its tabs in Liquid Glass
    private static final ImFont[] REGULAR = new ImFont[EMS.length + GLASS_EMS.length + TAB_PX.length], BOLD = new ImFont[REGULAR.length];
    private static ImFont clock;
    private static final Map<String, ThemeImages.Texture> IMAGES = new HashMap<>();
    private static final Map<String, Float> VALUES = new HashMap<>();

    private SoftUi() {
    }

    // ---- font ----

    /** Adds Inter in the sizes the styles use; called right before the client builds its font atlas (SoftFontMixin). */
    public static void loadFonts() {
        java.util.Arrays.fill(REGULAR, null);
        java.util.Arrays.fill(BOLD, null);
        clock = null;
        try {
            byte[] regular = bytes("/assets/caesar/font/game/inter-regular.ttf"), bold = bytes("/assets/caesar/font/game/inter-bold.ttf");
            if (regular == null || bold == null) {
                return;
            }
            int h = Math.max(360, class_310.method_1551().method_22683().method_4506()), w = Math.max(480, class_310.method_1551().method_22683().method_4489());
            float z = Math.min(w / 770.0f, h / 358.0f) * 1.0f;
            float glass = LiquidPanel.scale(w, h);
            for (int i = 0; i < REGULAR.length; i++) {
                boolean own = i < EMS.length;
                int tab = i - EMS.length - GLASS_EMS.length;
                float em = own ? EMS[i] : tab < 0 ? GLASS_EMS[i - EMS.length] : 0;
                int px = Math.max(9, tab < 0 ? Math.round(em * LINE * (own ? z : glass)) : Math.round(TAB_PX[tab] * ImGuiManager.getInstance().uiScale()));
                if (!own && Math.abs(font(true, px).getFontSize() - px) <= px * 0.04f) {
                    continue; // close enough to one of the others
                }
                REGULAR[i] = own || em < 20 ? add(regular, px) : null;
                BOLD[i] = add(bold, px);
            }
            clock = add(regular, Math.min(170, Math.round(112 * glass * LINE)), new short[]{'0', ':', 0});
        } catch (Throwable t) {
            java.util.Arrays.fill(REGULAR, null);
            java.util.Arrays.fill(BOLD, null);
            clock = null;
        }
    }

    private static ImFont add(byte[] data, int px) {
        return add(data, px, RANGES);
    }

    private static ImFont add(byte[] data, int px, short[] letters) {
        ImFontConfig c = new ImFontConfig();
        try {
            c.setOversampleH(2);
            c.setOversampleV(1);
            return ImGui.getIO().getFonts().addFontFromMemoryTTF(data, px, c, letters);
        } finally {
            c.destroy();
        }
    }

    private static byte[] bytes(String path) throws java.io.IOException {
        try (InputStream in = SoftUi.class.getResourceAsStream(path)) {
            return in == null ? null : in.readAllBytes();
        }
    }

    static ImFont font(boolean bold, int px) {
        ImFont[] set = bold ? BOLD : REGULAR;
        ImFont best = null;
        for (ImFont f : set) {
            if (f != null && (best == null || Math.abs(f.getFontSize() - px) < Math.abs(best.getFontSize() - px))) {
                best = f;
            }
        }
        if (best != null) {
            return best;
        }
        ImFont own = bold ? ImGuiManager.getInstance().categoryFont() : ImGuiManager.getInstance().moduleFont();
        return own == null ? ImGui.getFont() : own;
    }

    /** Large thin digits for a clock (0 to 9 and the colon), or null where Inter is missing. */
    static ImFont clock() {
        return clock;
    }

    /** Leaves out what the font has no letter for (emoji, other scripts, server icons). */
    static String clean(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = null;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean known = false;
            for (int r = 0; r + 1 < RANGES.length && !known; r += 2) {
                known = c >= RANGES[r] && c <= RANGES[r + 1];
            }
            if (!known && b == null) {
                b = new StringBuilder(s.length()).append(s, 0, i);
            }
            if (b != null && (known || c == '\t' || c == '\n' || c == 0x3000)) {
                b.append(known ? c : ' ');
            }
        }
        return b == null ? s : b.toString();
    }

    /** Text with its baseline at y; em is the letter size in pixels. */
    static void text(ImDrawList dl, String s, boolean bold, float x, float y, float em, int argb) {
        if (s == null || s.isEmpty() || (argb >>> 24) == 0) {
            return;
        }
        int px = Math.max(6, Math.round(em * LINE));
        dl.addText(font(bold, px), px, Math.round(x), Math.round(y - em * ASCENT), abgr(argb), s);
    }

    static float width(String s, boolean bold, float em) {
        if (s == null || s.isEmpty()) {
            return 0;
        }
        int px = Math.max(6, Math.round(em * LINE));
        return font(bold, px).calcTextSizeAX(px, Float.MAX_VALUE, 0, s);
    }

    static String fit(String s, boolean bold, float em, float max) {
        if (s == null || max < 6) {
            return "";
        }
        if (width(s, bold, em) <= max) {
            return s;
        }
        int lo = 0, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (width(s.substring(0, mid) + "...", bold, em) <= max) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return s.substring(0, lo).stripTrailing() + "...";
    }

    // ---- colours ----

    static int abgr(int argb) {
        return (argb & 0xFF00FF00) | (argb >> 16 & 0xFF) | (argb & 0xFF) << 16;
    }

    /** The menu's accent as ARGB, opaque. */
    static int accent() {
        return 0xFF000000 | abgr(GuiPalette.accent()) & 0xFFFFFF;
    }

    static int fade(int argb, float a) {
        return Math.round((argb >>> 24) * Math.max(0, Math.min(1, a))) << 24 | argb & 0xFFFFFF;
    }

    static int white(float a255) {
        return Math.max(0, Math.min(255, (int) a255)) << 24 | 0xFFFFFF;
    }

    // ---- eased values ----

    static float delta() {
        return Math.min(0.06f, Math.max(0.001f, ImGui.getIO().getDeltaTime()));
    }

    static float approach(float from, float to, float speed) {
        float v = from + (to - from) * (1.0f - (float) Math.exp(-delta() * speed));
        return Math.abs(v - to) < 0.002f ? to : v;
    }

    static float anim(String key, boolean on, float speed) {
        return value(key, on ? 1.0f : 0.0f, speed);
    }

    static float value(String key, float to, float speed) {
        float v = approach(VALUES.getOrDefault(key, to), to, speed);
        VALUES.put(key, v);
        return v;
    }

    static void forget(String key) {
        VALUES.remove(key);
    }

    // ---- shapes ----

    static void rect(ImDrawList dl, float x, float y, float w, float h, float r, int argb) {
        if ((argb >>> 24) != 0 && w > 0 && h > 0) {
            dl.addRectFilled(x, y, x + w, y + h, abgr(argb), Math.min(r, Math.min(w, h) / 2));
        }
    }

    static void outline(ImDrawList dl, float x, float y, float w, float h, float r, int argb, float t) {
        if ((argb >>> 24) != 0 && w > 0 && h > 0) {
            dl.addRect(x + 0.5f, y + 0.5f, x + w - 0.5f, y + h - 0.5f, abgr(argb), Math.min(r, Math.min(w, h) / 2), 0, t);
        }
    }

    /** Thin light edge that is brightest in the middle of the top side. */
    static void rim(ImDrawList dl, float x, float y, float w, float h, float r, float a, float t) {
        outline(dl, x, y, w, h, r, fade(0x30FFFFFF, a), t);
        float in = Math.min(r, h / 2);
        if (w > in * 2 + 4) {
            int c = abgr(fade(0x66FFFFFF, a)), n = 0x00FFFFFF;
            float m = x + w / 2;
            dl.addRectFilledMultiColor(x + in, y, m, y + t, n, c, c, n);
            dl.addRectFilledMultiColor(m, y, x + w - in, y + t, c, n, n, c);
        }
    }

    /** Soft round light with radius r. */
    static void dot(ImDrawList dl, float x, float y, float r, int argb) {
        ThemeImages.Texture t = glow();
        if (t != null && (argb >>> 24) != 0) {
            dl.addImage(t.id(), x - r, y - r, x + r, y + r, 0, 0, 1, 1, abgr(argb));
        }
    }

    private static ThemeImages.Texture glow() {
        ThemeImages.Texture t = IMAGES.get("*glow");
        if (t == null && !IMAGES.containsKey("*glow")) {
            try {
                BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 64; x++) {
                        double d = Math.min(1, Math.hypot(x - 31.5, y - 31.5) / 31.5), a = (1 - d) * (1 - d) * (1 + 2 * d);
                        img.setRGB(x, y, (int) Math.round(a * 255) << 24 | 0xFFFFFF);
                    }
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                javax.imageio.ImageIO.write(img, "png", out);
                t = ThemeImages.decode(out.toByteArray(), "soft glow", false);
            } catch (Throwable ignored) {
                t = null;
            }
            IMAGES.put("*glow", t);
        }
        return t;
    }

    /** A bundled picture (assets/caesar/textures/gui/...), or null. */
    static ThemeImages.Texture picture(String path) {
        if (!IMAGES.containsKey(path)) {
            ThemeImages.Texture t = null;
            try {
                byte[] b = bytes("/assets/caesar/textures/gui/" + path);
                t = b == null ? null : ThemeImages.decode(b, path, false);
            } catch (Throwable ignored) {
                // the style just draws without it
            }
            IMAGES.put(path, t);
        }
        return IMAGES.get(path);
    }

    static void image(ImDrawList dl, String path, float x, float y, float w, float h, int argb) {
        ThemeImages.Texture t = picture(path);
        if (t != null && (argb >>> 24) != 0) {
            dl.addImage(t.id(), x, y, x + w, y + h, 0, 0, 1, 1, abgr(argb));
        }
    }

    /** Picture fitted into a box, centred. */
    static void fitted(ImDrawList dl, String path, float x, float y, float w, float h, int argb) {
        ThemeImages.Texture t = picture(path);
        if (t != null) {
            float s = Math.min(w / t.width(), h / t.height());
            image(dl, path, x + (w - t.width() * s) / 2, y + (h - t.height() * s) / 2, t.width() * s, t.height() * s, argb);
        }
    }

    static void chevron(ImDrawList dl, float x, float y, float s, int argb, float t) {
        int c = abgr(argb);
        dl.addLine(x - s / 2, y - s, x + s / 2, y, c, t);
        dl.addLine(x + s / 2, y, x - s / 2, y + s, c, t);
    }

    static void toggle(ImDrawList dl, float x, float y, float w, float h, float on, int accent, float a) {
        rect(dl, x, y, w, h, h / 2, fade(GuiStyles.lerp(0x5C787880, accent, on), a));
        float k = h - h / 7 * 2, kx = x + h / 7 + (w - k - h / 7 * 2) * on;
        rect(dl, kx, y + h / 7 + h / 14, k, k, k / 2, fade(0x50000000, a));
        rect(dl, kx, y + h / 7, k, k, k / 2, fade(0xFFFFFFFF, a));
    }

    /** Inter as an ImGui font for text the client draws itself; em in units of z. */
    static ImFont uiFont(boolean bold, float em) {
        return font(bold, Math.max(6, Math.round(em * unit * LINE)));
    }

    /** Size of one soft unit in pixels, kept from the last soft panel. */
    static float unit = 1.6f;

    /** Text field in a soft box; true when the text was changed. */
    static boolean input(String id, imgui.type.ImString buf, String hint, float x, float y, float w, float h, float z, float a, boolean input) {
        ImFont f = font(false, Math.max(6, Math.round(6.8f * z * LINE)));
        ImGui.pushFont(f);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.FrameBg, abgr(fade(0x1FFFFFFF, a)));
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.Border, abgr(fade(0x24FFFFFF, a)));
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, abgr(fade(0xFFFFFFFF, a)));
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.TextDisabled, abgr(fade(0x99EBEBF5, a)));
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.FramePadding, 7 * z, Math.max(0, (h - f.getFontSize()) / 2));
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.FrameRounding, 6 * z);
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.FrameBorderSize, 1);
        ImGui.setCursorPos(x, y);
        ImGui.setNextItemWidth(w);
        int flags = input ? 0 : imgui.flag.ImGuiInputTextFlags.ReadOnly;
        boolean changed = hint == null ? ImGui.inputText(id, buf, flags) : ImGui.inputTextWithHint(id, hint, buf, flags);
        if (changed) {
            sound("glass_type", 0.95f + (float) Math.random() * 0.1f, 0.3f);
        }
        ImGui.popStyleVar(3);
        ImGui.popStyleColor(4);
        ImGui.popFont();
        return changed;
    }

    /** Magnifier and text input for a search pill at (x, y, w, h); the pill itself is drawn by the style. */
    static void searchField(String id, ImDrawList dl, float x, float y, float w, float h, float z, float a, boolean input) {
        float r = 3 * z, mx = x + 13 * z, my = y + h / 2 - 0.6f * z;
        int c = abgr(fade(0x99EBEBF5, a));
        dl.addCircle(mx, my, r, c, 18, 1.2f * z);
        dl.addLine(mx + r * 0.72f, my + r * 0.72f, mx + r * 1.7f, my + r * 1.7f, c, 1.2f * z);
        int px = Math.max(6, Math.round(6.9f * z * LINE));
        ImFont f = font(false, px);
        ImGui.pushFont(f);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.FrameBg, 0);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.Border, 0);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, abgr(fade(0xFFFFFFFF, a)));
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.TextDisabled, c);
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.FramePadding, 0, 0);
        String before = GuiStyles.SEARCH_BUF.get();
        ImGui.setCursorScreenPos(x + 22 * z, Math.round(y + (h - f.getFontSize()) / 2));
        ImGui.pushItemWidth(Math.max(10, w - (before.isEmpty() ? 30 : 42) * z));
        ImGui.inputTextWithHint("##soft_search_" + id, "Search", GuiStyles.SEARCH_BUF, input ? 0 : imgui.flag.ImGuiInputTextFlags.ReadOnly);
        if (!before.equals(GuiStyles.SEARCH_BUF.get())) {
            sound("glass_type", 0.95f + (float) Math.random() * 0.1f, 0.3f);
        }
        ImGui.popItemWidth();
        ImGui.popStyleVar();
        ImGui.popStyleColor(4);
        ImGui.popFont();
        if (!before.isEmpty()) {
            clearSearch(id, dl, x + w - 13 * z, y + h / 2, z, a, input);
        }
    }

    /** Small cross at the end of a search field that empties it. */
    private static void clearSearch(String id, ImDrawList dl, float x, float y, float z, float a, boolean input) {
        float half = 7 * z, k = 2.1f * z;
        ImGui.setCursorScreenPos(x - half, y - half);
        boolean hit = ImGui.invisibleButton("##soft_clear_" + id, half * 2, half * 2) && input;
        float hover = anim("soft.clear." + id, input && ImGui.isItemHovered(), 14);
        dl.addCircleFilled(x, y, 5.6f * z, abgr(fade(GuiStyles.lerp(0x24FFFFFF, 0x4CFFFFFF, hover), a)), 24);
        int c = abgr(fade(GuiStyles.lerp(0xB3FFFFFF, 0xFFFFFFFF, hover), a));
        dl.addLine(x - k, y - k, x + k, y + k, c, 1.1f * z);
        dl.addLine(x - k, y + k, x + k, y - k, c, 1.1f * z);
        if (hit) {
            click();
            GuiStyles.SEARCH_BUF.set("");
        }
    }

    // ---- opening zoom: everything drawn into the current window grows around a point ----

    static void zoom(ImDrawList dl, float cx, float cy, float s) {
        zoom(dl, 0, cx, cy, s);
    }

    /** Same for what was drawn since vertex index from. */
    static void zoom(ImDrawList dl, int from, float cx, float cy, float s) {
        if (s > 0.9995f && s < 1.0005f) {
            return;
        }
        try {
            int end = dl.getVtxCurrentIdx();
            if (end > from) {
                imgui.internal.ImGui.shadeVertsTransformPos(dl, from, end, cx, cy, s, 0.0f, cx, cy);
            }
        } catch (Throwable ignored) {
            // binding without ShadeVertsTransformPos: no zoom
        }
    }

    /** Turns everything drawn into the current window around a point (radians, clockwise). */
    static void turn(ImDrawList dl, float cx, float cy, float angle) {
        if (Math.abs(angle) < 0.0004f) {
            return;
        }
        try {
            int end = dl.getVtxCurrentIdx();
            if (end > 0) {
                imgui.internal.ImGui.shadeVertsTransformPos(dl, 0, end, cx, cy, (float) Math.cos(angle), (float) Math.sin(angle), cx, cy);
            }
        } catch (Throwable ignored) {
            // binding without ShadeVertsTransformPos: windows stay straight
        }
    }

    private static int lastFrame = -10;
    private static float open;
    private static boolean shown, listening;

    /**
     * Opening progress of the menu (0 to 1). Starts again when the menu was not drawn in the last frames, with the
     * opening sound; the closing sound follows once no screen is open any more.
     */
    static float opening() {
        int f = ImGui.getFrameCount();
        if (f - lastFrame > 2 || f < lastFrame) {
            open = 0;
            if (!shown) {
                sound("glass_open", 1.0f, 0.5f);
            }
            shown = true;
        }
        if (f != lastFrame) {
            open = approach(open, 1, 6.5f);
        }
        lastFrame = f;
        if (!listening) {
            listening = true;
            net.anubis.client.event.impl.TickEvent.TYPE.listen(SoftUi.class, e -> {
                if (shown && class_310.method_1551().field_1755 == null) {
                    shown = false;
                    sound("glass_close", 1.0f, 0.45f);
                }
            });
        }
        return open;
    }

    /** Alpha for an opening progress. */
    static float openAlpha(float o) {
        return 1 - (1 - o) * (1 - o) * (1 - o);
    }

    /** Scale for an opening progress: 0.9 to 1 with a small overshoot. */
    static float openScale(float o) {
        float p = o - 1;
        return 0.9f + 0.1f * (1 + 2.1f * p * p * p + 1.1f * p * p);
    }

    // ---- smooth scrolling of the current child window (made with NoScrollWithMouse) ----

    private static final Map<String, float[]> SCROLL = new HashMap<>();

    static void scroll(String id, float step, boolean input) {
        float[] s = SCROLL.computeIfAbsent(id, k -> new float[2]);
        float max = ImGui.getScrollMaxY();
        if (input && ImGui.isWindowHovered(imgui.flag.ImGuiHoveredFlags.ChildWindows | imgui.flag.ImGuiHoveredFlags.NoPopupHierarchy | imgui.flag.ImGuiHoveredFlags.AllowWhenBlockedByActiveItem)) {
            s[1] -= ImGui.getIO().getMouseWheel() * step;
        }
        s[1] = Math.max(0, Math.min(max, s[1]));
        s[0] = approach(s[0], s[1], 14.0f);
        ImGui.setScrollY(s[0]);
    }

    static void resetScroll(String id) {
        SCROLL.remove(id);
    }

    // ---- sounds ----

    private static long lastHover;
    private static String hovered = "";

    static void sound(String name, float pitch, float volume) {
        float v = GuiStyleModule.soundVolume() * volume;
        class_310 mc = class_310.method_1551();
        if (v <= 0.0f || mc.method_1483() == null) {
            return;
        }
        try {
            mc.method_1483().method_4873(new class_1109(class_2960.method_60655("caesar_ui", name), class_3419.field_61058, v, pitch,
                class_1113.method_43221(), false, 0, class_1113.class_1114.field_5478, 0.0, 0.0, 0.0, true));
        } catch (Throwable ignored) {
            // no sound engine
        }
    }

    static void click() {
        sound("glass_click", 1.0f + (float) (Math.random() * 0.03 - 0.015), 0.42f);
    }

    static void select() {
        sound("glass_select", 1.0f, 0.42f);
    }

    static void toggled(boolean on) {
        sound(on ? "glass_check_on" : "glass_check_off", 1.0f, 0.5f);
    }

    /** Soft tick when the mouse gets onto another element. */
    static void hover(String key) {
        if (key.equals(hovered)) {
            return;
        }
        hovered = key;
        long now = System.currentTimeMillis();
        if (now - lastHover > 60) {
            sound("glass_hover", 1.0f + (float) (Math.random() * 0.04 - 0.02), 0.22f);
        }
        lastHover = now;
    }
}
