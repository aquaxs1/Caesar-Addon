package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImFont;
import java.lang.reflect.Method;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.gui.mainmenu.MenuAction;
import net.anubis.client.gui.mainmenu.MenuContext;
import net.minecraft.class_310;
import net.minecraft.class_412;
import net.minecraft.class_437;
import net.minecraft.class_639;
import net.minecraft.class_642;

/**
 * The title screens of the Title Screen module. Everything (sky, buildings, sea, snow, buttons) is drawn here with
 * ImGui shapes every frame, no background pictures; only the Caesar logo and emblem are images.
 * Called from TitleScreenMixin in place of the client's own picture menu (DuskMenu).
 */
public final class TitleScreens {
    static final Map<String, ThemeImages.Texture> LOGOS = new HashMap<>();
    static final float[][] STARS = new float[180][];
    static final float[][] FLAKES = new float[260][];
    static final float[][] COINS = new float[14][];
    static Method edgeDock;
    static boolean edgeDockMissing;
    static boolean wasClicked;
    /** Backdrop mode (TitleBackdrop): only the scene, no menu, logos or widgets. */
    static boolean sceneOnly;
    /** The scene is already on the screen (TitleBackdrop.show); what the style draws of it is cut away. */
    static boolean behind;
    private static boolean cut;
    static MenuContext current;
    /** True while a scene is drawn: c() then maps colours onto the chosen palette. */
    static boolean tinting;
    static int[] palette;

    static {
        Random r = new Random(1337);
        for (int i = 0; i < STARS.length; i++) {
            STARS[i] = new float[]{r.nextFloat(), (float) Math.pow(r.nextFloat(), 1.6) * 0.62f, 0.6f + r.nextFloat() * 1.4f, r.nextFloat() * 6.28f, 0.6f + r.nextFloat() * 2.2f};
        }
        for (int i = 0; i < FLAKES.length; i++) {
            FLAKES[i] = new float[]{r.nextFloat(), r.nextFloat(), i % 3, r.nextFloat() * 6.28f, 0.7f + r.nextFloat() * 0.6f};
        }
        for (int i = 0; i < COINS.length; i++) {
            COINS[i] = new float[]{r.nextFloat(), r.nextFloat(), 0.4f + r.nextFloat() * 0.9f, r.nextFloat() * 6.28f, 0.3f + r.nextFloat() * 0.7f};
        }
    }

    private TitleScreens() {
    }

    private static boolean told;

    /** The client's own menu takes over after an error; the log says once why. */
    public static void failed(Throwable e) {
        if (!told) {
            told = true;
            System.err.println("[Caesar] The title screen style does not work here: " + e);
            e.printStackTrace();
        }
    }

    /** Draws the chosen style; false keeps the client's own picture menu (style "Forum (Picture)"). */
    public static boolean render(MenuContext ctx) {
        String style = TitleScreenModule.style();
        if (TitleScreenModule.PICTURE.equals(style)) {
            return false;
        }
        behind = TitleBackdrop.show(ctx);
        current = ctx;
        if (behind) {
            cut = true;
            ctx.bg().pushClipRect(0, 0, 0, 0, false);
        }
        beginScene();
        try {
            style(ctx, style);
        } finally {
            tinting = false;
            uncut();
        }
        try {
            edgeDock(ctx);
            TitleKit.editBar(ctx);
        } finally {
            if (moving) {
                moving = false;
                MenuAnimationModule.endWindow();
                MenuAnimationModule.endWindow();
            }
        }
        wasClicked = ctx.clicked();
        return true;
    }

    /** Only the scene of the chosen style (no menu, logos or widgets), for the menus' background. False for the picture style. */
    static boolean backdrop(MenuContext ctx, float[] view) {
        String style = TitleScreenModule.style();
        if (TitleScreenModule.PICTURE.equals(style)) {
            return false;
        }
        boolean own = TitleBackgrounds.texture(TitleScreenModule.backgroundImage()) != null;
        if (!own && LiveScenes.draw(ctx.bg(), TitleScreenModule.live(), ctx.width(), ctx.height(), ctx.dt(), ctx.lookX(), ctx.lookY(), view, TitleScreenModule.palette())) {
            return true;
        }
        sceneOnly = true;
        current = ctx;
        try {
            if (own) {
                ownBackground(ctx);
            } else {
                beginScene();
                style(ctx, style);
            }
        } finally {
            sceneOnly = false;
            tinting = false;
        }
        // the drawn scenes end at the edge of the screen: move closer first, then only as far aside as that leaves room
        float w = ctx.width(), h = ctx.height(), closer = 1 + view[2] * 0.6f + (Math.abs(view[0]) + Math.abs(view[1])) * 0.25f;
        if (closer > 1.0005f) {
            float room = (closer - 1) / 2, dx = Math.max(-room * w, Math.min(room * w, -view[0] * 0.2f * h)), dy = Math.max(-room * h, Math.min(room * h, view[1] * 0.2f * h));
            SoftUi.zoom(ctx.bg(), 0, w / 2 + dx / (1 - closer), h / 2 + dy / (1 - closer), closer);
        }
        return true;
    }

    private static void uncut() {
        if (cut) {
            cut = false;
            current.bg().popClipRect();
        }
    }

    private static void style(MenuContext ctx, String style) {
        switch (style) {
            case TitleScreenModule.IMPERIUM -> imperium(ctx);
            case TitleScreenModule.VILLA -> villa(ctx);
            case TitleScreenModule.MARE -> mare(ctx);
            case TitleScreenModule.CLASSIC -> classic(ctx);
            case TitleScreenModule.SNOWY -> TitleSober.snowy(ctx);
            case TitleScreenModule.VANILLA_PLUS -> TitleSober.vanillaPlus(ctx);
            case TitleScreenModule.SAKURA -> TitleSober.sakura(ctx);
            case TitleScreenModule.ISLAND -> TitleSober.island(ctx);
            case TitleScreenModule.ECLIPSE -> TitleSober.eclipse(ctx);
            case TitleScreenModule.VALLEY -> TitleSober.valley(ctx);
            case TitleScreenModule.LIQUID -> TitleLiquid.render(ctx);
            case TitleScreenModule.LARP -> {
                if (sceneOnly) {
                    TitleLarp.backdrop(ctx);
                } else {
                    TitleLarp.render(ctx);
                }
            }
            default -> saturnalia(ctx);
        }
    }

    static void beginScene() {
        palette = TitleScreenModule.palette();
        tinting = palette != null;
    }

    /** Every style calls this where its menu starts: ends the palette tint; true in backdrop mode (stop drawing). */
    static boolean sceneDone() {
        tinting = false;
        if (!sceneOnly) {
            uncut();
        }
        if (!behind || sceneOnly) {
            ownBackground(current);
        }
        if (!sceneOnly && !moving && current != null) {
            // Menu Animations: everything after the scene (menu, logo, widgets) flies in when the title screen opens
            moving = true;
            float[] o = MenuAnimationModule.offset("title-screen", 0);
            MenuAnimationModule.beginWindow(current.bg(), o, 0, 0, current.width(), current.height(), false);
            MenuAnimationModule.beginWindow(current.fg(), o, 0, 0, current.width(), current.height(), false);
        }
        return sceneOnly;
    }

    /** True between sceneDone and the end of render while the title UI is moved by Menu Animations. */
    private static boolean moving;

    /** The own background picture (Background tab) covers the style's scene; the style's menu and widgets stay. */
    private static void ownBackground(MenuContext ctx) {
        if (ctx == null) {
            return;
        }
        ThemeImages.Texture t = TitleBackgrounds.texture(TitleScreenModule.backgroundImage());
        if (t == null) {
            return;
        }
        float w = ctx.width(), h = ctx.height(), u = ctx.scale();
        boolean motion = TitleScreenModule.backgroundMotion();
        float dx = motion ? -ctx.lookX() * 14 * u : 0, dy = motion ? -ctx.lookY() * 8 * u : 0;
        ImDrawList dl = ctx.bg();
        dl.addRectFilled(0, 0, w, h, 0xFF000000);
        cover(dl, t, w, h, motion ? 1.04f : 1.0f, dx, dy, 0xFFFFFFFF);
        float dim = TitleScreenModule.backgroundDim();
        if (dim > 0.001f) {
            dl.addRectFilled(0, 0, w, h, c(0xFF000000, dim));
        }
    }

    // ------------------------------------------------------------------ styles

    /** Winter night at the forum: snow on the temple, torches, stars and falling snow. Menu on the left. */
    static void saturnalia(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), u = ctx.scale(), t = ctx.time();
        float lx = ctx.lookX() * 10 * u, ly = ctx.lookY() * 6 * u;
        grad(dl, 0, 0, w, h * 0.75f, 0xFF070B1C, 0xFF1C2747);
        grad(dl, 0, h * 0.5f, w, h, 0x001C2747, 0xFF2B3557);
        stars(dl, w, h, t, u, 1.0f);
        if (TitleScreenModule.weather()) {
            TitleKit.aurora(dl, w, h, t, u, 0xFF3CFFB4, 0xFF7A6CFF);
            TitleKit.shootingStars(dl, w, h, t, u);
        }
        moon(dl, w * 0.6f - lx * 0.3f, h * 0.15f, 40 * u, 0xFFEFF1FF);
        ridge(dl, w, h * 0.63f - ly * 0.3f, 70 * u, 420 * u, 3, -lx * 0.3f, 0xFF27324F, h);
        // temple on the right, cypresses and pines around it
        float tx = w * 0.66f - lx * 0.6f, tb = h * 0.80f - ly * 0.6f;
        ridge(dl, w, tb - 10 * u, 40 * u, 300 * u, 8, -lx * 0.5f, 0xFF1D2742, h);
        float[] cyp = {-0.40f, -0.33f, 0.34f, 0.41f, -0.12f};
        for (int i = 0; i < cyp.length; i++) {
            cypress(dl, tx + cyp[i] * 1000 * u, tb - 4 * u, (170 + (i * 37) % 60) * u, 34 * u, 0xFF131B33, 0x60E8EDF8);
        }
        temple(dl, tx, tb, 520 * u, 330 * u, t, 0xFFB9BFCF, 0xFF7D8499, true, 0xFFFFA43C);
        torch(dl, tx - 300 * u, tb, 70 * u, t, u);
        torch(dl, tx + 300 * u, tb, 70 * u, t + 1.7f, u);
        if (TitleScreenModule.weather()) {
            TitleKit.sparks(dl, tx - 300 * u, tb - 84 * u, t, u, 10);
            TitleKit.sparks(dl, tx + 300 * u, tb - 84 * u, t + 0.8f, u, 10);
            glow(dl, tx, tb - 120 * u, 300 * u, 0xFFFFB45A, 0.10f + 0.04f * (float) Math.sin(t * 2.1f));
        }
        snowGround(dl, w, tb - 4 * u, h, u, -lx * 0.8f);
        for (int i = 0; i < 4; i++) {
            float px = (i < 2 ? w * 0.1f + i * 120 * u : w * 0.92f + (i - 2) * 110 * u) - lx;
            pine(dl, px, h * 0.98f - ly, (230 - i * 25) * u, 0xFF0E1628);
        }
        if (TitleScreenModule.weather()) {
            snow(dl, w, h, t, u, 1.0f);
        }
        vignette(dl, w, h, 0.55f);
        if (sceneDone()) {
            return;
        }
        // menu
        float a0 = ctx.intro(0.15f);
        float mx = w * 0.27f, bw = 300 * u, bh = 40 * u;
        float lw = 330 * u, lh = lw * 160f / 441f;
        float y = h * 0.5f - 230 * u;
        logo(dl, "caesar_wordmark", mx - lw / 2, y + (1 - a0) * 12 * u, lw, lh, a0);
        y += lh + 10 * u;
        String hello = "Ave, " + ctx.displayName() + "!";
        ctx.text(dl, ctx.bodyFont(), mx - ctx.textWidth(ctx.bodyFont(), hello) / 2, y, 0xFFE9DFC8, 0.8f * a0, hello);
        y += ctx.textHeight(ctx.bodyFont()) + 26 * u;
        MenuAction[] items = {MenuAction.SINGLEPLAYER, MenuAction.MULTIPLAYER, MenuAction.OPTIONS, MenuAction.QUIT};
        for (int i = 0; i < items.length; i++) {
            float a = ctx.intro(0.3f + i * 0.07f);
            boolean first = i == 0;
            pill(ctx, items[i], mx - bw / 2, y + (1 - a) * 10 * u, bw, bh, bh / 2,
                first ? 0xF2F4EFE6 : 0x40101828, first ? 0xFFFFFFFF : 0x7027324F,
                first ? 0x00000000 : 0x60FFFFFF, first ? 0xFF1A1420 : 0xFFF1ECE2, a);
            y += bh + 12 * u;
        }
        TitleKit.column(ctx, 36 * u, h * 0.5f - 210 * u, 300 * u, 1.0f, "clock", "servers");
        TitleKit.column(ctx, w - 336 * u, h * 0.5f - 210 * u, 300 * u, 1.0f, "news", "discord");
        footer(ctx, 0xFFC9D2EA, 0.55f);
    }

    /** Imperial purple: spinning gold coins on dark crimson, vanilla-like button layout. */
    static void imperium(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), u = ctx.scale(), t = ctx.time();
        grad(dl, 0, 0, w, h, 0xFF1A0710, 0xFF2E0B16);
        glow(dl, w * 0.5f, h * 0.38f, 520 * u, 0xFF7A1424, 0.35f);
        TitleKit.rays(dl, w / 2, -40 * u, h * 1.1f, t, 0xFFFFD27A, 0.05f);
        if (TitleScreenModule.weather()) {
            for (int i = 0; i < 60; i++) {
                float[] f = FLAKES[i];
                float px = (float) (f[0] * w + Math.sin(t * 0.3f + f[3]) * 30 * u);
                float py = (float) ((1.0 - ((f[1] + t * 0.008f * f[4]) % 1.0)) * h);
                float tw = (float) Math.pow(Math.max(0, Math.sin(t * 1.5f * f[4] + f[3])), 6);
                dl.addCircleFilled(px, py, (1.2f + f[2]) * u, c(0xFFFFD27A, 0.15f + 0.6f * tw), 8);
            }
        }
        if (TitleScreenModule.weather()) {
            for (float[] c : COINS) {
                float s = (40 + 70 * c[2]) * u;
                float cx = (float) ((c[0] * (w + 2 * s) + t * 6 * u * c[4]) % (w + 2 * s)) - s;
                float cy = c[1] * h + (float) Math.sin(t * 0.4f + c[3]) * 20 * u;
                float spin = (float) Math.cos(t * 0.6f * c[4] + c[3]);
                float sw = s * Math.max(0.08f, Math.abs(spin));
                boolean behindMenu = Math.abs(cx - w / 2) < 300 * u && cy < h * 0.7f;
                logo(dl, "caesar_mark", cx - sw / 2, cy - s / 2, sw, s, (0.10f + 0.10f * c[2]) * (behindMenu ? 0.3f : 1.0f));
            }
        }
        vignette(dl, w, h, 0.7f);
        if (sceneDone()) {
            return;
        }
        float a0 = ctx.intro(0.1f);
        // one logo only: the wordmark already carries the eagle (the coin above it was a second logo)
        float cs = 0, ly = h * 0.14f;
        float lw = 520 * u, lh = lw * 160f / 441f;
        logo(dl, "caesar_wordmark", w / 2 - lw / 2, ly + cs + 4 * u, lw, lh, a0);
        String sub = "DISCORD.GG/YN2JKVVUC8   ·   1.21.11";
        float sp = 3 * u;
        ctx.spacedText(dl, ctx.tagFont(), w / 2 - ctx.spacedWidth(ctx.tagFont(), sub, sp) / 2, ly + cs + lh + 10 * u, sp, 0xFFD9B45A, 0.75f * a0, sub);
        float bw = 420 * u, bh = 42 * u, x = w / 2 - bw / 2, y = ly + cs + lh + 48 * u;
        MenuAction[] main = {MenuAction.SINGLEPLAYER, MenuAction.MULTIPLAYER, MenuAction.REALMS};
        for (int i = 0; i < main.length; i++) {
            float a = ctx.intro(0.25f + i * 0.07f);
            pill(ctx, main[i], x, y, bw, bh, 6 * u, 0xE0571322, 0xFF8A1B30, 0xFFC9A24A, 0xFFF6E7C1, a);
            y += bh + 10 * u;
        }
        y += 14 * u;
        float a = ctx.intro(0.5f), sq = bh, half = (bw - 2 * sq - 20 * u) / 2;
        square(ctx, MenuAction.LANGUAGE, x, y, sq, "A", a);
        pill(ctx, MenuAction.OPTIONS, x + sq + 10 * u, y, half, bh, 6 * u, 0xE0571322, 0xFF8A1B30, 0xFFC9A24A, 0xFFF6E7C1, a);
        pill(ctx, MenuAction.QUIT, x + sq + 10 * u + half + 0 * u, y, half, bh, 6 * u, 0xE0571322, 0xFF8A1B30, 0xFFC9A24A, 0xFFF6E7C1, a);
        square(ctx, MenuAction.ACCOUNTS, x + bw - sq, y, sq, null, a);
        account(ctx, w - 24 * u, 20 * u, 0xC0200810, 0xFFC9A24A);
        TitleKit.column(ctx, 60 * u, h * 0.3f, 320 * u, 1.0f, "clock", "servers");
        TitleKit.column(ctx, w - 380 * u, h * 0.3f, 320 * u, 1.0f, "news", "discord");
        footer(ctx, 0xFFD9B45A, 0.6f);
    }

    /** Sunset at a villa by the sea; glass tiles, player card, top bar with the clock. */
    static void villa(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), u = ctx.scale(), t = ctx.time();
        float lx = ctx.lookX() * 10 * u, ly = ctx.lookY() * 6 * u;
        float hz = h * 0.62f - ly * 0.3f;
        grad(dl, 0, 0, w, hz * 0.55f, 0xFF2B1D4A, 0xFF8A3E6B);
        grad(dl, 0, hz * 0.55f, w, hz, 0xFF8A3E6B, 0xFFF29A5B);
        float sx = w * 0.62f - lx * 0.3f;
        glow(dl, sx, hz - 30 * u, 380 * u, 0xFFFFC27A, 0.30f);
        dl.addCircleFilled(sx, hz - 30 * u, 70 * u, c(0xFFFFD9A0), 64);
        // sea with the sun's reflection
        grad(dl, 0, hz, w, h, 0xFFB45A6E, 0xFF2A1E44);
        for (int i = 0; i < 28; i++) {
            float k = i / 28f, yy = hz + (h - hz) * k * k + 3 * u;
            float len = (40 + 160 * (1 - k)) * u * (0.6f + 0.4f * (float) Math.sin(t * 1.3f + i));
            dl.addLine(sx - len / 2, yy, sx + len / 2, yy, c(0xFFFFD9A0, 0.35f * (1 - k)), Math.max(1, 2 * u * (1 - k)));
        }
        // far coast and villa on the right
        ridge(dl, w, hz + 2 * u, 34 * u, 260 * u, 11, -lx * 0.4f, 0xFF4A2747, hz + 6 * u);
        float vx = w * 0.80f - lx * 0.7f, vb = h * 0.78f - ly * 0.6f;
        dl.addRectFilled(-10, vb, w + 10, h, c(0xFF1C1230));
        ridge(dl, w, vb + 6 * u, 22 * u, 180 * u, 5, -lx * 0.7f, 0xFF1C1230, h);
        villaHouse(dl, vx, vb, 360 * u, 150 * u, t);
        for (int i = 0; i < 4; i++) {
            cypress(dl, vx - 250 * u + i * 110 * u + (i > 1 ? 280 * u : 0), vb + 4 * u, (150 + i * 23 % 40) * u, 42 * u, 0xFF140C22, 0);
        }
        TitleKit.rays(dl, sx, hz - 30 * u, h * 0.9f, t, 0xFFFFD9A0, 0.035f);
        for (int i = 0; i < 4; i++) {
            float bx = (float) (((i * 0.27f + t * 0.015f) % 1.2) * w), by = h * (0.2f + i * 0.05f) + (float) Math.sin(t * 2 + i) * 6 * u;
            gull(dl, bx, by, (8 + i % 2 * 3) * u, t + i);
        }
        if (TitleScreenModule.weather()) {
            TitleKit.fireflies(dl, w, vb - 40 * u, h - 20 * u, t, u, 26);
        }
        // blossom petals drifting
        if (TitleScreenModule.weather()) {
            for (int i = 0; i < 70; i++) {
                float[] f = FLAKES[i];
                float px = (float) (((f[0] + t * 0.012f * f[4]) % 1.0) * w + Math.sin(t + f[3]) * 30 * u);
                float py = (float) (((f[1] + t * 0.03f * f[4]) % 1.0) * h);
                dl.addCircleFilled(px, py, (1.5f + f[2]) * u, c(0xFFFFB7C9, 0.55f), 8);
            }
        }
        vignette(dl, w, h, 0.45f);
        if (sceneDone()) {
            return;
        }
        homeUi(ctx);
    }

    /** The glass "home" layout shared by Villa and Sakura Home: top bar, tiles, quick join, player card, widgets. */
    static void homeUi(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), u = ctx.scale();
        // top bar
        float a0 = ctx.intro(0.1f);
        glass(dl, 24 * u, 16 * u, w - 48 * u, 46 * u, 14 * u, a0);
        ctx.text(dl, ctx.bodyFont(), 42 * u, 39 * u - ctx.textHeight(ctx.bodyFont()) / 2, 0xFFFFFFFF, a0, "Caesar Client");
        String clock = String.format("%02d:%02d", LocalTime.now().getHour(), LocalTime.now().getMinute());
        float chipW = account(ctx, w - 36 * u, 22 * u, 0x40FFFFFF, 0x00000000);
        ctx.text(dl, ctx.bodyFont(), w - 52 * u - chipW - ctx.textWidth(ctx.bodyFont(), clock), 39 * u - ctx.textHeight(ctx.bodyFont()) / 2, 0xFFFFFFFF, 0.85f * a0, clock);
        // left column
        float x = 90 * u, y = h * 0.25f;
        float lw = 400 * u, lh = lw * 160f / 441f;
        logo(dl, "caesar_wordmark", x - 12 * u, y, lw, lh, a0);
        y += lh + 2 * u;
        ctx.text(dl, ctx.tagFont(), x, y, 0xFFFFE6D2, 0.8f * a0, "Minecraft 1.21.11  ·  Caesar Client");
        y += 34 * u;
        float tw = 250 * u, th = 74 * u;
        tile(ctx, MenuAction.SINGLEPLAYER, x, y, tw, th, "Jump back into your worlds", ctx.intro(0.25f));
        tile(ctx, MenuAction.MULTIPLAYER, x + tw + 14 * u, y, tw, th, "Servers and LAN games", ctx.intro(0.32f));
        y += th + 14 * u;
        float sw = (2 * tw + 14 * u - 28 * u) / 3, sh = 44 * u;
        MenuAction[] small = {MenuAction.REALMS, MenuAction.OPTIONS, MenuAction.QUIT};
        for (int i = 0; i < 3; i++) {
            float a = ctx.intro(0.4f + i * 0.05f);
            float k = control(ctx, small[i], x + i * (sw + 14 * u), y, sw, sh, a);
            glassButton(ctx, x + i * (sw + 14 * u), y, sw, sh, k, a, small[i].label(), ctx.enabled(small[i]));
        }
        y += sh + 26 * u;
        if (TitleScreenModule.quickJoin()) {
            TitleKit.servers(ctx, x, y, 2 * tw + 14 * u, ctx.intro(0.55f));
        }
        // player card
        float pw = 240 * u, ph = 320 * u, px = w - pw - 80 * u, py = h * 0.5f - ph / 2;
        float a = ctx.intro(0.4f);
        boolean over = ctx.inside(px, py, pw, ph);
        glass(dl, px, py, pw, ph, 18 * u, a * (over ? 1.3f : 1.0f));
        ThemeImages.Texture body = remote("body", 240);
        if (body != null) {
            float bh = 190 * u, bw = bh * body.width() / Math.max(1, body.height());
            dl.addImage(body.id(), px + (pw - bw) / 2, py + 24 * u, px + (pw + bw) / 2, py + 24 * u + bh, 0, 0, 1, 1, c(0xFFFFFFFF, a));
        } else {
            float hs = 150 * u;
            ctx.image(dl, ctx.head(), px + (pw - hs) / 2, py + 40 * u, px + (pw + hs) / 2, py + 40 * u + hs, 0xFFFFFFFF, a);
        }
        String name = ctx.displayName();
        ctx.text(dl, ctx.nameFont(), px + (pw - ctx.textWidth(ctx.nameFont(), name)) / 2, py + 226 * u, 0xFFFFFFFF, a, name);
        String hint = "Switch account";
        ctx.text(dl, ctx.tagFont(), px + (pw - ctx.textWidth(ctx.tagFont(), hint)) / 2, py + ph - 40 * u, 0xFFFFE6D2, (over ? 0.9f : 0.55f) * a, hint);
        if (over && ctx.clicked() && !wasClicked && a > 0.5f) {
            ctx.activate(MenuAction.ACCOUNTS);
        }
        TitleKit.column(ctx, px - 320 * u, py, 290 * u, 1.0f, "news", "discord");
        footer(ctx, 0xFFFFE6D2, 0.5f);
    }

    /** A sunny day on the Mediterranean: island with a temple, a galley, clouds and gulls. Buttons in one row. */
    static void mare(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), u = ctx.scale(), t = ctx.time();
        float lx = ctx.lookX() * 10 * u, ly = ctx.lookY() * 6 * u;
        float hz = h * 0.6f - ly * 0.3f;
        grad(dl, 0, 0, w, hz, 0xFF3C8DE0, 0xFFBFE4FF);
        glow(dl, w * 0.18f, h * 0.16f, 260 * u, 0xFFFFF6C8, 0.45f);
        dl.addCircleFilled(w * 0.18f, h * 0.16f, 46 * u, c(0xFFFFFBE6), 48);
        for (int i = 0; i < 7; i++) {
            float cw = (110 + (i * 53) % 90) * u;
            float cx = (float) (((i * 0.17f + t * 0.004f * (1 + i % 3)) % 1.2) * (w + 2 * cw)) - cw;
            cloud(dl, cx, h * (0.08f + (i * 0.073f) % 0.3f), cw, 0xFFFFFFFF);
        }
        // sea
        grad(dl, 0, hz, w, h, 0xFF2D9BD6, 0xFF0D4E8C);
        for (int i = 0; i < 60; i++) {
            float k = (i % 20) / 20f, row = hz + (h - hz) * (float) Math.pow((i / 60f), 1.5) + 4 * u;
            float xx = (float) (((i * 0.137f + t * 0.01f * (1 + k)) % 1.0) * w);
            float len = (14 + 30 * (row - hz) / (h - hz)) * u;
            dl.addLine(xx, row, xx + len, row, c(0xFFFFFFFF, 0.25f + 0.2f * (float) Math.sin(t * 2 + i)), Math.max(1, 1.5f * u));
        }
        TitleKit.glints(dl, w, hz, h, t, u, 40);
        // island with temple and cypresses
        float ix = w * 0.5f - lx * 0.6f, ib = hz + 40 * u - ly * 0.5f;
        for (int i = 0; i < 2; i++) {
            float cyc = (float) ((t / 4.2 + i * 0.5) % 1.0), sc = 1 + cyc * 0.25f;
            float fa = 0.5f * (1 - cyc) * Math.min(1, cyc * 6);
            ring(dl, ix, ib, 300 * u * sc, 26 * u * sc, c(0xFFFFFFFF, fa), Math.max(1, 3 * u));
        }
        ring(dl, ix, ib, 290 * u, 22 * u, c(0xFFFFFFFF, 0.6f), Math.max(1, 3 * u));
        island(dl, ix, ib, 520 * u, 110 * u);
        temple(dl, ix + 40 * u, ib - 70 * u, 250 * u, 170 * u, t, 0xFFF4EEE0, 0xFFC9BFA8, false, 0);
        for (int i = 0; i < 3; i++) {
            cypress(dl, ix - 170 * u + i * 34 * u, ib - 62 * u, (110 - i * 15) * u, 20 * u, 0xFF2E5A2A, 0);
        }
        cypress(dl, ix + 220 * u, ib - 58 * u, 90 * u, 18 * u, 0xFF2E5A2A, 0);
        // galley sailing past
        float gx = (float) (((t * 0.012f) % 1.3) * (w + 400 * u)) - 200 * u;
        for (int i = 1; i <= 6; i++) {
            dl.addLine(gx - 80 * u - i * 26 * u, hz + 98 * u + i * 2 * u, gx - 60 * u - i * 26 * u, hz + 98 * u + i * 2 * u, c(0xFFFFFFFF, 0.4f / i), Math.max(1, 2 * u));
        }
        galley(dl, gx, hz + 90 * u, 1.0f * u, t);
        for (int i = 0; i < 5; i++) {
            float bx = (float) (((i * 0.21f + t * 0.02f) % 1.2) * w), by = h * (0.18f + i * 0.04f) + (float) Math.sin(t * 2 + i) * 6 * u;
            gull(dl, bx, by, (7 + i % 3 * 2) * u, t + i);
        }
        if (sceneDone()) {
            return;
        }
        float a0 = ctx.intro(0.1f);
        float lw = 560 * u, lh = lw * 160f / 441f;
        logo(dl, "caesar_wordmark", w / 2 - lw / 2 + 3 * u, h * 0.08f + 4 * u, lw, lh, 0.35f * a0, 0xFF000000);
        logo(dl, "caesar_wordmark", w / 2 - lw / 2, h * 0.08f, lw, lh, a0);
        MenuAction[] items = {MenuAction.SINGLEPLAYER, MenuAction.MULTIPLAYER, MenuAction.OPTIONS, MenuAction.QUIT};
        float bw = 220 * u, bh = 52 * u, gap = 16 * u, x = w / 2 - (items.length * bw + (items.length - 1) * gap) / 2, y = h * 0.86f;
        for (int i = 0; i < items.length; i++) {
            float a = ctx.intro(0.3f + i * 0.06f);
            pill(ctx, items[i], x + i * (bw + gap), y, bw, bh, 12 * u, 0xE6F4EEE0, 0xFFFFFFFF, 0xFFC9A24A, 0xFF3A2A12, a);
        }
        TitleKit.column(ctx, 30 * u, 30 * u, 290 * u, 1.0f, "clock");
        TitleKit.column(ctx, w - 320 * u, 110 * u, 290 * u, 1.0f, "news", "discord");
        float fy = h - 34 * u;
        ctx.text(dl, ctx.bodyFont(), 18 * u, fy - 4 * u, 0xFFFFFFFF, 0.9f, "CAESAR CLIENT  ·  MINECRAFT 1.21.11");
    }

    /** Dark and calm: one card in the middle, embers rising. */
    static void classic(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), u = ctx.scale(), t = ctx.time();
        grad(dl, 0, 0, w, h, 0xFF100C0E, 0xFF1C1416);
        glow(dl, w / 2, h / 2, 600 * u, 0xFF5A1420, 0.25f);
        if (TitleScreenModule.weather()) {
            for (int i = 0; i < 90; i++) {
                float[] f = FLAKES[i];
                float px = (float) ((f[0] * w + Math.sin(t * 0.7f + f[3]) * 24 * u));
                float py = (float) ((1.0 - ((f[1] + t * 0.02f * f[4]) % 1.0)) * h);
                dl.addCircleFilled(px, py, (1 + f[2] * 0.6f) * u, c(0xFFFFA040, 0.25f + 0.25f * (float) Math.sin(t * 3 + f[3])), 8);
            }
        }
        vignette(dl, w, h, 0.6f);
        if (sceneDone()) {
            return;
        }
        float cw = 440 * u, ch = 540 * u, cx = w / 2 - cw / 2, cy = h / 2 - ch / 2;
        float a0 = ctx.intro(0.1f);
        for (int i = 0; i < 48; i++) {
            double ang = t * 0.08 + Math.PI * 2 * i / 48;
            float rr = 400 * u + (float) Math.sin(t * 0.9 + i * 0.6) * 8 * u;
            dl.addCircleFilled(w / 2 + (float) Math.cos(ang) * rr, h / 2 + (float) Math.sin(ang) * rr * 0.8f, 2.2f * u, c(0xFFC9A24A, 0.25f + 0.2f * (float) Math.sin(t * 2 + i)), 8);
        }
        glow(dl, w / 2, h / 2, 380 * u, 0xFFC9A24A, 0.05f + 0.03f * (float) Math.sin(t * 1.3f));
        dl.addRectFilled(cx + 6 * u, cy + 10 * u, cx + cw + 6 * u, cy + ch + 10 * u, c(0xFF000000, 0.35f * a0), 22 * u);
        dl.addRectFilled(cx, cy, cx + cw, cy + ch, c(0xFF1E1719, 0.92f * a0), 22 * u);
        dl.addRect(cx, cy, cx + cw, cy + ch, c(0xFFC9A24A, 0.35f * a0), 22 * u, 0, Math.max(1, u));
        // one logo only (the wordmark already carries the eagle)
        float cs = 0;
        float lw = 360 * u, lh = lw * 160f / 441f;
        logo(dl, "caesar_wordmark", w / 2 - lw / 2, cy + 44 * u, lw, lh, a0);
        float y = cy + 44 * u + cs + lh + 56 * u, bw = cw - 80 * u, bh = 46 * u;
        MenuAction[] items = {MenuAction.SINGLEPLAYER, MenuAction.MULTIPLAYER, MenuAction.OPTIONS, MenuAction.QUIT};
        for (int i = 0; i < items.length; i++) {
            float a = ctx.intro(0.25f + i * 0.06f);
            pill(ctx, items[i], cx + 40 * u, y, bw, bh, 10 * u, 0xFF2A2124, 0xFF7A1424, 0x40C9A24A, 0xFFEFE6D6, a);
            y += bh + 12 * u;
        }
        TitleKit.column(ctx, 60 * u, h * 0.5f - 200 * u, 320 * u, 1.0f, "clock", "servers");
        TitleKit.column(ctx, w - 380 * u, h * 0.5f - 160 * u, 320 * u, 1.0f, "news", "discord");
        footer(ctx, 0xFFBFB2A4, 0.5f);
    }

    // ------------------------------------------------------------------ widgets

    static float control(MenuContext ctx, MenuAction a, float x, float y, float w, float h, float alpha) {
        return alpha > 0.5f ? ctx.control(a, x, y, w, h) : ctx.hover(a, false);
    }

    /** Rounded button for a menu action: fill/hover fill, border and text colour (ARGB). */
    static void pill(MenuContext ctx, MenuAction a, float x, float y, float w, float h, float r, int fill, int hoverFill, int border, int text, float alpha) {
        ImDrawList dl = ctx.bg();
        int[] own = TitleScreenModule.buttons();
        if (own != null) {
            fill = own[0];
            hoverFill = own[1];
            text = own[2];
            border = own[3];
            r = TitleScreenModule.buttonRound() * h / 2;
        }
        float k = control(ctx, a, x, y, w, h, alpha);
        boolean on = ctx.enabled(a);
        float lift = k * 2 * ctx.scale();
        dl.addRectFilled(x, y - lift, x + w, y + h - lift, c(mix(fill, hoverFill, k), alpha * (on ? 1 : 0.5f)), r);
        if (k > 0.02f && on) {
            float p = (ctx.time() * 0.9f) % 1.6f - 0.3f, bx = x + p * w, sw = h * 0.8f;
            dl.pushClipRect(x, y - lift, x + w, y + h - lift, true);
            dl.addQuadFilled(bx, y - lift, bx + sw, y - lift, bx + sw - h * 0.5f, y + h - lift, bx - h * 0.5f, y + h - lift, c(0xFFFFFFFF, 0.16f * k * alpha));
            dl.popClipRect();
        }
        if ((border >>> 24) != 0) {
            dl.addRect(x, y - lift, x + w, y + h - lift, c(border, alpha * (0.7f + 0.3f * k)), r, 0, Math.max(1, ctx.scale() * 1.2f));
        }
        ImFont f = ctx.bodyFont();
        String l = a.label();
        ctx.text(dl, f, x + (w - ctx.textWidth(f, l)) / 2, y - lift + (h - ctx.textHeight(f)) / 2, text, alpha * (on ? 1 : 0.45f), l);
    }

    static void square(MenuContext ctx, MenuAction a, float x, float y, float s, String glyph, float alpha) {
        ImDrawList dl = ctx.bg();
        float k = control(ctx, a, x, y, s, s, alpha);
        dl.addRectFilled(x, y, x + s, y + s, c(mix(0xE0571322, 0xFF8A1B30, k), alpha), 6 * ctx.scale());
        dl.addRect(x, y, x + s, y + s, c(0xFFC9A24A, alpha), 6 * ctx.scale(), 0, Math.max(1, ctx.scale() * 1.2f));
        if (glyph != null) {
            ImFont f = ctx.bodyFont();
            ctx.text(dl, f, x + (s - ctx.textWidth(f, glyph)) / 2, y + (s - ctx.textHeight(f)) / 2, 0xFFF6E7C1, alpha, glyph);
        } else {
            ThemeImages.Texture face = remote("avatar", 64);
            if (face != null) {
                dl.addImage(face.id(), x + s * 0.22f, y + s * 0.22f, x + s * 0.78f, y + s * 0.78f, 0, 0, 1, 1, c(0xFFFFFFFF, alpha));
            } else {
                ctx.image(dl, ctx.head(), x + s * 0.18f, y + s * 0.18f, x + s * 0.82f, y + s * 0.82f, 0xFFFFFFFF, alpha);
            }
        }
        if (k > 0.5f) {
            ctx.tooltip(a.label(), x + s / 2, y + s + 8 * ctx.scale());
        }
    }

    /** Account chip ending at right edge rx: head and name; a click opens Accounts. Returns its width. */
    static float account(MenuContext ctx, float rx, float y, int fill, int border) {
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), hgt = 34 * u;
        String name = ctx.displayName();
        float w = 46 * u + ctx.textWidth(ctx.bodyFont(), name);
        float x = rx - w;
        float k = control(ctx, MenuAction.ACCOUNTS, x, y, w, hgt, ctx.intro(0.3f));
        dl.addRectFilled(x, y, rx, y + hgt, c(mix(fill, 0x60FFFFFF, k * 0.5f)), hgt / 2);
        if ((border >>> 24) != 0) {
            dl.addRect(x, y, rx, y + hgt, c(border, 0.6f), hgt / 2, 0, Math.max(1, u));
        }
        ThemeImages.Texture face = remote("avatar", 64);
        if (face != null) {
            dl.addImage(face.id(), x + 7 * u, y + 7 * u, x + 27 * u, y + 27 * u, 0, 0, 1, 1, c(0xFFFFFFFF));
        } else {
            ctx.image(dl, ctx.head(), x + 6 * u, y + 5 * u, x + 30 * u, y + 29 * u, 0xFFFFFFFF, 1);
        }
        ctx.text(dl, ctx.bodyFont(), x + 36 * u, y + (hgt - ctx.textHeight(ctx.bodyFont())) / 2, 0xFFFFFFFF, 0.95f, name);
        return w;
    }

    static void glass(ImDrawList dl, float x, float y, float w, float h, float r, float alpha) {
        // colour and opacity come from the Widgets settings (default: white at 18 %, border 33 %)
        int fill = TitleScreenModule.glassFill(), border = TitleScreenModule.glassBorder();
        if (behind && !sceneOnly && Glass.ready()) {
            float u = Glass.unit();
            int top = over(0x4A12141C, SoftUi.fade(fill, Math.min(1.6f, alpha))), low = over(0x5C0A0B12, SoftUi.fade(fill, Math.min(1.6f, alpha) * 0.55f));
            Glass.pane(dl, x, y, w, h, r).tint(top, low).lens(Math.min(26 * u, Math.min(w, h) * 0.4f), 46 * u).shadow(26 * u, 0.34f, 8 * u)
                .edge(border).shine(Math.min(1.4f, (border >>> 24) / 60.0f)).alpha(Math.min(1, alpha)).draw();
            return;
        }
        dl.addRectFilled(x, y, x + w, y + h, c(fill, alpha), r);
        if ((border >>> 24) != 0) {
            dl.addRect(x, y, x + w, y + h, c(border, alpha), r, 0, 1.0f);
        }
    }

    /** One see-through colour on top of another (ARGB). */
    static int over(int below, int above) {
        float a = (above >>> 24) / 255.0f, b = (below >>> 24) / 255.0f * (1 - a), sum = a + b;
        if (sum < 0.004f) {
            return 0;
        }
        int out = Math.round(sum * 255) << 24;
        for (int s = 0; s <= 16; s += 8) {
            out |= Math.round(((above >> s & 0xFF) * a + (below >> s & 0xFF) * b) / sum) << s;
        }
        return out;
    }

    static void glassButton(MenuContext ctx, float x, float y, float w, float h, float k, float alpha, String label, boolean on) {
        ImDrawList dl = ctx.bg();
        glass(dl, x, y, w, h, 12 * ctx.scale(), alpha * (1 + k * 0.8f));
        ImFont f = ctx.bodyFont();
        ctx.text(dl, f, x + (w - ctx.textWidth(f, label)) / 2, y + (h - ctx.textHeight(f)) / 2, 0xFFFFFFFF, alpha * (on ? 1 : 0.45f), label);
    }

    static void tile(MenuContext ctx, MenuAction a, float x, float y, float w, float h, String sub, float alpha) {
        ImDrawList dl = ctx.bg();
        float u = ctx.scale();
        float k = control(ctx, a, x, y, w, h, alpha);
        glass(dl, x, y, w, h, 16 * u, alpha * (1 + k * 0.8f));
        float is = 40 * u;
        dl.addRectFilled(x + 16 * u, y + (h - is) / 2, x + 16 * u + is, y + (h + is) / 2, c(0xFFFFFFFF, 0.9f * alpha), 10 * u);
        people(dl, x + 16 * u + is / 2, y + h / 2, is * 0.62f, a == MenuAction.MULTIPLAYER ? 3 : 1, c(0xFFB0302A, alpha), c(0xFFFFFFFF, 0.9f * alpha));
        float tx = x + 16 * u + is + 14 * u;
        ctx.text(dl, ctx.bodyFont(), tx, y + h / 2 - ctx.textHeight(ctx.bodyFont()) - 1 * u, 0xFFFFFFFF, alpha * (ctx.enabled(a) ? 1 : 0.45f), a.label());
        ctx.text(dl, ctx.tagFont(), tx, y + h / 2 + 3 * u, 0xFFFFE6D2, 0.65f * alpha, sub);
    }

    /**
     * Filled person icon(s) centred on (cx, cy), size = icon height: one person (Singleplayer) or three side by side,
     * the middle one in front (Multiplayer). bg is the colour behind, used for the outline between the figures.
     */
    static void people(ImDrawList dl, float cx, float cy, float size, int count, int col, int bg) {
        if (count <= 1) {
            person(dl, cx, cy, size, col, 0, bg);
            return;
        }
        float s = size * 0.78f, off = size * 0.36f;
        person(dl, cx - off, cy + size * 0.04f, s, col, 0, bg);
        person(dl, cx + off, cy + size * 0.04f, s, col, 0, bg);
        person(dl, cx, cy, size, col, size * 0.09f, bg);
    }

    /** Head and rounded shoulders; ring > 0 draws a bg-coloured outline first so the figure stands in front of others. */
    private static void person(ImDrawList dl, float cx, float cy, float size, int col, float ring, int bg) {
        float headR = size * 0.22f, headY = cy - size * 0.22f;
        float bodyR = size * 0.40f, bodyY = cy + size * 0.48f;
        if (ring > 0) {
            dl.addCircleFilled(cx, headY, headR + ring, bg, 24);
            dl.pathClear();
            dl.pathArcTo(cx, bodyY, bodyR + ring, (float) Math.PI, (float) (Math.PI * 2), 24);
            dl.pathFillConvex(bg);
        }
        dl.addCircleFilled(cx, headY, headR, col, 24);
        dl.pathClear();
        dl.pathArcTo(cx, bodyY, bodyR, (float) Math.PI, (float) (Math.PI * 2), 24);
        dl.pathFillConvex(col);
    }

    static void footer(MenuContext ctx, int col, float alpha) {
        ImDrawList dl = ctx.bg();
        ImFont f = TitleKit.tag(ctx);
        float u = ctx.scale(), y = ctx.height() - 14 * u - ctx.textHeight(f);
        ctx.text(dl, f, 16 * u, y, col, alpha, "Caesar Client  ·  Minecraft 1.21.11");
        String r = "Copyright Mojang AB. Do not distribute!";
        ctx.text(dl, f, ctx.width() - 16 * u - ctx.textWidth(f, r), y, col, alpha, r);
    }

    static void edgeDock(MenuContext ctx) {
        if (edgeDockMissing) {
            return;
        }
        try {
            if (edgeDock == null) {
                Class<?> k = Class.forName(MenuContext.class.getPackageName() + ".EdgeDock");
                edgeDock = k.getDeclaredMethod("draw", MenuContext.class);
                edgeDock.setAccessible(true);
            }
            edgeDock.invoke(null, ctx);
        } catch (Throwable e) {
            edgeDockMissing = true;
        }
    }

    /**
     * Connects to a server from a widget. Queued with Minecraft.schedule (method_63588) like the menu's own buttons:
     * execute() ran the screen change right away, inside the ImGui frame of the title screen, and crashed the game.
     */
    static void join(String name, String address) {
        class_310 mc = class_310.method_1551();
        mc.method_63588(() -> {
            try {
                class_437 parent = mc.field_1755;
                class_642.class_8678[] types = class_642.class_8678.values();
                class_642 info = new class_642(name, address, types[types.length - 1]);
                class_412.method_36877(parent, mc, class_639.method_2950(address), info, false, null);
            } catch (Throwable e) {
                // keep the title screen when the address cannot be used
            }
        });
    }

    // ------------------------------------------------------------------ scenery

    static void stars(ImDrawList dl, float w, float h, float t, float u, float alpha) {
        for (float[] s : STARS) {
            float tw = 0.55f + 0.45f * (float) Math.sin(t * s[4] + s[3]);
            dl.addCircleFilled(s[0] * w, s[1] * h, s[2] * u, c(0xFFFFFFFF, alpha * tw * 0.85f), 6);
        }
    }

    static void snow(ImDrawList dl, float w, float h, float t, float u, float alpha) {
        for (float[] f : FLAKES) {
            float layer = f[2], speed = 0.03f + layer * 0.025f;
            float px = (float) (((f[0] + t * 0.004f * (layer + 1)) % 1.0) * w + Math.sin(t * 0.8f + f[3]) * 18 * u);
            float py = (float) (((f[1] + t * speed * f[4]) % 1.0) * (h + 20 * u)) - 10 * u;
            dl.addCircleFilled(px, py, (1.1f + layer * 1.1f) * u, c(0xFFFFFFFF, alpha * (0.45f + layer * 0.2f)), 8);
        }
    }

    static void moon(ImDrawList dl, float x, float y, float r, int col) {
        glow(dl, x, y, r * 4, col, 0.25f);
        dl.addCircleFilled(x, y, r, c(col), 48);
        dl.addCircleFilled(x - r * 0.3f, y - r * 0.15f, r * 0.18f, c(0xFFD9DCEB, 0.7f), 16);
        dl.addCircleFilled(x + r * 0.25f, y + r * 0.3f, r * 0.12f, c(0xFFD9DCEB, 0.6f), 16);
    }

    static void glow(ImDrawList dl, float x, float y, float r, int col, float alpha) {
        for (int i = 12; i >= 1; i--) {
            float k = i / 12f;
            dl.addCircleFilled(x, y, r * k, c(col, alpha * 0.14f * (1 - k * 0.7f)), 48);
        }
    }

    static void vignette(ImDrawList dl, float w, float h, float a) {
        int e = c(0xFF000000, a), z = c(0xFF000000, 0);
        float bw = w * 0.25f, bh = h * 0.3f;
        dl.addRectFilledMultiColor(0, 0, bw, h, e, z, z, e);
        dl.addRectFilledMultiColor(w - bw, 0, w, h, z, e, e, z);
        dl.addRectFilledMultiColor(0, h - bh, w, h, z, z, e, e);
        dl.addRectFilledMultiColor(0, 0, w, bh * 0.6f, e, e, z, z);
    }

    /** Hilly silhouette from base up to amp high, filled down to bottom. */
    static void ridge(ImDrawList dl, float w, float base, float amp, float scale, int seed, float shift, int col, float bottom) {
        int n = 120;
        int cc = c(col);
        for (int i = 0; i < n; i++) {
            float x0 = w * i / n - 2, x1 = w * (i + 1) / n + 2;
            float y0 = base - amp * noise((x0 - shift) / scale, seed), y1 = base - amp * noise((x1 - shift) / scale, seed);
            dl.addQuadFilled(x0, y0, x1, y1, x1, bottom, x0, bottom, cc);
        }
    }

    static float noise(float x, int seed) {
        double v = Math.sin(x * 1.0 + seed * 1.7) * 0.5 + Math.sin(x * 2.3 + seed * 0.9) * 0.3 + Math.sin(x * 5.1 + seed * 2.3) * 0.2;
        return (float) (0.5 + 0.5 * v);
    }

    static void snowGround(ImDrawList dl, float w, float y, float h, float u, float shift) {
        ridge(dl, w, y + 6 * u, 14 * u, 240 * u, 21, shift, 0xFFD5DCEC, y + 40 * u);
        dl.addRectFilledMultiColor(0, y + 20 * u, w, h, c(0xFFD5DCEC), c(0xFFD5DCEC), c(0xFF8592B2), c(0xFF8592B2));
    }

    /** Temple with steps, columns, entablature and pediment; base is the ground line. */
    static void temple(ImDrawList dl, float cx, float base, float W, float H, float t, int stone, int shade, boolean snow, int glow) {
        float stepH = H * 0.045f;
        for (int i = 0; i < 3; i++) {
            float sw = W * (1.0f - i * 0.04f);
            dl.addRectFilled(cx - sw / 2, base - stepH * (i + 1), cx + sw / 2, base - stepH * i, c(mix(stone, shade, 0.25f + i * 0.1f)));
            if (snow) {
                dl.addRectFilled(cx - sw / 2, base - stepH * (i + 1) - 2, cx + sw / 2, base - stepH * (i + 1) + stepH * 0.3f, c(0xFFF3F6FF, 0.9f));
            }
        }
        float yS = base - stepH * 3, colH = H * 0.55f, yE = yS - colH;
        float inner = W * 0.88f;
        if ((glow >>> 24) != 0) {
            float flick = 0.85f + 0.15f * (float) (Math.sin(t * 7.1) * Math.sin(t * 3.3 + 1));
            dl.addRectFilledMultiColor(cx - inner / 2, yE, cx + inner / 2, yS, c(glow, 0.55f * flick), c(glow, 0.55f * flick), c(0xFFFFD27A, 0.9f * flick), c(0xFFFFD27A, 0.9f * flick));
        } else {
            dl.addRectFilled(cx - inner / 2, yE, cx + inner / 2, yS, c(mix(shade, 0xFF000000, 0.35f)));
        }
        int cols = 6;
        float cw = W * 0.07f;
        for (int i = 0; i < cols; i++) {
            float x = cx - inner / 2 + (inner - cw) * i / (cols - 1);
            dl.addRectFilled(x, yE, x + cw, yS, c(stone));
            dl.addRectFilled(x + cw * 0.62f, yE, x + cw, yS, c(shade, 0.75f));
            dl.addLine(x + cw * 0.3f, yE + 4, x + cw * 0.3f, yS - 4, c(shade, 0.5f), 1.0f);
            dl.addRectFilled(x - cw * 0.18f, yE - H * 0.025f, x + cw * 1.18f, yE, c(mix(stone, shade, 0.2f)));
            dl.addRectFilled(x - cw * 0.12f, yS - H * 0.02f, x + cw * 1.12f, yS, c(mix(stone, shade, 0.3f)));
        }
        float eTop = yE - H * 0.025f - H * 0.1f, ew = W * 0.96f;
        dl.addRectFilled(cx - ew / 2, eTop, cx + ew / 2, yE - H * 0.025f, c(stone));
        dl.addRectFilled(cx - ew / 2, eTop + H * 0.065f, cx + ew / 2, yE - H * 0.025f, c(shade, 0.5f));
        float pTop = eTop - H * 0.2f;
        dl.addTriangleFilled(cx - ew / 2 - W * 0.01f, eTop, cx + ew / 2 + W * 0.01f, eTop, cx, pTop, c(mix(stone, shade, 0.15f)));
        dl.addTriangleFilled(cx - ew * 0.4f, eTop - H * 0.02f, cx + ew * 0.4f, eTop - H * 0.02f, cx, pTop + H * 0.05f, c(shade, 0.55f));
        if (snow) {
            float sh = H * 0.035f;
            dl.addQuadFilled(cx - ew / 2 - W * 0.015f, eTop + 2, cx, pTop - 2, cx, pTop + sh, cx - ew / 2 + W * 0.03f, eTop + sh * 0.3f, c(0xFFF3F6FF));
            dl.addQuadFilled(cx, pTop - 2, cx + ew / 2 + W * 0.015f, eTop + 2, cx + ew / 2 - W * 0.03f, eTop + sh * 0.3f, cx, pTop + sh, c(0xFFF3F6FF));
        }
    }

    static void cypress(ImDrawList dl, float x, float base, float h, float w, int col, int snowCol) {
        int cc = c(col);
        dl.pathClear();
        for (int i = 0; i <= 20; i++) {
            double a = Math.PI * i / 20.0;
            float px = x + (float) Math.sin(a) * w / 2 * (float) Math.pow(Math.sin(a * 0.5 + 0.3), 0.5);
            float py = base - h + (float) (1 - Math.cos(a)) / 2 * h;
            dl.pathLineTo(px, py);
        }
        for (int i = 20; i >= 0; i--) {
            double a = Math.PI * i / 20.0;
            float px = x - (float) Math.sin(a) * w / 2 * (float) Math.pow(Math.sin(a * 0.5 + 0.3), 0.5);
            float py = base - h + (float) (1 - Math.cos(a)) / 2 * h;
            dl.pathLineTo(px, py);
        }
        dl.pathFillConvex(cc);
        if ((snowCol >>> 24) != 0) {
            dl.addTriangleFilled(x - w * 0.18f, base - h * 0.75f, x + w * 0.18f, base - h * 0.75f, x, base - h, c(snowCol));
        }
    }

    static void pine(ImDrawList dl, float x, float base, float h, int col) {
        dl.addRectFilled(x - h * 0.03f, base - h * 0.12f, x + h * 0.03f, base, c(0xFF1A1210));
        for (int i = 0; i < 4; i++) {
            float top = base - h + i * h * 0.2f, bot = top + h * 0.38f, hw = h * (0.16f + i * 0.07f);
            dl.addTriangleFilled(x - hw, bot, x + hw, bot, x, top, c(col));
            dl.addTriangleFilled(x - hw * 0.55f, top + h * 0.2f, x + hw * 0.2f, top + h * 0.17f, x, top, c(0xFFE8EDF8, 0.85f));
            dl.addQuadFilled(x - hw, bot, x - hw * 0.2f, bot - h * 0.03f, x + hw * 0.4f, bot - h * 0.02f, x + hw, bot, c(0xFFE8EDF8, 0.7f));
        }
    }

    static void torch(ImDrawList dl, float x, float base, float h, float t, float u) {
        dl.addRectFilled(x - 3 * u, base - h, x + 3 * u, base, c(0xFF3A2A1C));
        dl.addRectFilled(x - 7 * u, base - h - 6 * u, x + 7 * u, base - h, c(0xFF5A4028));
        float f = 0.8f + 0.2f * (float) (Math.sin(t * 13 + x) * Math.sin(t * 7.3));
        float fy = base - h - 14 * u;
        glow(dl, x, fy, 90 * u * f, 0xFFFFA43C, 0.55f);
        dl.addCircleFilled(x, fy, 9 * u * f, c(0xFFFF7A1A, 0.9f), 16);
        dl.addCircleFilled(x, fy - 5 * u * f, 6 * u * f, c(0xFFFFC44A, 0.95f), 16);
        dl.addCircleFilled(x, fy - 1 * u, 3.5f * u, c(0xFFFFF2C0), 12);
    }

    static void villaHouse(ImDrawList dl, float cx, float base, float W, float H, float t) {
        float wall = H * 0.62f;
        dl.addRectFilled(cx - W / 2, base - wall, cx + W / 2, base, c(0xFF3B2238));
        dl.addRectFilled(cx - W * 0.2f, base - wall - H * 0.3f, cx + W * 0.25f, base - wall, c(0xFF432742));
        dl.addTriangleFilled(cx - W / 2 - 10, base - wall, cx + W / 2 + 10, base - wall, cx - W * 0.1f, base - wall - H * 0.18f, c(0xFF5A2430));
        dl.addTriangleFilled(cx - W * 0.24f, base - wall - H * 0.3f, cx + W * 0.29f, base - wall - H * 0.3f, cx + W * 0.02f, base - wall - H * 0.45f, c(0xFF6A2A36));
        float flick = 0.9f + 0.1f * (float) Math.sin(t * 5);
        for (int i = 0; i < 5; i++) {
            float x = cx - W * 0.42f + i * W * 0.19f;
            dl.addRectFilled(x, base - wall * 0.7f, x + W * 0.07f, base - wall * 0.3f, c(0xFFFFC27A, 0.9f * flick), 3);
        }
        for (int i = 0; i < 2; i++) {
            float x = cx - W * 0.12f + i * W * 0.2f;
            dl.addRectFilled(x, base - wall - H * 0.24f, x + W * 0.06f, base - wall - H * 0.06f, c(0xFFFFC27A, 0.85f * flick), 3);
        }
    }

    static void island(ImDrawList dl, float cx, float base, float W, float H) {
        dl.pathClear();
        for (int i = 0; i <= 32; i++) {
            double a = Math.PI * i / 32.0;
            dl.pathLineTo(cx - (float) Math.cos(a) * W / 2, base - (float) Math.pow(Math.sin(a), 0.6) * H);
        }
        dl.pathFillConvex(c(0xFF5E8F3A));
        dl.addRectFilledMultiColor(cx - W / 2 - 20, base - 6, cx + W / 2 + 20, base + 10, c(0xFFE9D7A6), c(0xFFE9D7A6), c(0x00E9D7A6), c(0x00E9D7A6));
        dl.addRectFilled(cx - W / 2 - 10, base - 10, cx + W / 2 + 10, base, c(0xFFEADBB0), 6);
    }

    static void ring(ImDrawList dl, float cx, float cy, float rx, float ry, int abgr, float th) {
        dl.pathClear();
        for (int i = 0; i <= 48; i++) {
            double a = Math.PI * 2 * i / 48;
            dl.pathLineTo(cx + (float) Math.cos(a) * rx, cy + (float) Math.sin(a) * ry);
        }
        dl.pathStroke(abgr, 0, th);
    }

    static void cloud(ImDrawList dl, float x, float y, float w, int col) {
        float r = w * 0.22f;
        int cc = c(col, 0.92f);
        dl.addCircleFilled(x + w * 0.25f, y, r, cc, 24);
        dl.addCircleFilled(x + w * 0.5f, y - r * 0.5f, r * 1.25f, cc, 24);
        dl.addCircleFilled(x + w * 0.75f, y, r, cc, 24);
        dl.addRectFilled(x + w * 0.2f, y, x + w * 0.8f, y + r, cc, r);
    }

    static void galley(ImDrawList dl, float x, float y, float s, float t) {
        float bob = (float) Math.sin(t * 1.6) * 3 * s;
        y += bob;
        dl.addQuadFilled(x - 90 * s, y - 16 * s, x + 100 * s, y - 16 * s, x + 75 * s, y + 8 * s, x - 70 * s, y + 8 * s, c(0xFF5A3A1E));
        dl.addRectFilled(x - 80 * s, y - 20 * s, x + 90 * s, y - 15 * s, c(0xFFC9A24A));
        for (int i = 0; i < 9; i++) {
            float ox = x - 60 * s + i * 15 * s, sw = (float) Math.sin(t * 2.5 + i * 0.4) * 6 * s;
            dl.addLine(ox, y, ox - 10 * s + sw, y + 22 * s, c(0xFF3A2614), Math.max(1, 1.5f * s));
        }
        dl.addLine(x, y - 16 * s, x, y - 100 * s, c(0xFF3A2614), Math.max(1, 3 * s));
        dl.addQuadFilled(x - 42 * s, y - 92 * s, x + 42 * s, y - 92 * s, x + 46 * s, y - 34 * s, x - 46 * s, y - 34 * s, c(0xFFB0202C));
        dl.addCircle(x, y - 63 * s, 14 * s, c(0xFFE8C36A), 24, Math.max(1, 2.5f * s));
    }

    static void gull(ImDrawList dl, float x, float y, float s, float t) {
        float flap = (float) Math.sin(t * 6) * 0.4f * s;
        dl.addLine(x - s, y - flap, x, y, c(0xFF2A3040, 0.8f), Math.max(1, s * 0.25f));
        dl.addLine(x, y, x + s, y - flap, c(0xFF2A3040, 0.8f), Math.max(1, s * 0.25f));
    }

    static void grad(ImDrawList dl, float x0, float y0, float x1, float y1, int top, int bottom) {
        dl.addRectFilledMultiColor(x0, y0, x1, y1, c(top), c(top), c(bottom), c(bottom));
    }

    // ------------------------------------------------------------------ images and colours

    static final Map<String, ThemeImages.Texture> REMOTE = new HashMap<>();
    static final Map<String, byte[]> LOADED = new java.util.concurrent.ConcurrentHashMap<>();
    static final java.util.Set<String> STARTED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * The player's own skin as a face ("avatar") or full body ("body") picture, from the public mc-heads.net renderer
     * (only the player's UUID is sent). Loaded once in the background; null until it is there or when offline.
     */
    static ThemeImages.Texture remote(String kind, int size) {
        java.util.UUID id;
        try {
            id = class_310.method_1551().method_1548().method_44717();
        } catch (Throwable e) {
            return null;
        }
        if (id == null) {
            return null;
        }
        String key = kind + "/" + id + "/" + size;
        ThemeImages.Texture t = REMOTE.get(key);
        if (t != null) {
            return t;
        }
        byte[] bytes = LOADED.remove(key);
        if (bytes != null) {
            try {
                t = ThemeImages.decode(bytes, "skin " + kind, kind.equals("avatar"));
            } catch (Throwable e) {
                t = null;
            }
            REMOTE.put(key, t);
            return t;
        }
        if (STARTED.add(key)) {
            Thread th = new Thread(() -> {
                try {
                    java.net.http.HttpClient http = java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(6)).build();
                    java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://mc-heads.net/" + key))
                        .timeout(java.time.Duration.ofSeconds(10)).header("User-Agent", "CaesarClient").build();
                    java.net.http.HttpResponse<byte[]> res = http.send(req, java.net.http.HttpResponse.BodyHandlers.ofByteArray());
                    if (res.statusCode() == 200 && res.body().length > 0) {
                        LOADED.put(key, res.body());
                    }
                } catch (Throwable ignored) {
                }
            }, "Caesar title skin");
            th.setDaemon(true);
            th.start();
        }
        return null;
    }

    static void logo(ImDrawList dl, String name, float x, float y, float w, float h, float alpha) {
        logo(dl, name, x, y, w, h, alpha, 0xFFFFFFFF);
    }

    static void logo(ImDrawList dl, String name, float x, float y, float w, float h, float alpha, int tint) {
        ThemeImages.Texture t = tex(name);
        if (t == null || alpha <= 0.01f) {
            return;
        }
        dl.addImage(t.id(), x, y, x + w, y + h, 0, 0, 1, 1, c(tint, alpha));
    }

    /** A bundled picture under assets/caesar/textures/gui/ ("name" = name.png, or a path with its extension). */
    static ThemeImages.Texture tex(String name) {
        ThemeImages.Texture t = LOGOS.get(name);
        if (t == null && !LOGOS.containsKey(name)) {
            String file = name.contains(".") ? name : name + ".png";
            try (java.io.InputStream in = TitleScreens.class.getResourceAsStream("/assets/caesar/textures/gui/" + file)) {
                t = in == null ? null : ThemeImages.decode(in.readAllBytes(), "title " + name, false);
            } catch (Throwable e) {
                t = null;
            }
            LOGOS.put(name, t);
        }
        return t;
    }

    /** Picture drawn into any four corners (rotation, shear), corners clockwise from the top left. */
    static void quad(ImDrawList dl, ThemeImages.Texture t, float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, int abgr) {
        if (t != null) {
            dl.addImageQuad(t.id(), x1, y1, x2, y2, x3, y3, x4, y4, 0, 0, 1, 0, 1, 1, 0, 1, abgr);
        }
    }

    /** Picture rotated by angle (radians) around its centre. */
    static void rotated(ImDrawList dl, ThemeImages.Texture t, float cx, float cy, float w, float h, float angle, int abgr) {
        float cs = (float) Math.cos(angle), sn = (float) Math.sin(angle), hw = w / 2, hh = h / 2;
        quad(dl, t, cx + (-hw * cs + hh * sn), cy + (-hw * sn - hh * cs), cx + (hw * cs + hh * sn), cy + (hw * sn - hh * cs),
            cx + (hw * cs - hh * sn), cy + (hw * sn + hh * cs), cx + (-hw * cs - hh * sn), cy + (-hw * sn + hh * cs), abgr);
    }

    /** Picture filling the screen (cover), zoomed by zoom and shifted by dx/dy. */
    static void cover(ImDrawList dl, ThemeImages.Texture t, float w, float h, float zoom, float dx, float dy, int abgr) {
        if (t == null) {
            return;
        }
        float aspect = (float) t.height() / Math.max(1, t.width());
        float iw = Math.max(w, h / Math.max(0.01f, aspect)) * zoom, ih = iw * aspect;
        float x = (w - iw) / 2 + dx, y = (h - ih) / 2 + dy;
        dl.addImage(t.id(), x, y, x + iw, y + ih, 0, 0, 1, 1, abgr);
        if (tinting && (abgr >>> 24) == 0xFF) {
            // pictures only take a multiplied tint, so a light wash of the palette colour goes on top
            int wash = TitlePalette.wash(palette);
            boolean was = tinting;
            tinting = false;
            dl.addRectFilled(0, 0, w, h, c(wash, 0.30f));
            tinting = was;
        }
    }

    /** ARGB to ImGui's ABGR, with the alpha scaled. */
    static int c(int argb, float alpha) {
        if (tinting) {
            argb = TitlePalette.map(argb, palette);
        }
        int a = Math.round((argb >>> 24) * Math.max(0.0f, Math.min(1.0f, alpha)));
        return a << 24 | (argb & 0xFF) << 16 | (argb & 0xFF00) | (argb >> 16 & 0xFF);
    }

    static int c(int argb) {
        return c(argb, 1.0f);
    }

    static int mix(int from, int to, float k) {
        k = Math.max(0.0f, Math.min(1.0f, k));
        int a = Math.round((from >>> 24) + ((to >>> 24) - (from >>> 24)) * k);
        int r = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * k);
        int g = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * k);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k);
        return a << 24 | r << 16 | g << 8 | b;
    }
}
