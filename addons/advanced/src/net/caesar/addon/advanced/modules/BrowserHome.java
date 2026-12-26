package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import java.time.LocalDateTime;
import java.time.chrono.IsoChronology;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Start page of a new tab: clock, search field, bookmarks as tiles, what was open last. Drawn by us, without Chromium. */
final class BrowserHome {
    private static final BrowserField FIELD = new BrowserField();
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH);
    /** Where each tile is on its way to; tiles glide when one is added, removed or dragged. */
    private static final Map<BrowserStore.Site, Spring[]> PLACES = new IdentityHashMap<>();
    private static Boolean half;
    private static int page = -1;
    private static BrowserStore.Site drag;
    private static float grabX, grabY, downX, downY;
    private static boolean moved;

    private BrowserHome() {
    }

    static void reset() {
        page = -1;
        drag = null;
        PLACES.clear();
        FIELD.stop();
    }

    static void focus() {
        FIELD.start("");
    }

    /** Draws the page and returns an address to open, or null. */
    static String draw(BrowserScreen s, ImDrawList dl, BrowserPage p, float x, float y, float w, float h, float z, float a) {
        if (page != p.id) {
            page = p.id;
            FIELD.start("");
            Spring.forget("web.home");
        }
        float in = Spring.of("web.home", 0).once(1, 0.7f, 0.9f), cx = x + w / 2;
        float search = Math.min(580 * z, w - 40 * z), tile = 96 * z, tall = 102 * z;
        int across = Math.max(3, Math.min(8, (int) ((w - 40 * z) / tile))), marks = Math.min(BrowserStore.BOOKMARKS.size(), across * 2), lines = (marks + across - 1) / across;
        List<BrowserStore.Site> late = recent();
        float all = 146 * z + 52 * z + 34 * z + lines * tall + (late.isEmpty() ? 0 : 92 * z), top = y + Math.max(6 * z, (h - 50 * z - all) * 0.42f);
        String out = null;

        // clock
        LocalDateTime now = LocalDateTime.now();
        float ca = a * Math.min(1, in * 1.2f), rise = (1 - in) * 24 * z;
        clock(dl, now, cx, top - rise, z, ca);
        BrowserUi.centered(dl, DAY.format(now), true, cx, top + 118 * z - rise, 16 * z, BrowserUi.white(0.82f * ca));

        // tiles
        float ty = top + 146 * z + 52 * z + 34 * z, fromX = cx - Math.min(across, Math.max(1, marks)) * tile / 2;
        String hit = tiles(s, dl, fromX, ty, across, marks, tile, tall, z, a, in);
        out = hit != null ? hit : out;
        if (!late.isEmpty()) {
            hit = late(s, dl, late, cx, ty + lines * tall + 16 * z, w, z, a * Math.max(0, Math.min(1, in * 2 - 1)));
            out = hit != null ? hit : out;
        }
        if (!BrowserHost.start()) {
            setup(dl, cx, y + h - 26 * z, z, a, "");
        }

        // search field, after the tiles so that its list lies above them
        float sx = cx - search / 2, sy = top + 146 * z + rise * 0.4f, sh = 52 * z, lit = Spring.to("web.homeLit", FIELD.active, 0.3f, 1);
        Glass.pane(dl, sx, sy, search, sh, sh / 2).tint(LiquidPanel.smoke(0x7A181A24), LiquidPanel.smoke(0x8E0E0F16)).lens(sh * 0.36f, 34 * z * GuiStyleModule.bend()).shadow(30 * z, 0.4f, 8 * z).alpha(ca).draw();
        SoftUi.outline(dl, sx, sy, search, sh, sh / 2, SoftUi.fade(SoftUi.accent(), 0.8f * lit * ca), 1.6f * z);
        ModuleIcons.draw(dl, "search", sx + 27 * z, sy + sh / 2, 8.5f * z, BrowserUi.white(0.8f * ca), 1.8f * z);
        String url = FIELD.draw(dl, "##home", "Search with " + BrowserModule.searchName() + " or type an address", sx + 48 * z, sy, search - 72 * z, sh, 16 * z, ca);
        fieldX = sx;
        fieldY = sy + sh + 8 * z;
        fieldW = search;
        return url != null ? url : out;
    }

    private static float fieldX, fieldY, fieldW;

    static String hits() {
        return FIELD.list(fieldX, fieldY, fieldW);
    }

    static boolean lists() {
        return FIELD.lists();
    }

    static void clear() {
        FIELD.start("");
    }

    // ---- clock ----

    private static void clock(ImDrawList dl, LocalDateTime now, float cx, float y, float z, float a) {
        if (half == null) {
            half = DateTimeFormatterBuilder.getLocalizedDateTimePattern(null, FormatStyle.SHORT, IsoChronology.INSTANCE, Locale.getDefault()).contains("a");
        }
        int hour = half ? (now.getHour() + 11) % 12 + 1 : now.getHour();
        String time = (half || hour > 9 ? "" : "0") + hour + ":" + (now.getMinute() < 10 ? "0" : "") + now.getMinute(), end = half ? now.getHour() < 12 ? "AM" : "PM" : "";
        ImFont f = SoftUi.clock();
        int size = Math.round(112 * z * SoftUi.LINE);
        if (f == null) {
            BrowserUi.centered(dl, time + (end.isEmpty() ? "" : " " + end), true, cx, y + 56 * z, 64 * z, BrowserUi.white(a));
            return;
        }
        // figures of the same width, so that the clock stands still
        float digit = 0, colon = f.calcTextSizeAX(size, 9999, 0, ":");
        for (char c = '0'; c <= '9'; c++) {
            digit = Math.max(digit, f.calcTextSizeAX(size, 9999, 0, String.valueOf(c)));
        }
        float wide = 0;
        for (char c : time.toCharArray()) {
            wide += c == ':' ? colon : digit;
        }
        float x = cx - wide / 2, top = y + 56 * z - size * 0.5f;
        Glass.glow(dl, x + digit * 0.4f, y + 34 * z, wide - digit * 0.8f, 44 * z, 22 * z, 0x3C000000, 60 * z).alpha(a).draw();
        for (char c : time.toCharArray()) {
            float cw = c == ':' ? colon : digit, own = f.calcTextSizeAX(size, 9999, 0, String.valueOf(c));
            dl.addText(f, size, x + (cw - own) / 2, top - (c == ':' ? size * 0.055f : 0), SoftUi.abgr(BrowserUi.white(0.97f * a)), String.valueOf(c));
            x += cw;
        }
        if (!end.isEmpty()) {
            BrowserUi.text(dl, end, true, x + 8 * z, y + 84 * z, 18 * z, BrowserUi.white(0.7f * a));
        }
    }

    // ---- bookmarks ----

    private static String tiles(BrowserScreen s, ImDrawList dl, float x, float y, int across, int count, float tile, float tall, float z, float a, float in) {
        List<BrowserStore.Site> all = BrowserStore.BOOKMARKS;
        float mx = ImGui.getIO().getMousePosX(), my = ImGui.getIO().getMousePosY();
        if (!ImGui.isMouseDown(0) && drag != null && !moved || drag != null && !all.contains(drag)) {
            drag = null;
        }
        if (drag != null && moved) {
            int to = Math.max(0, Math.min(count - 1, (int) Math.floor((my - y) / tall) * across + Math.max(0, Math.min(across - 1, (int) Math.floor((mx - x) / tile))))), i = all.indexOf(drag);
            if (to != i) {
                all.remove(i);
                all.add(to, drag);
                BrowserStore.touch();
                SoftUi.hover("site" + to + System.nanoTime());
            }
            if (!ImGui.isMouseDown(0)) {
                drag = null;
            }
        }
        String out = null;
        for (int i = 0; i < count && i < all.size(); i++) {
            BrowserStore.Site site = all.get(i);
            float gx = x + i % across * tile, gy = y + i / across * tall;
            Spring[] at = PLACES.computeIfAbsent(site, k -> new Spring[]{new Spring(gx), new Spring(gy), new Spring(0)});
            boolean held = site == drag && moved;
            float dt = Math.min(0.05f, Math.max(0.0005f, ImGui.getIO().getDeltaTime()));
            if (held) {
                at[0].jump(mx - grabX);
                at[1].jump(my - grabY);
            } else {
                at[0].step(gx, 0.4f, 0.78f, dt);
                at[1].step(gy, 0.4f, 0.78f, dt);
            }
            float pop = at[2].step(in > 0.12f + i * 0.035f ? 1 : 0, 0.42f, 0.68f, dt), show = Math.max(0, Math.min(1, pop)) * a;
            float tx = at[0].at, ty = at[1].at, box = 60 * z, bx = tx + (tile - box) / 2, by = ty + 2 * z;
            ImGui.setCursorScreenPos(tx + 5 * z, ty);
            ImGui.invisibleButton("##site" + System.identityHashCode(site), tile - 10 * z, tall - 10 * z);
            boolean over = ImGui.isItemHovered() && drag == null || held;
            float hv = Spring.to("web.site" + System.identityHashCode(site), over, 0.3f, 0.62f);
            if (ImGui.isItemActivated()) {
                drag = site;
                grabX = mx - tx;
                grabY = my - ty;
                downX = mx;
                downY = my;
                moved = false;
            }
            if (site == drag && !moved && Math.hypot(mx - downX, my - downY) > 7 * z) {
                moved = true;
            }
            if (ImGui.isItemDeactivated() && ImGui.isItemHovered() && !moved) {
                out = site.url;
            }
            if (over && !held) {
                ImGui.setMouseCursor(imgui.flag.ImGuiMouseCursor.Hand);
                SoftUi.hover("site" + System.identityHashCode(site));
                if (ImGui.isMouseClicked(2)) {
                    s.openTab(site.url, false);
                } else if (ImGui.isMouseClicked(1)) {
                    BrowserPanels.siteMenu(s, site, true, mx, my);
                }
            }
            int from = dl.getVtxCurrentIdx();
            Glass.pane(dl, bx, by, box, box, 18 * z).tint(LiquidPanel.smoke(GuiStyles.lerp(0x7416182A, 0x84303448, Math.max(0, Math.min(1, hv)))), LiquidPanel.smoke(0x8A0D0E15)).lens(12 * z, 26 * z * GuiStyleModule.bend())
                .shadow((16 + 12 * hv) * z, 0.36f, (5 + 5 * hv) * z).alpha(show).draw();
            BrowserUi.site(dl, site.url, bx + box / 2, by + box / 2, 32 * z, show);
            String name = SoftUi.fit(SoftUi.clean(site.name()), false, 12.6f * z, tile - 10 * z);
            BrowserUi.centered(dl, name, false, tx + tile / 2, by + box + 15 * z, 12.6f * z, BrowserUi.white((0.8f + 0.2f * hv) * show));
            SoftUi.zoom(dl, from, bx + box / 2, by + box / 2, (0.8f + 0.2f * pop) * (1 + 0.06f * hv + (held ? 0.05f : 0)));
        }
        return out;
    }

    // ---- last visited ----

    /** The newest pages of different sites that are no bookmarks. */
    private static List<BrowserStore.Site> recent() {
        List<BrowserStore.Site> out = new ArrayList<>();
        for (int i = 0; i < Math.min(60, BrowserStore.HISTORY.size()) && out.size() < 4; i++) {
            BrowserStore.Site s = BrowserStore.HISTORY.get(i);
            boolean known = BrowserStore.bookmark(s.url) != null;
            for (BrowserStore.Site o : out) {
                known |= BrowserStore.host(o.url).equals(BrowserStore.host(s.url));
            }
            if (!known) {
                out.add(s);
            }
        }
        return out;
    }

    private static String late(BrowserScreen s, ImDrawList dl, List<BrowserStore.Site> list, float cx, float y, float w, float z, float a) {
        float cw = Math.min(196 * z, (w - 40 * z) / list.size() - 8 * z), ch = 48 * z, x = cx - (cw + 8 * z) * list.size() / 2 + 4 * z;
        BrowserUi.centered(dl, "Last visited", true, cx, y, 12.6f * z, BrowserUi.white(0.55f * a));
        String out = null;
        for (int i = 0; i < list.size(); i++) {
            BrowserStore.Site site = list.get(i);
            float ty = y + 16 * z;
            ImGui.setCursorScreenPos(x, ty);
            boolean hit = ImGui.invisibleButton("##late" + i, cw, ch), over = ImGui.isItemHovered();
            float hv = Spring.to("web.late" + i, over, 0.28f, 0.7f);
            int from = dl.getVtxCurrentIdx();
            Glass.pane(dl, x, ty, cw, ch, 16 * z).tint(LiquidPanel.smoke(GuiStyles.lerp(0x7416182A, 0x84303448, Math.max(0, Math.min(1, hv)))), LiquidPanel.smoke(0x8A0D0E15)).lens(11 * z, 22 * z * GuiStyleModule.bend())
                .shadow(14 * z, 0.3f, 4 * z).alpha(a).draw();
            BrowserUi.site(dl, site.url, x + 25 * z, ty + ch / 2, 22 * z, a);
            float tx = x + 45 * z, tw = cw - 57 * z;
            BrowserUi.text(dl, SoftUi.fit(SoftUi.clean(site.name()), true, 12.6f * z, tw), true, tx, ty + 17 * z, 12.6f * z, BrowserUi.white(0.95f * a));
            BrowserUi.text(dl, SoftUi.fit(BrowserStore.host(site.url), false, 11.4f * z, tw), false, tx, ty + 32 * z, 11.4f * z, BrowserUi.white(0.52f * a));
            SoftUi.zoom(dl, from, x + cw / 2, ty + ch / 2, 1 + 0.025f * hv);
            if (over) {
                ImGui.setMouseCursor(imgui.flag.ImGuiMouseCursor.Hand);
                SoftUi.hover("late" + i);
                if (ImGui.isMouseClicked(2)) {
                    s.openTab(site.url, false);
                }
            }
            if (hit) {
                out = site.url;
            }
            x += cw + 8 * z;
        }
        return out;
    }

    // ---- how far the engine is ----

    /** Line with a bar while Chromium is loaded and started; with it running, only the address that is opened. */
    static void setup(ImDrawList dl, float cx, float cy, float z, float a, String url) {
        float em = 13 * z;
        if (BrowserHost.start()) {
            if (!url.isEmpty()) {
                BrowserUi.centered(dl, BrowserStore.host(url), false, cx, cy, em, BrowserUi.white(0.6f * a));
            }
            return;
        }
        float[] part = new float[1];
        String text = BrowserHost.error() != null ? BrowserHost.error() : BrowserHost.stage(part);
        boolean bar = BrowserHost.error() == null && part[0] > 0 && part[0] < 1;
        if (bar) {
            text += "  " + Math.round(part[0] * 100) + "%";
        }
        float w = SoftUi.width(text, false, em) + 32 * z, h = 30 * z, x = cx - w / 2, y = cy - h / 2;
        Glass.pane(dl, x, y, w, h, h / 2).tint(LiquidPanel.smoke(0x9014161E), LiquidPanel.smoke(0xA40B0C12)).lens(10 * z, 20 * z * GuiStyleModule.bend()).shadow(18 * z, 0.36f, 5 * z).alpha(a).draw();
        if (bar) {
            dl.pushClipRect(x, y, x + w * part[0], y + h, true);
            Glass.gel(dl, x, y, w, h, h / 2, SoftUi.fade(SoftUi.accent(), 0.6f), SoftUi.fade(SoftUi.accent(), 0.42f)).alpha(a).draw();
            dl.popClipRect();
        }
        BrowserUi.centered(dl, text, false, cx, cy, em, BrowserUi.white(0.92f * a));
    }
}
