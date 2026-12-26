package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.caesar.addon.advanced.PanelView;
import net.minecraft.class_310;

/**
 * Menu style "Liquid Glass": one sheet of glass over the game (Glass), categories on the left, module cards in the middle
 * and the settings of a module as a sheet on the right. Everything that moves hangs on springs (Spring): cards glide to
 * their new place when the list changes, the pill under the category stretches on its way, the window swings after the
 * mouse when it is dragged. Sizes are in units of a 1080 pixel high screen; z is one unit in pixels.
 */
final class LiquidPanel {
    private static final float W = 1240, H = 716;
    private static final int SOFT = 0x8CFFFFFF, FAINT = 0x66FFFFFF;
    private static final String[] FILTERS = {"All", "On", "Off"};

    private static final Map<String, Card> CARDS = new LinkedHashMap<>();
    private static final Map<String, List<String>> WRAPPED = new HashMap<>();
    private static final Spring OPEN = new Spring(0), X = new Spring(0), Y = new Spring(0), TOP = new Spring(0), BOTTOM = new Spring(0),
        SEG_LEFT = new Spring(0), SEG_RIGHT = new Spring(0), SCROLL = new Spring(0), SHEET = new Spring(0), SCROLL_SET = new Spring(0), TURN = new Spring(0);

    private static ClientModule selected, shown;
    private static int filter;
    private static float z = 1, a = 1, dt, time, offX = Float.NaN, offY, scrollGoal, scrollSet, grabX, grabY, gripX, gripY;
    private static boolean input, dragging, pillPlaced, searchFocus;
    private static String listKey = "", titleKey = "", lastQuery = "";
    private static int drawnFrame = -10;

    private LiquidPanel() {
    }

    /** One module in the grid. x, y and w are units inside the grid. */
    private static final class Card {
        final ClientModule m;
        final Spring x = new Spring(0), y = new Spring(0), w = new Spring(0), in = new Spring(0), lift = new Spring(0), dip = new Spring(0), on = new Spring(0), more = new Spring(0);
        float born, rippleX, rippleY, ripple = 9;
        boolean listed;

        Card(ClientModule m) {
            this.m = m;
        }
    }

    /** Pixels per unit for a screen; small windows get a relatively larger menu so that text stays readable. */
    static float scale(float sw, float sh) {
        float s = Math.min(sw / 1620, sh / 905);
        if (s < 1) {
            s = (float) Math.pow(s, 0.68);
        }
        s *= GuiStyleModule.size();
        return Math.max(0.3f, Math.min(s, Math.min((sw - 20) / W, (sh - 16) / (H + LiquidDock.ROOM + 14))));
    }

    /** The smoke colour of a pane with the chosen strength. */
    static int smoke(int argb) {
        float s = GuiStyleModule.smoke();
        return Math.max(0, Math.min(255, Math.round((argb >>> 24) * s / 0.6f))) << 24 | argb & 0xFFFFFF;
    }

    /**
     * Moves the two edges of a pill to their new places. The edge in the direction of travel is quicker, so the pill gets
     * longer on the way.
     */
    static float[] stretch(Spring first, Spring second, float from, float to) {
        boolean forward = from + to > first.at + second.at;
        float quick = 0.24f, slow = 0.40f;
        first.once(from, forward ? slow : quick, 0.8f);
        second.once(to, forward ? quick : slow, 0.8f);
        return new float[]{Math.min(first.at, second.at - 1), Math.max(second.at, first.at + 1)};
    }

    static void draw(Object renderer, float sw, float sh) {
        GuiStyles.ownMotion = true;
        input = !GuiStyles.passive;
        int frame = ImGui.getFrameCount();
        dt = Math.min(0.05f, Math.max(0.0005f, ImGui.getIO().getDeltaTime()));
        time += dt;
        if (frame - drawnFrame > 2 || frame < drawnFrame) {
            opened();
        }
        drawnFrame = frame;
        SoftUi.opening();
        float open = OPEN.once(1, 0.42f, 0.72f);
        a = Math.max(0, Math.min(1, open * 1.25f)) * (input ? 1 : 0.35f);
        z = scale(sw, sh);
        // the tab Theme has its own window on the right: this one makes room for it
        float side = Spring.to("liq.side", "THEME".equals(SettingsTab.tab(renderer)), 0.5f, 0.86f);
        float room = sw - 390 * net.anubis.client.imgui.ImGuiManager.getInstance().uiScale() - 28 * z;
        if (side > 0.001f) {
            z *= 1 + (Math.max(0.6f, Math.min(1, room / (W * z))) - 1) * side;
        }
        SoftUi.unit = rowUnit();
        if (Float.isNaN(offX)) {
            float[] saved = GuiStyleModule.liquidPlace();
            offX = saved[0];
            offY = saved[1];
            X.jump(offX);
            Y.jump(offY);
        }
        float ww = W * z, wh = H * z, free = sh - LiquidDock.ROOM * z;
        // may leave the screen a little; past that it is held back like on a rubber band and returns when it is let go
        float maxX = Math.max(0, (sw - ww) / 2 / z) + W * 0.16f, maxY = Math.max(0, (free - wh) / 2 / z) + H * 0.03f;
        if (!dragging) {
            offX = band(offX, maxX, 0);
            offY = band(offY, maxY, 0);
        }
        X.once(band(offX, maxX, 0.3f), dragging ? 0.15f : 0.4f, dragging ? 0.75f : 0.6f);
        Y.once(band(offY, maxY, 0.3f), dragging ? 0.15f : 0.4f, dragging ? 0.75f : 0.6f);
        // leans a few pixels away from the mouse, like something lying a little above the game
        float lean = GuiStyleModule.lean() ? 5 * z : 0, mx = ImGui.getIO().getMousePosX(), my = ImGui.getIO().getMousePosY();
        boolean mouse = input && mx > -9999 && my > -9999;
        float lx = Spring.to("liq.lx", mouse ? (mx / sw - 0.5f) * -2 * lean : 0, 0.7f, 1), ly = Spring.to("liq.ly", mouse ? (my / sh - 0.5f) * -2 * lean : 0, 0.7f, 1);
        float mid = (sw - ww) / 2 + X.at * z;
        float wx = Math.round(mid + (Math.min(mid, 14 * z + (room - ww) / 2) - mid) * side + lx), wy = Math.round(Math.max(8 * z, (free - wh) / 2) + Y.at * z * (1 - side) + ly);
        float m = 74 * z;
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        boolean on = GuiStyles.begin("##gs_liquid", wx - m, wy - m, ww + m * 2, wh + m * 2);
        ImGui.popStyleVar();
        if (on) {
            ImDrawList dl = ImGui.getWindowDrawList();
            float cx = wx + ww / 2, cy = wy + wh / 2, s = 0.93f + 0.07f * open;
            Glass.pane(dl, wx, wy, ww, wh, 34 * z).tint(smoke(0x9412141A), smoke(0xA80A0B10)).lens(40 * z, 86 * z * GuiStyleModule.bend())
                .frost(GuiStyleModule.liquidFrost()).shadow(46 * z, 0.5f, 14 * z).alpha(a).draw();
            grab(wx, wy, ww);
            if (dragging) {
                gripX = ImGui.getMousePosX();
                gripY = ImGui.getMousePosY();
            }
            boolean swing = dragging && MenuAnimationModule.swings();
            TURN.once(swing ? MenuAnimationModule.tilt(X.speed * z, wh) * 0.55f : 0, swing ? 0.3f : 0.46f, swing ? 0.7f : 0.36f);
            rail(dl, wx, wy, wh);
            header(renderer, dl, wx, wy, ww);
            settle(dl, cx, cy, s);
            grid(renderer, wx, wy, ww, wh, cx, cy, s);
            sheet(renderer, wx, wy, ww, wh, cx, cy, s);
        }
        MenuAnimationModule.endWindow();
        ImGui.end();
    }

    /** The opening zoom and the swing of a dragged window, for one of its draw lists. */
    private static void settle(ImDrawList dl, float cx, float cy, float s) {
        SoftUi.zoom(dl, cx, cy, s);
        SoftUi.turn(dl, gripX, gripY, TURN.at);
    }

    private static float band(float v, float most, float give) {
        float over = Math.abs(v) - most;
        return over <= 0 ? v : Math.signum(v) * (most + over * give);
    }

    private static void opened() {
        OPEN.jump(0);
        pillPlaced = false;
        listKey = "";
        for (Card c : CARDS.values()) {
            c.listed = false;
        }
        CARDS.clear();
        titleKey = "";
        dragging = false;
        if (selected == null) {
            SHEET.jump(0);
            shown = null;
        }
    }

    /** The window is held anywhere on the glass that is not a button. */
    private static void grab(float x, float y, float w) {
        ImGui.setCursorScreenPos(x, y);
        ImGui.setNextItemAllowOverlap();
        ImGui.invisibleButton("##grab", w, 84 * z);
        if (!input) {
            dragging = false;
            return;
        }
        float mx = ImGui.getMousePosX() / z, my = ImGui.getMousePosY() / z;
        if (ImGui.isItemActivated()) {
            grabX = mx - offX;
            grabY = my - offY;
        }
        if (ImGui.isItemActive() && (dragging || ImGui.isMouseDragging(0, 3))) {
            dragging = true;
            offX = mx - grabX;
            offY = my - grabY;
            if (Math.abs(offX) < 8) { // light catch in the middle
                offX = 0;
            }
        } else if (dragging) {
            dragging = false;
            GuiStyleModule.liquidPlace(offX, offY);
        }
        if (ImGui.isItemHovered() && ImGui.isMouseDoubleClicked(0)) {
            offX = offY = 0;
            GuiStyleModule.liquidPlace(0, 0);
        }
    }

    // ---- small helpers ----

    static float rowUnit() {
        return z * 2.06f;
    }

    private static int c(int argb) {
        return SoftUi.fade(argb, a);
    }

    private static void text(ImDrawList dl, String s, boolean bold, float x, float y, float em, int col, float alpha) {
        SoftUi.text(dl, s, bold, x, y, em * z, SoftUi.fade(col, a * alpha));
    }

    private static float width(String s, boolean bold, float em) {
        return SoftUi.width(s, bold, em * z);
    }

    private static int light(int accent) {
        return GuiStyles.lerp(accent, 0xFFFFFFFF, 0.12f);
    }

    private static int dark(int accent) {
        return GuiStyles.lerp(accent, 0xFF000000, 0.14f);
    }

    private static int with(int argb, float alpha) {
        return Math.max(0, Math.min(255, Math.round(alpha * 255))) << 24 | argb & 0xFFFFFF;
    }

    /** Words broken into at most two lines; remembered because it is asked every frame. */
    static List<String> wrap(String s, float em, float max, int most) {
        String key = most + "|" + Math.round(max) + "|" + Math.round(em * 10) + "|" + s;
        List<String> l = WRAPPED.get(key);
        if (l == null) {
            if (WRAPPED.size() > 1500) {
                WRAPPED.clear();
            }
            l = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            String[] words = s == null ? new String[0] : s.trim().split("\\s+");
            for (int i = 0; i < words.length; i++) {
                String next = line.isEmpty() ? words[i] : line + " " + words[i];
                if (line.isEmpty() || SoftUi.width(next, false, em) <= max) {
                    line.setLength(0);
                    line.append(next);
                    continue;
                }
                if (l.size() == most - 1) {
                    StringBuilder rest = new StringBuilder(line);
                    for (int k = i; k < words.length; k++) {
                        rest.append(' ').append(words[k]);
                    }
                    l.add(SoftUi.fit(rest.toString(), false, em, max));
                    line.setLength(0);
                    break;
                }
                l.add(line.toString());
                line.setLength(0);
                line.append(words[i]);
            }
            if (!line.isEmpty()) {
                l.add(SoftUi.fit(line.toString(), false, em, max));
            }
            WRAPPED.put(key, l);
        }
        return l;
    }

    /** Gel switch; the knob gets longer while it slides. */
    static void toggle(ImDrawList dl, float x, float y, float w, float h, float on, float speed, int accent, float alpha) {
        float o = Math.max(0, Math.min(1, on));
        if (o < 0.995f) {
            Glass.tile(dl, x, y, w, h, h / 2).tint(0x33FFFFFF, 0x24FFFFFF).edge(0x30FFFFFF).mouse(0.5f).alpha(alpha * (1 - o * 0.6f)).draw();
        }
        if (o > 0.005f) {
            Glass.gel(dl, x, y, w, h, h / 2, light(accent), accent).shadow(h * 0.5f, 0.3f, 0).alpha(alpha * o).draw();
        }
        float pad = h * 0.125f, k = h - pad * 2, more = Math.min(k * 0.42f, Math.abs(speed) * k * 0.055f), flat = more * 0.22f;
        float kx = x + pad + (w - k - pad * 2) * Math.max(-0.06f, Math.min(1.06f, on)) - more * o;
        Glass.gel(dl, kx, y + pad + flat, k + more, k - flat * 2, (k - flat * 2) / 2, 0xFFFFFFFF, 0xFFE8EAF0).shine(0.4f).shadow(h * 0.12f, 0.0f, 0).alpha(alpha).draw();
    }

    // ---- categories ----

    private static void rail(ImDrawList dl, float wx, float wy, float wh) {
        float x = wx + 14 * z, y = wy + 14 * z, w = 226 * z, h = wh - 28 * z;
        Glass.tile(dl, x, y, w, h, 22 * z).tint(0x0FFFFFFF, 0x08FFFFFF).edge(0x1CFFFFFF).mouse(0.7f).alpha(a).draw();
        float spin = Spring.to("liq.mark", ImGui.isMouseHoveringRect(x + 12 * z, y + 10 * z, x + w - 12 * z, y + 54 * z) && input, 0.4f, 0.5f);
        float ms = (34 + 3 * spin) * z;
        SoftUi.fitted(dl, "caesar_mark.png", x + 33 * z - ms / 2, y + 32 * z - ms / 2, ms, ms, c(0xFFFFFFFF));
        text(dl, "Caesar", true, x + 60 * z, y + 31 * z, 17, 0xFFFFFFFF, 1);
        text(dl, version(), false, x + 60 * z, y + 47 * z, 11.5f, SOFT, 1);

        List<String> ids = new ArrayList<>(), names = new ArrayList<>();
        List<ModuleCategory> cats = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        ids.add(GuiStyles.FAV);
        names.add("Favorites");
        cats.add(null);
        counts.add(GuiStyleModule.favorites().size());
        for (ModuleCategory m : GuiStyles.categories()) {
            ids.add(m.name());
            names.add(m.displayName());
            cats.add(m);
            counts.add(PanelView.inCategory(m).size());
        }
        if (GuiStyleModule.clientTab() && GuiStyles.hasClient()) {
            ids.add(GuiStyles.CLIENT);
            names.add("Client");
            cats.add(GuiStyles.clientCategory());
            counts.add(PanelView.inCategory(GuiStyles.clientCategory()).size());
        }
        float listY = y + 68 * z, step = Math.min(43 * z, (h - 68 * z - 72 * z) / ids.size()), rh = step - 3 * z, px = x + 10 * z, pw = w - 20 * z;
        boolean searching = !GuiStyles.SEARCH_BUF.get().isBlank();
        int at = ids.indexOf(GuiStyles.tab);
        float goal = Math.max(0, at) * step / z, end = goal + rh / z;
        if (!pillPlaced) {
            pillPlaced = true;
            TOP.jump(goal);
            BOTTOM.jump(end);
        }
        float[] pill = stretch(TOP, BOTTOM, goal, end);
        float show = Spring.to("liq.pill", at >= 0 && !searching, 0.3f, 1), extra = Math.max(0, pill[1] - pill[0] - rh / z), thin = Math.min(7, extra * 0.06f) * z;
        int accent = SoftUi.accent();
        Glass.gel(dl, px + thin, listY + pill[0] * z, pw - thin * 2, (pill[1] - pill[0]) * z, 15 * z, with(light(accent), 0.96f), with(dark(accent), 0.96f))
            .shadow(18 * z, 0.32f, 0).alpha(a * show).draw();
        for (int i = 0; i < ids.size(); i++) {
            float ry = listY + i * step, my = ry + rh / 2;
            boolean sel = i == at && !searching;
            ImGui.setCursorScreenPos(px, ry);
            if (ImGui.invisibleButton("##cat" + i, pw, step) && input) {
                if (!sel) {
                    SoftUi.select();
                }
                GuiStyles.select(ids.get(i));
                select(null);
            }
            boolean over = ImGui.isItemHovered() && input;
            if (over) {
                SoftUi.hover("liq.cat" + i);
            }
            float hv = Spring.to("liq.catH" + i, over && !sel, 0.26f, 0.8f), on = Spring.to("liq.catO" + i, sel, 0.3f, 1), dip = Spring.to("liq.catP" + i, over && ImGui.isMouseDown(0), 0.2f, 0.6f);
            if (hv > 0.01f) {
                Glass.tile(dl, px, ry, pw, rh, 15 * z).tint(0x1AFFFFFF, 0x10FFFFFF).edge(0x22FFFFFF).alpha(a * Math.min(1, hv)).draw();
            }
            int start = dl.getVtxCurrentIdx();
            float in = appear(i * 0.018f), shift = 5 * z * hv - 14 * z * (1 - in);
            int col = SoftUi.fade(GuiStyles.lerp(0xC4FFFFFF, 0xFFFFFFFF, Math.max(on, hv)), a * in);
            if (cats.get(i) == null) {
                GuiStyles.star(dl, px + 22 * z + shift, my, 8.5f * z, SoftUi.abgr(col));
            } else {
                GuiStyles.icon(dl, cats.get(i), px + 22 * z + shift, my, 8.5f * z, SoftUi.abgr(col));
            }
            SoftUi.text(dl, SoftUi.fit(names.get(i), sel, 15 * z, 116 * z), sel, px + 42 * z + shift, my + 5.4f * z, 15 * z, col);
            String n = String.valueOf(counts.get(i));
            text(dl, n, false, px + pw - 14 * z - width(n, false, 12.5f), my + 5 * z, 12.5f, GuiStyles.lerp(FAINT, 0xE6FFFFFF, on), in);
            SoftUi.zoom(dl, start, px + pw / 2, my, 1 - 0.03f * dip);
        }
        profile(dl, px, y + h - 62 * z, pw, 52 * z);
    }

    /** 0 to 1 while the menu opens, later for later parts. */
    private static float appear(float delay) {
        float t = Math.max(0, Math.min(1, (OPEN.at - delay * 1.5f) / 0.8f));
        return t * t * (3 - 2 * t);
    }

    private static String version() {
        try {
            return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("caesar").map(c -> c.getMetadata().getVersion().getFriendlyString().split("\\+")[0]).orElse("");
        } catch (Throwable t) {
            return "";
        }
    }

    private static void profile(ImDrawList dl, float x, float y, float w, float h) {
        Glass.tile(dl, x, y, w, h, 16 * z).alpha(a).draw();
        ThemeImages.Texture face = TitleScreens.remote("avatar", 64);
        String name = "Player";
        try {
            name = class_310.method_1551().method_1548().method_1676();
        } catch (Throwable ignored) {
            // no account
        }
        float s = 32 * z, fx = x + 10 * z, fy = y + 10 * z;
        if (face != null) {
            dl.addImageRounded(face.id(), fx, fy, fx + s, fy + s, 0, 0, 1, 1, SoftUi.abgr(c(0xFFFFFFFF)), 10 * z);
            Glass.tile(dl, fx, fy, s, s, 10 * z).tint(0, 0).edge(0x50FFFFFF).alpha(a).draw();
        } else {
            Glass.gel(dl, fx, fy, s, s, 10 * z, 0xFF7C8596, 0xFF4B5260).alpha(a).draw();
            String l = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
            text(dl, l, true, fx + (s - width(l, true, 15)) / 2, fy + 21.4f * z, 15, 0xFFFFFFFF, 1);
        }
        text(dl, SoftUi.fit(name, true, 14 * z, w - 64 * z), true, fx + 42 * z, y + 24 * z, 14, 0xFFFFFFFF, 1);
        int on = 0;
        for (ClientModule m : PanelView.all()) {
            on += m.isEnabled() ? 1 : 0;
        }
        text(dl, on == 1 ? "1 module on" : on + " modules on", false, fx + 42 * z, y + 40 * z, 11.5f, SOFT, 1);
    }

    // ---- title, filter, search ----

    private static void header(Object renderer, ImDrawList dl, float wx, float wy, float ww) {
        float x = wx + 262 * z, y = wy + 24 * z, right = wx + ww - 24 * z, h = 40 * z;
        List<ClientModule> all = GuiStyles.current();
        int on = 0;
        for (ClientModule m : all) {
            on += m.isEnabled() ? 1 : 0;
        }
        String q = GuiStyles.SEARCH_BUF.get().trim(), title = q.isEmpty() ? GuiStyles.tabTitle() : "\u201C" + q + "\u201D";
        String key = q.isEmpty() ? title : "search";
        Spring in = Spring.of("liq.title", 0);
        if (!key.equals(titleKey)) {
            titleKey = key;
            in.jump(0);
        }
        in.once(1, 0.4f, 0.8f);
        float tv = Math.max(0, Math.min(1, in.at)), room = right - 40 * z - 12 * z - 262 * z - 194 * z - x - 100 * z;
        title = SoftUi.fit(title, true, 28 * z, Math.max(60 * z, room));
        text(dl, title, true, x - 12 * z * (1 - in.at), y + 30 * z, 28, 0xFFFFFFFF, tv);
        text(dl, on + " of " + all.size() + " on", false, x + width(title, true, 28) + 14 * z - 6 * z * (1 - in.at), y + 30 * z, 13.5f, SOFT, tv);

        // close
        float bx = right - h;
        if (round(dl, "close", bx, y, h)) {
            class_310.method_1551().method_1507(null);
        }
        float s = 5.2f * z, cx = bx + h / 2, cy = y + h / 2, turn = Spring.to("liq.hclose", ImGui.isItemHovered() && input, 0.3f, 0.6f) * 1.5708f;
        float ca = (float) Math.cos(turn + 0.7854f) * s * 1.35f, sa = (float) Math.sin(turn + 0.7854f) * s * 1.35f;
        int w = SoftUi.abgr(c(0xFFFFFFFF));
        dl.addLine(cx - ca, cy - sa, cx + ca, cy + sa, w, 1.8f * z);
        dl.addLine(cx + sa, cy - ca, cx - sa, cy + ca, w, 1.8f * z);

        // search
        float grow = Spring.to("liq.search", searchFocus || !q.isEmpty(), 0.36f, 0.74f), sw = (222 + 40 * grow) * z, sx = bx - 12 * z - sw;
        Glass.tile(dl, sx, y, sw, h, h / 2).tint(with(0xFFFFFF, 0.086f + 0.05f * grow), with(0xFFFFFF, 0.055f + 0.04f * grow)).edge(with(GuiStyles.lerp(0xFFFFFFFF, SoftUi.accent(), grow * 0.5f), 0.11f + 0.25f * grow)).alpha(a).draw();
        SoftUi.searchField("liquid", dl, sx, y, sw, h, z * 2.05f, a, input);
        searchFocus = ImGui.isItemActive();
        if (!q.equals(lastQuery)) {
            lastQuery = q;
            select(null);
        }

        // all / on / off
        float seg = 58 * z, fx = sx - 12 * z - seg * 3 - 8 * z;
        Glass.tile(dl, fx, y, seg * 3 + 8 * z, h, h / 2).tint(0x16FFFFFF, 0x0EFFFFFF).alpha(a).draw();
        float from = filter * seg / z, to = from + seg / z;
        if (OPEN.at < 0.05f) {
            SEG_LEFT.jump(from);
            SEG_RIGHT.jump(to);
        }
        float[] pill = stretch(SEG_LEFT, SEG_RIGHT, from, to);
        Glass.gel(dl, fx + 4 * z + pill[0] * z, y + 4 * z, (pill[1] - pill[0]) * z, h - 8 * z, h / 2 - 4 * z, 0x3DFFFFFF, 0x26FFFFFF).alpha(a).draw();
        for (int i = 0; i < 3; i++) {
            float bxs = fx + 4 * z + i * seg;
            ImGui.setCursorScreenPos(bxs, y);
            if (ImGui.invisibleButton("##filter" + i, seg, h) && input && filter != i) {
                filter = i;
                SoftUi.select();
            }
            boolean over = ImGui.isItemHovered() && input;
            float lit = Math.max(Spring.to("liq.segO" + i, filter == i, 0.3f, 1), Spring.to("liq.segH" + i, over, 0.25f, 1) * 0.7f);
            text(dl, FILTERS[i], filter == i, bxs + (seg - width(FILTERS[i], filter == i, 13.5f)) / 2, y + 25 * z, 13.5f, GuiStyles.lerp(0xA8FFFFFF, 0xFFFFFFFF, lit), 1);
        }
    }

    private static boolean round(ImDrawList dl, String id, float x, float y, float s) {
        ImGui.setCursorScreenPos(x, y);
        boolean hit = ImGui.invisibleButton("##" + id, s, s) && input;
        boolean over = ImGui.isItemHovered() && input;
        if (over) {
            SoftUi.hover("liq." + id);
        }
        if (hit) {
            SoftUi.click();
        }
        float hv = Spring.to("liq.r" + id, over, 0.26f, 0.7f), dip = Spring.to("liq.d" + id, ImGui.isItemActive() && input, 0.2f, 0.6f), g = (1.6f * hv - 2 * dip) * z;
        Glass.tile(dl, x - g, y - g, s + g * 2, s + g * 2, s / 2 + g).tint(with(0xFFFFFF, 0.086f + 0.08f * hv), with(0xFFFFFF, 0.055f + 0.06f * hv)).edge(with(0xFFFFFF, 0.11f + 0.12f * hv)).alpha(a).draw();
        return hit;
    }

    // ---- cards ----

    private static void select(ClientModule m) {
        if (m == selected) {
            return;
        }
        selected = m;
        if (m != null) {
            shown = m;
            scrollSet = 0;
            SCROLL_SET.jump(0);
        }
    }

    private static void grid(Object renderer, float wx, float wy, float ww, float wh, float cx, float cy, float s) {
        float x = wx + 262 * z, y = wy + 80 * z, right = wx + ww - 24 * z, h = wh - 80 * z - 14 * z;
        float full = (right - x) / z, wide = selected == null ? full : full - 392;
        int cols = wide > 800 ? 3 : wide > 430 ? 2 : 1;
        float gap = 14, cardW = (wide - gap * (cols - 1)) / cols, cardH = GuiStyleModule.descriptions() ? 88 : 62;

        List<ClientModule> mods = new ArrayList<>();
        for (ClientModule m : GuiStyles.current()) {
            if (filter == 0 || m.isEnabled() == (filter == 1)) {
                mods.add(m);
            }
        }
        String key = GuiStyles.tab + "|" + GuiStyles.SEARCH_BUF.get() + "|" + filter;
        boolean changed = !key.equals(listKey), other = !key.split("\\|", 2)[0].equals(listKey.split("\\|", 2)[0]);
        if (changed) {
            listKey = key;
            scrollGoal = 0;
            if (other) {
                SCROLL.jump(0);
            }
        }
        for (Card c : CARDS.values()) {
            c.listed = false;
        }
        int rows = 0;
        for (int i = 0; i < mods.size(); i++) {
            ClientModule m = mods.get(i);
            float gx = i % cols * (cardW + gap), gy = 14 + i / cols * (cardH + gap);
            rows = i / cols + 1;
            Card c = CARDS.get(m.id());
            if (c == null) {
                c = new Card(m);
                CARDS.put(m.id(), c);
                c.born = time + (OPEN.at < 0.5f ? 0.05f : 0) + Math.min(24, i) * 0.016f;
                c.x.jump(gx);
                c.y.jump(gy + 30);
                c.w.jump(cardW);
                c.on.jump(m.isEnabled() ? 1 : 0);
            }
            c.listed = true;
            if (time >= c.born) {
                c.x.once(gx, 0.42f, 0.78f);
                c.y.once(gy, 0.42f, 0.78f);
                c.w.once(cardW, 0.42f, 0.86f);
                c.in.once(1, 0.36f, 0.85f);
            }
        }
        float total = 14 + rows * (cardH + gap) + 4, most = Math.max(0, total - h / z);

        ImGui.setCursorScreenPos(x - 14 * z, y);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);
        if (ImGui.beginChild("##liq_grid", right - x + 28 * z, h, false, ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            boolean over = input && ImGui.isWindowHovered(imgui.flag.ImGuiHoveredFlags.AllowWhenBlockedByActiveItem);
            if (over && ImGui.getMousePosX() < x + (wide + 7) * z) {
                scrollGoal -= ImGui.getIO().getMouseWheel() * 118;
            }
            scrollGoal = Math.max(-70, Math.min(most + 70, scrollGoal));
            scrollGoal += (Math.max(0, Math.min(most, scrollGoal)) - scrollGoal) * (1 - (float) Math.exp(-dt * 16));
            SCROLL.once(scrollGoal, 0.3f, 0.92f);
            if (mods.isEmpty()) {
                String none = filter == 0 ? GuiStyles.emptyText() : filter == 1 ? "Nothing here is switched on." : "Everything here is switched on.";
                float in = Spring.to("liq.none", 1, 0.4f, 1);
                ModuleIcons.draw(dl, "search", x + wide * z / 2, y + h * 0.4f, 17 * z, SoftUi.fade(0x59FFFFFF, a * in), 2.2f * z);
                text(dl, none, false, x + (wide * z - width(none, false, 14)) / 2, y + h * 0.4f + 48 * z, 14, SOFT, in);
            } else {
                Spring.forget("liq.none");
            }
            CARDS.values().removeIf(c -> {
                if (!c.listed) {
                    c.in.once(0, 0.2f, 1);
                    if (c.in.at < 0.03f || changed && other) {
                        return true;
                    }
                }
                return false;
            });
            for (Card c : new ArrayList<>(CARDS.values())) {
                card(renderer, dl, c, x, y, h, cardH, wide);
            }
            if (most > 1) { // thin bar on the right of the cards
                float len = Math.max(40 * z, h * h / z / total), at = y + (h - len) * Math.max(0, Math.min(1, SCROLL.at / most));
                float show = Spring.to("liq.bar", over || Math.abs(SCROLL.speed) > 20, 0.4f, 1);
                Glass.tile(dl, x + wide * z + 5 * z, at, 4 * z, len, 2 * z).tint(0x60FFFFFF, 0x60FFFFFF).edge(0).alpha(a * (0.25f + 0.75f * show)).draw();
            }
            settle(dl, cx, cy, s);
        }
        ImGui.endChild();
        ImGui.popStyleColor();
        ImGui.popStyleVar();
    }

    private static void card(Object renderer, ImDrawList dl, Card c, float gx, float gy, float gh, float cardH, float wide) {
        float x = gx + c.x.at * z, y = gy + (c.y.at - SCROLL.at) * z, w = c.w.at * z, h = cardH * z;
        if (y > gy + gh || y + h < gy || c.in.at < 0.01f) {
            return;
        }
        ClientModule m = c.m;
        // cards melt at the upper and lower end of the list
        float edge = Math.min(1, Math.min((y + h - gy) / (h * 0.75f), (gy + gh - y) / (h * 0.6f))), in = Math.max(0, Math.min(1, c.in.at));
        float alpha = a * in * edge * edge * (3 - 2 * edge);
        int start = dl.getVtxCurrentIdx();
        boolean over = false, setting = false, active = false;
        if (input && c.listed) {
            ImGui.pushID(m.id());
            ImGui.setCursorScreenPos(x, Math.max(y, gy));
            float hit = Math.min(y + h, gy + gh) - Math.max(y, gy);
            boolean clicked = hit > 2 && ImGui.invisibleButton("##card", w, hit);
            over = hit > 2 && ImGui.isItemHovered();
            active = hit > 2 && ImGui.isItemActive();
            float mx = ImGui.getMousePosX(), my = ImGui.getMousePosY();
            setting = over && c.more.at > 0.4f && mx > x + w - 62 * z && my > y + h / 2 + 2 * z;
            if (over) {
                SoftUi.hover("liq.m" + m.id());
            }
            if (clicked && setting || over && ImGui.isMouseClicked(1)) {
                SoftUi.click();
                select(selected == m ? null : m);
                ripple(c, mx - x, my - y);
            } else if (clicked) {
                ripple(c, mx - x, my - y);
                press(m, x + w - 35 * z, y + h / 2 - 12 * z * c.more.at);
            }
            if (over && ImGui.isMouseClicked(2)) {
                GuiStyleModule.toggleFavorite(m);
                SoftUi.select();
                ClickFx.burst(ClickFx.STAR, mx, my, new int[]{0xFFFFD36B, 0xFFFFFFFF}, 9, z, 0.7f);
            }
            ImGui.popID();
        }
        boolean open = m == selected;
        float lift = c.lift.once(over ? 1 : 0, 0.3f, 0.68f), dip = c.dip.once(active ? 1 : 0, 0.22f, 0.55f), on = c.on.once(m.isEnabled() && !m.isAction() ? 1 : 0, 0.34f, 0.72f);
        float more = c.more.once(over ? 1 : 0, 0.28f, 0.8f), o = Math.max(0, Math.min(1, on));
        c.ripple += dt;
        int accent = SoftUi.accent();
        float sel = Spring.to("liq.sel" + m.id(), open, 0.3f, 1);
        int off1 = with(0xFFFFFF, 0.067f + 0.045f * lift + 0.05f * sel), off2 = with(0xFFFFFF, 0.035f + 0.04f * lift + 0.05f * sel);
        int on1 = with(light(accent), 0.25f + 0.06f * lift), on2 = with(accent, 0.11f + 0.05f * lift);
        float t = Math.min(1, c.ripple / 0.65f), far = (float) Math.hypot(w, h);
        Glass.tile(dl, x, y, w, h, 20 * z).tint(GuiStyles.lerp(off1, on1, o), GuiStyles.lerp(off2, on2, o))
            .edge(GuiStyles.lerp(with(0xFFFFFF, 0.10f + 0.07f * lift + 0.3f * sel), with(GuiStyles.lerp(accent, 0xFFFFFFFF, 0.45f), 0.30f + 0.12f * lift + 0.3f * sel), o))
            .ripple(x + c.rippleX, y + c.rippleY, far * (1 - (1 - t) * (1 - t)), t < 1 ? 0.55f * (1 - t) : 0).alpha(alpha).draw();

        // icon
        float b = Math.min(42 * z, h - 16 * z), bx = x + 14 * z, by = y + (h - b) / 2;
        if (o < 0.99f) {
            Glass.tile(dl, bx, by, b, b, 14 * z).tint(0x1CFFFFFF, 0x10FFFFFF).edge(0x24FFFFFF).alpha(alpha * (1 - o)).draw();
        }
        if (o > 0.01f) {
            float g = (on - 1) * 3 * z * (on > 1 ? 1 : 0);
            Glass.gel(dl, bx - g, by - g, b + g * 2, b + g * 2, 14 * z, light(accent), dark(accent)).shadow(14 * z, 0.26f, 0).alpha(alpha * o).draw();
        }
        ModuleIcons.draw(dl, m, bx + b / 2, by + b / 2, 9.6f * z, SoftUi.fade(GuiStyles.lerp(0xC8FFFFFF, 0xFFFFFFFF, Math.max(o, lift)), alpha), 1.75f * z);

        // words
        float tx = x + 28 * z + b, free = x + w - 66 * z - tx - 6 * z;
        boolean desc = GuiStyleModule.descriptions();
        List<String> lines = desc ? wrap(m.description(), 12 * z, free, 2) : List.of();
        float block = 15.5f + (lines.isEmpty() ? 0 : 2.5f + lines.size() * 15.5f), ty = y + h / 2 - block * z / 2 + 12.6f * z;
        String name = SoftUi.fit(m.name(), true, 15.5f * z, free - (GuiStyleModule.isFavorite(m) ? 18 * z : 0));
        SoftUi.text(dl, name, true, tx, ty, 15.5f * z, SoftUi.fade(0xFFFFFFFF, alpha));
        if (GuiStyleModule.isFavorite(m)) {
            GuiStyles.star(dl, tx + width(name, true, 15.5f) + 11 * z, ty - 5 * z, 5.4f * z, SoftUi.abgr(SoftUi.fade(0xFFFFD36B, alpha)));
        }
        for (int i = 0; i < lines.size(); i++) {
            SoftUi.text(dl, lines.get(i), false, tx, ty + (18 + i * 15.5f) * z, 12 * z, SoftUi.fade(GuiStyles.lerp(SOFT, 0xB4FFFFFF, Math.max(lift, o * 0.6f)), alpha));
        }

        // switch, or an arrow for modules that only do something once; under the mouse it moves up for the settings button
        float cy = y + h / 2 - 12 * z * more;
        if (more > 0.02f && c.listed) {
            float k = Math.max(0, Math.min(1, more)), bw = 42 * z * (0.7f + 0.3f * k), bh = 20 * z * (0.7f + 0.3f * k), mx = x + w - 35 * z, my = y + h / 2 + (4 + 10 * more) * z;
            float lit = Spring.to("liq.set" + m.id(), setting, 0.24f, 0.8f);
            Glass.tile(dl, mx - bw / 2, my - bh / 2, bw, bh, bh / 2).tint(with(0xFFFFFF, 0.13f + 0.16f * lit), with(0xFFFFFF, 0.08f + 0.13f * lit)).edge(with(0xFFFFFF, 0.18f + 0.25f * lit)).alpha(alpha * k).draw();
            sliders(dl, mx, my, (5.6f + 0.7f * lit) * z, SoftUi.fade(0xFFFFFFFF, alpha * k * (0.75f + 0.25f * lit)));
        }
        if (m.isAction()) {
            SoftUi.chevron(dl, x + w - (30 - 3 * lift) * z, cy, 5.5f * z, SoftUi.fade(GuiStyles.lerp(SOFT, 0xFFFFFFFF, lift), alpha), 1.9f * z);
        } else {
            toggle(dl, x + w - 56 * z, cy - 12 * z, 42 * z, 24 * z, on, c.on.speed, accent, alpha);
        }
        SoftUi.zoom(dl, start, x + w / 2, y + h / 2, (0.92f + 0.08f * c.in.at) * (0.9f + 0.1f * edge) * (1 + 0.012f * lift) * (1 - 0.028f * dip));
    }

    private static void ripple(Card c, float x, float y) {
        c.rippleX = x;
        c.rippleY = y;
        c.ripple = 0;
    }

    private static void press(ClientModule m, float x, float y) {
        if (m.isAction()) {
            SoftUi.click();
            m.onClick();
            return;
        }
        m.toggle();
        SoftUi.toggled(m.isEnabled());
        if (m.isEnabled() && GuiStyleModule.confetti()) {
            ClickFx.switchedOn(x, y, SoftUi.accent(), z);
        }
    }

    /** Two small sliders: settings. */
    private static void sliders(ImDrawList dl, float x, float y, float r, int argb) {
        int col = SoftUi.abgr(argb);
        float t = Math.max(1, r * 0.26f);
        dl.addLine(x - r, y - r * 0.45f, x + r, y - r * 0.45f, col, t);
        dl.addLine(x - r, y + r * 0.45f, x + r, y + r * 0.45f, col, t);
        dl.addCircleFilled(x + r * 0.35f, y - r * 0.45f, r * 0.34f, col, 14);
        dl.addCircleFilled(x - r * 0.35f, y + r * 0.45f, r * 0.34f, col, 14);
    }

    // ---- settings ----

    private static void sheet(Object renderer, float wx, float wy, float ww, float wh, float cx, float cy, float s) {
        float in = SHEET.once(selected == null ? 0 : 1, selected == null ? 0.3f : 0.42f, selected == null ? 1 : 0.78f);
        ClientModule m = shown;
        if (m == null || in < 0.01f && selected == null) {
            shown = null;
            return;
        }
        float w = 376 * z, h = wh - 94 * z - 20 * z, x = wx + ww - 24 * z - w + (1 - in) * 90 * z, y = wy + 94 * z, alpha = a * Math.max(0, Math.min(1, in));
        boolean use = input && selected != null;
        ImGui.setCursorScreenPos(wx + ww - 24 * z - w - 8 * z, y - 10 * z);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);
        int flags = ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse;
        if (ImGui.beginChild("##liq_sheet", w + 26 * z, h + 24 * z, false, flags | (use ? 0 : ImGuiWindowFlags.NoInputs))) {
            ImDrawList dl = ImGui.getWindowDrawList();
            Glass.tile(dl, x, y, w, h, 24 * z).tint(0x1CFFFFFF, 0x10FFFFFF).edge(0x34FFFFFF).alpha(alpha).draw();
            float px = x + 22 * z, em = 19;
            boolean fav = GuiStyleModule.isFavorite(m);
            SoftUi.text(dl, SoftUi.fit(m.name(), true, em * z, w - 122 * z), true, px, y + 38 * z, em * z, SoftUi.fade(0xFFFFFFFF, alpha));
            List<String> lines = wrap(m.description(), 12.5f * z, w - 44 * z, 3);
            for (int i = 0; i < lines.size(); i++) {
                SoftUi.text(dl, lines.get(i), false, px, y + (60 + i * 16.5f) * z, 12.5f * z, SoftUi.fade(0x96FFFFFF, alpha));
            }
            float bs = 32 * z, bx = x + w - 16 * z - bs, by = y + 16 * z, was = a;
            a = alpha;
            boolean in0 = input;
            input = use;
            if (round(dl, "sheetClose", bx, by, bs)) {
                select(null);
            }
            float k = 4.4f * z, mx = bx + bs / 2, my = by + bs / 2;
            int white = SoftUi.abgr(SoftUi.fade(0xFFFFFFFF, alpha));
            dl.addLine(mx - k, my - k, mx + k, my + k, white, 1.7f * z);
            dl.addLine(mx + k, my - k, mx - k, my + k, white, 1.7f * z);
            if (round(dl, "sheetStar", bx - bs - 8 * z, by, bs)) {
                GuiStyleModule.toggleFavorite(m);
                if (!fav) {
                    ClickFx.burst(ClickFx.STAR, bx - bs / 2 - 8 * z, my, new int[]{0xFFFFD36B, 0xFFFFFFFF}, 10, z, 0.7f);
                }
            }
            float pop = Spring.to("liq.fav", fav, 0.36f, 0.45f);
            GuiStyles.star(dl, bx - bs / 2 - 8 * z, my, (6.4f + 1.4f * pop) * z, SoftUi.abgr(SoftUi.fade(GuiStyles.lerp(0x80FFFFFF, 0xFFFFD36B, pop), alpha)));
            input = in0;
            a = was;
            float top = 60 + Math.max(1, lines.size()) * 16.5f + 6, vh = h - top * z - 14 * z, u = rowUnit();
            settle(dl, cx, cy, s);
            ImGui.setCursorScreenPos(x + 10 * z, y + top * z);
            if (ImGui.beginChild("##liq_rows", w - 20 * z, vh, false, flags)) {
                SoftRows.melt(y + top * z, y + top * z + vh, 26 * z);
                float end = SoftRows.draw(renderer, m, 12 * z, 2 * z - SCROLL_SET.at, w - 44 * z, u, alpha, use);
                SoftRows.melt(0, 0, 0);
                float all = end + SCROLL_SET.at + 10 * z, most = Math.max(0, all - vh);
                if (use && ImGui.isWindowHovered(imgui.flag.ImGuiHoveredFlags.AllowWhenBlockedByActiveItem)) {
                    scrollSet -= ImGui.getIO().getMouseWheel() * 92 * z;
                }
                scrollSet = Math.max(-46 * z, Math.min(most + 46 * z, scrollSet));
                scrollSet += (Math.max(0, Math.min(most, scrollSet)) - scrollSet) * (1 - (float) Math.exp(-dt * 16));
                SCROLL_SET.once(scrollSet, 0.28f, 0.95f);
                ImDrawList rl = ImGui.getWindowDrawList();
                if (most > 1) {
                    float len = Math.max(30 * z, vh * vh / all), at = y + top * z + (vh - len) * Math.max(0, Math.min(1, SCROLL_SET.at / most));
                    SoftUi.rect(rl, x + w - 14 * z, at, 3 * z, len, 1.5f * z, SoftUi.fade(0x50FFFFFF, alpha));
                }
                settle(rl, cx, cy, s);
            }
            ImGui.endChild();
        }
        ImGui.endChild();
        ImGui.popStyleColor();
        ImGui.popStyleVar();
    }

    /** Opens the settings of a module here instead of in the client's card. */
    static void show(ClientModule m) {
        select(m);
    }
}
