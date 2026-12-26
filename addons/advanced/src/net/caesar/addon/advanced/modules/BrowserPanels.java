package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.anubis.client.module.setting.ModeSetting;
import net.minecraft.class_310;
import org.cef.browser.CefFrame;

/** What opens above the page: bookmarks and history, menus, questions of pages, search on the page, notes, names of buttons. */
final class BrowserPanels {
    /** One line of a menu; null as the line = a gap. */
    private record Item(String icon, String label, String keys, boolean works, Runnable action) {
    }

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH), HOUR = DateTimeFormatter.ofPattern("HH:mm");
    private static final String ZOOM = "Zoom";
    private static final String[] SHELVES = {"Bookmarks", "History", "Settings"};

    private static boolean library;
    private static int shelf;
    private static final ImString SEARCH = new ImString(128), WORDS = new ImString(256), ANSWER = new ImString(1024);
    private static List<Item> items;
    private static float menuX, menuY;
    private static int menuFrame;
    private static boolean main;
    private static BrowserPage.Question own, asked;
    private static boolean finding, grabFind;
    private static String found = "";
    private static String note = "", noteButton;
    private static Runnable noteAction;
    private static long noteTill;
    private static String tip = "", wanted = "";
    private static float tipX, tipY;
    private static long tipSince;

    private BrowserPanels() {
    }

    static void reset() {
        library = finding = main = false;
        items = null;
        own = asked = null;
        noteTill = 0;
        tip = wanted = "";
    }

    /** The page gets neither mouse nor keys while a menu or a question is open. */
    static boolean busy() {
        return items != null || question(BrowserScreen.page()) != null;
    }

    /** Esc closes the topmost of these; false when nothing was open. */
    static boolean escape(BrowserPage p) {
        if (question(p) != null) {
            answer(p, null);
        } else if (items != null) {
            items = null;
        } else if (p.start() && BrowserHome.lists()) {
            BrowserHome.clear();
        } else if (finding) {
            closeFind();
        } else if (library) {
            library = false;
            SoftUi.click();
        } else {
            return false;
        }
        return true;
    }

    static void draw(BrowserScreen s, BrowserPage p, float x, float y, float sw, float sh, float z) {
        shelf(s, x, y, 340 * z, sh - y - x, z);
        find(p, z);
        note(z, sw, sh);
        String url = p.start() ? BrowserHome.hits() : BrowserBar.FIELD.active ? BrowserBar.hits(y) : null;
        if (url != null) {
            s.go(url);
        }
        question(p, sw, sh, z);
        menu(s, sw, sh, z);
        tip(z, sw);
    }

    // ---- bookmarks and history ----

    static boolean libraryOpen() {
        return library;
    }

    /** Opens the sheet with bookmarks (0), history (1) or settings (2); the same again, or -1, closes it. */
    static void library(int which) {
        library = !library || which >= 0 && which != shelf;
        shelf = which >= 0 ? which : shelf;
        SEARCH.set("");
        SoftUi.resetScroll("web.shelf");
        SoftUi.click();
    }

    private static void shelf(BrowserScreen s, float x, float y, float w, float h, float z) {
        float in = Spring.to("web.shelf", library, 0.42f, library ? 0.82f : 1);
        if (in < 0.01f) {
            return;
        }
        float a = Math.max(0, Math.min(1, in * 1.4f)), wx = x - (w + x * 2) * (1 - in), pad = 10 * z;
        if (BrowserUi.begin("##web_shelf", wx, y, w, h, 22 * z, a)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            ImGui.pushFont(SoftUi.font(false, Math.round(13.4f * z * SoftUi.LINE)));
            ImGui.setCursorScreenPos(wx + pad, y + pad);
            int tab = LiquidWidgets.tabs("##web_shelves", SHELVES, shelf, w - pad * 2, 34 * z);
            ImGui.popFont();
            if (tab >= 0 && tab != shelf) {
                shelf = tab;
                SEARCH.set("");
                SoftUi.resetScroll("web.shelf");
            }
            float fy = y + pad + 42 * z, fh = 32 * z, ly = shelf == 2 ? fy + 2 * z : fy + fh + 8 * z, foot = shelf == 1 && !BrowserStore.HISTORY.isEmpty() ? 44 * z : 0;
            if (shelf != 2) {
                field(dl, "##web_find", SEARCH, shelf == 0 ? "Search bookmarks" : "Search history", wx + pad, fy, w - pad * 2, fh, z, a, "search", false);
            }
            ImGui.setCursorScreenPos(wx + pad * 0.6f, ly);
            if (ImGui.beginChild("##web_list", w - pad * 1.2f, y + h - ly - pad - foot, false, ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse)) {
                if (shelf == 2) {
                    float all = BrowserPrefs.draw(s, w - pad * 1.2f, z, a);
                    ImGui.setCursorPos(0, 0);
                    ImGui.dummy(1, all);
                } else {
                    rows(s, w - pad * 1.2f, z, a);
                }
                SoftUi.scroll("web.shelf", 90 * z, true);
            }
            ImGui.endChild();
            if (foot > 0 && BrowserUi.pill(ImGui.getWindowDrawList(), "##web_clear", "Clear history", wx + pad, y + h - pad - 32 * z, w - pad * 2, 32 * z, false, a)) {
                askClearHistory();
            }
        }
        BrowserUi.end();
    }

    static void askClearHistory() {
        int n = BrowserStore.HISTORY.size();
        ask("Clear history", n == 0 ? "The history is empty." : "Remove all " + n + " pages from the history?", null, t -> BrowserStore.clearHistory());
    }

    static void askClearCookies(BrowserScreen s) {
        ask("Clear cookies", "All sites forget you: you are signed out everywhere in this browser.", null, t -> {
            BrowserHost.clearCookies();
            s.say("Cookies cleared", null, null);
        });
    }

    private static void rows(BrowserScreen s, float w, float z, float a) {
        ImDrawList dl = ImGui.getWindowDrawList();
        String[] words = SEARCH.get().toLowerCase(Locale.ROOT).strip().split("\\s+");
        List<BrowserStore.Site> list = shelf == 0 ? BrowserStore.BOOKMARKS : BrowserStore.HISTORY;
        float row = 44 * z, y = 0, from = ImGui.getScrollY() - row, to = ImGui.getScrollY() + ImGui.getWindowHeight() + row;
        float wx = ImGui.getWindowPosX(), wy = ImGui.getWindowPosY() - ImGui.getScrollY(), em = 13 * z;
        LocalDate day = null;
        BrowserStore.Site gone = null;
        for (int i = 0; i < list.size(); i++) {
            BrowserStore.Site site = list.get(i);
            String all = (site.title + " " + site.url).toLowerCase(Locale.ROOT);
            boolean fits = true;
            for (String word : words) {
                fits &= all.contains(word);
            }
            if (!fits) {
                continue;
            }
            if (shelf == 1) {
                LocalDate d = Instant.ofEpochMilli(site.at).atZone(ZoneId.systemDefault()).toLocalDate();
                if (!d.equals(day)) {
                    day = d;
                    LocalDate now = LocalDate.now();
                    if (y >= from && y <= to) {
                        BrowserUi.text(dl, d.equals(now) ? "Today" : d.equals(now.minusDays(1)) ? "Yesterday" : DAY.format(d), true, wx + 12 * z, wy + y + 16 * z, 12.4f * z, BrowserUi.white(0.6f * a));
                    }
                    y += 28 * z;
                }
            }
            if (y >= from && y <= to) {
                float ry = wy + y, mx = ImGui.getIO().getMousePosX();
                boolean open = BrowserStore.brief(site.url).equals(BrowserStore.brief(BrowserScreen.page().url));
                int hit = BrowserUi.row(dl, "##shelf" + i, wx, ry, w, row, open, a);
                boolean over = ImGui.isItemHovered(), cross = over && mx > wx + w - 34 * z;
                BrowserUi.site(dl, site.url, wx + 22 * z, ry + row / 2, 21 * z, a);
                String time = shelf == 1 && !over ? HOUR.format(Instant.ofEpochMilli(site.at).atZone(ZoneId.systemDefault())) : "";
                float tx = wx + 42 * z, tw = w - 42 * z - 42 * z;
                BrowserUi.text(dl, SoftUi.fit(SoftUi.clean(site.name()), true, em, tw), true, tx, ry + 15.5f * z, em, BrowserUi.white(0.95f * a));
                BrowserUi.text(dl, SoftUi.fit(SoftUi.clean(BrowserStore.brief(site.url)), false, 11.6f * z, tw), false, tx, ry + 30 * z, 11.6f * z, BrowserUi.white(0.5f * a));
                BrowserUi.text(dl, time, false, wx + w - 12 * z - SoftUi.width(time, false, 11.4f * z), ry + row / 2, 11.4f * z, BrowserUi.white(0.45f * a));
                if (over) {
                    ModuleIcons.draw(dl, "cross", wx + w - 20 * z, ry + row / 2, 5.4f * z, BrowserUi.white((cross ? 1 : 0.55f) * a), 1.5f * z);
                }
                if (hit == 1 && cross) {
                    gone = site;
                } else if (hit == 1) {
                    s.go(site.url);
                } else if (hit == 2) {
                    s.openTab(site.url, false);
                } else if (hit == 3) {
                    siteMenu(s, site, shelf == 0, mx, ImGui.getIO().getMousePosY());
                }
            }
            y += row;
        }
        if (y == 0) {
            String text = !SEARCH.get().isBlank() ? "Nothing found" : shelf == 0 ? "No bookmarks yet. The star in the address adds one." : "No pages visited yet.";
            for (String line : LiquidPanel.wrap(text, em, w - 40 * z, 3)) {
                BrowserUi.centered(dl, line, false, wx + w / 2, wy + y + 40 * z, em, BrowserUi.white(0.5f * a));
                y += 19 * z;
            }
        }
        ImGui.setCursorPos(0, 0);
        ImGui.dummy(1, y);
        if (gone != null) {
            remove(s, gone, shelf == 0);
        }
    }

    private static void remove(BrowserScreen s, BrowserStore.Site site, boolean bookmark) {
        List<BrowserStore.Site> list = bookmark ? BrowserStore.BOOKMARKS : BrowserStore.HISTORY;
        int at = list.indexOf(site);
        if (at >= 0) {
            list.remove(at);
            BrowserStore.touch();
            s.say(bookmark ? "Bookmark removed" : "Removed from the history", "Undo", () -> {
                list.add(Math.min(at, list.size()), site);
                BrowserStore.touch();
            });
        }
    }

    /** Text field in a light pill. */
    private static boolean field(ImDrawList dl, String id, ImString text, String hint, float x, float y, float w, float h, float z, float a, String icon, boolean grab) {
        Glass.tile(dl, x, y, w, h, h / 2).tint(0x1CFFFFFF, 0x12FFFFFF).edge(0x26FFFFFF).mouse(0.4f).alpha(a).draw();
        float in = icon == null ? 14 * z : 30 * z, em = 13 * z;
        if (icon != null) {
            ModuleIcons.draw(dl, icon, x + 17 * z, y + h / 2, 5.6f * z, BrowserUi.white(0.6f * a), 1.4f * z);
        }
        boolean enter = BrowserUi.input(id, hint, text, x + in, y, w - in - 12 * z, h, em, a, grab);
        return enter;
    }

    // ---- menus ----

    static boolean mainMenuOpen() {
        return items != null && main;
    }

    private static void open(float x, float y, List<Item> list) {
        items = list;
        menuX = x;
        menuY = y;
        menuFrame = ImGui.getFrameCount();
        main = false;
        Spring.of("web.menu", 0).jump(0);
        SoftUi.click();
    }

    /** List with the choices of a setting; right = where its right edge goes. */
    static void choose(ModeSetting m, float right, float y) {
        List<Item> l = new ArrayList<>();
        for (String mode : m.modes()) {
            l.add(new Item(m.is(mode) ? "check" : "", mode, "", true, () -> m.set(mode)));
        }
        open(right - 268 * BrowserUi.z, y, l);
    }

    private static void copy(String text, String said) {
        class_310.method_1551().field_1774.method_1455(text);
        say(said, null, null);
    }

    static void mainMenu(BrowserScreen s, BrowserPage p, float right, float y) {
        if (mainMenuOpen()) {
            items = null;
            return;
        }
        boolean page = !p.start();
        List<Item> l = new ArrayList<>();
        l.add(new Item("plus", "New tab", "Ctrl+T", BrowserScreen.PAGES.size() < BrowserScreen.MOST_TABS, s::newTab));
        l.add(new Item("undo", "Reopen closed tab", "Ctrl+Shift+T", BrowserScreen.canReopen(), s::reopen));
        l.add(null);
        l.add(new Item("search", ZOOM, "", true, () -> { }));
        l.add(new Item("whole", "Full screen", "Ctrl+Shift+F", page, () -> s.whole(true)));
        l.add(new Item("text", "Find on page", "Ctrl+F", page, () -> find(p)));
        l.add(null);
        l.add(new Item("copy", "Copy address", "", page, () -> copy(p.url, "Address copied")));
        l.add(new Item("outside", "Open in my own browser", "", page, () -> BrowserScreen.outside(p.url)));
        l.add(null);
        l.add(new Item("gear", "Settings", "", !library || shelf != 2, () -> library(2)));
        open(right - 268 * BrowserUi.z, y, l);
        main = true;
    }

    static void tabMenu(BrowserScreen s, BrowserPage t, int i, float x, float y) {
        List<Item> l = new ArrayList<>();
        l.add(new Item("copy", "Duplicate", "", !t.start() && BrowserScreen.PAGES.size() < BrowserScreen.MOST_TABS, () -> {
            s.show(BrowserScreen.PAGES.indexOf(t));
            s.openTab(t.url, true);
        }));
        l.add(new Item("reload", "Load again", "", !t.start(), t::reload));
        l.add(new Item("star", BrowserStore.bookmark(t.url) != null ? "Remove bookmark" : "Bookmark", "", !t.start(), () -> BrowserBar.star(s, t)));
        l.add(null);
        l.add(new Item("cross", "Close", "", BrowserScreen.PAGES.size() > 1 || !t.start(), () -> s.closeTab(BrowserScreen.PAGES.indexOf(t))));
        l.add(new Item("cross", "Close the others", "", BrowserScreen.PAGES.size() > 1, () -> {
            for (BrowserPage o : new ArrayList<>(BrowserScreen.PAGES)) {
                if (o != t) {
                    s.closeTab(BrowserScreen.PAGES.indexOf(o));
                }
            }
        }));
        open(x, y, l);
    }

    /** Right mouse button on a bookmark or on a page of the history. */
    static void siteMenu(BrowserScreen s, BrowserStore.Site site, boolean bookmark, float x, float y) {
        List<Item> l = new ArrayList<>();
        l.add(new Item("plus", "Open in new tab", "", BrowserScreen.PAGES.size() < BrowserScreen.MOST_TABS, () -> s.openTab(site.url, false)));
        l.add(new Item("copy", "Copy address", "", true, () -> copy(site.url, "Address copied")));
        if (bookmark) {
            l.add(new Item("pen", "Rename", "", true, () -> ask("Rename bookmark", BrowserStore.brief(site.url), site.name(), t -> {
                site.title = t.strip();
                BrowserStore.touch();
            })));
        } else {
            l.add(new Item("star", "Bookmark", "", BrowserStore.bookmark(site.url) == null, () -> {
                BrowserStore.mark(site.name(), site.url);
                s.say("Added to your bookmarks", null, null);
            }));
        }
        l.add(null);
        l.add(new Item("trash", "Remove", "", true, () -> remove(s, site, bookmark)));
        open(x, y, l);
    }

    /** Right mouse button on a page. */
    static void pageMenu(BrowserScreen s, BrowserPage p, float x, float y, String link, String picture, String selected, boolean field) {
        List<Item> l = new ArrayList<>();
        boolean room = BrowserScreen.PAGES.size() < BrowserScreen.MOST_TABS;
        CefFrame f = p.engine.getFocusedFrame() == null ? p.engine.getMainFrame() : p.engine.getFocusedFrame();
        String words = selected.strip().replaceAll("\\s+", " ");
        if (!link.isEmpty()) {
            l.add(new Item("plus", "Open link in new tab", "", room && BrowserStore.allowed(link), () -> s.openTab(link, false)));
            l.add(new Item("copy", "Copy link", "", true, () -> copy(link, "Link copied")));
            l.add(null);
        }
        if (!picture.isEmpty()) {
            l.add(new Item("image", "Open picture in new tab", "", room && BrowserStore.allowed(picture), () -> s.openTab(picture, false)));
            l.add(new Item("copy", "Copy picture address", "", BrowserStore.allowed(picture), () -> copy(picture, "Address copied")));
            l.add(null);
        }
        if (field && f != null) {
            l.add(new Item("cut", "Cut", "Ctrl+X", !words.isEmpty(), f::cut));
            l.add(new Item("copy", "Copy", "Ctrl+C", !words.isEmpty(), f::copy));
            l.add(new Item("paste", "Paste", "Ctrl+V", true, f::paste));
            l.add(new Item("text", "Select all", "Ctrl+A", true, f::selectAll));
            l.add(null);
        } else if (!words.isEmpty() && f != null) {
            l.add(new Item("copy", "Copy", "Ctrl+C", true, f::copy));
            l.add(new Item("search", "Search for \"" + SoftUi.clean(words) + "\"", "", room, () -> s.openTab(BrowserStore.search(words, BrowserModule.searchUrl()), true)));
            l.add(null);
        }
        if (link.isEmpty() && !field) {
            l.add(new Item("back", "Back", "Alt+Left", p.back, p::back));
            l.add(new Item("forward", "Forward", "Alt+Right", p.forward, p::forward));
            l.add(new Item("reload", "Load again", "Ctrl+R", true, p::reload));
            l.add(null);
        }
        l.add(new Item("outside", "Open in my own browser", "", true, () -> BrowserScreen.outside(!link.isEmpty() && BrowserStore.allowed(link) ? link : p.url)));
        open(x, y, l);
    }

    private static void menu(BrowserScreen s, float sw, float sh, float z) {
        if (items == null) {
            return;
        }
        List<Item> list = items;
        float in = Spring.of("web.menu", 0).once(1, 0.26f, 0.8f), a = Math.max(0, Math.min(1, in * 1.5f));
        float row = 33 * z, pad = 6 * z, w = 268 * z, h = pad * 2;
        for (Item i : list) {
            h += i == null ? 9 * z : row;
        }
        float x = Math.max(8 * z, Math.min(sw - w - 8 * z, menuX)), y = menuY + h > sh - 8 * z ? Math.max(8 * z, sh - h - 8 * z) : menuY;
        float mx = ImGui.getIO().getMousePosX(), my = ImGui.getIO().getMousePosY();
        boolean inside = mx >= x && my >= y && mx < x + w && my < y + h;
        if (ImGui.getFrameCount() > menuFrame + 1 && !inside && (ImGui.isMouseClicked(0) || ImGui.isMouseClicked(1) || ImGui.isMouseClicked(2))) {
            items = null;
            return;
        }
        Runnable action = null;
        if (BrowserUi.quiet("##web_menu", x, y, w, h, -1, a, true)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            int from = dl.getVtxCurrentIdx();
            dl.pushClipRectFullScreen();
            BrowserUi.sheet(dl, x, y, w, h, 18 * z, a);
            float ry = y + pad, em = 13.4f * z;
            for (int i = 0; i < list.size(); i++) {
                Item it = list.get(i);
                if (it == null) {
                    dl.addRectFilled(x + 14 * z, ry + 4 * z, x + w - 14 * z, ry + 4 * z + Math.max(1, Math.round(z)), SoftUi.abgr(BrowserUi.white(0.12f * a)));
                    ry += 9 * z;
                    continue;
                }
                float cy = ry + row / 2, on = it.works ? 1 : 0.35f;
                if (it.label == ZOOM) {
                    zoom(s, dl, x, ry, w, row, z, a);
                } else if (it.works && BrowserUi.row(dl, "##item" + i, x + pad, ry, w - pad * 2, row, false, a) == 1) {
                    action = it.action;
                }
                ModuleIcons.draw(dl, it.icon, x + pad + 18 * z, cy, 6.6f * z, BrowserUi.white(0.85f * on * a), 1.5f * z);
                float keys = it.keys.isEmpty() ? 0 : SoftUi.width(it.keys, false, 11.6f * z) + 12 * z, tx = x + pad + 36 * z;
                BrowserUi.text(dl, SoftUi.fit(it.label, false, em, x + w - pad - 10 * z - keys - tx), false, tx, cy, em, BrowserUi.white(0.96f * on * a));
                BrowserUi.text(dl, it.keys, false, x + w - pad - 10 * z - SoftUi.width(it.keys, false, 11.6f * z), cy, 11.6f * z, BrowserUi.white(0.42f * on * a));
                ry += row;
            }
            dl.popClipRect();
            SoftUi.zoom(dl, from, Math.max(x, Math.min(x + w, menuX)), y, 0.9f + 0.1f * in);
        }
        BrowserUi.end();
        if (action != null) {
            items = null;
            action.run();
        }
    }

    private static void zoom(BrowserScreen s, ImDrawList dl, float x, float y, float w, float h, float z, float a) {
        float bs = h - 5 * z, right = x + w - 12 * z, by = y + (h - bs) / 2;
        if (BrowserUi.round(dl, "##zoomin", "plus", right - bs, by, bs, BrowserStore.zoom < 2.99f, false, a)) {
            s.zoom(1);
        }
        String text = Math.round(BrowserStore.zoom * 100) + "%";
        ImGui.setCursorScreenPos(right - bs - 48 * z, by);
        if (ImGui.invisibleButton("##zoomone", 46 * z, bs)) {
            s.zoom(0);
        }
        BrowserUi.centered(dl, text, true, right - bs - 25 * z, y + h / 2, 13 * z, BrowserUi.white((ImGui.isItemHovered() ? 1 : 0.8f) * a));
        if (BrowserUi.round(dl, "##zoomout", "minus", right - bs * 2 - 50 * z, by, bs, BrowserStore.zoom > 0.51f, false, a)) {
            s.zoom(-1);
        }
    }

    // ---- questions ----

    private static BrowserPage.Question question(BrowserPage p) {
        return own != null ? own : p.question;
    }

    /** Our own question; preset null = only yes and no. */
    private static void ask(String title, String text, String preset, java.util.function.Consumer<String> yes) {
        own = new BrowserPage.Question(title, text, true, preset, t -> {
            if (t != null) {
                yes.accept(t);
            }
        });
    }

    private static void answer(BrowserPage p, String text) {
        if (own != null) {
            BrowserPage.Question q = own;
            own = null;
            q.answer().accept(text);
        } else {
            p.answer(text);
        }
        SoftUi.click();
    }

    private static void question(BrowserPage p, float sw, float sh, float z) {
        BrowserPage.Question q = question(p);
        if (q == null) {
            asked = null;
            return;
        }
        boolean fresh = q != asked;
        if (fresh) {
            asked = q;
            ANSWER.set(q.preset() == null ? "" : q.preset());
            Spring.of("web.ask", 0).jump(0);
        }
        float in = Spring.of("web.ask", 0).once(1, 0.36f, 0.74f), a = Math.max(0, Math.min(1, in * 1.4f)), pad = 20 * z, w = Math.min(420 * z, sw - 40 * z);
        List<String> lines = new ArrayList<>();
        for (String part : SoftUi.clean(q.text()).split("\n")) {
            lines.addAll(LiquidPanel.wrap(part, 14 * z, w - pad * 2, 8));
        }
        while (lines.size() > 10) {
            lines.remove(lines.size() - 1);
        }
        float h = pad + 24 * z + lines.size() * 20 * z + (q.preset() != null ? 46 * z : 0) + 14 * z + 36 * z + pad * 0.8f, x = (sw - w) / 2, y = Math.max(70 * z, sh * 0.4f - h / 2);
        // darkens the page below and keeps clicks away from it
        if (BrowserUi.begin("##web_shade", 0, 0, sw, sh, -1, a)) {
            ImGui.getWindowDrawList().addRectFilled(0, 0, sw, sh, SoftUi.abgr(SoftUi.fade(0x66000000, a)));
        }
        BrowserUi.end();
        if (BrowserUi.begin("##web_ask", x, y, w, h, -1, a)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            int from = dl.getVtxCurrentIdx();
            dl.pushClipRectFullScreen();
            BrowserUi.sheet(dl, x, y, w, h, 24 * z, a);
            String title = own != null ? q.from() : (q.from().isEmpty() ? "This page" : q.from()) + " says";
            BrowserUi.text(dl, SoftUi.fit(title, true, 16 * z, w - pad * 2), true, x + pad, y + pad + 6 * z, 16 * z, BrowserUi.white(a));
            float ly = y + pad + 34 * z;
            for (String line : lines) {
                BrowserUi.text(dl, line, false, x + pad, ly, 14 * z, BrowserUi.white(0.72f * a));
                ly += 20 * z;
            }
            boolean yes = false;
            if (q.preset() != null) {
                yes = field(dl, "##web_answer", ANSWER, "", x + pad, ly, w - pad * 2, 36 * z, z, a, null, fresh || ImGui.isWindowAppearing());
            } else if (!fresh) {
                yes = ImGui.isKeyPressed(ImGuiKey.Enter, false) || ImGui.isKeyPressed(ImGuiKey.KeypadEnter, false);
            }
            float bw = q.canSayNo() ? (w - pad * 2 - 8 * z) / 2 : w - pad * 2, by = y + h - pad * 0.8f - 36 * z;
            boolean no = q.canSayNo() && BrowserUi.pill(dl, "##web_no", "Cancel", x + pad, by, bw, 36 * z, false, a);
            yes |= BrowserUi.pill(dl, "##web_yes", own != null && q.preset() != null ? "Save" : "OK", x + w - pad - bw, by, bw, 36 * z, true, a);
            dl.popClipRect();
            SoftUi.zoom(dl, from, x + w / 2, y + h / 2, 0.92f + 0.08f * in);
            if (yes || no) {
                answer(p, yes ? ANSWER.get() : null);
            }
        }
        BrowserUi.end();
    }

    // ---- search on the page ----

    static void find(BrowserPage p) {
        if (!p.start()) {
            finding = grabFind = true;
        }
    }

    static void closeFind() {
        BrowserPage p = BrowserScreen.page();
        if (finding && p.engine != null && p.engine.ready()) {
            p.engine.stopFinding(true);
        }
        finding = false;
        found = "";
    }

    private static void find(BrowserPage p, float z) {
        float in = Spring.to("web.find", finding && !p.start(), 0.32f, 0.84f);
        if (in < 0.01f) {
            return;
        }
        float w = 320 * z, h = 44 * z, x = BrowserScreen.px + BrowserScreen.pw - w - 14 * z, y = BrowserScreen.py + 12 * z - (1 - in) * 30 * z, a = Math.max(0, Math.min(1, in * 1.3f)), bs = 30 * z;
        if (BrowserUi.begin("##web_findbar", x, y, w, h, h / 2, a)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            boolean enter = field(dl, "##web_words", WORDS, "Find on page", x + 7 * z, y + 7 * z, w - 24 * z - bs * 3, bs, z, a, "search", grabFind);
            grabFind = enter; // Enter goes on to the next place and leaves the cursor here
            String words = WORDS.get();
            float bx = x + w - 7 * z - bs, by = y + 7 * z;
            boolean close = BrowserUi.round(dl, "##web_f3", "cross", bx, by, bs, true, false, a);
            boolean next = BrowserUi.round(dl, "##web_f2", "down", bx - bs - z, by, bs, !words.isEmpty(), false, a);
            boolean last = BrowserUi.round(dl, "##web_f1", "above", bx - bs * 2 - 2 * z, by, bs, !words.isEmpty(), false, a);
            if (finding && p.engine != null && p.engine.ready()) {
                if (words.isEmpty() && !found.isEmpty()) {
                    p.engine.stopFinding(true);
                    found = "";
                } else if (!words.equals(found)) {
                    p.engine.find(words, true, false, false);
                    found = words;
                } else if (!words.isEmpty() && (next || last || enter)) {
                    p.engine.find(words, !last && !(enter && ImGui.getIO().getKeyShift()), false, true);
                }
            }
            if (close) {
                closeFind();
            }
        }
        BrowserUi.end();
    }

    // ---- notes ----

    static void say(String text, String button, Runnable action) {
        note = text;
        noteButton = button;
        noteAction = action;
        noteTill = System.currentTimeMillis() + (button == null ? 2200 : 5000);
        Spring.of("web.note", 0).push(6);
    }

    private static void note(float z, float sw, float sh) {
        float in = Spring.to("web.note", System.currentTimeMillis() < noteTill, 0.4f, 0.74f);
        if (in < 0.01f) {
            return;
        }
        float em = 13.4f * z, tw = Math.min(SoftUi.width(note, false, em), sw * 0.6f), bw = noteButton == null ? 0 : SoftUi.width(noteButton, true, 12.6f * z) + 26 * z, h = 40 * z;
        float w = tw + 36 * z + (bw > 0 ? bw : 0), x = BrowserScreen.px + (BrowserScreen.pw - w) / 2, y = sh - 24 * z - h + (1 - in) * (h + 30 * z), a = Math.max(0, Math.min(1, in));
        if (BrowserUi.quiet("##web_note", x, y, w, h, h / 2, a, true)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            BrowserUi.text(dl, SoftUi.fit(note, false, em, tw + 1), false, x + 18 * z, y + h / 2, em, BrowserUi.white(0.96f * a));
            if (bw > 0 && BrowserUi.pill(dl, "##web_do", noteButton, x + w - bw - 6 * z, y + 6 * z, bw, h - 12 * z, true, a)) {
                noteTill = 0;
                noteAction.run();
            }
        }
        BrowserUi.end();
    }

    // ---- names of buttons ----

    /** The thing under the mouse has this name; shown when the mouse rests there. */
    static void tip(String text, float cx, float bottom) {
        wanted = text;
        tipX = cx;
        tipY = bottom;
    }

    private static void tip(float z, float sw) {
        long now = System.currentTimeMillis();
        if (!wanted.equals(tip)) {
            // quick from one button to the next, slow at the first
            tipSince = wanted.isEmpty() ? 0 : Spring.of("web.tip", 0).at > 0.5f && !tip.isEmpty() ? now - 1000 : now;
            tip = wanted.isEmpty() ? tip : wanted;
        }
        boolean on = !wanted.isEmpty() && now - tipSince > 480 && items == null && !ImGui.isMouseDown(0);
        float in = Spring.to("web.tip", on, 0.24f, 1);
        if (wanted.isEmpty() && in < 0.02f) {
            tip = "";
        }
        wanted = "";
        if (in < 0.02f || tip.isEmpty()) {
            return;
        }
        String text = SoftUi.fit(tip, false, 12.2f * z, 360 * z);
        float w = SoftUi.width(text, false, 12.2f * z) + 22 * z, h = 26 * z, x = Math.max(8 * z, Math.min(sw - w - 8 * z, tipX - w / 2)), y = tipY + 7 * z;
        if (BrowserUi.quiet("##web_tip", x, y, w, h, h / 2, in, false)) {
            BrowserUi.centered(ImGui.getWindowDrawList(), text, false, x + w / 2, y + h / 2, 12.2f * z, BrowserUi.white(0.92f * in));
        }
        BrowserUi.end();
    }
}
