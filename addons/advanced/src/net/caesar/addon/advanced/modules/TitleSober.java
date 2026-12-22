package net.caesar.addon.advanced.modules;

import static net.caesar.addon.advanced.modules.TitleScreens.c;
import static net.caesar.addon.advanced.modules.TitleScreens.mix;
import static net.caesar.addon.advanced.modules.TitleScreens.tex;

import imgui.ImDrawList;
import imgui.ImFont;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.gui.mainmenu.MenuAction;
import net.anubis.client.gui.mainmenu.MenuContext;

/**
 * Title screens ported from SoberClient Free 1.0.0 by Violet (GPL-3.0): Snowy Forest (SoberScreen + MenuScene),
 * Vanilla Plus (VanillaPlusScreen), Sakura Home (HomeScreen) and Island (MenuScreen + IslandScene). The scene logic,
 * timings and colours follow the originals; they are drawn with ImGui here and show the Caesar logo instead of the
 * SoberClient one. The pictures are SoberClient's (assets/caesar/textures/gui/title, see NOTICE-TitleScreens.md); the
 * Christmas house in the Snowy Forest picture is "Building in Christmas" by Kayozz (CC-BY-4.0).
 */
final class TitleSober {
    private static final String DIR = "title/";
    private static final float[][] CLOUDS = {{0.08f, 0.4f, 0.17f, 0, 0.0075f, 1.0f}, {0.62f, 0.33f, 0.15f, 1, 0.0095f, 1.0f}, {0.3f, 0.52f, 0.075f, 3, 0.0042f, 0.92f},
        {0.86f, 0.55f, 0.09f, 2, 0.005f, 0.92f}, {0.47f, 0.47f, 0.06f, 0, 0.0035f, 0.85f}, {0.18f, 0.08f, 0.11f, 2, 0.006f, 0.9f}, {0.74f, 0.05f, 0.12f, 3, 0.0068f, 0.9f}};
    private static final float[] ISLAND_BOX = {137.0f, 1142.0f, 1331.0f, 331.0f};
    private static final float[] TRUNK_BOX = {619.0f, 290.0f, 288.0f, 973.0f};
    private static final float[] BACK_BOX = {140.0f, 26.0f, 1070.0f, 472.0f};
    private static final float[] FRONT_BOX = {26.0f, 64.0f, 1313.0f, 708.0f};
    private static final List<float[]> PROPS = new ArrayList<>();
    private static float parallaxX, parallaxY;

    static {
        Random r = new Random(21L);
        int tries = 0;
        while (PROPS.size() < 32 && tries++ < 4000) {
            int depth = PROPS.size() < 13 ? 0 : PROPS.size() < 24 ? 1 : 2;
            float x = r.nextFloat(), y = r.nextFloat();
            if (depth > 0 && Math.abs(x - 0.5f) < (depth == 2 ? 0.25f : 0.19f) && y > 0.04f && y < 0.93f || depth > 0 && x < 0.3f && y > 0.44f) {
                continue;
            }
            float size = (depth == 0 ? 0.045f : depth == 1 ? 0.07f : 0.1f) * (0.8f + r.nextFloat() * 0.5f);
            PROPS.add(new float[]{x, y, size, r.nextFloat() * 360 - 180, (r.nextFloat() - 0.5f) * 14, r.nextFloat() * 6.283f, depth});
        }
    }

    private TitleSober() {
    }

    // ------------------------------------------------------------------ Snowy Forest

    static void snowy(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), t = ctx.time(), g = h / 360f;
        float mx = mouseX(ctx) / Math.max(1, w) - 0.5f, my = mouseY(ctx) / Math.max(1, h) - 0.5f;
        dl.addRectFilled(0, 0, w, h, c(0xFF0A1020));
        float zoom = 1.08f + 0.025f * (float) Math.sin(t * 0.05f);
        float dx = (-mx * 18 + 10 * (float) Math.sin(t * 0.031f)) * g, dy = -my * 10 * g;
        TitleScreens.cover(dl, tex(DIR + "forest_dim.jpg"), w, h, zoom, dx, dy, c(0xFFFFFFFF));
        float lit = 0.62f + 0.18f * (float) Math.sin(t * 1.3f) + 0.12f * (float) Math.sin(t * 3.7f + 1) + 0.08f * (float) Math.sin(t * 9.1f);
        TitleScreens.cover(dl, tex(DIR + "forest_lit.jpg"), w, h, zoom, dx, dy, c(0xFFFFFFFF, Math.max(0, Math.min(1, lit))));
        float gust = 0.5f + 0.5f * (float) Math.sin(t * 0.37f) * (float) Math.sin(t * 0.11f + 1.3f);
        if (TitleScreenModule.weather()) {
            for (int i = 0; i < 2400; i++) {
                float d = frac(Math.sin(i * 91.7) * 4375.85);
                d *= d;
                float speed = 0.09f + 0.26f * d;
                float bx = frac(Math.sin(i * 12.9898) * 43758.5453);
                float fy = frac(frac(Math.sin(i * 78.233) * 12345.678) + t * speed);
                float sway = 0.015f * (float) Math.sin(t * (0.7f + d * 1.5f) + i);
                float drift = t * (0.012f + 0.03f * d) + gust * 0.04f * d * (float) Math.sin(i);
                float x = frac(bx + sway + drift) * w - mx * 50 * d * g;
                float y = fy * (h + 30 * g) - 15 * g - my * 24 * d * g;
                float r = (0.55f + 1.9f * d + (d > 0.85f ? 5.0f * (d - 0.85f) / 0.15f : 0)) * g * 0.5f;
                int alpha = d > 0.85f ? Math.round(170 - 80 * (d - 0.85f) / 0.15f) : Math.round(80 + 160 * d);
                dl.addCircleFilled(x, y, Math.max(0.6f, r), c(alpha << 24 | 0xF2F6FF), r > 2.5f ? 14 : 6);
            }
        }
        int mist = c(Math.round(40 + 22 * gust) << 24 | 0xC8D4E8), clear = c(0x00C8D4E8);
        dl.addRectFilledMultiColor(0, h / 2, w, h, clear, clear, mist, mist);
        dl.addRectFilledMultiColor(0, 0, w, h / 3, c(0x88000000), c(0x88000000), c(0), c(0));
        dl.addRectFilledMultiColor(0, h * 2 / 3, w, h, c(0), c(0), c(0x80000000), c(0x80000000));
        if (TitleScreens.sceneDone()) {
            return;
        }
        soberMenu(ctx);
    }

    /** SoberScreen's centred menu, sizes in its 323-pixel reference height. */
    private static void soberMenu(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), t = ctx.time();
        float s = h / 323f;
        float top = h / 2 - 92 * s, logoY = top + 22 * s;
        float a0 = appear(ctx, 0.0f);
        float lw = 128 * s * 1.15f, lh = lw * 160f / 441f, bob = (float) Math.sin(t * 0.9) * 1.6f * s;
        TitleScreens.glow(dl, w / 2, logoY + bob, lw * 0.85f, 0xFFFFFFFF, 0.12f * a0);
        TitleScreens.logo(dl, "caesar_wordmark", (w - lw) / 2, logoY - lh / 2 + bob + (1 - ease(a0)) * 16 * s, lw, lh, a0);
        String hello = "Welcome back, " + ctx.displayName();
        ImFont f = ctx.bodyFont();
        ctx.text(dl, f, (w - ctx.textWidth(f, hello)) / 2, logoY + lh / 2 + 10 * s, 0xFFA1A1AA, appear(ctx, 0.1f), hello);
        float bw = 132 * s, bh = 19 * s, step = 23 * s, bx = (w - bw) / 2, by = top + 84 * s;
        MenuAction[] items = {MenuAction.SINGLEPLAYER, MenuAction.MULTIPLAYER, MenuAction.OPTIONS, MenuAction.QUIT};
        for (int i = 0; i < items.length; i++) {
            soberPill(ctx, items[i], bx, by + i * step, bw, bh, s, appear(ctx, 0.18f + i * 0.09f));
        }
        float fa = appear(ctx, 0.7f);
        float fy = h - 8 * s - ctx.textHeight(ctx.tagFont());
        ctx.text(dl, ctx.tagFont(), 10 * s, fy, 0xFF71717A, fa, "Caesar Client  ·  Minecraft 1.21.11");
        String clock = String.format("%02d:%02d", LocalTime.now().getHour(), LocalTime.now().getMinute());
        ctx.text(dl, ctx.tagFont(), w - 10 * s - ctx.textWidth(ctx.tagFont(), clock), fy, 0xFF71717A, fa, clock);
        float u = ctx.scale();
        TitleKit.column(ctx, 36 * u, h * 0.5f - 160 * u, 300 * u, 1.0f, "clock", "servers");
        TitleKit.column(ctx, w - 336 * u, h * 0.5f - 120 * u, 300 * u, 1.0f, "news", "discord");
    }

    // ------------------------------------------------------------------ Eclipse, Silver Valley (SoberClient's Silver)

    private static double cycle(double v) {
        return v - Math.floor(v);
    }

    private static void light(ImDrawList dl, float x, float y, float r, double alpha255) {
        SoftUi.dot(dl, x, y, r, (int) Math.max(0, Math.min(255, alpha255)) << 24 | c(0xFFFFFFFF) & 0xFFFFFF);
    }

    private static void picture(ImDrawList dl, String name, float x, float y, float w, float h, double alpha255) {
        ThemeImages.Texture t = tex("sober/" + name);
        if (t != null) {
            dl.addImage(t.id(), x, y, x + w, y + h, 0, 0, 1, 1, c(0xFFFFFFFF, (float) Math.max(0, Math.min(1, alpha255 / 255))));
        }
    }

    /** Eclipse over a waterfall: mist, comets on the ring, falling water, spray and rising dust. */
    static void eclipse(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), ratio = 1672.0f / 941.0f;
        float iw = Math.max(w, h * ratio), ih = iw / ratio, x = (w - iw) * 0.55f, y = (h - ih) * 0.25f, s = iw / 1672;
        double t = ctx.time();
        dl.addRectFilled(0, 0, w, h, c(0xFF08080A));
        picture(dl, "eclipse.png", x, y, iw, ih, 255);
        for (int i = 0; i < 5; i++) {
            double v = cycle(t * (0.009 + i * 0.0017) + i * 0.217);
            float px = 360 + (float) v * 1460, py = 735 + 73 * (i % 3) + 18 * (float) Math.sin(t * 0.25 + i);
            picture(dl, i % 2 == 0 ? "veil0.png" : "veil1.png", x + (px - 310) * s, y + (py - 85) * s, 620 * s, 182 * s, 118 * Math.sin(Math.PI * v));
        }
        picture(dl, "veil1.png", x + (609 + 55 * (float) Math.sin(t * 0.13)) * s, y + 522 * s, 356 * s, 121 * s, 99);
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 12; k++) {
                double a = t * 0.235 + i * Math.PI / 2 - k * 0.009, ca = Math.cos(a), sa = Math.sin(a);
                float px = (float) (1196 + 429 * ca + 19 * sa), py = (float) (210 - 163 * ca + 50 * sa);
                if (sa < 0 && px > 951 && px < 1407 || px > 1200 && px < 1510 && py > 135) {
                    continue; // behind the planet
                }
                light(dl, x + px * s, y + py * s, s * (k == 0 ? 6 : 2), 220 - k * 17);
                if (k == 0) {
                    light(dl, x + px * s, y + py * s, 16 * s, 106);
                }
            }
        }
        for (int i = 0; i < 48; i++) {
            double v = cycle(i * 0.61803399 + t * (0.59 + 0.039 * (i % 7)));
            float f = (float) (0.32 * v + 0.68 * v * v), py = 565 + 313 * f;
            float px = 1252 + i * 23 % 57 - 12 * (float) (1 - Math.exp(-f * 15)) + 2 * (float) Math.sin(t * 3 + i), len = (15 + 54 * f) * (1 + i % 4 * 0.16f);
            picture(dl, "veil2.png", x + (px - 3) * s, y + (py - len / 2) * s, (5 + i % 5) * s, len * s, 166 * Math.sin(Math.PI * v));
        }
        for (int i = 0; i < 17; i++) {
            float v = (float) cycle(t * 0.54 + i * 0.371);
            light(dl, x + (1267 + (i % 2 == 0 ? 1 : -1) * (15 + i * 3) * v) * s, y + (865 - 49 * v + 19 * v * v) * s, (6 + 20 * v) * s, 97 * (1 - v));
        }
        if (TitleScreenModule.weather()) {
            for (int i = 0; i < 64; i++) {
                float v = (float) cycle(t * (0.012 + 0.002 * (i % 6)) + i * 0.75487766);
                light(dl, x + s * (float) (1672 * cycle(i * 0.618034) + 19 * Math.sin(t * 0.29 + i) + v * 23), y + 941 * s * (1 - v), s * (2 + i % 4),
                    (85 + 56 * Math.sin(t * 0.71 + i)) * Math.sin(v * Math.PI));
            }
        }
        dl.addRectFilledMultiColor(0, 0, w * 0.75f, h, c(0x90000000), c(0), c(0), c(0x90000000));
        if (!TitleScreens.sceneDone()) {
            soberMenu(ctx);
        }
    }

    /** Quiet valley with rising lights on both sides. */
    static void valley(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height();
        double t = ctx.time();
        float k = Math.max(w / 1672, h / 941) * (1.04f + 0.015f * (float) Math.sin(t * 0.06)), lx = ctx.lookX() * 10 * k, ly = ctx.lookY() * 6 * k;
        dl.addRectFilled(0, 0, w, h, c(0xFF08080A));
        picture(dl, "valley.png", (w - 1672 * k) / 2 - lx, (h - 941 * k) * 0.28f - ly, 1672 * k, 941 * k, 255);
        dl.addRectFilled(0, 0, w, h, c(0x5B040810));
        if (TitleScreenModule.weather()) {
            for (int i = 0; i < 36; i++) {
                float v = (float) cycle(i * 0.618 + t * (0.016 + i % 4 * 0.004)), p = (float) (0.025 + 0.16 * cycle(i * 0.4142) + 0.012 * Math.sin(t * 0.3 + i));
                light(dl, w * (i % 2 == 0 ? p : 1 - p), h * (1 - v), Math.max(1, k * (3 + i % 4)), 159 * Math.sin(Math.PI * v));
            }
        }
        if (!TitleScreens.sceneDone()) {
            soberMenu(ctx);
        }
    }

    /** SoberScreen's glass pill: grows a little and turns white on hover, with an icon before the label. */
    private static void soberPill(MenuContext ctx, MenuAction a, float x, float y, float w, float h, float s, float appear) {
        if (appear <= 0.002f) {
            return;
        }
        ImDrawList dl = ctx.bg();
        float k = appear > 0.5f ? ctx.control(a, x, y, w, h) : ctx.hover(a, false);
        float grow = k * 4 * s, e = ease(appear);
        float x0 = x - grow, y0 = y + (1 - e) * 18 * s, w0 = w + grow * 2, r = h / 2;
        dl.addRectFilled(x0, y0 + 2, x0 + w0, y0 + h + 2, c(0x40000000, appear), r);
        dl.addRectFilled(x0, y0, x0 + w0, y0 + h, c(mix(0x12FFFFFF, 0xF0FFFFFF, k), appear), r);
        dl.addRect(x0, y0, x0 + w0, y0 + h, c(mix(0x30FFFFFF, 0xFFFFFFFF, k), appear), r, 0, 1.0f);
        int col = mix(0xFFE4E4E7, 0xFF0A0A0C, k);
        ImFont f = ctx.bodyFont();
        String l = a.label();
        float is = 5.4f * s, gap = 3.2f * s, tw = ctx.textWidth(f, l);
        float lx = x0 + (w0 - is - gap - tw) / 2, cy = y0 + h / 2;
        icon(dl, a, lx + is / 2, cy, is, c(col, appear));
        ctx.text(dl, f, lx + is + gap, cy - ctx.textHeight(f) / 2, col, appear, l);
    }

    /** Small line icons: person, globe, gear, close. */
    static void icon(ImDrawList dl, MenuAction a, float cx, float cy, float size, int abgr) {
        float r = size / 2, th = Math.max(1.0f, size * 0.14f);
        switch (a) {
            case SINGLEPLAYER, ACCOUNTS, ACCESSIBILITY -> {
                dl.addCircle(cx, cy - r * 0.35f, r * 0.38f, abgr, 12, th);
                dl.pathClear();
                for (int i = 0; i <= 10; i++) {
                    double ang = Math.PI + Math.PI * i / 10.0;
                    dl.pathLineTo(cx + (float) Math.cos(ang) * r * 0.75f, cy + r * 0.95f + (float) Math.sin(ang) * r * 0.75f);
                }
                dl.pathStroke(abgr, 0, th);
            }
            case MULTIPLAYER, REALMS, LANGUAGE -> {
                dl.addCircle(cx, cy, r, abgr, 16, th);
                dl.addLine(cx - r, cy, cx + r, cy, abgr, th);
                dl.pathClear();
                for (int i = 0; i <= 12; i++) {
                    double ang = Math.PI * 2 * i / 12.0;
                    dl.pathLineTo(cx + (float) Math.cos(ang) * r * 0.44f, cy + (float) Math.sin(ang) * r);
                }
                dl.pathStroke(abgr, 0, th);
            }
            case OPTIONS -> {
                dl.addCircle(cx, cy, r * 0.42f, abgr, 12, th);
                for (int i = 0; i < 8; i++) {
                    double ang = Math.PI * 2 * i / 8.0;
                    dl.addLine(cx + (float) Math.cos(ang) * r * 0.62f, cy + (float) Math.sin(ang) * r * 0.62f, cx + (float) Math.cos(ang) * r, cy + (float) Math.sin(ang) * r, abgr, th * 1.3f);
                }
            }
            default -> {
                dl.addLine(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy + r * 0.7f, abgr, th);
                dl.addLine(cx + r * 0.7f, cy - r * 0.7f, cx - r * 0.7f, cy + r * 0.7f, abgr, th);
            }
        }
    }

    // ------------------------------------------------------------------ Vanilla Plus

    static void vanillaPlus(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), t = ctx.time() + 40, g = h / 360f;
        float fade = appear(ctx, 0.0f);
        dl.addRectFilled(0, 0, w, h, c(0xFF0E0E10));
        float scale = Math.min(w, h * 1.78f);
        float mx = (mouseX(ctx) - w / 2) / Math.max(1, w), my = (mouseY(ctx) - h / 2) / Math.max(1, h);
        float[] alpha = {0.55f, 0.75f, 1.0f};
        float[] par = {4, 9, 16};
        ThemeImages.Texture coin = tex("caesar_mark");
        if (TitleScreenModule.weather()) {
            for (float[] p : PROPS) {
                int depth = (int) p[6];
                float size = p[2] * scale;
                float x = p[0] * w + (float) Math.cos(t * 0.21f + p[5]) * size * 0.18f - mx * par[depth] * g;
                float y = p[1] * h + (float) Math.sin(t * 0.33f + p[5]) * size * 0.22f - my * par[depth] * g;
                float ang = (float) Math.toRadians(p[3] + p[4] * t * 0.6f + Math.sin(t * 0.4f + p[5]) * 9);
                if (depth == 2) {
                    TitleScreens.rotated(dl, coin, x + size * 0.04f, y + size * 0.07f, size, size, ang, c(0x38000000, fade));
                }
                TitleScreens.rotated(dl, coin, x, y, size, size, ang, c(0xFFC4B0FF, alpha[depth] * fade));
            }
        }
        // the coins sit behind a dark veil so they stay a quiet backdrop
        dl.addRectFilled(0, 0, w, h, c(0xC80E0E10));
        TitleScreens.glow(dl, w * 0.3f, h * 0.3f, h * 0.7f, 0xFF4C2A8A, 0.35f);
        TitleScreens.glow(dl, w * 0.75f, h * 0.75f, h * 0.7f, 0xFF2A1C52, 0.35f);
        TitleScreens.stars(dl, w, h, t, ctx.scale(), 0.35f);
        dl.addRectFilledMultiColor(0, h * 0.62f, w, h, c(0x000B0716), c(0x000B0716), c(0x780B0716), c(0x780B0716));
        if (TitleScreens.sceneDone()) {
            return;
        }
        // vanilla layout in GUI units (g pixels each)
        float bw = 200 * g, bh = 20 * g, step = 24 * g;
        float top = Math.max(h / 4 + 48 * g, Math.min(h / 2 - 8 * g, h - (3 * step + 12 * g + bh) - 18 * g));
        float x = w / 2 - bw / 2;
        // one logo only (the wordmark already carries the eagle; the coin above it was a second logo)
        float space = top - 10 * g, wordH = space * 0.62f;
        float wordW = Math.min(wordH * 441f / 160f, w - 20 * g);
        wordH = wordW * 160f / 441f;
        float wordTop = 8 * g + Math.max(0, space - 14 * g - wordH) / 2;
        TitleScreens.glow(dl, w / 2, wordTop + wordH / 2, wordH * 1.4f, 0xFF8B5CF6, 0.3f * fade);
        TitleScreens.logo(dl, "caesar_wordmark", w / 2 - wordW / 2, wordTop, wordW, wordH, fade);
        String tag = "DISCORD.GG/YN2JKVVUC8  ·  1.21.11";
        float sp = 1.4f * g;
        ctx.spacedText(dl, ctx.tagFont(), w / 2 - ctx.spacedWidth(ctx.tagFont(), tag, sp) / 2, Math.min(wordTop + wordH + 6 * g, top - 4 * g - ctx.textHeight(ctx.tagFont())), sp, 0xFFC8B4FF, 0.8f * fade, tag);
        MenuAction[] main = {MenuAction.SINGLEPLAYER, MenuAction.MULTIPLAYER, MenuAction.REALMS};
        String[] labels = {"Singleplayer", "Multiplayer", "Minecraft Realms"};
        float y = top;
        for (int i = 0; i < 3; i++) {
            violet(ctx, main[i], labels[i], x, y, bw, bh, g, fade);
            y += step;
        }
        y += 12 * g;
        violet(ctx, MenuAction.OPTIONS, "Options...", x, y, 98 * g, bh, g, fade);
        violet(ctx, MenuAction.QUIT, "Quit Game", x + 102 * g, y, 98 * g, bh, g, fade);
        violet(ctx, MenuAction.LANGUAGE, null, x - 24 * g, y, 20 * g, bh, g, fade);
        violet(ctx, MenuAction.ACCESSIBILITY, null, x + bw + 4 * g, y, 20 * g, bh, g, fade);
        TitleScreens.account(ctx, w - 6 * g, 6 * g, 0xB4180F30, 0x3CFFFFFF);
        float u = ctx.scale();
        TitleKit.column(ctx, 36 * u, h * 0.5f - 150 * u, 300 * u, 1.0f, "clock", "servers");
        TitleKit.column(ctx, w - 336 * u, h * 0.5f - 110 * u, 300 * u, 1.0f, "news", "discord");
        ctx.text(dl, ctx.tagFont(), 6 * g, h - 6 * g - ctx.textHeight(ctx.tagFont()), 0xFFC4B5FD, 0.7f * fade, "Minecraft 1.21.11  ·  Fabric  ·  Caesar Client");
        String cr = "Copyright Mojang AB. Do not distribute!";
        ctx.text(dl, ctx.tagFont(), w - 6 * g - ctx.textWidth(ctx.tagFont(), cr), h - 6 * g - ctx.textHeight(ctx.tagFont()), 0xFFC4B5FD, 0.7f * fade, cr);
    }

    private static void violet(MenuContext ctx, MenuAction a, String label, float x, float y, float w, float h, float g, float fade) {
        ImDrawList dl = ctx.bg();
        float k = fade > 0.5f ? ctx.control(a, x, y, w, h) : ctx.hover(a, false);
        float r = 5 * g;
        dl.addRectFilled(x, y, x + w, y + h, c(mix(0xE62A1A52, 0xFF8B5CF6, k), fade), r);
        dl.addRectFilled(x, y + h / 2, x + w, y + h, c(mix(0x3C0B0716, 0x405B21B6, k), fade), r, imgui.flag.ImDrawFlags.RoundCornersBottom);
        dl.addRectFilled(x + 2 * g, y + 1 * g, x + w - 2 * g, y + 3 * g, c(mix(0x30FFFFFF, 0x70FFFFFF, k), fade), g);
        dl.addRect(x, y, x + w, y + h, c(mix(0x80A78BFA, 0xFFC4B5FD, k), fade), r, 0, Math.max(1, 0.6f * g));
        int col = c(0xFFFFFFFF, fade * (ctx.enabled(a) ? 1 : 0.45f));
        if (label != null) {
            ImFont f = ctx.bodyFont();
            ctx.text(dl, f, x + (w - ctx.textWidth(f, label)) / 2, y + (h - ctx.textHeight(f)) / 2, 0xFFFFFFFF, fade * (ctx.enabled(a) ? 1 : 0.45f), label);
        } else {
            icon(dl, a, x + w / 2, y + h / 2, 10 * g, col);
            if (k > 0.5f) {
                ctx.tooltip(a.label(), x + w / 2, y + h + 6 * g);
            }
        }
    }

    // ------------------------------------------------------------------ Sakura Home

    static void sakura(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), t = ctx.time(), u = ctx.scale();
        float lx = ctx.lookX() * 14 * u, ly = ctx.lookY() * 8 * u;
        dl.addRectFilled(0, 0, w, h, c(0xFF2A1636));
        TitleScreens.cover(dl, tex(DIR + "sakura.jpg"), w, h, 1.06f + 0.02f * (float) Math.sin(t * 0.05f), -lx, -ly, c(0xFFFFFFFF));
        if (TitleScreenModule.weather()) {
            for (int i = 0; i < 140; i++) {
                float d = frac(Math.sin(i * 91.7) * 4375.85);
                float px = frac(frac(Math.sin(i * 12.9898) * 43758.5) + t * (0.01f + 0.02f * d)) * w + (float) Math.sin(t * 1.3f + i) * 20 * u;
                float py = frac(frac(Math.sin(i * 78.233) * 12345.6) + t * (0.03f + 0.04f * d)) * (h + 20 * u) - 10 * u;
                float r = (1.5f + 2.5f * d) * u;
                float ang = t * (1 + d) + i;
                dl.addTriangleFilled(px + (float) Math.cos(ang) * r, py + (float) Math.sin(ang) * r, px + (float) Math.cos(ang + 2.3) * r * 0.6f, py + (float) Math.sin(ang + 2.3) * r * 0.6f,
                    px + (float) Math.cos(ang + 4.0) * r * 0.6f, py + (float) Math.sin(ang + 4.0) * r * 0.6f, c(0xFFFFC2DA, 0.5f + 0.4f * d));
            }
        }
        dl.addRectFilledMultiColor(0, h * 0.55f, w, h, c(0x002A1636), c(0x002A1636), c(0xA02A1636), c(0xA02A1636));
        // darker sides so the white glass cards stay readable on the bright blossoms
        int side = c(0x9A1E0E28), none = c(0x001E0E28);
        dl.addRectFilledMultiColor(0, 0, w * 0.42f, h, side, none, none, side);
        dl.addRectFilledMultiColor(w * 0.6f, 0, w, h, none, side, side, none);
        if (TitleScreens.sceneDone()) {
            return;
        }
        TitleScreens.homeUi(ctx);
    }

    // ------------------------------------------------------------------ Island

    static void island(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), t = ctx.time();
        float follow = 1.0f - (float) Math.exp(-3.5f * ctx.dt());
        parallaxX += (mouseX(ctx) / Math.max(1, w) - 0.5f - parallaxX) * follow;
        parallaxY += (mouseY(ctx) / Math.max(1, h) - 0.5f - parallaxY) * follow;
        float horizon = h * 0.635f;
        sky(dl, w, h, horizon);
        TitleScreens.glow(dl, w / 2, h * 0.16f, Math.min(w, h * 1.6f) * 0.42f, 0xFFFFFFFF, 0.16f);
        for (float[] cl : CLOUDS) {
            ThemeImages.Texture ct = tex(DIR + "cloud_" + (int) cl[3]);
            if (ct == null) {
                continue;
            }
            float cw = w * cl[2], ch = cw * ct.height() / (float) ct.width(), span = w + cw * 2, near = cl[2] / 0.17f;
            float x = (float) ((cl[0] * span + t * cl[4] * w) % span) - cw - parallaxX * w * 0.012f * near;
            float y = h * cl[1] - ch / 2 + (float) Math.sin(t * 0.35 + cl[0] * 9) * h * 0.004f - parallaxY * h * 0.006f * near;
            dl.addImage(ct.id(), x, y, x + cw, y + ch, 0, 0, 1, 1, c(0xFFFFFFFF, cl[5]));
        }
        birds(dl, w, h, t);
        sea(dl, w, h, horizon, t);
        isle(dl, w, h, t);
        if (TitleScreens.sceneDone()) {
            return;
        }
        // title
        float p = clamp((t - 0.75f) / 0.85f);
        if (p > 0) {
            float titleW = Math.min(w * 0.54f, h);
            float tw = titleW * 0.62f, th = tw * 160f / 441f, e = easeOut4(p), sz = 0.9f + 0.1f * e;
            float cx = w / 2 - parallaxX * w * 0.008f;
            float cy = h * 0.13f - parallaxY * h * 0.008f + (float) Math.sin(t * 1.15) * h * 0.0035f + (1 - e) * h * 0.025f;
            TitleScreens.logo(dl, "caesar_wordmark", cx - tw * sz / 2 + 3, cy - th * sz / 2 + 4, tw * sz, th * sz, 0.3f * clamp(p * 2.2f), 0xFF000000);
            TitleScreens.logo(dl, "caesar_wordmark", cx - tw * sz / 2, cy - th * sz / 2, tw * sz, th * sz, clamp(p * 2.2f));
        }
        // bottom shade and the button row
        float shade = easeOut4(clamp((t - 0.4f) / 1.2f));
        float sh = Math.max(40, h / 6);
        dl.addRectFilledMultiColor(0, h - sh, w, h, c(0x00061226), c(0x00061226), c(0xFF061226, 0.42f * shade), c(0xFF061226, 0.42f * shade));
        float g = h / 360f;
        MenuAction[] items = {MenuAction.SINGLEPLAYER, MenuAction.MULTIPLAYER, MenuAction.OPTIONS, MenuAction.QUIT};
        String[] labels = {"Singleplayer", "Multiplayer", "Options", "Quit Game"};
        float gap = 6 * g, bh = 24 * g, bw = Math.min(104 * g, (w - 40 * g - gap * 3) / 4);
        float rowW = 4 * bw + 3 * gap, top = Math.min(h * 0.835f, h - 36 * g - bh);
        for (int i = 0; i < 4; i++) {
            float pa = easeOut4(clamp((t - (2.05f + i * 0.08f)) / 0.45f));
            if (pa <= 0.01f) {
                continue;
            }
            float bx = w / 2 - rowW / 2 + i * (bw + gap), by = top + (1 - pa) * 14 * g;
            float k = pa >= 1 ? ctx.control(items[i], bx, top, bw, bh) : ctx.hover(items[i], false);
            boolean danger = items[i] == MenuAction.QUIT;
            dl.addRectFilled(bx - 1, by + 2, bx + bw + 1, by + bh + 3, c(0xFF000000, 0.2f * pa), 9 * g);
            dl.addRectFilled(bx, by, bx + bw, by + bh, c(mix(0xBF2C3036, danger ? 0xD64A2F33 : 0xD63A3F47, k), pa), 8 * g);
            dl.addRectFilledMultiColor(bx + 2, by + 1, bx + bw - 2, by + bh * 0.5f, c(0xFFFFFFFF, 0.07f * pa), c(0xFFFFFFFF, 0.07f * pa), c(0), c(0));
            if (k > 0.01f) {
                dl.addRect(bx, by, bx + bw, by + bh, c(danger ? 0xFFE8838A : 0xFFFFFFFF, 0.18f * k * pa), 8 * g, 0, 1.0f);
            }
            int col = danger ? mix(0xFFC4C8D0, 0xFFF0A8AE, k) : mix(0xFFD0D3D8, 0xFFF0F2F4, k);
            ImFont f = ctx.bodyFont();
            ctx.text(dl, f, bx + (bw - ctx.textWidth(f, labels[i])) / 2, by + (bh - ctx.textHeight(f)) / 2, col, pa, labels[i]);
        }
        float fa = easeOut4(clamp((t - 2.5f) / 0.5f));
        ctx.text(dl, ctx.bodyFont(), 8 * g, h - 31 * g, 0xFFF0F2F4, fa, "Caesar Client");
        ctx.text(dl, ctx.tagFont(), 8 * g, h - 18 * g, 0xFFC4C8D0, fa, "Minecraft 1.21.11");
        float u = ctx.scale();
        TitleKit.column(ctx, 30 * u, 30 * u, 260 * u, fa, "clock", "discord");
    }

    private static void sky(ImDrawList dl, float w, float h, float horizon) {
        float a = horizon * 0.45f, b = horizon * 0.8f;
        grad(dl, 0, 0, w, a, 0xFF2F6FD0, 0xFF4693E8);
        grad(dl, 0, a, w, b, 0xFF4693E8, 0xFF5DAEEE);
        grad(dl, 0, b, w, horizon, 0xFF5DAEEE, 0xFF8AD3F8);
        float s1 = horizon + (h - horizon) * 0.12f, s2 = horizon + (h - horizon) * 0.55f;
        grad(dl, 0, horizon, w, s1, 0xFF3A86D6, 0xFF3F8FDA);
        grad(dl, 0, s1, w, s2, 0xFF3F8FDA, 0xFF47A2DA);
        grad(dl, 0, s2, w, h, 0xFF47A2DA, 0xFF3E95C8);
        grad(dl, 0, horizon - h * 0.07f, w, horizon, 0x00FFFFFF, 0x2EFFFFFF);
        grad(dl, 0, horizon, w, horizon + Math.max(2, h * 0.014f), 0x40FFFFFF, 0x00FFFFFF);
    }

    private static void birds(ImDrawList dl, float w, float h, float t) {
        ThemeImages.Texture bird = tex(DIR + "bird");
        if (bird == null) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            double period = 22 + i * 7, local = (t + i * 9.5) % period;
            if (local > 15.0) {
                continue;
            }
            float p = (float) (local / 15.0), size = w * (0.016f - i * 0.004f);
            float x = -size + p * (w + size * 2), y = h * (0.27f + i * 0.06f) + (float) Math.sin(t * 0.8 + i) * h * 0.015f;
            float flap = (float) Math.sin(t * 7.5 + i * 2), sy = 0.25f + 0.75f * Math.abs(flap);
            float hh = size / 4 * (flap < 0 ? sy * 0.6f : sy);
            float v0 = flap < 0 ? 1 : 0, v1 = flap < 0 ? 0 : 1;
            dl.addImage(bird.id(), x - size / 2, y - hh, x + size / 2, y + hh, 0, v0, 1, v1, c(0xBF1E3550));
        }
    }

    private static void sea(ImDrawList dl, float w, float h, float horizon, float t) {
        ThemeImages.Texture sea = tex(DIR + "sea");
        float seaH = h - horizon, tile = w * 0.75f;
        if (sea != null) {
            for (int layer = 0; layer < 2; layer++) {
                float speed = layer == 0 ? 0.012f : -0.007f;
                float off = (float) (t * speed * w % tile);
                if (off > 0) {
                    off -= tile;
                }
                float shift = -parallaxX * w * 0.01f;
                float a = (layer == 0 ? 0.55f : 0.32f) * (0.85f + 0.15f * (float) Math.sin(t * 0.9 + layer * 2));
                float y = horizon + (layer == 1 ? seaH * 0.015f : 0);
                for (float x = off + shift % tile - tile; x < w + tile; x += tile) {
                    if (layer == 0) {
                        dl.addImage(sea.id(), x, y, x + tile, y + seaH, 0, 0, 1, 1, c(0xFFFFFFFF, a));
                    } else {
                        float mxx = w - x - tile;
                        dl.addImage(sea.id(), mxx, y, mxx + tile, y + seaH, 1, 0, 0, 1, c(0xFFFFFFFF, a));
                    }
                }
            }
        }
        TitleKit.glints(dl, w, horizon, h, t, ctx_u(h), 22);
    }

    private static float ctx_u(float h) {
        return h / 1080f;
    }

    private static void isle(ImDrawList dl, float w, float h, float t) {
        float k = Math.min(h * (h < 300 ? 0.47f : 0.5f) / 1447f, w * 0.62f / 1494f);
        float cx = w / 2 - parallaxX * w * 0.018f, seaY = h * 0.758f;
        int white = c(0xFFFFFFFF);
        ThemeImages.Texture shallow = tex(DIR + "shallow"), foam = tex(DIR + "foam");
        if (shallow != null) {
            float sw = 1560.6f * k, sh = 363.4f * k;
            dl.addImage(shallow.id(), cx - sw / 2, seaY - sh / 2, cx + sw / 2, seaY + sh / 2, 0, 0, 1, 1, c(0xFFFFFFFF, 0.9f));
        }
        if (foam != null) {
            float rw = 1344.186f * k, rh = 183.72093f * k;
            for (int i = 0; i < 2; i++) {
                float cyc = (float) ((t / 4.2 + i * 0.5) % 1.0), sc = 1 + cyc * 0.32f, sy = 1 + cyc * 0.9f;
                dl.addImage(foam.id(), cx - rw * sc / 2, seaY - rh * sy / 2, cx + rw * sc / 2, seaY + rh * sy / 2, 0, 0, 1, 1, c(0xFFFFFFFF, 0.42f * (1 - cyc) * Math.min(1, cyc * 6)));
            }
            float br = 1 + 0.01f * (float) Math.sin(t * 1.7);
            dl.addImage(foam.id(), cx - rw * br / 2, seaY - rh * br / 2, cx + rw * br / 2, seaY + rh * br / 2, 0, 0, 1, 1, c(0xFFFFFFFF, 0.8f));
        }
        layer(dl, tex(DIR + "island3d"), ISLAND_BOX, cx, seaY, k, white);
        float sway = 0.016f * (float) Math.sin(t * 0.85) + 0.006f * (float) Math.sin(t * 2.3 + 1.1);
        if (t > 0.5f && t < 4.0f) {
            float l = t - 0.5f;
            sway += 0.05f * (float) Math.exp(-l * 1.9f) * (float) Math.sin(l * 7.5f);
        }
        float baseX = cx, baseY = seaY - 128.69995f * k, crownX = cx - 146.39996f * k, crownY = seaY - 1024.8f * k;
        float crownShift = sway * (baseY - crownY), angle = sway * 0.85f + 0.012f * (float) Math.sin(t * 2.7 + 0.4);
        crown(dl, tex(DIR + "crown_back"), BACK_BOX, cx, seaY, k, crownX, crownY, crownShift, angle, white);
        ThemeImages.Texture trunk = tex(DIR + "trunk3d");
        if (trunk != null) {
            float x0 = cx + (TRUNK_BOX[0] - 807.8f) * k, y0 = seaY + (TRUNK_BOX[1] - 1351f) * k, x1 = x0 + TRUNK_BOX[2] * k, y1 = y0 + TRUNK_BOX[3] * k;
            float s0 = -sway * (y0 - baseY), s1 = -sway * (y1 - baseY);
            TitleScreens.quad(dl, trunk, x0 + s0, y0, x1 + s0, y0, x1 + s1, y1, x0 + s1, y1, white);
        }
        crown(dl, tex(DIR + "crown_front"), FRONT_BOX, cx, seaY, k, crownX, crownY, crownShift, angle, white);
    }

    private static void layer(ImDrawList dl, ThemeImages.Texture tx, float[] box, float cx, float seaY, float k, int col) {
        if (tx != null) {
            float x = cx + (box[0] - 807.8f) * k, y = seaY + (box[1] - 1351f) * k;
            dl.addImage(tx.id(), x, y, x + box[2] * k, y + box[3] * k, 0, 0, 1, 1, col);
        }
    }

    private static void crown(ImDrawList dl, ThemeImages.Texture tx, float[] box, float cx, float seaY, float k, float px, float py, float shift, float angle, int col) {
        if (tx == null) {
            return;
        }
        float x0 = cx + (box[0] - 807.8f) * k, y0 = seaY + (box[1] - 1351f) * k, x1 = x0 + box[2] * k, y1 = y0 + box[3] * k;
        float cs = (float) Math.cos(angle), sn = (float) Math.sin(angle);
        float[] xs = {x0, x1, x1, x0}, ys = {y0, y0, y1, y1}, ox = new float[4], oy = new float[4];
        for (int i = 0; i < 4; i++) {
            float dx = xs[i] - px, dy = ys[i] - py;
            ox[i] = px + shift + dx * cs - dy * sn;
            oy[i] = py + dx * sn + dy * cs;
        }
        TitleScreens.quad(dl, tx, ox[0], oy[0], ox[1], oy[1], ox[2], oy[2], ox[3], oy[3], col);
    }

    // ------------------------------------------------------------------ helpers

    /** Mouse position for parallax: ImGui reports -FLT_MAX while the cursor is outside the window, so fall back to the centre. */
    private static float mouseX(MenuContext ctx) {
        float x = ctx.mouseX(), w = ctx.width();
        return Float.isFinite(x) && x >= 0 && x <= w ? x : w / 2;
    }

    private static float mouseY(MenuContext ctx) {
        float y = ctx.mouseY(), h = ctx.height();
        return Float.isFinite(y) && y >= 0 && y <= h ? y : h / 2;
    }

    private static void grad(ImDrawList dl, float x0, float y0, float x1, float y1, int top, int bottom) {
        dl.addRectFilledMultiColor(x0, y0, x1, y1, c(top), c(top), c(bottom), c(bottom));
    }

    /** SoberScreen's staggered fade-in. */
    private static float appear(MenuContext ctx, float delay) {
        return quint(clamp((ctx.time() - 0.35f - delay) / 0.8f));
    }

    private static float quint(float x) {
        float f = 1 - x;
        return 1 - f * f * f * f * f;
    }

    private static float ease(float a) {
        float v = a - 1;
        return 1 + 2.1f * v * v * v + 1.1f * v * v;
    }

    private static float easeOut4(float x) {
        float f = 1 - x;
        return 1 - f * f * f * f;
    }

    private static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }

    private static float frac(double v) {
        return (float) (v - Math.floor(v));
    }
}
