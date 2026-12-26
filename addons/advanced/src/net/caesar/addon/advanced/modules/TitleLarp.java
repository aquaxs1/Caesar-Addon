package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import net.anubis.client.gui.mainmenu.MenuAction;
import net.anubis.client.gui.mainmenu.MenuContext;

/**
 * Title screen "Larp Nebula": the layout of the Larp Client title screen. A "Press to enter" gate over a dark nebula,
 * then the logo anticipates, slides into a lockup beside the wordmark (which slides out from behind it) and the plain
 * text navigation staggers in: centred labels with a thin selection marker, no buttons.
 * The nebula is a CPU port of Larp's menu/nebula.fsh (same fbm domain warp, same colours, 47 % over #0a0e14) evaluated
 * on a coarse vertex grid and drawn as colour-interpolated quads. Pointer parallax uses MenuContext.lookX/lookY
 * (assumed -1..1; the shader's own pointer scale was not readable from the jar).
 * Update popup and Minecraft-account switcher text of the original are reduced to the Accounts link.
 */
final class TitleLarp {
    // ImGuiKey values of imgui-java 1.90.0 (the client's own widgets test 525 and 627 for Enter)
    private static final int KEY_SPACE = 524, KEY_ENTER = 525, KEY_KP_ENTER = 627;
    private static final float ENTRANCE = 1.6f;
    private static final int BG = 0xFF0A0E14, TEXT = 0xFFE8EEF8, TEXT_DIM = 0xFF8FA3BF, ACCENT = 0xFF6FB6E8;
    private static boolean entered;
    private static float enterAt = -1.0f;
    private static float lastTime = -1.0f;

    private TitleLarp() {
    }

    static void render(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), u = ctx.scale(), t = ctx.time();
        if (t < lastTime) {
            // the title screen was opened again in this session: gate already passed
            enterAt = entered ? t - 10.0f : -1.0f;
        }
        lastTime = t;
        if (!entered && !TitleScreenModule.larpGate()) {
            entered = true;
            enterAt = t;
        }
        boolean press = ImGui.isKeyPressed(KEY_ENTER, false) || ImGui.isKeyPressed(KEY_KP_ENTER, false)
            || ImGui.isKeyPressed(KEY_SPACE, false) || ctx.clicked();
        if (press) {
            if (!entered) {
                entered = true;
                enterAt = t;
            } else if (t - enterAt < ENTRANCE) {
                enterAt = t - ENTRANCE;
            }
        }
        float e = entered ? t - enterAt : -1.0f;
        scene(ctx, dl, w, h, u, t);
        TitleScreens.sceneDone();
        lockup(ctx, dl, w, h, u, t, e);
        if (e >= 0.0f) {
            navigation(ctx, w, h, u, e);
        }
        TitleScreens.footer(ctx, 0xFF8FA3BF, 0.5f);
    }

    /** Background only, for the menus (TitleBackdrop). */
    static void backdrop(MenuContext ctx) {
        scene(ctx, ctx.bg(), ctx.width(), ctx.height(), ctx.scale(), ctx.time());
        TitleScreens.sceneDone();
    }

    // ------------------------------------------------------------------ background

    private static void scene(MenuContext ctx, ImDrawList dl, float w, float h, float u, float t) {
        switch (TitleScreenModule.larpScene()) {
            case TitleScreenModule.SCENE_NONE -> dl.addRectFilled(0, 0, w, h, TitleScreens.c(BG));
            case TitleScreenModule.SCENE_GRADIENT -> TitleScreens.grad(dl, 0, 0, w, h, 0xFF0F1A2B, 0xFF070A10);
            case TitleScreenModule.SCENE_AURORA -> {
                TitleScreens.grad(dl, 0, 0, w, h, 0xFF070B14, 0xFF0A0E14);
                TitleKit.aurora(dl, w, h, t, u, 0xFF3CFFB4, 0xFF4F8CFF);
            }
            case TitleScreenModule.SCENE_WAVES -> waves(dl, w, h, u, t);
            default -> nebula(ctx, dl, w, h, u, t);
        }
        TitleScreens.vignette(dl, w, h, 0.45f);
    }

    /** Larp's nebula.fsh on a grid: row-by-row vertex colours, one multi-colour quad per cell. */
    private static void nebula(MenuContext ctx, ImDrawList dl, float w, float h, float u, float t) {
        float cell = Math.max(36.0f, 52.0f * u);
        int cols = (int) Math.ceil(w / cell), rows = (int) Math.ceil(h / cell);
        int[] top = new int[cols + 1], bottom = new int[cols + 1];
        float time = t * 0.025f, px = ctx.lookX(), py = -ctx.lookY();
        for (int i = 0; i <= cols; i++) {
            top[i] = nebulaColor(i * cell, 0.0f, w, h, time, px, py);
        }
        for (int j = 0; j < rows; j++) {
            float y0 = j * cell, y1 = Math.min(h, (j + 1) * cell);
            for (int i = 0; i <= cols; i++) {
                bottom[i] = nebulaColor(i * cell, y1, w, h, time, px, py);
            }
            for (int i = 0; i < cols; i++) {
                float x0 = i * cell, x1 = Math.min(w, (i + 1) * cell);
                dl.addRectFilledMultiColor(x0, y0, x1, y1, top[i], top[i + 1], bottom[i + 1], bottom[i]);
            }
            int[] swap = top;
            top = bottom;
            bottom = swap;
        }
    }

    /** One fragment of nebula.fsh; screenY grows downwards, the shader's gl_FragCoord.y grows upwards. Returns ImGui ABGR. */
    private static int nebulaColor(float screenX, float screenY, float w, float h, float t, float pointerX, float pointerY) {
        float fx = screenX, fy = h - screenY;
        float uvx = fx / w;
        float ppx = (fx - 0.5f * w) / h * 3.0f + pointerX * 0.09f;
        float ppy = (fy - 0.5f * h) / h * 3.0f + pointerY * 0.09f;
        float qx = fbm(ppx + t, ppy - t * 0.4f);
        float qy = fbm(ppx + 4.2f, ppy - t * 0.7f);
        float rx = fbm(ppx + 3.1f * qx + 1.7f, ppy + 3.1f * qy + t * 0.6f);
        float ry = fbm(ppx + 3.3f * qx + 8.3f, ppy + 3.3f * qy - t * 0.45f);
        float f = fbm(ppx + 3.6f * rx, ppy + 3.6f * ry);
        float bandArg = (ppy - 0.42f * (float) Math.sin(ppx * 1.4f + t) - 0.12f) * 0.9f;
        float band = (float) Math.exp(-bandArg * bandArg);
        float mist = smooth(0.25f, 0.78f, f) * band;
        float wisps = (float) Math.pow(Math.max(0.0f, 1.0f - Math.abs(f - 0.53f) * 5.2f), 5.0) * smooth(0.34f, 0.8f, rx) * band;
        float q3 = qx * qx * qx;
        float cr = 0.006f + 0.025f * mist + 0.07f * wisps * 0.72f + 0.025f * q3;
        float cg = 0.018f + 0.12f * mist + 0.30f * wisps * 0.72f + 0.08f * q3;
        float cb = 0.04f + 0.27f * mist + 0.43f * wisps * 0.72f + 0.17f * q3;
        float shade = 0.62f + (1.0f - 0.62f) * smooth(0.05f, 0.8f, Math.abs(uvx - 0.46f) * 1.7f);
        cr *= shade;
        cg *= shade;
        cb *= shade;
        // "The homepage displays the nebula canvas at 47% over #0a0e14."
        cr = 10.0f / 255.0f + (cr - 10.0f / 255.0f) * 0.47f;
        cg = 14.0f / 255.0f + (cg - 14.0f / 255.0f) * 0.47f;
        cb = 20.0f / 255.0f + (cb - 20.0f / 255.0f) * 0.47f;
        int abgr = 0xFF000000 | channel(cb) << 16 | channel(cg) << 8 | channel(cr);
        return TitleScreens.tinting ? TitlePalette.mapAbgr(abgr, TitleScreens.palette) : abgr;
    }

    private static int channel(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255.0f)));
    }

    private static float smooth(float a, float b, float x) {
        float k = Math.max(0.0f, Math.min(1.0f, (x - a) / (b - a)));
        return k * k * (3.0f - 2.0f * k);
    }

    private static float hash(float x, float y) {
        double s = Math.sin(x * 127.1f + y * 311.7f) * 43758.5453;
        return (float) (s - Math.floor(s));
    }

    private static float noise(float x, float y) {
        float ix = (float) Math.floor(x), iy = (float) Math.floor(y);
        float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3.0f - 2.0f * fx);
        fy = fy * fy * (3.0f - 2.0f * fy);
        float a = hash(ix, iy), b = hash(ix + 1, iy), c = hash(ix, iy + 1), d = hash(ix + 1, iy + 1);
        float top = a + (b - a) * fx, bot = c + (d - c) * fx;
        return top + (bot - top) * fy;
    }

    private static float fbm(float x, float y) {
        float v = 0.0f, a = 0.5f;
        for (int i = 0; i < 5; i++) {
            v += a * noise(x, y);
            float nx = (0.8f * x + 0.6f * y) * 2.03f + 2.1f;
            float ny = (-0.6f * x + 0.8f * y) * 2.03f + 2.1f;
            x = nx;
            y = ny;
            a *= 0.5f;
        }
        return v;
    }

    private static void waves(ImDrawList dl, float w, float h, float u, float t) {
        TitleScreens.grad(dl, 0, 0, w, h, 0xFF08111F, 0xFF0A0E14);
        int[] tints = {0xFF2F6FB0, 0xFF3C9DB8, 0xFF5B7FD0};
        float step = Math.max(6.0f, 8.0f * u);
        for (int layer = 0; layer < tints.length; layer++) {
            float base = h * (0.55f + layer * 0.12f), amp = (26 - layer * 5) * u;
            int top = TitleScreens.c(tints[layer], 0.22f), none = TitleScreens.c(tints[layer], 0.0f);
            for (float x = 0; x < w; x += step) {
                float y0 = base + amp * (float) Math.sin(x * 0.006f / Math.max(0.5f, u) + t * (0.35f + layer * 0.12f) + layer * 1.7f);
                float y1 = base + amp * (float) Math.sin((x + step) * 0.006f / Math.max(0.5f, u) + t * (0.35f + layer * 0.12f) + layer * 1.7f);
                dl.addRectFilledMultiColor(x, Math.min(y0, y1), x + step, h, top, top, none, none);
            }
        }
    }

    // ------------------------------------------------------------------ lockup and gate

    private static void lockup(MenuContext ctx, ImDrawList dl, float w, float h, float u, float t, float e) {
        float cx = w / 2;
        float markS = 92 * u, wordW = 300 * u, wordH = wordW * 160.0f / 441.0f, gap = 18 * u;
        float lockW = markS + gap + wordW;
        float lockX = cx - lockW / 2, lockY = h * 0.5f - 210 * u;
        float gateS = 132 * u, gateX = cx - gateS / 2, gateY = h * 0.5f - 30 * u - gateS / 2;
        float breathe = 1.0f + 0.03f * (float) Math.sin(t * 1.6f);
        if (e < 0.0f) {
            float s = gateS * breathe;
            TitleScreens.glow(dl, cx, gateY + gateS / 2, gateS * 1.5f, ACCENT, 0.10f + 0.04f * (float) Math.sin(t * 1.6f));
            TitleScreens.logo(dl, "caesar_mark", cx - s / 2, gateY + gateS / 2 - s / 2, s, s, ctx.intro(0.1f));
            String go = "Press to enter";
            ImFont f = ctx.bodyFont();
            float pulse = 0.55f + 0.35f * (float) Math.sin(t * 2.2f);
            ctx.text(dl, f, cx - ctx.textWidth(f, go) / 2, gateY + gateS + 30 * u, TEXT, pulse * ctx.intro(0.4f), go);
            String hint = "Enter  \u00b7  Space  \u00b7  Click";
            ctx.text(dl, ctx.tagFont(), cx - ctx.textWidth(ctx.tagFont(), hint) / 2, gateY + gateS + 30 * u + ctx.textHeight(f) + 8 * u, TEXT_DIM, 0.6f * ctx.intro(0.5f), hint);
            return;
        }
        // anticipation, then the coin rises and hands over to the wordmark: only one logo stays (the wordmark carries the eagle)
        float anticipation = 1.0f - 0.10f * bump(e / 0.35f);
        float travel = ease((e - 0.35f) / 0.8f);
        float size = (gateS + (markS - gateS) * travel) * anticipation;
        float mx = cx - size / 2;
        float my = gateY + (lockY - gateY) * travel + (gateS + (markS - gateS) * travel - size) / 2;
        float slide = ease((e - 0.7f) / 0.7f);
        if (slide < 1.0f) {
            TitleScreens.logo(dl, "caesar_mark", mx, my, size, size, 1.0f - slide);
        }
        if (slide > 0.0f) {
            float big = 1.25f, ww = wordW * big * (0.9f + 0.1f * slide), wh = ww * 160.0f / 441.0f;
            TitleScreens.logo(dl, "caesar_wordmark", cx - ww / 2, lockY + markS / 2 - wh / 2 + (1 - slide) * 8 * u, ww, wh, slide);
        }
    }

    /** 0 -> 1 -> 0 over x in 0..1 (anticipation dip), zero outside. */
    private static float bump(float x) {
        if (x <= 0.0f || x >= 1.0f) {
            return 0.0f;
        }
        return (float) Math.sin(x * Math.PI);
    }

    private static float ease(float x) {
        float k = Math.max(0.0f, Math.min(1.0f, x));
        float inv = 1.0f - k;
        return 1.0f - inv * inv * inv;
    }

    // ------------------------------------------------------------------ text navigation

    private static void navigation(MenuContext ctx, float w, float h, float u, float e) {
        ImDrawList dl = ctx.bg();
        float cx = w / 2, markS = 92 * u, lockY = h * 0.5f - 210 * u;
        float y = lockY + markS + 64 * u, rowH = 46 * u;
        MenuAction[] items = {MenuAction.SINGLEPLAYER, MenuAction.MULTIPLAYER, MenuAction.OPTIONS, TitleKit.clientMenu(), MenuAction.QUIT};
        ImFont f = ctx.bodyFont();
        for (int i = 0; i < items.length; i++) {
            float a = smooth(0.0f, 1.0f, (e - 1.0f - i * 0.08f) / 0.45f);
            if (a <= 0.0f) {
                y += rowH;
                continue;
            }
            MenuAction act = items[i];
            String label = act.label();
            float tw = ctx.textWidth(f, label), bw = tw + 120 * u;
            float k = TitleScreens.control(ctx, act, cx - bw / 2, y + (1 - a) * 10 * u, bw, rowH - 6 * u, a);
            boolean on = ctx.enabled(act);
            int col = TitleScreens.mix(TEXT_DIM, 0xFFFFFFFF, k);
            float ty = y + (1 - a) * 10 * u + (rowH - 6 * u - ctx.textHeight(f)) / 2;
            ctx.text(dl, f, cx - tw / 2, ty, col, a * (on ? 1.0f : 0.45f), label);
            if (k > 0.02f && on) {
                // subtle selection markers: two short bars that grow outwards
                float len = 16 * u * k, my = ty + ctx.textHeight(f) / 2, off = 14 * u;
                int mc = TitleScreens.c(ACCENT, a * k);
                dl.addLine(cx - tw / 2 - off - len, my, cx - tw / 2 - off, my, mc, Math.max(1.0f, 1.6f * u));
                dl.addLine(cx + tw / 2 + off, my, cx + tw / 2 + off + len, my, mc, Math.max(1.0f, 1.6f * u));
            }
            y += rowH;
        }
        if (ctx.accountsAvailable()) {
            float a = smooth(0.0f, 1.0f, (e - 1.5f) / 0.5f);
            String s = "Switch Microsoft account: " + ctx.displayName();
            ImFont tf = ctx.tagFont();
            float tw = ctx.textWidth(tf, s), ay = h - 56 * u;
            float k = TitleScreens.control(ctx, MenuAction.ACCOUNTS, cx - tw / 2 - 12 * u, ay - 6 * u, tw + 24 * u, ctx.textHeight(tf) + 12 * u, a);
            ctx.text(dl, tf, cx - tw / 2, ay, TitleScreens.mix(TEXT_DIM, 0xFFFFFFFF, k), a * 0.9f, s);
        }
    }
}
