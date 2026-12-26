package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.anubis.client.imgui.ImGuiManager;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_156;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_437;
import org.lwjgl.glfw.GLFW;

/**
 * The in-game browser: one bar of glass with tabs and address (BrowserBar), below it the page of the chosen tab or our
 * start page (BrowserHome), the chat beside it (BrowserChat), and what opens above all that (BrowserPanels).
 */
public final class BrowserScreen extends class_437 implements BrowserHost.Window {
    static final int MOST_TABS = 24;
    static final List<BrowserPage> PAGES = new ArrayList<>();
    static int active;
    private static final List<BrowserStore.Site> CLOSED = new ArrayList<>();
    /** Place of the page in pixels of the window. */
    static float px, py, pw, ph;

    private final class_437 parent;
    private boolean closeForGood;
    /** Keys and letters go to the page. */
    private boolean pageKeys;
    private boolean wasInside;
    private BrowserEngine focused;
    private long clickAt;
    private int clicks, clickButton;
    private double clickX, clickY;
    private float edge;

    public BrowserScreen(class_437 parent) {
        super(class_2561.method_43470("Browser"));
        this.parent = parent;
    }

    @Override
    protected void method_25426() {
        super.method_25426();
        if (BrowserHost.window == this) {
            return; // only a new window size
        }
        BrowserModule m = BrowserModule.instance();
        BrowserStore.load(m == null ? List.of() : m.sites.get());
        if (PAGES.isEmpty()) {
            if (m == null || m.lastTabs.get()) {
                for (BrowserStore.Site s : BrowserStore.TABS) {
                    PAGES.add(new BrowserPage(s.url, s.title));
                }
            }
            active = Math.max(0, Math.min(PAGES.size() - 1, BrowserStore.activeTab));
            if (PAGES.isEmpty()) {
                PAGES.add(new BrowserPage(BrowserModule.newTabUrl(), ""));
            }
        }
        BrowserHost.window = this;
        BrowserModule.screenOpen = true;
        this.pageKeys = !page().start();
        Spring.forget("web.");
        Spring.of("web.open", 0);
        BrowserPanels.reset();
        BrowserHome.reset();
        page().visible(true);
        BrowserHost.start();
        ImGuiManager.getInstance().activate(this::ui);
    }

    @Override
    public void method_25432() {
        super.method_25432();
        ImGuiManager.getInstance().deactivate();
        BrowserModule.screenOpen = false;
        BrowserHost.window = null;
        remember();
        BrowserStore.save(true);
        BrowserModule.save();
        if (this.focused != null) {
            this.focused.setFocus(false);
        }
        BrowserModule m = BrowserModule.instance();
        if (this.closeForGood || m != null && !m.keepOpen.get()) {
            for (BrowserPage p : PAGES) {
                p.close();
            }
            PAGES.clear();
        } else {
            page().visible(false);
        }
    }

    @Override
    public boolean method_25421() {
        return false;
    }

    @Override
    public void method_25420(class_332 g, int mx, int my, float delta) {
    }

    @Override
    public void method_25394(class_332 g, int mx, int my, float delta) {
        double s = scale();
        BrowserEngine e = page().engine;
        if (e != null && this.inPage(mx * s, my * s)) {
            g.method_74037(e.getCursorType());
        } else {
            ImGuiManager.getInstance().requestCursor(g);
        }
    }

    /** X: ends the pages too, with their sound; Esc leaves them running when "Keep Page On Esc" is on. */
    void quit(boolean forGood) {
        this.closeForGood = forGood;
        class_310.method_1551().method_1507(this.parent);
    }

    // ---- tabs ----

    static BrowserPage page() {
        if (PAGES.isEmpty()) {
            PAGES.add(new BrowserPage("", ""));
        }
        active = Math.max(0, Math.min(PAGES.size() - 1, active));
        return PAGES.get(active);
    }

    void show(int i) {
        if (i >= 0 && i < PAGES.size() && i != active) {
            page().visible(false);
            active = i;
            page().visible(true);
            page().used = System.nanoTime();
            this.pageKeys = !page().start();
            BrowserBar.FIELD.stop();
            BrowserPanels.closeFind();
            BrowserStore.touch();
        }
    }

    @Override
    public void openTab(String url, boolean front) {
        if (PAGES.size() >= MOST_TABS) {
            this.say("There are " + MOST_TABS + " tabs already. Close one first.", null, null);
            return;
        }
        PAGES.add(Math.min(PAGES.size(), active + 1), new BrowserPage(url, ""));
        SoftUi.select();
        BrowserStore.touch();
        if (front) {
            this.show(active + 1);
        } else {
            this.say("Opened in a new tab", "Show", () -> this.show(Math.min(PAGES.size() - 1, active + 1)));
        }
    }

    void newTab() {
        this.openTab(BrowserModule.newTabUrl(), true);
    }

    void closeTab(int i) {
        if (i < 0 || i >= PAGES.size()) {
            return;
        }
        BrowserPage p = PAGES.get(i);
        if (PAGES.size() == 1 && p.start()) {
            return; // the last tab is the start page
        }
        if (!p.start()) {
            CLOSED.add(new BrowserStore.Site(p.title, p.url, 0));
            if (CLOSED.size() > 20) {
                CLOSED.remove(0);
            }
        }
        boolean front = i == active;
        p.close();
        PAGES.remove(i);
        SoftUi.click();
        if (i < active || active >= PAGES.size()) {
            active--;
        }
        if (PAGES.isEmpty()) {
            PAGES.add(new BrowserPage("", ""));
        }
        if (front) {
            page().visible(true);
            this.pageKeys = !page().start();
            BrowserBar.FIELD.stop();
        }
        BrowserStore.touch();
    }

    void reopen() {
        if (!CLOSED.isEmpty()) {
            BrowserStore.Site s = CLOSED.remove(CLOSED.size() - 1);
            this.openTab(s.url, true);
            page().title = s.title;
        }
    }

    static boolean canReopen() {
        return !CLOSED.isEmpty();
    }

    /** Opens an address in the tab on top. */
    void go(String url) {
        page().open(url);
        this.pageKeys = true;
        BrowserBar.FIELD.stop();
        imgui.internal.ImGui.clearActiveID();
        SoftUi.select();
    }

    private static void remember() {
        BrowserStore.TABS.clear();
        for (BrowserPage p : PAGES) {
            BrowserStore.TABS.add(new BrowserStore.Site(p.title, p.url, 0));
        }
        BrowserStore.activeTab = active;
    }

    // ---- zoom, own browser ----

    /** Chromium's zoom step for the size of the window and the chosen zoom. */
    static double zoomLevel() {
        float h = class_310.method_1551().method_22683().method_4506(), own = Math.max(0.75f, Math.min(2.5f, h / 1080.0f));
        return Math.log(own * BrowserStore.zoom) / Math.log(1.2);
    }

    void zoom(int step) {
        float z = step == 0 ? 1 : Math.round(BrowserStore.zoom * 10 + step) / 10.0f;
        BrowserStore.zoom = Math.max(0.5f, Math.min(3, z));
        BrowserStore.touch();
        for (BrowserPage p : PAGES) {
            if (p.engine != null && p.engine.ready()) {
                p.engine.setZoomLevel(zoomLevel());
            }
        }
        this.say("Zoom " + Math.round(BrowserStore.zoom * 100) + "%", null, null);
    }

    static void outside(String url) {
        if (BrowserStore.allowed(url)) {
            class_156.method_668().method_670(url);
        }
    }

    // ---- what pages ask for ----

    @Override
    public void menu(BrowserPage page, int x, int y, String link, String picture, String selected, boolean field) {
        if (page == page()) {
            BrowserPanels.pageMenu(this, page, px + x, py + y, link, picture, selected, field);
        }
    }

    @Override
    public void say(String text, String button, Runnable action) {
        BrowserPanels.say(text, button, action);
    }

    @Override
    public boolean clickedJustNow() {
        return System.currentTimeMillis() - this.clickAt < 1500;
    }

    // ---- drawing ----

    static boolean chatShown() {
        BrowserModule m = BrowserModule.instance();
        return (m == null || m.showChat.get()) && class_310.method_1551().field_1724 != null;
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private void ui() {
        float sw = ImGui.getIO().getDisplaySizeX(), sh = ImGui.getIO().getDisplaySizeY(), dt = Math.min(0.05f, Math.max(0.0005f, ImGui.getIO().getDeltaTime()));
        float z = LiquidPanel.scale(sw, sh);
        BrowserUi.frame(z);
        for (BrowserPage p : PAGES) {
            p.tick(dt);
        }
        BrowserPage p = page();
        BrowserUi.dark = Math.max(0, Math.min(1, Spring.to("web.dark", !p.start(), 0.4f, 1)));
        boolean whole = p.whole && !p.start(), chat = chatShown() && !whole;
        float open = Spring.to("web.open", 1, 0.44f, 0.8f), a = Math.max(0, Math.min(1, open * 1.3f));
        float m = 10 * z, bar = 46 * z, gap = 8 * z, chatW = Math.min(330 * z, sw * 0.32f), top = m + bar + gap;
        float chatOn = Spring.to("web.chat", chat, 0.4f, 0.92f), wide = Math.max(0, Math.min(1, Spring.to("web.whole", whole, 0.42f, 1)));
        // Chromium gets the final size at once, only the picture moves there
        int w = Math.round(whole ? sw : sw - m * 2 - (chat ? chatW + gap : 0)), h = Math.round(whole ? sh : sh - top - m);
        px = Math.round(mix(m, 0, wide));
        py = Math.round(mix(top, 0, wide));
        pw = Math.round(mix(sw - m * 2 - (chatW + gap) * chatOn, sw, wide));
        ph = Math.round(mix(sh - top - m, sh, wide));
        float mouseY = ImGui.getIO().getMousePosY();
        this.edge = whole && mouseY >= 0 && mouseY < (this.edge > 0.18f ? m + bar + 26 * z : 3) ? this.edge + dt : 0;
        boolean peek = this.edge > 0.18f || BrowserBar.FIELD.active || BrowserPanels.busy();
        float shown = Spring.to("web.bar", !whole || peek, 0.36f, 0.9f), barY = m - (1 - shown) * (bar + m * 2) - (1 - open) * 40 * z;

        ImGui.setNextWindowPos(0, 0);
        ImGui.setNextWindowSize(sw, sh);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        if (ImGui.begin("##caesar_browser", ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoBringToFrontOnFocus | ImGuiWindowFlags.NoScrollWithMouse | ImGuiWindowFlags.NoNav)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            background(dl, sw, sh, p.start(), a);
            if (p.start()) {
                String url = BrowserHome.draw(this, dl, p, px, top, pw, sh - top, z, a);
                if (url != null) {
                    this.go(url);
                }
            } else {
                this.card(dl, p, w, h, 14 * z * (1 - wide), z, a, open);
            }
            if (shown > 0.01f) {
                BrowserBar.draw(this, dl, m, barY, sw - m * 2, bar, z, a);
            }
        }
        ImGui.end();
        ImGui.popStyleVar();
        if (chatOn > 0.01f) {
            BrowserChat.draw(this, sw - m - chatW + (chatW + m * 2) * (1 - Math.min(1, chatOn)), top + (1 - open) * 30 * z, chatW, sh - top - m, z, a * Math.min(1, chatOn));
        }
        BrowserPanels.draw(this, p, m, barY + bar + gap, sw, sh, z);
        BrowserUi.done();
        this.focus(p.engine);
        if (ImGui.getFrameCount() % 30 == 0) {
            remember();
            BrowserStore.save(false);
        }
    }

    /** Tells Chromium which page has the keyboard. */
    private void focus(BrowserEngine e) {
        if (this.focused != null && this.focused != e) {
            this.focused.setFocus(false);
        }
        this.focused = e;
        if (e != null) {
            e.setFocus(this.pageKeys && !typing());
        }
    }

    /** Behind everything: the live background on the start page and without a world, else the game behind dark glass. */
    private static void background(ImDrawList dl, float sw, float sh, boolean start, float a) {
        BrowserModule m = BrowserModule.instance();
        boolean world = class_310.method_1551().field_1687 != null, live = !world || start && (m == null || m.live.get());
        float scene = Math.max(0, Math.min(1, Spring.to("web.scene", live, 0.5f, 1)));
        if (scene > 0.01f) {
            String name = TitleScreenModule.live();
            float mx = ImGui.getIO().getMousePosX() / sw - 0.5f, my = ImGui.getIO().getMousePosY() / sh - 0.5f;
            boolean near = Math.abs(mx) <= 0.5f && Math.abs(my) <= 0.5f;
            int[] pic = LiveScenes.picture(LiveScenes.OFF.equals(name) ? LiveScenes.SILK : name, sw, sh, Spring.to("web.lookx", near ? mx : 0, 1.4f, 1), Spring.to("web.looky", near ? my : 0, 1.4f, 1),
                TitleScreenModule.palette());
            if (pic == null) {
                int up = SoftUi.abgr(SoftUi.fade(0xFF1B1220, a * scene)), down = SoftUi.abgr(SoftUi.fade(0xFF0A0A10, a * scene));
                dl.addRectFilledMultiColor(0, 0, sw, sh, up, up, down, down);
            } else {
                Glass.lay(pic[0], pic[1], pic[2], false, 0, 0, sw, sh);
                dl.addImage(pic[0], 0, 0, sw, sh, 0, 1, 1, 0, SoftUi.abgr(BrowserUi.white(a * scene)));
            }
        }
        if (scene < 0.99f) {
            Glass.pane(dl, -60, -60, sw + 120, sh + 120, 0).tint(0x8C101118, 0x9C08090D).lens(0, 0).shadow(0, 0, 0).shine(0).edge(0).alpha(a * (1 - scene)).draw();
        }
    }

    /** The page as a card. */
    private void card(ImDrawList dl, BrowserPage p, int w, int h, float r, float z, float a, float open) {
        BrowserEngine e = p.wake(w, h);
        int picture = e == null || p.failed != null ? 0 : e.picture(), col = SoftUi.abgr(BrowserUi.white(a));
        float y = py + (1 - open) * 26 * z, there = Spring.to("web.page" + p.id, picture != 0, 0.3f, 1);
        Glass.glow(dl, px, y + 5 * z, pw, ph, r, 0x8C000000, 24 * z).alpha(a).draw();
        SoftUi.rect(dl, px, y, pw, ph, r, SoftUi.fade(0xF216171D, a));
        if (picture != 0) {
            int tw = e.pictureW(), th = e.pictureH();
            float vw = Math.min(pw, tw), vh = Math.min(ph, th);
            Glass.lay(picture, tw, th, true, px, y, tw, th);
            dl.addImageRounded(picture, px, y, px + vw, y + vh, 0, 0, vw / tw, vh / th, SoftUi.abgr(BrowserUi.white(a * there)), r);
            Rectangle l = e.list();
            int list = l == null ? 0 : e.listPicture();
            if (list != 0) {
                Glass.glow(dl, px + l.x, y + l.y + 3 * z, l.width, l.height, 5 * z, 0x80000000, 14 * z).draw();
                dl.addImageRounded(list, px + l.x, y + l.y, px + l.x + l.width, y + l.y + l.height, 0, 0, 1, 1, col, 5 * z);
            }
        }
        float cx = px + pw / 2, cy = y + ph / 2;
        if (p.failed != null || e == null && BrowserHost.error() != null) {
            this.failure(dl, p, cx, cy, z, a);
        } else if (there < 0.98f) {
            float s = a * (1 - there) * Spring.to("web.wait" + p.id, 1, 0.9f, 1);
            BrowserUi.spinner(dl, cx, cy - 14 * z, 13 * z, s);
            BrowserHome.setup(dl, cx, cy + 26 * z, z, s, p.url);
        }
        if (r > 0.5f) {
            SoftUi.outline(dl, px, y, pw, ph, r, SoftUi.fade(0x24FFFFFF, a), Math.max(1, z));
        }
        this.target(dl, p, z, a);
    }

    private String target = "";

    /** Where the link under the mouse leads. */
    private void target(ImDrawList dl, BrowserPage p, float z, float a) {
        boolean on = !p.target.isEmpty() && p.failed == null;
        this.target = on ? p.target : this.target;
        float in = Spring.to("web.target", on, 0.2f, 1);
        if (in < 0.02f || this.target.isEmpty()) {
            return;
        }
        String s = SoftUi.fit(SoftUi.clean(BrowserStore.brief(this.target)), false, 12.2f * z, pw * 0.6f);
        float w = SoftUi.width(s, false, 12.2f * z) + 22 * z, h = 26 * z, x = px + 8 * z, y = py + ph - h - 8 * z;
        if (ImGui.getIO().getMousePosX() < x + w + 30 * z && ImGui.getIO().getMousePosY() > y - 24 * z) {
            x = px + pw - w - 20 * z; // out of the way of the mouse
        }
        BrowserUi.sheet(dl, x, y, w, h, h / 2, in * a);
        BrowserUi.text(dl, s, false, x + 11 * z, y + h / 2, 12.2f * z, BrowserUi.white(0.92f * in * a));
    }

    private void failure(ImDrawList dl, BrowserPage p, float cx, float cy, float z, float a) {
        String why = p.failed != null ? p.failed : BrowserHost.error();
        ModuleIcons.draw(dl, "warn", cx, cy - 86 * z, 22 * z, BrowserUi.white(0.85f * a), 2.4f * z);
        BrowserUi.centered(dl, "This page did not open", true, cx, cy - 34 * z, 21 * z, BrowserUi.white(a));
        float y = cy - 4 * z;
        for (String line : LiquidPanel.wrap(why, 14 * z, Math.min(pw - 60 * z, 460 * z), 4)) {
            BrowserUi.centered(dl, line, false, cx, y, 14 * z, BrowserUi.white(0.66f * a));
            y += 20 * z;
        }
        BrowserUi.centered(dl, SoftUi.fit(BrowserStore.brief(p.url), false, 13 * z, pw - 60 * z), false, cx, y + 2 * z, 13 * z, BrowserUi.white(0.4f * a));
        float bw = 158 * z, bh = 34 * z;
        if (BrowserUi.pill(dl, "##again", "Try again", cx - bw - 5 * z, y + 24 * z, bw, bh, true, a)) {
            p.reload();
        }
        if (BrowserUi.pill(dl, "##outside", "Open in my browser", cx + 5 * z, y + 24 * z, bw, bh, false, a)) {
            outside(p.url);
        }
    }

    // ---- mouse ----

    private static boolean typing() {
        return ImGuiManager.getInstance().typing() || ImGui.getIO().getWantTextInput();
    }

    private static double scale() {
        return class_310.method_1551().method_22683().method_4495();
    }

    /** Pixels of the window. */
    private boolean inPage(double x, double y) {
        BrowserPage p = page();
        return p.engine != null && p.failed == null && x >= px && y >= py && x < px + pw && y < py + ph && !BrowserUi.covered((float) x, (float) y) && !BrowserPanels.busy()
            && !(p.whole && BrowserBar.over((float) x, (float) y));
    }

    @Override
    public boolean method_25402(class_11909 click, boolean doubled) {
        double s = scale(), x = click.comp_4798() * s, y = click.comp_4799() * s;
        int button = click.method_74245();
        if (button == 3 || button == 4) { // the side buttons of a mouse
            if (button == 3) {
                page().back();
            } else {
                page().forward();
            }
            return true;
        }
        if (this.inPage(x, y)) {
            long now = System.currentTimeMillis();
            boolean again = now - this.clickAt < 420 && button == this.clickButton && Math.hypot(x - this.clickX, y - this.clickY) < 6;
            this.clicks = again ? this.clicks % 3 + 1 : 1;
            this.clickAt = now;
            this.clickButton = button;
            this.clickX = x;
            this.clickY = y;
            this.pageKeys = true;
            BrowserBar.FIELD.stop();
            imgui.internal.ImGui.clearActiveID();
            BrowserEngine e = page().engine;
            e.setFocus(true);
            e.press((int) (x - px), (int) (y - py), button, this.clicks, click.comp_4797());
            return true;
        }
        this.pageKeys = false;
        return true;
    }

    @Override
    public boolean method_25406(class_11909 click) {
        BrowserEngine e = page().engine;
        if (e != null) {
            double s = scale();
            e.release((int) (click.comp_4798() * s - px), (int) (click.comp_4799() * s - py), click.method_74245(), click.comp_4797());
        }
        return true;
    }

    @Override
    public void method_16014(double mx, double my) {
        BrowserEngine e = page().engine;
        if (e == null) {
            return;
        }
        double s = scale(), x = mx * s, y = my * s;
        boolean inside = this.inPage(x, y);
        if (inside || e.holding()) {
            e.move((int) (x - px), (int) (y - py));
        } else if (this.wasInside) {
            e.leave();
        }
        this.wasInside = inside;
    }

    @Override
    public boolean method_25403(class_11909 click, double dx, double dy) {
        return true; // the move that comes with it is enough
    }

    @Override
    public boolean method_25401(double mx, double my, double across, double down) {
        double s = scale(), x = mx * s, y = my * s;
        if (this.inPage(x, y)) {
            long w = class_310.method_1551().method_22683().method_4490();
            if (GLFW.glfwGetKey(w, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(w, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS) {
                this.zoom(down > 0 ? 1 : -1);
            } else {
                page().engine.wheel((int) (x - px), (int) (y - py), across, down, 0);
            }
        }
        return true;
    }

    // ---- keys ----

    @Override
    public boolean method_25404(class_11908 key) {
        int k = key.comp_4795(), mods = key.comp_4797();
        if (k == GLFW.GLFW_KEY_ESCAPE) {
            this.escape();
            return true;
        }
        // AltGr reports Ctrl and Alt together: that is a letter, not a shortcut
        boolean ctrl = (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0 && (mods & GLFW.GLFW_MOD_ALT) == 0, shift = (mods & GLFW.GLFW_MOD_SHIFT) != 0;
        if (ctrl && this.shortcut(k, shift) || (mods & GLFW.GLFW_MOD_ALT) != 0 && this.history(k)) {
            return true;
        }
        if (k == GLFW.GLFW_KEY_F5) {
            page().reload();
            return true;
        }
        BrowserEngine e = page().engine;
        if (!typing() && this.pageKeys && e != null && !BrowserPanels.busy()) {
            e.key(key, true);
        }
        return true;
    }

    @Override
    public boolean method_16803(class_11908 key) {
        BrowserEngine e = page().engine;
        if (!typing() && this.pageKeys && e != null) {
            e.key(key, false);
        }
        return true;
    }

    @Override
    public boolean method_25400(class_11905 chr) {
        BrowserEngine e = page().engine;
        if (!typing() && this.pageKeys && e != null && !BrowserPanels.busy()) {
            e.letter(chr);
        }
        return true;
    }

    private void escape() {
        BrowserPage p = page();
        if (BrowserPanels.escape(p)) {
            return;
        }
        if (BrowserBar.FIELD.active) {
            BrowserBar.FIELD.stop();
            imgui.internal.ImGui.clearActiveID();
        } else if (p.whole && !p.start()) {
            this.whole(false);
        } else {
            this.quit(false);
        }
    }

    /** Full screen on and off; a page that asked for it has to hear about the end. */
    void whole(boolean on) {
        BrowserPage p = page();
        if (!on && p.engine != null && p.engine.getMainFrame() != null) {
            p.engine.getMainFrame().executeJavaScript("if(document.fullscreenElement)document.exitFullscreen()", "", 0);
        }
        p.whole = on;
        this.edge = 0;
    }

    private boolean history(int k) {
        if (k == GLFW.GLFW_KEY_LEFT) {
            page().back();
        } else if (k == GLFW.GLFW_KEY_RIGHT) {
            page().forward();
        } else {
            return false;
        }
        return true;
    }

    private boolean shortcut(int k, boolean shift) {
        switch (k) {
            case GLFW.GLFW_KEY_T -> {
                if (shift) {
                    this.reopen();
                } else {
                    this.newTab();
                }
            }
            case GLFW.GLFW_KEY_W -> this.closeTab(active);
            case GLFW.GLFW_KEY_TAB -> this.show(Math.floorMod(active + (shift ? -1 : 1), PAGES.size()));
            case GLFW.GLFW_KEY_L -> BrowserBar.edit(page());
            case GLFW.GLFW_KEY_R -> page().reload();
            case GLFW.GLFW_KEY_D -> BrowserBar.star(this, page());
            case GLFW.GLFW_KEY_H -> BrowserPanels.library(1);
            case GLFW.GLFW_KEY_B -> {
                if (!shift) {
                    return false; // bold text, on many pages
                }
                BrowserPanels.library(0);
            }
            case GLFW.GLFW_KEY_F -> {
                if (shift) {
                    this.whole(!page().whole);
                } else {
                    BrowserPanels.find(page());
                }
            }
            case GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_KP_ADD, GLFW.GLFW_KEY_RIGHT_BRACKET -> this.zoom(1);
            case GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_KP_SUBTRACT, GLFW.GLFW_KEY_SLASH -> this.zoom(-1);
            case GLFW.GLFW_KEY_0, GLFW.GLFW_KEY_KP_0 -> this.zoom(0);
            default -> {
                if (k < GLFW.GLFW_KEY_1 || k > GLFW.GLFW_KEY_9) {
                    return false;
                }
                this.show(k == GLFW.GLFW_KEY_9 ? PAGES.size() - 1 : k - GLFW.GLFW_KEY_1);
            }
        }
        return true;
    }
}
