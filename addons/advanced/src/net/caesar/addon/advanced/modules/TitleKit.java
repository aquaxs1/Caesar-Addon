package net.caesar.addon.advanced.modules;

import static net.caesar.addon.advanced.modules.TitleScreens.c;

import imgui.ImDrawList;
import imgui.ImFont;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.anubis.client.gui.mainmenu.MenuAction;
import net.anubis.client.gui.mainmenu.MenuContext;
import net.minecraft.class_156;
import net.minecraft.class_310;
import net.minecraft.class_641;
import net.minecraft.class_642;

/** Glass widgets and the extra effects of the title screens (see {@link TitleScreens}). */
final class TitleKit {
    static final String DISCORD = "https://discord.gg/Yn2jKvVUc8";
    private static final String[] NEWS = {"Menu and HUD made of liquid glass", "8 live backgrounds", "New browser with tabs"};
    /** Minecraft's 16 chat colours (RGB) for the section-sign codes 0-9 and a-f. */
    private static final int[] MC_COLORS = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
    private static List<String[]> servers = List.of();
    private static long serversAt;

    private TitleKit() {
    }

    // ------------------------------------------------------------------ widgets

    static boolean widgets() {
        TitleScreenModule m = TitleScreenModule.instance();
        return m == null || m.widgets.get();
    }

    /**
     * Stacks the named widgets (clock, servers, news, discord) from y downwards. A left column (one with the clock or
     * the servers) also gets the music player and visualizer, a right column (news or discord) gets weather, system
     * monitor and the rotating block, each when switched on in the module. A widget that would run off the bottom of
     * the screen is skipped.
     */
    static void column(MenuContext ctx, float x, float y, float w, float alpha, String... kinds) {
        if (!widgets()) {
            return;
        }
        float u = ctx.scale(), gap = 12 * u, bottom = ctx.height() - 24 * u, sw = ctx.width(), sh = ctx.height();
        java.util.List<String> list = expand(kinds);
        for (int i = 0; i < list.size(); i++) {
            String kind = list.get(i);
            float[] p = placed(kind);
            float wx = x, wy = y, ww = w;
            if (p != null) {
                // moved by the player: own spot, kept inside the screen
                ww = Math.max(120 * u, Math.min(sw, p[2] * sw));
                wx = Math.max(0, Math.min(sw - ww, p[0] * sw));
                wy = Math.max(0, Math.min(sh - 30 * u, p[1] * sh));
            } else if (y + estimate(kind, u) > bottom) {
                continue;
            }
            float a = alpha * ctx.intro(0.45f + i * 0.08f);
            float hh = switch (kind) {
                case "clock" -> clock(ctx, wx, wy, ww, a);
                case "servers" -> servers(ctx, wx, wy, ww, a);
                case "news" -> news(ctx, wx, wy, ww, a);
                case "discord" -> discord(ctx, wx, wy, ww, a);
                default -> TitleWidgets.draw(ctx, kind, wx, wy, ww, a);
            };
            if (editing) {
                edit(ctx, kind, wx, wy, ww, hh);
            }
            if (p == null) {
                y += hh + gap;
            }
        }
    }

    /** Opens the client's own menu; it is named after the client the addon runs in. */
    static MenuAction clientMenu() {
        for (MenuAction a : MenuAction.values()) {
            if (a.name().equals("CAESAR") || a.name().equals("ANUBIS")) {
                return a;
            }
        }
        return MenuAction.OPTIONS;
    }

    // ------------------------------------------------------------------ moving widgets

    /** True while the title screen is in "move widgets" mode (Widgets tab of the client settings). */
    static boolean editing;
    private static String dragKind;
    private static float dragDX, dragDY;
    private static String layoutSource;
    private static final java.util.Map<String, float[]> LAYOUT = new java.util.LinkedHashMap<>();

    /** Own spot of a widget as screen fractions {x, y, width}, or null while it sits in its column. */
    static float[] placed(String kind) {
        String src = TitleScreenModule.widgetLayout();
        if (!src.equals(layoutSource)) {
            layoutSource = src;
            LAYOUT.clear();
            for (String part : src.split(";")) {
                String[] kv = part.split(":");
                if (kv.length != 2) {
                    continue;
                }
                String[] n = kv[1].split(",");
                try {
                    if (n.length == 3) {
                        LAYOUT.put(kv[0].trim(), new float[]{Float.parseFloat(n[0]), Float.parseFloat(n[1]), Float.parseFloat(n[2])});
                    }
                } catch (NumberFormatException ignored) {
                    // skip a broken entry
                }
            }
        }
        // the clock keeps its spot whichever of the two clocks is shown
        float[] p = LAYOUT.get(kind);
        if (p == null && kind.equals("smoothclock")) {
            p = LAYOUT.get("clock");
        } else if (p == null && kind.equals("clock")) {
            p = LAYOUT.get("smoothclock");
        }
        return p;
    }

    private static void store(boolean save) {
        StringBuilder b = new StringBuilder();
        for (java.util.Map.Entry<String, float[]> e : LAYOUT.entrySet()) {
            float[] p = e.getValue();
            if (b.length() > 0) {
                b.append(';');
            }
            b.append(e.getKey()).append(':').append(String.format(Locale.ROOT, "%.4f,%.4f,%.4f", p[0], p[1], p[2]));
        }
        layoutSource = b.toString();
        if (save) {
            TitleScreenModule.widgetLayout(layoutSource);
        }
    }

    static void resetLayout() {
        LAYOUT.clear();
        store(true);
    }

    private static void edit(MenuContext ctx, String kind, float x, float y, float w, float h) {
        ImDrawList dl = ctx.fg();
        float u = ctx.scale(), mx = ctx.mouseX(), my = ctx.mouseY();
        boolean over = mx >= x && mx <= x + w && my >= y && my <= y + h;
        boolean dragging = kind.equals(dragKind);
        int accent = TitleScreenModule.widgetAccent();
        dl.addRect(x - 3 * u, y - 3 * u, x + w + 3 * u, y + h + 3 * u, c(accent, dragging ? 1.0f : over ? 0.85f : 0.45f), 14 * u, 0, Math.max(1, 1.6f * u));
        if (dragKind == null && over && ctx.clicked()) {
            dragKind = kind;
            dragDX = mx - x;
            dragDY = my - y;
            dragging = true;
        }
        if (dragging) {
            float sw = ctx.width(), sh = ctx.height();
            float nx = Math.max(0, Math.min(sw - w, mx - dragDX)), ny = Math.max(0, Math.min(sh - Math.min(h, sh), my - dragDY));
            String key = kind.equals("clock") && LAYOUT.containsKey("smoothclock") ? "smoothclock" : kind.equals("smoothclock") && LAYOUT.containsKey("clock") ? "clock" : kind;
            LAYOUT.put(key, new float[]{nx / sw, ny / sh, w / sw});
            boolean down = imgui.ImGui.isMouseDown(0);
            store(!down);
            if (!down) {
                dragKind = null;
            }
        }
    }

    /** Top bar while moving widgets: hint, Reset and Done. */
    static void editBar(MenuContext ctx) {
        if (!editing) {
            dragKind = null;
            return;
        }
        ImDrawList dl = ctx.fg();
        float u = ctx.scale(), w = 520 * u, h = 44 * u, x = (ctx.width() - w) / 2, y = 14 * u;
        dl.addRectFilled(x, y, x + w, y + h, c(0xE0141012), h / 2);
        dl.addRect(x, y, x + w, y + h, c(TitleScreenModule.widgetAccent(), 0.8f), h / 2, 0, Math.max(1, 1.2f * u));
        ctx.text(dl, body(ctx), x + 22 * u, y + (h - ctx.textHeight(body(ctx))) / 2, 0xFFFFFFFF, 0.9f, "Drag the widgets to move them");
        float bw = 84 * u, bh = 30 * u, by = y + (h - bh) / 2;
        float doneX = x + w - bw - 8 * u, resetX = doneX - bw - 8 * u;
        if (barButton(ctx, dl, resetX, by, bw, bh, "Reset", 0x33FFFFFF)) {
            resetLayout();
        }
        if (barButton(ctx, dl, doneX, by, bw, bh, "Done", TitleScreenModule.widgetAccent())) {
            editing = false;
            dragKind = null;
        }
    }

    private static boolean barButton(MenuContext ctx, ImDrawList dl, float x, float y, float w, float h, String label, int fill) {
        boolean over = ctx.inside(x, y, w, h);
        dl.addRectFilled(x, y, x + w, y + h, c(fill, over ? 1.0f : 0.8f), h / 2);
        boolean dark = ((fill >>> 16 & 0xFF) + (fill >>> 8 & 0xFF) + (fill & 0xFF)) > 520 && (fill >>> 24) > 0xC0;
        ImFont f = body(ctx);
        ctx.text(dl, f, x + (w - ctx.textWidth(f, label)) / 2, y + (h - ctx.textHeight(f)) / 2, dark ? 0xFF1A1420 : 0xFFFFFFFF, 1.0f, label);
        return over && ctx.clicked() && dragKind == null;
    }

    private static java.util.List<String> expand(String... kinds) {
        java.util.List<String> out = new java.util.ArrayList<>();
        boolean left = false, right = false;
        for (String k : kinds) {
            if (k.equals("clock")) {
                out.add(TitleScreenModule.widget("smoothclock") ? "smoothclock" : "clock");
                left = true;
            } else {
                out.add(k);
                left |= k.equals("servers");
                right |= k.equals("news") || k.equals("discord");
            }
        }
        if (left) {
            int at = out.contains("servers") ? out.indexOf("servers") : out.size();
            for (String k : new String[]{"visualizer", "music"}) {
                if (TitleScreenModule.widget(k)) out.add(at, k);
            }
        }
        if (right) {
            int at = 0;
            while (at < out.size() && !out.get(at).equals("news") && !out.get(at).equals("discord")) {
                at++;
            }
            for (String k : new String[]{"weather", "system"}) {
                if (TitleScreenModule.widget(k)) out.add(at++, k);
            }
            if (TitleScreenModule.widget("block")) out.add("block");
        }
        return out;
    }

    private static float estimate(String kind, float u) {
        return switch (kind) {
            case "clock" -> 92 * u;
            case "servers" -> 120 * u;
            case "news" -> (40 + NEWS.length * 24) * u;
            case "discord" -> 60 * u;
            default -> TitleWidgets.height(kind) * u;
        };
    }

    /** Small letters of the widgets: Inter in the Liquid Glass style, the menu's Roman letters in all others. */
    static ImFont tag(MenuContext ctx) {
        return TitleScreenModule.LIQUID.equals(TitleScreenModule.style()) ? SoftUi.font(false, Math.round(ctx.textHeight(ctx.tagFont()) * 1.02f)) : ctx.tagFont();
    }

    static ImFont name(MenuContext ctx) {
        return TitleScreenModule.LIQUID.equals(TitleScreenModule.style()) ? SoftUi.font(true, Math.round(ctx.textHeight(ctx.nameFont()) * 0.94f)) : ctx.nameFont();
    }

    static ImFont body(MenuContext ctx) {
        return TitleScreenModule.LIQUID.equals(TitleScreenModule.style()) ? SoftUi.font(true, Math.round(ctx.textHeight(ctx.bodyFont()) * 0.96f)) : ctx.bodyFont();
    }

    static float clock(MenuContext ctx, float x, float y, float w, float a) {
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), h = 92 * u;
        TitleScreens.glass(dl, x, y, w, h, 16 * u, a);
        LocalDateTime now = LocalDateTime.now();
        String time = now.format(DateTimeFormatter.ofPattern("HH:mm"));
        String date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH));
        ImFont big = ctx.nameFont();
        ctx.text(dl, big, x + 18 * u, y + 16 * u, 0xFFFFFFFF, a, time);
        float tw = ctx.textWidth(big, time);
        float blink = (now.getSecond() % 2 == 0) ? 1.0f : 0.35f;
        dl.addCircleFilled(x + 26 * u + tw, y + 16 * u + ctx.textHeight(big) * 0.55f, 3 * u, c(0xFFFFD27A, a * blink), 10);
        ctx.text(dl, tag(ctx), x + 18 * u, y + h - 18 * u - ctx.textHeight(tag(ctx)), 0xFFFFFFFF, 0.65f * a, date);
        return h;
    }

    static float servers(MenuContext ctx, float x, float y, float w, float a) {
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), row = 40 * u, head = 30 * u;
        List<String[]> list = serverList();
        float h = head + list.size() * row + 8 * u;
        TitleScreens.glass(dl, x, y, w, h, 16 * u, a);
        ctx.text(dl, tag(ctx), x + 16 * u, y + 11 * u, 0xFFFFFFFF, 0.6f * a, "QUICK JOIN");
        float ry = y + head;
        for (String[] s : list) {
            boolean over = a > 0.5f && ctx.inside(x + 6 * u, ry, w - 12 * u, row - 4 * u);
            if (over) {
                dl.addRectFilled(x + 6 * u, ry, x + w - 6 * u, ry + row - 4 * u, c(0x26FFFFFF, a), 10 * u);
            }
            dl.addCircleFilled(x + 20 * u, ry + (row - 4 * u) / 2, 4 * u, c(0xFF55E07A, a), 10);
            formatted(ctx, dl, body(ctx), x + 32 * u, ry + 3 * u, 0xFFFFFFFF, a, s[0], w - 90 * u);
            ctx.text(dl, tag(ctx), x + 32 * u, ry + row - 8 * u - ctx.textHeight(tag(ctx)), 0xFFFFFFFF, 0.55f * a, fit(ctx, tag(ctx), s[1], w - 90 * u));
            String go = "JOIN";
            ctx.text(dl, tag(ctx), x + w - 18 * u - ctx.textWidth(tag(ctx), go), ry + (row - 4 * u - ctx.textHeight(tag(ctx))) / 2, 0xFFFFD27A, (over ? 1.0f : 0.5f) * a, go);
            if (over && ctx.clicked() && !TitleScreens.wasClicked && ctx.enabled(net.anubis.client.gui.mainmenu.MenuAction.MULTIPLAYER)) {
                TitleScreens.join(s[0], s[1]);
            }
            ry += row;
        }
        return h;
    }

    static float news(MenuContext ctx, float x, float y, float w, float a) {
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), line = 24 * u, h = 40 * u + NEWS.length * line;
        TitleScreens.glass(dl, x, y, w, h, 16 * u, a);
        ctx.text(dl, tag(ctx), x + 16 * u, y + 11 * u, 0xFFFFFFFF, 0.6f * a, "WHAT'S NEW  ·  2.2.7");
        float ly = y + 34 * u;
        for (String n : NEWS) {
            dl.addCircleFilled(x + 20 * u, ly + ctx.textHeight(body(ctx)) / 2, 2.5f * u, c(0xFFFFD27A, a), 8);
            ctx.text(dl, body(ctx), x + 30 * u, ly, 0xFFFFFFFF, 0.9f * a, fit(ctx, body(ctx), n, w - 44 * u));
            ly += line;
        }
        return h;
    }

    static float discord(MenuContext ctx, float x, float y, float w, float a) {
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), h = 60 * u;
        boolean over = a > 0.5f && ctx.inside(x, y, w, h);
        TitleScreens.glass(dl, x, y, w, h, 16 * u, a * (over ? 1.5f : 1.0f));
        float r = 17 * u, cx = x + 16 * u + r, cy = y + h / 2;
        net.anubis.client.gui.ThemeImages.Texture logo = TitleScreens.tex("discord_logo");
        if (logo != null) {
            // Discord's own logo mark (white Clyde on blurple), see NOTICE-TitleScreens.md
            dl.addImage(logo.id(), cx - r, cy - r, cx + r, cy + r, 0, 0, 1, 1, c(0xFFFFFFFF, a));
        } else {
            dl.addCircleFilled(cx, cy, r, c(0xFF5865F2, a), 32);
        }
        ctx.text(dl, body(ctx), cx + r + 12 * u, y + 11 * u, 0xFFFFFFFF, a, "Caesar Discord");
        ctx.text(dl, tag(ctx), cx + r + 12 * u, y + h - 12 * u - ctx.textHeight(tag(ctx)), 0xFFFFFFFF, 0.6f * a, "discord.gg/Yn2jKvVUc8");
        if (over && ctx.clicked() && !TitleScreens.wasClicked) {
            class_156.method_668().method_670(DISCORD);
        }
        return h;
    }

    /**
     * Text with Minecraft formatting codes (section sign + 0-9/a-f colours, l bold, m strikethrough, n underline, r reset,
     * and the hex form x followed by six digits), cut with "..." to max width. base is the colour before any code (ARGB).
     */
    static void formatted(MenuContext ctx, ImDrawList dl, ImFont f, float x, float y, int base, float alpha, String s, float max) {
        if (s == null || s.isEmpty()) {
            return;
        }
        float u = ctx.scale(), dots = ctx.textWidth(f, "..."), bold = Math.max(1.0f, 0.7f * u), lineY = ctx.textHeight(f);
        boolean cut = ctx.textWidth(f, strip(s)) > max;
        float limit = cut ? max - dots : Float.MAX_VALUE;
        int color = base;
        boolean b = false, strike = false, under = false;
        float cx = x;
        StringBuilder run = new StringBuilder();
        int i = 0;
        while (i <= s.length()) {
            boolean end = i == s.length();
            char ch = end ? 0 : s.charAt(i);
            if (end || ch == '\u00a7' && i + 1 < s.length()) {
                if (run.length() > 0) {
                    String part = run.toString();
                    boolean full = false;
                    // shorten the run that crosses the limit; nothing after it is drawn
                    while (!part.isEmpty() && cx + ctx.textWidth(f, part) > x + limit) {
                        part = part.substring(0, part.length() - 1);
                        full = true;
                    }
                    float pw = ctx.textWidth(f, part);
                    if (!part.isEmpty()) {
                        ctx.text(dl, f, cx, y, color, alpha, part);
                        if (b) {
                            ctx.text(dl, f, cx + bold, y, color, alpha, part);
                        }
                        if (under) {
                            dl.addLine(cx, y + lineY, cx + pw, y + lineY, c(color, alpha), Math.max(1.0f, u));
                        }
                        if (strike) {
                            dl.addLine(cx, y + lineY * 0.55f, cx + pw, y + lineY * 0.55f, c(color, alpha), Math.max(1.0f, u));
                        }
                    }
                    cx += pw + (b && !part.isEmpty() ? bold : 0);
                    run.setLength(0);
                    if (full) {
                        break;
                    }
                }
                if (end) {
                    break;
                }
                char code = Character.toLowerCase(s.charAt(i + 1));
                int idx = "0123456789abcdef".indexOf(code);
                if (idx >= 0) {
                    color = 0xFF000000 | MC_COLORS[idx];
                    b = strike = under = false;
                } else if (code == 'x' && hex(s, i + 2) >= 0) {
                    color = 0xFF000000 | hex(s, i + 2);
                    b = strike = under = false;
                    i += 12;
                } else if (code == 'l') {
                    b = true;
                } else if (code == 'm') {
                    strike = true;
                } else if (code == 'n') {
                    under = true;
                } else if (code == 'r') {
                    color = base;
                    b = strike = under = false;
                }
                i += 2;
                continue;
            }
            run.append(ch);
            i++;
        }
        if (cut) {
            ctx.text(dl, f, cx, y, color, alpha, "...");
        }
    }

    /** RGB of a "section sign + x" hex colour: six (section sign, digit) pairs starting at from, or -1. */
    private static int hex(String s, int from) {
        if (from + 12 > s.length()) {
            return -1;
        }
        int v = 0;
        for (int k = 0; k < 6; k++) {
            if (s.charAt(from + k * 2) != '\u00a7') {
                return -1;
            }
            int d = Character.digit(s.charAt(from + k * 2 + 1), 16);
            if (d < 0) {
                return -1;
            }
            v = v << 4 | d;
        }
        return v;
    }

    /** The text without formatting codes. */
    static String strip(String s) {
        return s == null ? "" : s.replaceAll("(?i)\u00a7x(\u00a7[0-9a-f]){6}|\u00a7[0-9a-fk-or]", "");
    }

    private static String fit(MenuContext ctx, ImFont f, String s, float max) {
        if (s == null) {
            return "";
        }
        if (ctx.textWidth(f, s) <= max) {
            return s;
        }
        while (s.length() > 1 && ctx.textWidth(f, s + "...") > max) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "...";
    }

    /** DonutSMP plus the first saved servers of the multiplayer list (re-read every 10 seconds). */
    private static List<String[]> serverList() {
        long now = System.currentTimeMillis();
        if (now - serversAt > 10_000) {
            serversAt = now;
            List<String[]> l = new ArrayList<>();
            l.add(new String[]{"DonutSMP", "donutsmp.net"});
            try {
                class_641 list = new class_641(class_310.method_1551());
                list.method_2981();
                for (int i = 0; i < list.method_2984() && l.size() < 4; i++) {
                    class_642 s = list.method_2982(i);
                    if (s != null && s.field_3761 != null && !s.field_3761.toLowerCase(Locale.ROOT).contains("donutsmp")) {
                        l.add(new String[]{s.field_3752, s.field_3761});
                    }
                }
            } catch (Throwable ignored) {
            }
            servers = l;
        }
        return servers;
    }

    // ------------------------------------------------------------------ effects

    /** A shooting star every few seconds across the upper sky. */
    static void shootingStars(ImDrawList dl, float w, float h, float t, float u) {
        for (int i = 0; i < 2; i++) {
            float period = 7.0f + i * 4.3f, local = (t + i * 3.1f) % period;
            if (local > 1.1f) {
                continue;
            }
            float p = local / 1.1f;
            float seed = (float) Math.floor((t + i * 3.1f) / period) * 0.37f + i;
            float sx = w * (0.15f + (float) frac(Math.sin(seed * 12.9898) * 43758.5)) * 0.8f, sy = h * (0.05f + 0.2f * (float) frac(Math.sin(seed * 78.233) * 12345.6));
            float len = 160 * u, dx = 0.86f, dy = 0.5f;
            float hx = sx + p * 420 * u * dx, hy = sy + p * 420 * u * dy;
            float fade = (float) Math.sin(p * Math.PI);
            for (int k = 0; k < 10; k++) {
                float a0 = k / 10f, a1 = (k + 1) / 10f;
                dl.addLine(hx - dx * len * a0, hy - dy * len * a0, hx - dx * len * a1, hy - dy * len * a1, c(0xFFFFFFFF, fade * (1 - a0) * 0.9f), Math.max(1, 2.2f * u * (1 - a0)));
            }
            dl.addCircleFilled(hx, hy, 2.4f * u, c(0xFFFFFFFF, fade), 10);
        }
    }

    /** Slowly waving aurora ribbons. */
    static void aurora(ImDrawList dl, float w, float h, float t, float u, int col1, int col2) {
        int n = 90;
        for (int band = 0; band < 2; band++) {
            int col = band == 0 ? col1 : col2;
            float base = h * (0.16f + band * 0.07f);
            for (int i = 0; i < n; i++) {
                float x0 = w * i / n, x1 = w * (i + 1) / n;
                float y0 = base + (float) Math.sin(x0 / w * 6.0 + t * 0.25 + band) * 34 * u;
                float y1 = base + (float) Math.sin(x1 / w * 6.0 + t * 0.25 + band) * 34 * u;
                float k = 0.5f + 0.5f * (float) Math.sin(x0 / w * 11 + t * 0.6 + band * 2);
                float hgt = (60 + 50 * k) * u;
                int top = c(col, 0.0f), bot = c(col, 0.20f * k);
                dl.addRectFilledMultiColor(x0, Math.min(y0, y1) - hgt, x1 + 1, Math.max(y0, y1), top, top, bot, bot);
            }
        }
    }

    /** Sparks rising from a flame at (x, y). */
    static void sparks(ImDrawList dl, float x, float y, float t, float u, int count) {
        for (int i = 0; i < count; i++) {
            float life = 1.6f + (i % 3) * 0.4f;
            float p = (float) ((t * 0.9f + i * 0.37f) % life) / life;
            float px = x + (float) Math.sin(i * 2.1f + t * 1.7f) * 14 * u * p;
            float py = y - p * 90 * u;
            dl.addCircleFilled(px, py, (1.8f - p) * u, c(0xFFFFB347, (1 - p) * 0.9f), 6);
        }
    }

    /** Soft god rays fanning down from (cx, cy). */
    static void rays(ImDrawList dl, float cx, float cy, float len, float t, int col, float alpha) {
        int n = 9;
        for (int i = 0; i < n; i++) {
            float a = (float) (Math.PI * (0.2 + 0.6 * i / (n - 1)) + Math.sin(t * 0.2 + i) * 0.05);
            float spread = 0.05f + 0.03f * (float) Math.sin(t * 0.5 + i * 1.7);
            float k = 0.5f + 0.5f * (float) Math.sin(t * 0.7 + i * 2.3);
            float x1 = cx + (float) Math.cos(a - spread) * len, y1 = cy + (float) Math.sin(a - spread) * len;
            float x2 = cx + (float) Math.cos(a + spread) * len, y2 = cy + (float) Math.sin(a + spread) * len;
            dl.addTriangleFilled(cx, cy, x1, y1, x2, y2, c(col, alpha * (0.4f + 0.6f * k)));
        }
    }

    /** Fireflies drifting between y0 and y1. */
    static void fireflies(ImDrawList dl, float w, float y0, float y1, float t, float u, int count) {
        for (int i = 0; i < count; i++) {
            float bx = (float) frac(Math.sin(i * 12.9898) * 43758.5453), by = (float) frac(Math.sin(i * 78.233) * 12345.678);
            float x = (float) (bx * w + Math.sin(t * 0.4 + i) * 40 * u);
            float y = y0 + by * (y1 - y0) + (float) Math.cos(t * 0.6 + i * 1.3) * 18 * u;
            float glow = (float) Math.pow(Math.max(0, Math.sin(t * (0.8 + bx) + i)), 3);
            dl.addCircleFilled(x, y, 7 * u, c(0xFFFFE27A, 0.15f * glow), 12);
            dl.addCircleFilled(x, y, 2 * u, c(0xFFFFF4B0, 0.9f * glow), 8);
        }
    }

    /** Sun glints twinkling on water between top and bottom. */
    static void glints(ImDrawList dl, float w, float top, float bottom, float t, float u, int count) {
        for (int i = 0; i < count; i++) {
            float bx = (float) frac(Math.sin(i * 91.7) * 4375.85), by = (float) frac(Math.sin(i * 33.1) * 9187.3);
            float depth = (float) Math.pow(by, 1.4);
            float tw = (float) Math.pow(Math.max(0, Math.sin(t * (0.6 + bx * 1.4) + i)), 14);
            if (tw < 0.02f) {
                continue;
            }
            float x = bx * w, y = top + 3 + depth * (bottom - top - 6), r = (0.8f + 2.6f * depth) * u;
            dl.addCircleFilled(x, y, r * 2.2f, c(0xFFFFFFFF, tw * 0.45f), 10);
            dl.addCircleFilled(x, y, r, c(0xFFFFFFFF, tw), 8);
        }
    }

    static double frac(double v) {
        return v - Math.floor(v);
    }
}
