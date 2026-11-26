package net.caesar.client.gui.mainmenu;

import java.util.List;

import imgui.ImDrawList;
import net.caesar.client.gui.EgyptDraw;

/** Seitenleiste am rechten Rand: faehrt aus, wenn die Maus an den Rand kommt. Icons in drei Gruppen, die nacheinander einschweben. */
final class EdgeDock {
    private static final List<List<MenuAction>> GROUPS = List.of(
            List.of(MenuAction.CAESAR, MenuAction.MODS),
            List.of(MenuAction.ACCOUNTS, MenuAction.LANGUAGE, MenuAction.ACCESSIBILITY),
            List.of(MenuAction.CREDITS));
    private static final float TRIGGER = 14.0f;
    private static final float WIDTH = 58.0f;
    private static final float STEP = 44.0f;
    private static final float GAP = 22.0f;
    private static final float PAD = 24.0f;
    private static final float ROUNDING = 14.0f;
    private static final float EASE = 10.0f;
    private static final float STAGGER = 0.07f;
    private static final int PANEL = 0xFF140D08;
    private static final int GOLD = 0xFFB8A588;
    private static final int ROUND_LEFT = 16 | 64;

    private static float open;

    private EdgeDock() {
    }

    static void draw(MenuContext ctx) {
        ImDrawList dl = ctx.bg();
        float w = ctx.width();
        float h = ctx.height();
        float s = ctx.scale();
        float intro = ctx.intro(0.7f);

        int count = 0;
        for (List<MenuAction> g : GROUPS) {
            count += g.size();
        }
        float panelW = WIDTH * s;
        float panelH = ((count - GROUPS.size()) * STEP + (GROUPS.size() - 1) * (STEP + GAP)) * s + 2 * PAD * s;
        float top = (h - panelH) * 0.5f;

        float mx = ctx.mouseX();
        float my = ctx.mouseY();
        float x0 = w - panelW * ease(open);
        boolean atEdge = mx >= w - TRIGGER * s;
        boolean onPanel = open > 0.05f && mx >= x0 - 8 * s && my >= top - 8 * s && my <= top + panelH + 8 * s;
        float target = intro > 0.5f && (atEdge || onPanel) ? 1.0f : 0.0f;
        float speed = ctx.dt() * EASE * (target > open ? 0.6f : 1.0f);
        open = target > open ? Math.min(target, open + speed * 0.5f) : Math.max(target, open - speed * 0.5f);
        float o = ease(open);
        x0 = w - panelW * o;

        float hint = (1.0f - o) * intro * (0.3f + 0.2f * CaesarEmblem.breath(ctx.time()));
        if (hint > 0.01f) {
            float hx = w - 3 * s;
            float mid = top + panelH * 0.5f;
            float len = panelH * 0.3f;
            dl.addLine(hx, mid - len, hx, mid + len, EgyptDraw.col(GOLD, hint), Math.max(1.0f, 2 * s));
            dl.addCircleFilled(hx - 3 * s, mid, 2.2f * s, EgyptDraw.col(GOLD, hint * 1.4f), 10);
        }
        if (o <= 0.01f) {
            return;
        }

        dl.addRectFilled(x0, top, w + ROUNDING * s, top + panelH, EgyptDraw.col(PANEL, 0.8f * o), ROUNDING * s, ROUND_LEFT);
        dl.addRect(x0, top, w + ROUNDING * s, top + panelH, EgyptDraw.col(GOLD, 0.55f * o), ROUNDING * s, ROUND_LEFT,
                Math.max(1.0f, 1.2f * s));

        float cx = x0 + panelW * 0.5f;
        float y = top + PAD * s;
        int index = 0;
        for (int g = 0; g < GROUPS.size(); g++) {
            if (g > 0) {
                float dy = y - STEP * s + (STEP + GAP) * s * 0.5f;
                dl.addLine(cx - 12 * s, dy, cx + 12 * s, dy, EgyptDraw.col(GOLD, 0.35f * o), Math.max(1.0f, s));
                dl.addCircleFilled(cx, dy, 1.6f * s, EgyptDraw.col(GOLD, 0.6f * o), 8);
                y += GAP * s;
            }
            for (MenuAction action : GROUPS.get(g)) {
                float k = clamp((open - index * STAGGER) / (1.0f - 5 * STAGGER));
                float slide = (1.0f - ease(k)) * 16 * s;
                DuskMenu.icon(ctx, action, cx + slide, y, ease(k) * intro);
                y += STEP * s;
                index++;
            }
        }
    }

    private static float clamp(float x) {
        return Math.max(0.0f, Math.min(1.0f, x));
    }

    private static float ease(float x) {
        x = clamp(x);
        return 1.0f - (1.0f - x) * (1.0f - x) * (1.0f - x);
    }
}
