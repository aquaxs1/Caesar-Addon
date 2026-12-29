package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import java.util.ArrayList;
import java.util.List;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.gui.mainmenu.MenuAction;
import net.anubis.client.gui.mainmenu.MenuContext;

/**
 * Title screen "Liquid Glass": an animated background (LiveScenes), the wordmark and one glass dock with everything there
 * is to open. A light follows the mouse from tile to tile, the icon under it grows, a click sends a ring through the glass.
 * Below the dock: go on in the last world, and the account.
 */
public final class TitleLiquid {
    /** action null = join DonutSMP. */
    private record Tile(String icon, String label, MenuAction action) {
    }

    private static final Spring LEFT = new Spring(0), RIGHT = new Spring(0), RISE = new Spring(0), DROP = new Spring(0);
    private static final String DONUT = "donutsmp.net";
    private static float lastTime = -1, ringX, ringY, ringAt = -10;
    private static boolean placed;

    private TitleLiquid() {
    }

    // ---- the client's own cards on the title screen ----

    public static boolean on() {
        return TitleScreenModule.LIQUID.equals(TitleScreenModule.style());
    }

    /** Boxes of the client's Discord card: the big one becomes a pane of glass, shadow and stripe are left out. */
    public static boolean card(ImDrawList dl, float x1, float y1, float x2, float y2, int col, float r) {
        if (!on()) {
            return false;
        }
        float w = x2 - x1, h = y2 - y1, u = Glass.unit();
        if ((col & 0xFFFFFF) != 0 && w > h) {
            Glass.pane(dl, x1, y1, w, h, Math.min(h / 2, 18 * u)).lens(12 * u, 26 * u).shadow(26 * u, 0.36f, 8 * u).alpha((col >>> 24) / 240.0f).draw();
        }
        return true;
    }

    /** The client's dock at the right edge: glass that is only round on its left side. */
    public static boolean edge(ImDrawList dl, float x1, float y1, float x2, float y2, int col) {
        if (!on()) {
            return false;
        }
        float u = Glass.unit();
        Glass.pane(dl, x1, y1, x2 - x1 + 30 * u, y2 - y1, 20 * u).lens(14 * u, 30 * u).shadow(30 * u, 0.4f, 8 * u).alpha((col >>> 24) / 204.0f).draw();
        return true;
    }

    public static imgui.ImFont font(imgui.ImFont own, boolean bold) {
        return on() && own != null ? SoftUi.font(bold, Math.round(own.getFontSize())) : own;
    }

    static void render(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width(), h = ctx.height(), u = ctx.scale(), t = ctx.time();
        if (!TitleScreens.behind || TitleScreens.sceneOnly) {
            // no shader on this computer: quiet colours instead of the silk
            TitleScreens.grad(dl, 0, 0, w, h, 0xFF341019, 0xFF0B0508);
            TitleScreens.glow(dl, w * 0.72f, h * 0.24f, 620 * u, 0xFFB0302A, 0.30f);
            TitleScreens.glow(dl, w * 0.18f, h * 0.86f, 520 * u, 0xFFE8742C, 0.14f);
        }
        if (TitleScreens.sceneDone()) {
            return;
        }
        if (t < lastTime || lastTime < 0) {
            RISE.jump(0);
            DROP.jump(0);
            placed = false;
            ringAt = -10;
            LastWorld.look();
        }
        lastTime = t;
        float rise = RISE.step(t > 0.12f ? 1 : 0, 0.75f, 0.68f, ctx.dt()), drop = DROP.step(1, 0.85f, 0.8f, ctx.dt());
        float leanX = -ctx.lookX() * 7 * u, leanY = -ctx.lookY() * 4 * u;

        List<Tile> tiles = tiles();
        float side = TitleKit.widgets() ? 2 * 344 : 40, tile = Math.max(92, Math.min(136, (w / u - side - 40) / tiles.size() - 8)) * u;
        float gap = 8 * u, pad = 12 * u, high = 116 * u, full = tiles.size() * tile + (tiles.size() - 1) * gap + pad * 2, tall = high + pad * 2;
        float x = (w - full) / 2 + leanX, y = h * 0.52f - tall / 2 + (1 - rise) * 120 * u + leanY;

        // wordmark over the dock
        float lw = 400 * u, lh = lw * 160 / 441, a = Math.min(1, Math.max(0, drop));
        TitleScreens.glow(dl, w / 2 + leanX * 0.6f, h * 0.52f - tall / 2 - 34 * u - lh / 2, 300 * u, 0xFF000000, 0.16f * a);
        TitleScreens.logo(dl, "caesar_wordmark", w / 2 - lw / 2 + leanX * 0.6f, h * 0.52f - tall / 2 - 34 * u - lh - (1 - drop) * 50 * u + leanY * 0.6f, lw, lh, a);

        a = Math.min(1, Math.max(0, rise));
        Glass.Shape pane = Glass.pane(dl, x, y, full, tall, 34 * u).tint(0x6A14151C, 0x860B0C12).lens(34 * u, 74 * u).shadow(52 * u, 0.42f, 18 * u).alpha(a);
        float ring = t - ringAt;
        if (ring < 1.1f) {
            pane.ripple(ringX, ringY, ring * 620 * u, (1 - ring / 1.1f) * (1 - ring / 1.1f));
        }
        pane.draw();

        int at = -1;
        float from = 0, to = 0, tx = x + pad;
        for (int i = 0; i < tiles.size(); i++) {
            if (a > 0.5f && ctx.inside(tx - gap / 2, y + pad, tile + gap, high)) {
                at = i;
                from = (tx - x) / u;
                to = from + tile / u;
            }
            tx += tile + gap;
        }
        float show = Spring.to("liqt.show", at >= 0, 0.35f, 1);
        if (at >= 0) {
            if (!placed || show < 0.05f) {
                LEFT.jump(from + 8);
                RIGHT.jump(to - 8);
                placed = true;
            }
            LiquidPanel.stretch(LEFT, RIGHT, from, to);
        }
        if (show > 0.01f && placed) {
            float px = x + LEFT.at * u, pw = (RIGHT.at - LEFT.at) * u, squash = Math.min(7 * u, Math.max(0, pw - tile) * 0.05f);
            boolean red = at >= 0 && tiles.get(at).action == MenuAction.QUIT;
            float warm = Spring.to("liqt.red", red, 0.3f, 1);
            Glass.gel(dl, px, y + pad + squash, pw, high - squash * 2, 24 * u - squash, GuiStyles.lerp(0x3AFFFFFF, 0xB0E0323E, warm), GuiStyles.lerp(0x1CFFFFFF, 0x90A81C2A, warm))
                .alpha(a * show).draw();
        }

        tx = x + pad;
        for (int i = 0; i < tiles.size(); i++) {
            Tile tl = tiles.get(i);
            float seen = smooth((t - 0.22f - i * 0.05f) / 0.35f) * a;
            boolean on = tl.action == null ? ctx.enabled(MenuAction.MULTIPLAYER) : ctx.enabled(tl.action);
            boolean over = at == i && on;
            if (over && ctx.clicked() && !TitleScreens.wasClicked) {
                ringX = ctx.mouseX();
                ringY = ctx.mouseY();
                ringAt = t;
                SoftUi.select();
                if (tl.action == null) {
                    TitleScreens.join("DonutSMP", DONUT);
                }
            }
            if (over) {
                SoftUi.hover("liqt." + i);
            }
            if (tl.action != null && a > 0.5f) {
                ctx.control(tl.action, tx - gap / 2, y + pad, tile + gap, high);
            }
            float k = Spring.to("liqt.k" + i, over, 0.42f, 0.55f), cx = tx + tile / 2, cy = y + pad + high * 0.42f;
            int white = SoftUi.fade(GuiStyles.lerp(0xC8FFFFFF, 0xFFFFFFFF, Math.max(0, Math.min(1, k))), seen * (on ? 1 : 0.4f));
            int start = dl.getVtxCurrentIdx();
            icon(dl, tl.icon, cx, cy - 2 * u * k + (1 - seen) * 16 * u, 19 * u, white, 2.1f * u, seen);
            SoftUi.zoom(dl, start, cx, cy, 1 + 0.17f * k);
            float em = 15.5f * u;
            String label = SoftUi.fit(tl.label, true, em, tile - 8 * u);
            SoftUi.text(dl, label, true, cx - SoftUi.width(label, true, em) / 2, y + pad + high - 18 * u + (1 - seen) * 10 * u, em, white);
            tx += tile + gap;
        }

        below(ctx, dl, w / 2 + leanX, h * 0.52f + tall / 2 + 18 * u + (1 - rise) * 160 * u + leanY, u, smooth((t - 0.5f) / 0.4f) * a);
        float top = h * 0.52f - 250 * u;
        TitleKit.column(ctx, 40 * u, top, 304 * u, 1, "clock", "servers");
        TitleKit.column(ctx, w - 344 * u, top, 304 * u, 1, "news", "discord");
        TitleScreens.footer(ctx, 0xFFFFFFFF, 0.42f);
    }

    private static List<Tile> tiles() {
        List<Tile> l = new ArrayList<>();
        l.add(new Tile("person", "Singleplayer", MenuAction.SINGLEPLAYER));
        l.add(new Tile("people", "Multiplayer", MenuAction.MULTIPLAYER));
        if (TitleScreenModule.quickJoin()) {
            l.add(new Tile("donut", "DonutSMP", null));
        }
        l.add(new Tile("gear", "Options", MenuAction.OPTIONS));
        l.add(new Tile("caesar", "Caesar", TitleKit.clientMenu()));
        l.add(new Tile("power", "Quit", MenuAction.QUIT));
        return l;
    }

    private static void icon(ImDrawList dl, String name, float cx, float cy, float r, int argb, float line, float a) {
        if (name.equals("caesar")) {
            float s = r * 1.32f;
            TitleScreens.logo(dl, "caesar_mark", cx - s, cy - s, s * 2, s * 2, a);
        } else {
            ModuleIcons.draw(dl, name, cx, cy, r, argb, line);
        }
    }

    /** Round glass buttons under the dock: last world and account. */
    private static void below(MenuContext ctx, ImDrawList dl, float cx, float y, float u, float a) {
        if (a <= 0.01f) {
            return;
        }
        float em = 14 * u, hgt = 40 * u, gap = 10 * u;
        String name = ctx.displayName(), world = LastWorld.name(), since = LastWorld.since();
        String go = world == null ? null : SoftUi.fit(world, true, em, 260 * u);
        float ww = go == null ? 0 : 48 * u + SoftUi.width(go, true, em) + 10 * u + SoftUi.width(since, false, em * 0.86f) + 18 * u;
        boolean switches = ctx.accountsAvailable();
        float aw = 46 * u + SoftUi.width(name, true, em) + 18 * u, full = aw + (go == null ? 0 : ww + gap), x = cx - full / 2;
        if (go != null) {
            boolean over = a > 0.5f && ctx.inside(x, y, ww, hgt);
            float k = Spring.to("liqt.world", over, 0.3f, 0.7f);
            pill(dl, x, y, ww, hgt, u, a, k);
            ModuleIcons.draw(dl, "play", x + 25 * u, y + hgt / 2, 7.5f * u, SoftUi.fade(0xFFFFFFFF, a), 1.8f * u);
            SoftUi.text(dl, go, true, x + 44 * u, y + hgt / 2 + em * 0.36f, em, SoftUi.fade(0xFFFFFFFF, a * 0.95f));
            SoftUi.text(dl, since, false, x + ww - 18 * u - SoftUi.width(since, false, em * 0.86f), y + hgt / 2 + em * 0.31f, em * 0.86f, SoftUi.fade(0xFFFFFFFF, a * 0.6f));
            if (over && ctx.clicked() && !TitleScreens.wasClicked) {
                SoftUi.select();
                LastWorld.open();
            }
            x += ww + gap;
        }
        float k = switches && a > 0.5f ? ctx.control(MenuAction.ACCOUNTS, x, y, aw, hgt) : 0;
        pill(dl, x, y, aw, hgt, u, a, k);
        ThemeImages.Texture face = TitleScreens.remote("avatar", 64);
        float s = 24 * u, fx = x + 10 * u, fy = y + (hgt - s) / 2;
        if (face != null) {
            dl.addImageRounded(face.id(), fx, fy, fx + s, fy + s, 0, 0, 1, 1, TitleScreens.c(0xFFFFFFFF, a), 7 * u);
        } else {
            ctx.image(dl, ctx.head(), fx, fy, fx + s, fy + s, 0xFFFFFFFF, a);
        }
        SoftUi.text(dl, name, true, x + 42 * u, y + hgt / 2 + em * 0.36f, em, SoftUi.fade(0xFFFFFFFF, a * 0.95f));
    }

    private static void pill(ImDrawList dl, float x, float y, float w, float h, float u, float a, float k) {
        Glass.pane(dl, x, y, w, h, h / 2).tint(GuiStyles.lerp(0x6A14151C, 0x70444755, k), GuiStyles.lerp(0x860B0C12, 0x7A2A2C38, k)).lens(14 * u, 34 * u).shadow(22 * u, 0.32f, 7 * u).alpha(a).draw();
    }

    private static float smooth(float v) {
        float k = Math.max(0, Math.min(1, v));
        return k * k * (3 - 2 * k);
    }
}
