package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImDrawListFlags;
import imgui.flag.ImGuiMouseCursor;
import java.util.List;

/**
 * The bar of the browser: bookmarks and history, back and forward, the tabs, chat, menu and X. The tab on top is the
 * address field too; a liquid pill glides to it when another tab is chosen.
 */
final class BrowserBar {
    static final BrowserField FIELD = new BrowserField();
    private static final float GAP = 4;
    private static float bx, by, bw, bh;
    private static BrowserPage drag;
    private static float grabX, startX;
    private static boolean moved, wasTop;

    private BrowserBar() {
    }

    static boolean over(float x, float y) {
        return x >= bx && y >= by - 20 && x < bx + bw && y < by + bh;
    }

    /** Puts the cursor into the address of the tab on top. */
    static void edit(BrowserPage p) {
        if (p.start()) {
            BrowserHome.focus();
        } else {
            FIELD.start(p.url);
        }
    }

    static void star(BrowserScreen s, BrowserPage p) {
        if (!p.start()) {
            boolean on = BrowserStore.mark(p.name(), p.url);
            SoftUi.toggled(on);
            s.say(on ? "Added to your bookmarks" : "Bookmark removed", on ? null : "Undo", () -> BrowserStore.mark(p.name(), p.url));
        }
    }

    static void draw(BrowserScreen s, ImDrawList dl, float x, float y, float w, float h, float z, float a) {
        bx = x;
        by = y;
        bw = w;
        bh = h;
        BrowserPage p = BrowserScreen.page();
        float deep = Math.max(0, Math.min(1, Spring.to("web.deep", p.whole && !p.start(), 0.3f, 1))); // above a page that fills the screen
        Glass.pane(dl, x, y, w, h, h / 2).tint(LiquidPanel.smoke(GuiStyles.lerp(0x8A15171F, 0xD0101219, deep)), LiquidPanel.smoke(GuiStyles.lerp(0xA20C0D13, 0xDC08090D, deep))).lens(h * 0.36f, 30 * z * GuiStyleModule.bend()).shadow(14 * z, 0.3f, 2 * z).alpha(a).draw();
        float size = 32 * z, pad = (h - size) / 2, cy = y + pad, cx = x + pad;
        if (BrowserUi.round(dl, "##lib", "side", cx, cy, size, true, BrowserPanels.libraryOpen(), a)) {
            BrowserPanels.library(-1);
        }
        if (!BrowserPanels.libraryOpen()) {
            tip("Bookmarks and history", cx, y + h, size);
        }
        cx += size + 2 * z;
        if (BrowserUi.round(dl, "##back", "back", cx, cy, size, p.back, false, a)) {
            p.back();
        }
        tip("Back", cx, y + h, size);
        cx += size + 2 * z;
        if (BrowserUi.round(dl, "##forward", "forward", cx, cy, size, p.forward, false, a)) {
            p.forward();
        }
        tip("Forward", cx, y + h, size);
        float left = cx + size + 7 * z, rx = x + w - pad - size;
        if (BrowserUi.round(dl, "##quit", "cross", rx, cy, size, true, false, a)) {
            s.quit(true);
        }
        tip("Close the browser. Esc hides it, pages stay open", rx, y + h, size);
        rx -= size + 2 * z;
        if (BrowserUi.round(dl, "##more", "more", rx, cy, size, true, BrowserPanels.mainMenuOpen(), a)) {
            BrowserPanels.mainMenu(s, p, rx + size, y + h + 8 * z);
        }
        tip("More", rx, y + h, size);
        BrowserModule m = BrowserModule.instance();
        if (m != null && net.minecraft.class_310.method_1551().field_1724 != null) {
            rx -= size + 2 * z;
            if (BrowserUi.round(dl, "##chat", "chat", rx, cy, size, true, m.showChat.get(), a)) {
                m.showChat.set(!m.showChat.get());
            }
            tip(m.showChat.get() ? "Hide the chat" : "Show the chat", rx, y + h, size);
        }
        tabs(s, dl, left, cy, rx - 7 * z - left, size, z, a, y + h);
    }

    private static void tip(String text, float x, float bottom, float size) {
        if (ImGui.isItemHovered()) {
            BrowserPanels.tip(text, x + size / 2, bottom);
        }
    }

    private static void tabs(BrowserScreen s, ImDrawList dl, float x, float y, float w, float h, float z, float a, float bottom) {
        List<BrowserPage> pages = BrowserScreen.PAGES;
        int n = pages.size();
        float gap = GAP * z, plus = h, room = w - plus - gap;
        float front = n == 1 ? Math.min(room, 640 * z) : Math.max(Math.min(room, 250 * z), Math.min(620 * z, room * 0.46f));
        float other = n == 1 ? 0 : Math.max(20 * z, Math.min(172 * z, (room - front) / (n - 1) - gap));
        if (n > 1) {
            front = Math.min(620 * z, Math.max(80 * z, room - (other + gap) * (n - 1)));
        }
        float all = front + (other + gap) * (n - 1) + gap + plus, at = x + Math.max(0, (w - all) / 2);
        BrowserPage p = BrowserScreen.page();
        float px = ImGui.getIO().getMousePosX();
        // a dragged tab changes places as soon as its middle passes another one
        if (drag != null && !pages.contains(drag) || !ImGui.isMouseDown(0)) {
            drag = null;
        }
        if (drag != null && moved) {
            int i = pages.indexOf(drag);
            float mid = px - grabX + drag.w.at / 2;
            int to = i;
            float edge = at;
            for (int k = 0; k < n; k++) {
                float kw = (k == BrowserScreen.active ? front : other) + gap;
                if (mid >= edge && (mid < edge + kw || k == n - 1)) {
                    to = k;
                }
                edge += kw;
            }
            if (to != i) {
                BrowserPage top = p;
                pages.remove(i);
                pages.add(to, drag);
                BrowserScreen.active = pages.indexOf(top);
                BrowserStore.touch();
                SoftUi.hover("tab" + to + System.nanoTime());
            }
        }
        dl.pushClipRect(x - 2 * z, y - h, x + w + 2 * z, y + h * 2, true);
        float goal = at;
        for (BrowserPage t : pages) {
            float tw = t == p ? front : other;
            if (!t.placed) {
                t.placed = true;
                t.x.jump(goal + (n > 1 ? tw / 2 : 0));
                t.w.jump(n > 1 ? 0 : tw);
            }
            t.w.once(tw, 0.36f, 0.86f);
            if (t == drag && moved) {
                t.x.jump(Math.max(x, Math.min(x + w - t.w.at, px - grabX)));
            } else {
                t.x.once(goal, 0.36f, 0.86f);
            }
            goal += tw + gap;
        }
        float[] pill = LiquidPanel.stretch(Spring.of("web.pillA", p.x.at), Spring.of("web.pillB", p.x.at + p.w.at), p.x.at, p.x.at + p.w.at);
        float stretch = Math.max(0, pill[1] - pill[0] - p.w.at), flat = Math.min(h * 0.12f, stretch * 0.02f), typed = Spring.to("web.typing", FIELD.active, 0.26f, 1);
        Glass.gel(dl, pill[0], y + flat, pill[1] - pill[0], h - flat * 2, h / 2 - flat, SoftUi.fade(0x3CFFFFFF, 1 - 0.3f * typed), SoftUi.fade(0x24FFFFFF, 1 - 0.3f * typed)).alpha(a).draw();
        if (typed > 0.01f) {
            SoftUi.outline(dl, pill[0], y, pill[1] - pill[0], h, h / 2, SoftUi.fade(SoftUi.accent(), typed * a), 1.6f * z);
        }
        int gone = -1;
        for (int pass = 0; pass < 2; pass++) { // the dragged one on top
            for (int i = 0; i < pages.size(); i++) {
                BrowserPage t = pages.get(i);
                if (t == drag && moved != (pass == 1) || t != drag && pass == 1) {
                    continue;
                }
                int hit = tab(s, dl, t, t == p, i, y, h, z, a, bottom);
                gone = hit == 2 ? i : gone;
            }
        }
        dl.popClipRect();
        float ax = Spring.to("web.plus", goal, 0.36f, 0.86f);
        if (BrowserUi.round(dl, "##plus", "plus", ax, y, plus, pages.size() < BrowserScreen.MOST_TABS, false, a)) {
            s.newTab();
        }
        tip("New tab", ax, bottom, plus);
        if (gone >= 0) {
            s.closeTab(gone);
        }
    }

    /** Draws one tab; 2 = close it. */
    private static int tab(BrowserScreen s, ImDrawList dl, BrowserPage t, boolean top, int i, float y, float h, float z, float a, float bottom) {
        float x = t.x.at, w = t.w.at, em = 13.2f * z, cy = y + h / 2, icon = 16 * z;
        if (w < 8 * z) {
            return 0;
        }
        String id = "##tab" + t.id;
        float show = Math.min(1, w / (70 * z)) * a;
        if (drag != null && moved && t != drag) { // what lies under the dragged tab makes room for it
            float under = Math.min(x + w, drag.x.at + drag.w.at) - Math.max(x, drag.x.at);
            show *= Math.max(0, Math.min(1, 1 - (under - 8 * z) / Math.max(1, Math.min(w * 0.5f, 60 * z))));
        }
        float buttons = top && !t.start() ? 2 * (h - 4 * z) + 4 * z : 0, mx = ImGui.getIO().getMousePosX();
        if (top && FIELD.active) {
            BrowserUi.site(dl, t.url, x + 17 * z, cy, icon, show);
            String url = FIELD.draw(dl, "##address", "Search or type an address", x + 32 * z, y, w - 48 * z, h, em, a);
            if (url != null) {
                s.go(url);
            }
            return 0;
        }
        ImGui.setCursorScreenPos(x, y);
        ImGui.invisibleButton(id, Math.max(1, w - buttons), h);
        boolean over = ImGui.isItemHovered(), press = ImGui.isItemActivated(), hit = ImGui.isItemDeactivated();
        boolean closes = w > 88 * z && (BrowserScreen.PAGES.size() > 1 || !t.start()), onIcon = over && closes && mx < x + 30 * z;
        float hv = Spring.to("web" + id + "h", over, 0.22f, 1), kill = closes ? hv : 0;
        if (over) {
            ImGui.setMouseCursor(top && !onIcon ? ImGuiMouseCursor.TextInput : ImGuiMouseCursor.Hand);
            if (ImGui.isMouseClicked(2)) {
                return 2;
            }
            if (ImGui.isMouseClicked(1)) {
                BrowserPanels.tabMenu(s, t, i, mx, bottom + 6 * z);
            }
            if (!top || onIcon) {
                BrowserPanels.tip(onIcon ? "Close" : t.name(), onIcon ? x + 17 * z : x + w / 2, bottom);
            }
        }
        if (press && !onIcon) {
            drag = t;
            grabX = mx - x;
            startX = mx;
            moved = false;
            wasTop = top; // the click that brings a tab to the front does not open its address
            if (!top) {
                s.show(i);
                SoftUi.select();
            }
        }
        if (t == drag && !moved && Math.abs(mx - startX) > 6 * z) {
            moved = true;
        }
        if (hit && over) {
            if (onIcon) {
                return 2;
            }
            if (top && wasTop && !moved) {
                edit(t);
            }
        }
        if (!top && hv > 0.01f) {
            Glass.tile(dl, x, y, w, h, h / 2).tint(0x20FFFFFF, 0x14FFFFFF).edge(0x20FFFFFF).mouse(0.4f).alpha(hv * a).draw();
        }
        dl.pushClipRect(x, y, x + w - 6 * z, y + h, true);
        float ix = Math.min(x + 17 * z, x + w / 2);
        if (t.loading && !top) {
            BrowserUi.spinner(dl, ix, cy, icon * 0.42f, show * (1 - kill));
        } else if (t.start()) {
            ModuleIcons.draw(dl, top ? "search" : "spark", ix, cy, icon * 0.42f, BrowserUi.white(0.75f * show * (1 - kill)), 1.4f * z);
        } else {
            BrowserUi.site(dl, t.url, ix, cy, icon, show * (1 - kill));
        }
        if (kill > 0.01f) {
            ModuleIcons.draw(dl, "cross", ix, cy, icon * (onIcon ? 0.4f : 0.34f), BrowserUi.white((onIcon ? 1 : 0.7f) * kill * a), 1.5f * z);
        }
        float tx = x + 31 * z, wide = w - 31 * z - (top ? buttons : 0) - 12 * z;
        if (wide > 14 * z) {
            if (!top) {
                BrowserUi.text(dl, SoftUi.fit(t.name(), false, em, wide), false, tx, cy, em, BrowserUi.white((0.62f + 0.3f * hv) * show));
            } else if (t.start()) {
                BrowserUi.text(dl, SoftUi.fit("Search or type an address", false, em, wide), false, tx, cy, em, BrowserUi.white(0.6f * show));
            } else {
                address(dl, t, tx, cy, wide, em, z, show);
            }
        }
        dl.popClipRect();
        if (top && !t.start()) {
            float bs = h - 4 * z, sx = x + w - buttons, sy = y + 2 * z;
            boolean marked = BrowserStore.bookmark(t.url) != null;
            if (BrowserUi.round(dl, "##star", "star", sx, sy, bs, true, false, show)) {
                star(s, t);
            }
            tip(marked ? "Remove the bookmark" : "Bookmark this page", sx, bottom, bs);
            float lit = Spring.to("web.star", marked, 0.3f, 0.6f);
            if (lit > 0.01f) {
                star(dl, sx + bs / 2, sy + bs / 2, bs * 0.21f * lit, SoftUi.fade(0xFFFFC94D, Math.min(1, lit) * show));
            }
            if (BrowserUi.round(dl, "##load", t.loading ? "cross" : "reload", sx + bs + z, sy, bs, true, false, show)) {
                if (t.loading) {
                    t.stop();
                } else {
                    t.reload();
                }
            }
            tip(t.loading ? "Stop" : "Load again", sx + bs + z, bottom, bs);
            // thin line that fills while the page loads
            float on = Spring.to("web.load", t.progress < 1, 0.35f, 1);
            if (on > 0.01f) {
                float lx = x + h * 0.4f, lw = (w - h * 0.8f) * t.progress, ly = y + h - 2.4f * z;
                Glass.glow(dl, lx, ly, lw, 1.6f * z, z, SoftUi.fade(SoftUi.accent(), 0.8f), 6 * z).alpha(on * a).draw();
                SoftUi.rect(dl, lx, ly, lw, 1.8f * z, 0.9f * z, SoftUi.fade(GuiStyles.lerp(SoftUi.accent(), 0xFFFFFFFF, 0.35f), on * a));
            }
        }
        return 0;
    }

    /** Lock, name of the site in bold, the rest of the address in grey. */
    private static void address(ImDrawList dl, BrowserPage t, float x, float cy, float w, float em, float z, float a) {
        String host = SoftUi.clean(BrowserStore.host(t.url)), brief = SoftUi.clean(BrowserStore.brief(t.url)), rest = brief.startsWith(host) ? brief.substring(host.length()) : "";
        if (!t.secure()) {
            ModuleIcons.draw(dl, "warn", x + 6 * z, cy, 6 * z, SoftUi.fade(0xFFFFC46B, a), 1.3f * z);
            x += 18 * z;
            w -= 18 * z;
        }
        host = SoftUi.fit(host, true, em, w);
        BrowserUi.text(dl, host, true, x, cy, em, BrowserUi.white(a));
        float used = SoftUi.width(host, true, em) + z;
        if (w - used > 24 * z && !rest.isEmpty()) {
            BrowserUi.text(dl, SoftUi.fit(rest, false, em, w - used), false, x + used, cy, em, BrowserUi.white(0.45f * a));
        }
    }

    private static void star(ImDrawList dl, float cx, float cy, float r, int argb) {
        float[] p = {0, -0.94f, 0.28f, -0.32f, 0.94f, -0.26f, 0.44f, 0.18f, 0.6f, 0.84f, 0, 0.5f, -0.6f, 0.84f, -0.44f, 0.18f, -0.94f, -0.26f, -0.28f, -0.32f};
        int col = SoftUi.abgr(argb), flags = dl.getFlags();
        dl.setFlags(flags & ~ImDrawListFlags.AntiAliasedFill); // soft edges between the parts would show as lines
        for (int i = 0; i < 10; i++) { // from the middle, because the shape is not convex
            int j = (i + 1) % 10;
            dl.addTriangleFilled(cx, cy, cx + p[i * 2] * r, cy + p[i * 2 + 1] * r, cx + p[j * 2] * r, cy + p[j * 2 + 1] * r, col);
        }
        dl.setFlags(flags);
        ModuleIcons.draw(dl, "star", cx, cy, r, argb, Math.max(1, r * 0.16f));
    }

    /** The list below the address; drawn after everything else. */
    static String hits(float bottom) {
        BrowserPage p = BrowserScreen.page();
        float w = Math.max(p.w.at, 420 * BrowserUi.z), x = Math.max(10 * BrowserUi.z, p.x.at - (w - p.w.at) / 2);
        return FIELD.list(x, bottom, w);
    }
}
