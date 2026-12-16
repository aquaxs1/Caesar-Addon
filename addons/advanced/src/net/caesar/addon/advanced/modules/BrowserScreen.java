package net.caesar.addon.advanced.modules;

import com.mojang.blaze3d.textures.GpuTexture;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiInputTextFlags;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import java.util.List;
import net.anubis.client.gui.GuiPalette;
import net.anubis.client.imgui.ImGuiManager;
import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.class_10868;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_11910;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_437;
import org.lwjgl.glfw.GLFW;

/** The in-game browser: address bar and quick sites on top, the page on the left, the chat on the right. */
public final class BrowserScreen extends class_437 {
    private static MCEFBrowser browser;
    private boolean closeForGood;
    private static String lastUrl;
    private final class_437 parent;
    private final ImString address = new ImString(2048);
    private final ImString chatInput = new ImString(256);
    private long copiedAt;
    // page area in ImGui (framebuffer) pixels
    private float px, py, pw, ph;
    private int bw, bh;
    private boolean focusChat;
    private String error;

    public BrowserScreen(class_437 parent) {
        super(class_2561.method_43470("Browser"));
        this.parent = parent;
    }

    @Override
    protected void method_25426() {
        super.method_25426();
        ImGuiManager.getInstance().activate(this::ui);
        BrowserModule.screenOpen = true;
        MCEFApi.initialize();
    }

    @Override
    public void method_25432() {
        super.method_25432();
        ImGuiManager.getInstance().deactivate();
        BrowserModule.screenOpen = false;
        BrowserModule m = BrowserModule.instance();
        if (browser != null) {
            browser.setFocus(false);
            if (this.closeForGood || m == null || !m.keepOpen.get()) {
                browser.close();
                browser = null;
            }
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
        ImGuiManager.getInstance().requestCursor(g);
    }

    // ---- browser ----

    private MCEFBrowser browser() {
        if (browser != null || this.error != null) {
            return browser;
        }
        MCEFApi.Initialization init = MCEFApi.initialize();
        if (init.getFuture().isCompletedExceptionally()) {
            this.error = "The browser could not start: Chromium could not be downloaded or started. Check your internet connection and restart the game (see the log for details).";
            return null;
        }
        if (!init.isDone()) {
            return null;
        }
        try {
            BrowserModule m = BrowserModule.instance();
            String url = lastUrl != null ? lastUrl : m == null ? "https://duckduckgo.com" : m.home.get();
            browser = init.getFuture().join().createBrowser(url, false);
            browser.resize(Math.max(1, this.bw), Math.max(1, this.bh));
            this.address.set(url);
        } catch (Throwable t) {
            this.error = "The browser could not start: " + t.getMessage();
        }
        return browser;
    }

    private void open(String url) {
        url = url.trim();
        if (url.isEmpty()) {
            return;
        }
        if (!url.contains("://")) {
            url = url.contains(".") && !url.contains(" ") ? "https://" + url : "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(url, java.nio.charset.StandardCharsets.UTF_8);
        }
        this.address.set(url);
        lastUrl = url;
        if (browser != null) {
            browser.getCefBrowser().loadURL(url);
        }
    }

    // ---- ImGui ----

    private void ui() {
        float sw = ImGui.getIO().getDisplaySizeX(), sh = ImGui.getIO().getDisplaySizeY();
        float u = Math.max(0.75f, sh / 720.0f);
        BrowserModule m = BrowserModule.instance();
        boolean chat = m == null || m.showChat.get();
        float bar = 44 * u, chatW = chat ? Math.min(340 * u, sw * 0.3f) : 0;
        ImGui.setNextWindowPos(0, 0);
        ImGui.setNextWindowSize(sw, sh);
        int flags = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoBringToFrontOnFocus | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse;
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.WindowBg, 0xFF0E0B0C);
        if (ImGui.begin("##caesar_browser", flags)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            dl.addRectFilled(0, 0, sw, bar, 0xFF141012);
            float x = 8 * u, by = 8 * u, bh = bar - 16 * u;
            MCEFBrowser b = browser;
            if (button("<", x, by, bh, bh) && b != null) {
                b.getCefBrowser().goBack();
            }
            x += bh + 4 * u;
            if (button(">", x, by, bh, bh) && b != null) {
                b.getCefBrowser().goForward();
            }
            x += bh + 4 * u;
            if (button("R", x, by, bh, bh) && b != null) {
                b.getCefBrowser().reload();
            }
            x += bh + 8 * u;
            if (b != null && !ImGui.isAnyItemActive()) {
                String cur = b.getCefBrowser().getURL();
                if (cur != null && !cur.isEmpty() && !cur.equals(this.address.get())) {
                    this.address.set(cur);
                    lastUrl = cur;
                }
            }
            List<String> sites = m == null ? List.of() : m.sites.get();
            float sitesW = 0;
            for (String s : sites) {
                sitesW += ImGui.calcTextSizeX(label(s)) + 22 * u;
            }
            float closeW = bh;
            float addrW = Math.max(160 * u, sw - x - Math.min(sitesW, sw * 0.4f) - closeW - 24 * u);
            ImGui.setCursorPos(x, by + (bh - ImGui.getFrameHeight()) / 2);
            ImGui.pushItemWidth(addrW);
            if (ImGui.inputTextWithHint("##addr", "Search or type an address", this.address, ImGuiInputTextFlags.EnterReturnsTrue | ImGuiInputTextFlags.AutoSelectAll)) {
                this.open(this.address.get());
            }
            ImGui.popItemWidth();
            x += addrW + 8 * u;
            for (String s : sites) {
                float w = ImGui.calcTextSizeX(label(s)) + 18 * u;
                if (x + w > sw - closeW - 12 * u) {
                    break;
                }
                if (button(label(s), x, by, w, bh)) {
                    this.open(s);
                }
                x += w + 4 * u;
            }
            if (button("X", sw - closeW - 8 * u, by, closeW, bh)) {
                // the X really closes the browser (page, sound, video); Esc keeps the page if "Keep Page When Closed" is on
                this.closeForGood = true;
                class_310.method_1551().method_1507(this.parent);
            }
            // page
            this.px = 0;
            this.py = bar;
            this.pw = sw - chatW;
            this.ph = sh - bar;
            int nw = Math.max(1, (int) this.pw), nh = Math.max(1, (int) this.ph);
            if (nw != this.bw || nh != this.bh) {
                this.bw = nw;
                this.bh = nh;
                if (browser != null) {
                    browser.resize(nw, nh);
                }
            }
            b = this.browser();
            GpuTexture tex = b == null ? null : b.getTexture();
            if (tex instanceof class_10868 gl) {
                dl.addImage(gl.method_68427(), this.px, this.py, this.px + this.pw, this.py + this.ph);
            } else {
                String msg = this.error != null ? this.error : loadingText();
                dl.addText(this.px + 20 * u, this.py + 20 * u, 0xFFE0DADA, msg);
            }
            if (chat) {
                this.chatPanel(dl, sw - chatW, bar, chatW, sh - bar, u);
            }
        }
        ImGui.end();
        ImGui.popStyleColor();
    }

    private static String loadingText() {
        MCEFApi.Initialization init = MCEFApi.initialize();
        float p = init.getPercentage();
        String pct = p >= 0 ? String.format(" %.0f%%", p) : "";
        return switch (init.getStage()) {
            case DOWNLOADING -> "Downloading Chromium (only the first time, about 150 MB)..." + pct;
            case EXTRACTING -> "Unpacking Chromium..." + pct;
            case INSTALL, INITIALIZING -> "Starting the browser...";
            default -> "Starting...";
        };
    }

    private void chatPanel(ImDrawList dl, float x, float y, float w, float h, float u) {
        dl.addRectFilled(x, y, x + w, y + h, 0xFF120E10);
        dl.addLine(x, y, x, y + h, 0x30FFFFFF);
        float inputH = ImGui.getFrameHeight() + 16 * u;
        ImGui.setCursorPos(x + 8 * u, y + 8 * u);
        if (ImGui.beginChild("##chatlog", w - 16 * u, h - inputH - 16 * u, false)) {
            float wrap = w - 30 * u;
            int n = 0;
            for (java.util.List<BrowserModule.ChatSeg> line : BrowserModule.chatLines()) {
                float startY = ImGui.getCursorScreenPosY();
                float used = 0;
                StringBuilder plain = new StringBuilder();
                for (BrowserModule.ChatSeg seg : line) {
                    plain.append(seg.text());
                    int rgb = seg.rgb() < 0 ? 0xF2F0F0 : seg.rgb();
                    int abgr = 0xFF000000 | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF);
                    ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, abgr);
                    for (String word : seg.text().split("(?<= )")) {
                        if (word.isEmpty()) {
                            continue;
                        }
                        float tw = ImGui.calcTextSizeX(word);
                        if (used > 0 && used + tw > wrap) {
                            used = 0; // wrap: the next word starts a new row
                        } else if (used > 0) {
                            ImGui.sameLine(0, 0);
                        }
                        ImGui.textUnformatted(word);
                        used += tw;
                    }
                    ImGui.popStyleColor();
                }
                if (line.isEmpty()) {
                    ImGui.textUnformatted(" ");
                }
                // right-click a line to copy it
                float endY = ImGui.getCursorScreenPosY();
                float lx = ImGui.getWindowPosX();
                if (ImGui.isWindowHovered() && ImGui.isMouseClicked(1)) {
                    float my = ImGui.getIO().getMousePosY();
                    if (my >= startY && my < endY) {
                        ImGui.setClipboardText(plain.toString());
                        this.copiedAt = System.currentTimeMillis();
                    }
                }
                n++;
            }
            if (ImGui.getScrollY() >= ImGui.getScrollMaxY() - 40 * u) {
                ImGui.setScrollHereY(1.0f);
            }
        }
        ImGui.endChild();
        String note = System.currentTimeMillis() - this.copiedAt < 1500 ? "Copied" : "Right-click a line to copy it";
        dl.addText(x + 10 * u, y + h - inputH - 12 * u, 0x80F2F0F0, note);
        ImGui.setCursorPos(x + 8 * u, y + h - inputH + 8 * u);
        ImGui.pushItemWidth(w - 16 * u);
        if (this.focusChat) {
            ImGui.setKeyboardFocusHere();
            this.focusChat = false;
        }
        if (ImGui.inputTextWithHint("##chatin", "Chat or /command (Enter to send)", this.chatInput, ImGuiInputTextFlags.EnterReturnsTrue)) {
            this.send(this.chatInput.get());
            this.chatInput.set("");
            this.focusChat = true;
        }
        ImGui.popItemWidth();
    }

    private void send(String text) {
        text = text.trim();
        class_310 mc = class_310.method_1551();
        if (text.isEmpty() || mc.field_1724 == null) {
            return;
        }
        if (text.startsWith("/")) {
            allowTypedPay(text);
            mc.field_1724.field_3944.method_45730(text.substring(1));
        } else {
            mc.field_1724.field_3944.method_45729(text);
        }
    }

    // The client's PayGuard blocks /pay that was not typed by the player.
    // This input field is typed by the player, so register it like the chat screen does.
    private static void allowTypedPay(String text) {
        for (String cls : new String[]{"net.caesar.client.security.PayGuard", "net.anubis.client.security.PayGuard"}) {
            try {
                Class.forName(cls).getMethod("allowTyped", String.class).invoke(null, text);
                return;
            } catch (Throwable ignored) {
            }
        }
    }

    private static String label(String url) {
        String s = url.replaceFirst("^https?://", "").replaceFirst("^www\\.", "");
        int slash = s.indexOf('/');
        return slash > 0 ? s.substring(0, slash) : s;
    }

    private static boolean button(String text, float x, float y, float w, float h) {
        ImGui.setCursorPos(x, y);
        boolean click = ImGui.invisibleButton("##b" + text, w, h);
        boolean hover = ImGui.isItemHovered();
        ImDrawList dl = ImGui.getWindowDrawList();
        dl.addRectFilled(x, y, x + w, y + h, hover ? (GuiPalette.accent() | 0xFF000000) : 0xFF241E1F, 6);
        dl.addText(x + (w - ImGui.calcTextSizeX(text)) / 2, y + (h - ImGui.getFontSize()) / 2, 0xFFF2F0F0, text);
        return click;
    }

    // ---- input to the page ----

    private boolean imguiTyping() {
        return ImGuiManager.getInstance().typing() || ImGui.getIO().getWantTextInput();
    }

    private double scale() {
        return class_310.method_1551().method_22683().method_4495();
    }

    private boolean inPage(double gx, double gy) {
        double s = this.scale();
        double x = gx * s, y = gy * s;
        return x >= this.px && y >= this.py && x < this.px + this.pw && y < this.py + this.ph;
    }

    private class_11909 local(class_11909 c) {
        double s = this.scale();
        return new class_11909(c.comp_4798() * s - this.px, c.comp_4799() * s - this.py, c.comp_4800());
    }

    @Override
    public boolean method_25402(class_11909 click, boolean doubled) {
        if (browser != null && this.inPage(click.comp_4798(), click.comp_4799())) {
            ImGui.setWindowFocus(null);
            browser.setFocus(true);
            browser.onMouseClicked(this.local(click), doubled);
            return true;
        }
        if (browser != null) {
            browser.setFocus(false);
        }
        return super.method_25402(click, doubled);
    }

    @Override
    public boolean method_25406(class_11909 click) {
        if (browser != null) {
            browser.onMouseReleased(this.local(click));
        }
        return super.method_25406(click);
    }

    @Override
    public void method_16014(double mx, double my) {
        if (browser != null) {
            double s = this.scale();
            browser.onMouseMoved((int) (mx * s - this.px), (int) (my * s - this.py));
        }
    }

    @Override
    public boolean method_25403(class_11909 click, double dx, double dy) {
        if (browser != null && !dragToPage(click)) {
            this.method_16014(click.comp_4798(), click.comp_4799());
        }
        return true;
    }

    /**
     * Mouse drag into the page with the held button in the event's modifiers: Chromium only selects text (or drags
     * sliders) when the move event says a button is down, and MCEF's own move event leaves that out.
     */
    private static java.lang.reflect.Method sendMouse;
    private static java.lang.reflect.Field component;

    private boolean dragToPage(class_11909 click) {
        try {
            Object cef = browser.getCefBrowser();
            if (sendMouse == null) {
                Class<?> c = cef.getClass();
                while (c != null && component == null) {
                    try {
                        component = c.getDeclaredField("component");
                        component.setAccessible(true);
                    } catch (NoSuchFieldException e) {
                        c = c.getSuperclass();
                    }
                }
                for (Class<?> k = cef.getClass(); k != null && sendMouse == null; k = k.getSuperclass()) {
                    try {
                        sendMouse = k.getDeclaredMethod("sendMouseEvent", java.awt.event.MouseEvent.class);
                        sendMouse.setAccessible(true);
                    } catch (NoSuchMethodException e) {
                        // look further up
                    }
                }
            }
            if (sendMouse == null || component == null) {
                return false;
            }
            int button = click.method_74245();
            int mask = button == 1 ? java.awt.event.InputEvent.BUTTON3_DOWN_MASK : button == 2 ? java.awt.event.InputEvent.BUTTON2_DOWN_MASK
                : java.awt.event.InputEvent.BUTTON1_DOWN_MASK;
            int awtButton = button == 1 ? 3 : button == 2 ? 2 : 1;
            double s = this.scale();
            int mx = (int) (click.comp_4798() * s - this.px), my = (int) (click.comp_4799() * s - this.py);
            sendMouse.invoke(cef, new java.awt.event.MouseEvent((java.awt.Component) component.get(cef), java.awt.event.MouseEvent.MOUSE_DRAGGED,
                System.currentTimeMillis(), mask, mx, my, 0, false, awtButton));
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    @Override
    public boolean method_25401(double mx, double my, double h, double v) {
        if (browser != null && this.inPage(mx, my)) {
            double s = this.scale();
            browser.onMouseScrolled((int) (mx * s - this.px), (int) (my * s - this.py), v);
            return true;
        }
        return super.method_25401(mx, my, h, v);
    }

    @Override
    public boolean method_25404(class_11908 key) {
        if (key.comp_4795() == GLFW.GLFW_KEY_ESCAPE) {
            class_310.method_1551().method_1507(this.parent);
            return true;
        }
        if (this.imguiTyping()) {
            return true;
        }
        if (browser != null) {
            browser.onKeyPressed(key);
            return true;
        }
        return super.method_25404(key);
    }

    @Override
    public boolean method_16803(class_11908 key) {
        if (!this.imguiTyping() && browser != null) {
            browser.onKeyReleased(key);
            return true;
        }
        return super.method_16803(key);
    }

    @Override
    public boolean method_25400(class_11905 chr) {
        if (!this.imguiTyping() && browser != null) {
            browser.onCharTyped(chr);
            return true;
        }
        return super.method_25400(chr);
    }

    /** Unused helper kept for button input records. */
    static class_11910 noMods(int button) {
        return new class_11910(button, 0);
    }
}
