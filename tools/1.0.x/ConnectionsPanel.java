/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  imgui.ImDrawList
 *  imgui.ImFont
 *  imgui.ImGui
 *  imgui.ImGuiIO
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 *  net.minecraft.class_310
 *  org.lwjgl.util.tinyfd.TinyFileDialogs
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.ImGuiIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.caesar.client.account.Account;
import net.caesar.client.account.AccountType;
import net.caesar.client.account.Accounts;
import net.caesar.client.gui.EgyptDraw;
import net.caesar.client.gui.mainmenu.DuskScene;
import net.caesar.client.gui.mainmenu.DuskWidgets;
import net.caesar.client.gui.mainmenu.MenuFrame;
import net.caesar.client.gui.mainmenu.PlayerFaces;
import net.caesar.client.proxy.Proxies;
import net.caesar.client.proxy.Proxy;
import net.caesar.client.proxy.ProxyChecker;
import net.caesar.client.proxy.ProxyType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_310;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

@Environment(value=EnvType.CLIENT)
public final class ConnectionsPanel {
    private static final String NAME_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_";
    private static final int WINDOW_FLAGS = 447;
    private static final float ACCOUNTS_W = 820.0f;
    private static final float PROXIES_W = 860.0f;
    private static final float PAD = 24.0f;
    private static final float FIELD_H = 50.0f;
    private static final float ACCOUNT_ROW_H = 68.0f;
    private static final float PROXY_ROW_H = 46.0f;
    private static final float TAB_H = 40.0f;
    private static final float BAR_H = 30.0f;
    private static final float FACE = 46.0f;
    private static final float CHECK = 16.0f;
    private static final int ACCOUNT_ROWS = 6;
    private static final int PROXY_ROWS = 8;
    private static final float FADE = 0.15f;
    private static final float CONFIRM_FOR = 3.0f;
    static final int WINDOW = -15461610;
    private static final int ERROR = -1733516;
    private static final int GOOD = -6501498;
    private final Runnable onProxyChange;
    private final DuskWidgets ui = new DuskWidgets();
    private final MenuFrame frame = new MenuFrame();
    private boolean open;
    private boolean opening;
    private long openedAt;
    private Tab tab = Tab.ACCOUNTS;
    private String routeAtOpen = "";
    private Object armed;
    private float armedUntil;
    private AccountType adding = AccountType.CRACKED;
    private AccountType accountFilter;
    private final DuskWidgets.TextField crackedName = new DuskWidgets.TextField(16).placeholder("Username").allowedChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_");
    private final DuskWidgets.TextField token = new DuskWidgets.TextField(4096).placeholder("Minecraft access token").password(true);
    private CompletableFuture<?> microsoft;
    private String accountError;
    private final DuskWidgets.TextField proxyInput = new DuskWidgets.TextField(512).placeholder("host:port or socks5://user:pass@host:port");
    private String proxyMessage;
    private boolean proxyError;
    private Filter filter = Filter.ALL;
    private ProxyType typeFilter;
    private Sort sort = Sort.ADDED;
    private final Set<Proxy> selected = new HashSet<Proxy>();
    private boolean fileDialog;

    public ConnectionsPanel(Runnable onProxyChange) {
        this.onProxyChange = onProxyChange;
    }

    public void open(Tab tab) {
        if (!this.open) {
            this.open = true;
            this.opening = true;
            this.openedAt = System.nanoTime();
            this.routeAtOpen = ConnectionsPanel.route();
        }
        this.tab = tab;
        this.armed = null;
        if (tab == Tab.PROXIES) {
            this.proxyInput.focus();
        } else if (this.adding != AccountType.MICROSOFT) {
            this.field(this.adding).focus();
        }
    }

    public boolean isOpen() {
        return this.open;
    }

    public boolean keyPressed(int key) {
        if (!this.open) {
            return false;
        }
        if (key == 256) {
            this.close();
        }
        return true;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render(float width, float height, float scale, float dt) {
        if (!this.open) {
            return;
        }
        ImGuiIO io = ImGui.getIO();
        boolean click = !this.opening && ImGui.isMouseClicked((int)0);
        this.opening = false;
        ImGui.setNextWindowPos((float)0.0f, (float)0.0f);
        ImGui.setNextWindowSize((float)width, (float)height);
        ImGui.pushStyleVar((int)2, (float)0.0f, (float)0.0f);
        ImGui.pushStyleVar((int)4, (float)0.0f);
        ImGui.begin((String)"##caesar_connections", (int)447);
        ImGui.popStyleVar((int)2);
        try {
            this.frame.begin(ImGui.getWindowDrawList(), ImGui.getForegroundDrawList(), width, height, scale, (float)(System.nanoTime() - this.openedAt) / 1.0E9f, dt, io.getMousePosX(), io.getMousePosY(), click);
            this.ui.begin(this.frame);
            try {
                this.draw();
            }
            finally {
                this.ui.end();
            }
            this.drawTooltip();
        }
        finally {
            ImGui.end();
        }
    }

    private void close() {
        this.open = false;
        this.crackedName.setText("");
        this.token.setText("");
        this.proxyInput.setText("");
        this.selected.clear();
        if (this.microsoft != null) {
            Accounts.get().cancelMicrosoft();
        }
        if (!ConnectionsPanel.route().equals(this.routeAtOpen)) {
            this.onProxyChange.run();
        }
    }

    private static final int TEXT = -923950;
    private static final int MUTED = -7372954;
    private static final int GOLD = -871878;
    private static final int GOLD_TEXT = -11654;
    private static final int ACTIVE = -1326998;
    private static final int BLACK = -16777216;
    private static final int ROUND_TOP = 48;

    private void draw() {
        ImDrawList dl = this.frame.bg();
        float s = this.frame.scale();
        float sw = this.frame.width();
        float sh = this.frame.height();
        float fade = Math.min(1.0f, this.frame.time() / 0.22f);
        float a = 1.0f - (1.0f - fade) * (1.0f - fade) * (1.0f - fade);
        this.ui.alpha(a);
        DuskScene.veil(dl, sw, sh, 0.55f * a);
        boolean accounts = this.tab == Tab.ACCOUNTS;
        List<Proxy> shown = accounts ? List.of() : this.shownProxies();
        List<Account> listed = accounts ? this.shownAccounts() : List.of();
        float lineH = this.frame.textHeight(this.frame.bodyFont());
        float labelH = this.frame.textHeight(this.frame.detailFont()) + 10.0f * s;
        float headH = this.headerHeight(s);
        float listH = accounts ? (float)Math.max(3, Math.min(listed.size(), 5)) * 70.0f * s : (float)Math.max(2, Math.min(shown.size(), 7)) * 48.0f * s;
        float wPre = Math.min((accounts ? 760.0f : 880.0f) * s, sw - 32.0f * s);
        float body = accounts ? 18.0f * s + labelH + (this.inlineAdd(wPre - 48.0f * s, s) ? 0.0f : 50.0f * s) + 60.0f * s + lineH + 22.0f * s + 40.0f * s + 18.0f * s : 18.0f * s + labelH + 60.0f * s + lineH + 22.0f * s + 38.0f * s + 40.0f * s + 46.0f * s + 18.0f * s;
        float w = Math.min((accounts ? 760.0f : 880.0f) * s, sw - 32.0f * s);
        float h = Math.min(headH + body + listH, sh - 32.0f * s);
        float x = Math.round((sw - w) * 0.5f + (1.0f - a) * 22.0f * s * (accounts ? -1.0f : 1.0f));
        float y = Math.round((sh - h) * 0.5f);
        float r = 10.0f * s;
        for (int i = 1; i <= 4; ++i) {
            float g = (float)i * 4.0f * s;
            dl.addRectFilled(x - g, y - g + 6.0f * s, x + w + g, y + h + g + 6.0f * s, EgyptDraw.col(BLACK, 0.07f * a), r + g, 0);
        }
        dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(-15461610, a), r, 0);
        dl.addRectFilled(x, y, x + w, y + headH, EgyptDraw.col(TEXT, 0.035f * a), r, ROUND_TOP);
        dl.addRect(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.16f * a), r, 0, Math.max(1.0f, s));
        this.header(accounts, x, y, w, headH, s, a);
        float top = y + headH + 18.0f * s;
        float listBottom = y + h - 18.0f * s;
        if (accounts) {
            this.accounts(listed, x, top, w, listBottom, s, a);
        } else {
            this.proxies(shown, x, top, w, listBottom, s, a);
        }
    }

    private float headerHeight(float s) {
        return 20.0f * s + this.frame.textHeight(this.frame.itemFont()) + 4.0f * s + this.frame.textHeight(this.frame.detailFont()) + 16.0f * s;
    }

    private void header(boolean accounts, float x, float y, float w, float h, float s, float a) {
        ImDrawList dl = this.frame.bg();
        float pad = 24.0f * s;
        float cy = y + h * 0.5f;
        float ring = 20.0f * s;
        float cx = x + pad + ring;
        dl.addCircleFilled(cx, cy, ring, EgyptDraw.col(BLACK, 0.3f * a), 32);
        dl.addCircle(cx, cy, ring, EgyptDraw.col(GOLD, 0.45f * a), 32, Math.max(1.0f, s));
        int iconCol = EgyptDraw.col(GOLD_TEXT, a);
        float th = Math.max(1.2f, 1.5f * s);
        if (accounts) {
            RomanIcons.person(dl, cx, cy, 10.0f * s, iconCol, th);
        } else {
            RomanIcons.globe(dl, cx, cy, 10.0f * s, iconCol, th);
        }
        ImFont titleFont = this.frame.itemFont();
        ImFont subFont = this.frame.detailFont();
        float tx = cx + ring + 16.0f * s;
        float titleH = this.frame.textHeight(titleFont);
        float ty = cy - (titleH + 4.0f * s + this.frame.textHeight(subFont)) * 0.5f;
        this.frame.text(dl, titleFont, tx, ty, TEXT, a, accounts ? "Accounts" : "Proxies");
        String sub;
        int subCol = MUTED;
        if (accounts) {
            int n = Accounts.get().list().size();
            Account active = Accounts.get().active();
            sub = n + (n == 1 ? " account saved" : " accounts saved");
            if (active != null) {
                sub = sub + "   ·   Playing as " + (active.name().isEmpty() ? active.type().label() : active.name());
            }
        } else {
            int n = Proxies.get().list().size();
            Proxy on = Proxies.get().enabled();
            sub = n + (n == 1 ? " proxy saved" : " proxies saved") + "   ·   " + (on != null ? "Routing through " + on.displayAddress() : "Direct connection");
            if (on != null) {
                subCol = ACTIVE;
            }
        }
        float crossX = x + w - 20.0f * s - 32.0f * s;
        this.frame.text(dl, subFont, tx, ty + titleH + 4.0f * s, subCol, a, DuskWidgets.fit(subFont, sub, crossX - tx - 12.0f * s));
        this.closeCross(crossX, cy - 16.0f * s, 32.0f * s, s, a);
        dl.addLine(x, y + h, x + w, y + h, EgyptDraw.col(TEXT, 0.08f * a), Math.max(1.0f, s));
        dl.addRectFilled(x + pad, y + h - Math.max(1.0f, s), x + pad + 72.0f * s, y + h + Math.max(1.0f, s), EgyptDraw.col(GOLD, 0.9f * a));
    }

    private float section(String label, float x, float y, float right, boolean rule, float a) {
        ImDrawList dl = this.frame.bg();
        ImFont font = this.frame.detailFont();
        float s = this.frame.scale();
        float track = 1.6f * s;
        String up = label.toUpperCase(Locale.ROOT);
        float cx = x;
        for (int i = 0; i < up.length(); ++i) {
            String g = String.valueOf(up.charAt(i));
            this.frame.text(dl, font, cx, y, GOLD, 0.8f * a, g);
            cx += this.frame.textWidth(font, g) + track;
        }
        if (rule && right > cx + 20.0f * s) {
            float ly = y + this.frame.textHeight(font) * 0.5f;
            dl.addLine(cx + 10.0f * s, ly, right, ly, EgyptDraw.col(TEXT, 0.07f * a), Math.max(1.0f, s));
        }
        return cx;
    }

    private void closeCross(float x, float y, float size, float s, float a) {
        ImDrawList dl = this.frame.bg();
        boolean over = this.ui.hovered(x, y, size, size);
        if (this.ui.pressed(x, y, size, size)) {
            this.close();
        }
        float k = this.ui.hover("close", over);
        float cx = x + size * 0.5f;
        float cy = y + size * 0.5f;
        float c = 6.0f * s;
        int color = EgyptDraw.col(EgyptDraw.mix(-7372954, -923950, k), a);
        float line = Math.max(1.2f, 1.6f * s);
        dl.addLine(cx - c, cy - c, cx + c, cy + c, color, line);
        dl.addLine(cx - c, cy + c, cx + c, cy - c, color, line);
    }

    private List<Account> shownAccounts() {
        List<Account> all = Accounts.get().list();
        return this.accountFilter == null ? all : all.stream().filter(account -> account.type() == this.accountFilter).toList();
    }

    private void accounts(List<Account> listed, float x, float y, float w, float bottom, float s, float a) {
        String hint;
        float pad = 24.0f * s;
        float fx = x + pad;
        float fw = w - 2.0f * pad;
        boolean busy = Accounts.get().busy();
        this.section("Add account", fx, y, fx + fw, true, a);
        y += this.frame.textHeight(this.frame.detailFont()) + 10.0f * s;
        float segW = this.segmentWidth(fw, s);
        this.addTabs(fx, y, segW, s, a);
        float fh = 50.0f * s;
        float fieldX = fx + segW + 12.0f * s;
        float fieldW = fx + fw - fieldX;
        boolean inline = this.inlineAdd(fw, s);
        if (!inline) {
            y += 50.0f * s;
            fieldX = fx;
            fieldW = fw;
        }
        ImFont font = this.frame.bodyFont();
        if (this.adding == AccountType.MICROSOFT) {
            String label = this.microsoft != null ? "Waiting for the browser..." : "Sign in with Microsoft";
            if (this.box("microsoft", label, fieldX, y, fieldW, fh, this.microsoft == null && !busy, a)) {
                this.signInMicrosoft();
            }
            hint = "Opens Microsoft's sign-in in your browser";
        } else {
            DuskWidgets.TextField field = this.field(this.adding);
            if (this.ui.textField(field, fieldX, y, fieldW, fh) && !field.text().isBlank() && !busy) {
                this.add(field);
            }
            hint = this.adding == AccountType.CRACKED ? "Press Enter to add. Works on servers that don't check accounts." : "Press Enter to add. A token stays valid for about a day.";
        }
        y += fh + 10.0f * s;
        if (this.microsoft != null) {
            float cancelW = this.frame.textWidth(font, "Cancel");
            this.text(DuskWidgets.fit(font, Accounts.get().status(), fw - cancelW - 16.0f * s), fx, y, TEXT, a);
            if (this.link("cancel", "Cancel", fx + fw - cancelW, y, true, a)) {
                Accounts.get().cancelMicrosoft();
            }
        } else if (busy) {
            this.text(DuskWidgets.fit(font, Accounts.get().status(), fw), fx, y, MUTED, a);
        } else if (this.accountError != null) {
            this.text(DuskWidgets.fit(font, this.accountError, fw), fx, y, -1733516, a);
        } else {
            this.text(DuskWidgets.fit(font, hint, fw), fx, y, MUTED, a);
        }
        y += this.frame.textHeight(font) + 22.0f * s;
        float labelEnd = this.section("Saved accounts", fx, y + (30.0f * s - this.frame.textHeight(this.frame.detailFont())) * 0.5f, fx, false, a);
        this.accountFilters(labelEnd + 20.0f * s, fx + fw, y, s, a);
        y += 40.0f * s;
        float listH = bottom - y;
        if (listed.isEmpty()) {
            this.centered((String)(this.accountFilter == null ? "No accounts yet. Add one above." : "No " + this.accountFilter.label() + " accounts"), x, y, w, listH, a);
            return;
        }
        Account active = Accounts.get().active();
        float rowX = x + 16.0f * s;
        float rowW = w - 32.0f * s;
        float stride = 70.0f * s;
        float rowH = 64.0f * s;
        float scroll = this.ui.beginScroll("accounts", rowX, y, rowW, listH, (float)listed.size() * stride - 6.0f * s);
        for (int i = 0; i < listed.size(); ++i) {
            Account account = listed.get(i);
            this.accountRow(account, account.equals(active), rowX, y - scroll + (float)i * stride, rowW - 10.0f * s, rowH, s, a);
        }
        this.ui.endScroll();
    }

    private void addTabs(float x, float y, float w, float s, float a) {
        ImDrawList dl = this.frame.bg();
        ImFont font = this.frame.menuFont();
        float h = 50.0f * s;
        AccountType[] types = AccountType.values();
        dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(BLACK, 0.3f * a), 8.0f * s, 0);
        dl.addRect(x, y, x + w, y + h, EgyptDraw.col(TEXT, 0.08f * a), 8.0f * s, 0, Math.max(1.0f, s));
        float seg = w / (float)types.length;
        float inset = 4.0f * s;
        float ty = y + (h - this.frame.textHeight(font)) * 0.5f;
        for (int i = 0; i < types.length; ++i) {
            AccountType type = types[i];
            float sx = x + seg * (float)i;
            boolean on = type == this.adding;
            boolean over = this.ui.hovered(sx, y, seg, h);
            if (this.ui.pressed(sx, y, seg, h) && this.microsoft == null && !on) {
                this.adding = type;
                this.accountError = null;
                if (type != AccountType.MICROSOFT) {
                    this.field(type).focus();
                }
            }
            float k = this.ui.hover(new Key("add", type.label()), over);
            if (on) {
                dl.addRectFilled(sx + inset, y + inset, sx + seg - inset, y + h - inset, EgyptDraw.col(GOLD, 0.2f * a), 6.0f * s, 0);
                dl.addRect(sx + inset, y + inset, sx + seg - inset, y + h - inset, EgyptDraw.col(GOLD, 0.55f * a), 6.0f * s, 0, Math.max(1.0f, s));
            } else if (k > 0.01f) {
                dl.addRectFilled(sx + inset, y + inset, sx + seg - inset, y + h - inset, EgyptDraw.col(TEXT, 0.05f * k * a), 6.0f * s, 0);
            }
            String label = DuskWidgets.fit(font, type.label(), seg - 2.0f * inset - 8.0f * s);
            float tw = this.frame.textWidth(font, label);
            this.frame.text(dl, font, sx + (seg - tw) * 0.5f, ty, on ? GOLD_TEXT : EgyptDraw.mix(MUTED, TEXT, k), a, label);
        }
    }

    private void accountFilters(float left, float right, float y, float s, float a) {
        List<Account> all = Accounts.get().list();
        AccountType[] types = AccountType.values();
        int[] counts = new int[types.length];
        for (Account account : all) {
            int n = account.type().ordinal();
            counts[n] = counts[n] + 1;
        }
        float gap = 8.0f * s;
        float total = this.chipWidth("All", all.size());
        for (AccountType type : types) {
            total += gap + this.chipWidth(type.label(), counts[type.ordinal()]);
        }
        float x = Math.max(left, right - total);
        if (this.chip("all-accounts", "All", all.size(), this.accountFilter == null, x, y, a)) {
            this.accountFilter = null;
        }
        x += this.chipWidth("All", all.size()) + gap;
        for (AccountType type : types) {
            int count = counts[type.ordinal()];
            if (this.chip((Object)type, type.label(), count, this.accountFilter == type, x, y, a)) {
                this.accountFilter = type;
            }
            x += this.chipWidth(type.label(), count) + gap;
        }
    }

    private void accountRow(Account account, boolean inUse, float x, float y, float w, float h, float s, float a) {
        ImDrawList dl = this.frame.bg();
        boolean over = this.ui.hovered(x, y, w, h);
        float k = this.ui.hover(account, over);
        float r = 8.0f * s;
        dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(BLACK, 0.22f * a), r, 0);
        if (inUse) {
            dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.07f * a), r, 0);
            dl.addRect(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.35f * a), r, 0, Math.max(1.0f, s));
            dl.addRectFilled(x, y + 12.0f * s, x + 3.0f * s, y + h - 12.0f * s, EgyptDraw.col(GOLD, a), 1.5f * s, 0);
        } else {
            if (k > 0.01f) {
                dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(TEXT, 0.05f * k * a), r, 0);
            }
            dl.addRect(x, y, x + w, y + h, EgyptDraw.col(TEXT, (0.05f + 0.1f * k) * a), r, 0, Math.max(1.0f, s));
        }
        float face = 42.0f * s;
        float fx = x + 16.0f * s;
        PlayerFaces.draw(dl, account, fx, y + (h - face) * 0.5f, face, s, a);
        String name = account.name().isEmpty() ? account.type().label() + " account" : account.name();
        float right = this.removeCross(new Key(account, "remove"), x + w - 10.0f * s, y, h, k, s, a);
        if (right < 0.0f) {
            Accounts.get().remove(account);
            return;
        }
        if (inUse) {
            right = this.tag("Active", ACTIVE, right, y, h, a);
        } else if (k > 0.3f) {
            right = this.tag("Click to use", MUTED, right, y, h, a * k);
        }
        this.entry(this.frame.menuFont(), this.frame.listFont(), fx + face + 16.0f * s, y, h, right - 12.0f * s, name, account.type().label(), a);
        if (this.ui.pressed(x, y, w, h) && !inUse) {
            this.login(account);
        }
    }

    private float segmentWidth(float fw, float s) {
        return Math.min(fw, 360.0f * s);
    }

    private boolean inlineAdd(float fw, float s) {
        return fw - this.segmentWidth(fw, s) - 12.0f * s >= 220.0f * s;
    }

    private DuskWidgets.TextField field(AccountType type) {
        return type == AccountType.SESSION ? this.token : this.crackedName;
    }

    private void add(DuskWidgets.TextField field) {
        CompletableFuture<Account> added = field == this.token ? Accounts.get().addSession(field.text()) : Accounts.get().addCracked(field.text());
        this.track(added);
        added.thenRun(() -> field.setText(""));
    }

    private void login(Account account) {
        if (!Accounts.get().busy()) {
            this.track(Accounts.get().login(account));
        }
    }

    private void signInMicrosoft() {
        CompletableFuture<Account> signIn = Accounts.get().addMicrosoft();
        this.microsoft = signIn;
        this.track(signIn);
        signIn.whenComplete((account, failure) -> {
            this.microsoft = null;
        });
    }

    private void track(CompletableFuture<?> action) {
        this.accountError = null;
        action.whenComplete((result, failure) -> {
            this.accountError = failure == null ? null : ConnectionsPanel.messageOf(failure);
        });
    }

    private static String messageOf(Throwable failure) {
        Throwable cause = failure instanceof CompletionException && failure.getCause() != null ? failure.getCause() : failure;
        String message = cause.getMessage();
        return message == null || message.isBlank() ? "Login failed" : message;
    }

    private List<Proxy> shownProxies() {
        ArrayList<Proxy> shown = new ArrayList<Proxy>();
        for (Proxy proxy : Proxies.get().list()) {
            if (!this.filter.matches(proxy) || this.typeFilter != null && proxy.type != this.typeFilter) continue;
            shown.add(proxy);
        }
        if (this.sort.order != null) {
            shown.sort(this.sort.order);
        }
        return shown;
    }

    private static int pingOrder(Proxy proxy) {
        if (proxy.ping >= 0) {
            return proxy.ping;
        }
        return proxy.ping == -2 ? 0x7FFFFFFE : Integer.MAX_VALUE;
    }

    private void proxies(List<Proxy> shown, float x, float y, float w, float bottom, float s, float a) {
        float pad = 24.0f * s;
        float fx = x + pad;
        float fw = w - 2.0f * pad;
        List<Proxy> all = Proxies.get().list();
        this.selected.retainAll(new HashSet<Proxy>(all));
        this.section("Add proxy", fx, y, fx + fw, true, a);
        y += this.frame.textHeight(this.frame.detailFont()) + 10.0f * s;
        float fh = 50.0f * s;
        float fieldW = fw - fh - 8.0f * s;
        if (this.ui.textField(this.proxyInput, fx, y, fieldW, fh) && !this.proxyInput.text().isBlank()) {
            int added = Proxies.get().importText(this.proxyInput.text());
            this.message(added == 0 ? "Not added: already saved, or not host:port" : null, added == 0);
            if (added > 0) {
                this.proxyInput.setText("");
            }
        }
        float px = fx + fw - fh;
        if (this.pasteButton(px, y, fh, a)) {
            String clipboard = class_310.method_1551().field_1774.method_1460();
            this.imported(Proxies.get().importText(clipboard), clipboard.isBlank() ? "The clipboard is empty" : "Nothing new on the clipboard");
        }
        if (this.ui.hoverOf("paste") > 0.5f) {
            this.frame.tooltip("Paste proxies from the clipboard", px + fh * 0.5f, y + fh + 6.0f * s);
        }
        y += fh + 10.0f * s;
        ImFont font = this.frame.bodyFont();
        float lx = fx;
        String importLabel = "+ Import from file";
        if (this.link("file", importLabel, lx, y, !this.fileDialog, a, GOLD_TEXT)) {
            this.importFile();
        }
        if (this.ui.hoverOf("file") > 0.5f) {
            this.frame.tooltip("A text file with one proxy per line", lx + this.frame.textWidth(font, importLabel) * 0.5f, y + this.frame.textHeight(font) + 8.0f * s);
        }
        lx += this.frame.textWidth(font, importLabel) + 24.0f * s;
        int pending = ProxyChecker.get().pending();
        if (pending > 0) {
            this.statusRight("Checking, " + pending + " left", false, lx, fx + fw, y, a);
        } else if (this.proxyMessage != null) {
            this.statusRight(this.proxyMessage, this.proxyError, lx, fx + fw, y, a);
        }
        y += this.frame.textHeight(font) + 22.0f * s;
        this.section("Saved proxies", fx, y + (30.0f * s - this.frame.textHeight(this.frame.detailFont())) * 0.5f, fx, false, a);
        String sortLabel = "Sort: " + this.sort.label;
        float sortW = this.frame.textWidth(font, sortLabel);
        if (this.link("sort", sortLabel, fx + fw - sortW, y + (30.0f * s - this.frame.textHeight(font)) * 0.5f, true, a)) {
            this.sort = Sort.values()[(this.sort.ordinal() + 1) % Sort.values().length];
        }
        y += 38.0f * s;
        this.filters(all, fx, y, fw, s, a);
        y += 40.0f * s;
        this.actions(shown, all, fx, y, fw, s, a);
        y += 46.0f * s;
        float listH = bottom - y;
        if (shown.isEmpty()) {
            this.centered(all.isEmpty() ? "No proxies yet. Paste or type one above." : "No proxies match this filter", x, y, w, listH, a);
            return;
        }
        float rowX = x + 16.0f * s;
        float rowW = w - 32.0f * s;
        float stride = 48.0f * s;
        float rowH = 44.0f * s;
        float scroll = this.ui.beginScroll("proxies", rowX, y, rowW, listH, (float)shown.size() * stride - 4.0f * s);
        int first = Math.max(0, (int)(scroll / stride));
        int last = Math.min(shown.size(), (int)((scroll + listH) / stride) + 1);
        for (int i = first; i < last; ++i) {
            this.proxyRow(shown.get(i), rowX, y - scroll + (float)i * stride, rowW - 10.0f * s, rowH, s, a);
        }
        this.ui.endScroll();
    }

    private void filters(List<Proxy> all, float x, float y, float w, float s, float a) {
        int[] counts = new int[Filter.values().length];
        int[] types = new int[ProxyType.values().length];
        for (Proxy proxy : all) {
            for (Filter each : Filter.values()) {
                if (!each.matches(proxy)) continue;
                int n = each.ordinal();
                counts[n] = counts[n] + 1;
            }
            int n = proxy.type.ordinal();
            types[n] = types[n] + 1;
        }
        float gap = 8.0f * s;
        float cx = x;
        for (Filter filter : Filter.values()) {
            if (this.chip((Object)filter, filter.label, counts[filter.ordinal()], this.filter == filter, cx, y, a)) {
                this.filter = filter;
            }
            cx += this.chipWidth(filter.label, counts[filter.ordinal()]) + gap;
        }
        cx += 8.0f * s;
        this.frame.bg().addLine(cx, y + 6.0f * s, cx, y + 24.0f * s, EgyptDraw.col(TEXT, 0.14f * a), Math.max(1.0f, s));
        cx += 16.0f * s;
        for (ProxyType proxyType : ProxyType.values()) {
            boolean on = this.typeFilter == proxyType;
            if (this.chip((Object)proxyType, proxyType.label(), types[proxyType.ordinal()], on, cx, y, a)) {
                this.typeFilter = on ? null : proxyType;
            }
            cx += this.chipWidth(proxyType.label(), types[proxyType.ordinal()]) + gap;
        }
    }

    private void actions(List<Proxy> shown, List<Proxy> all, float x, float y, float w, float s, float a) {
        ImDrawList dl = this.frame.bg();
        ImFont font = this.frame.bodyFont();
        float bh = 36.0f * s;
        boolean any = !this.selected.isEmpty();
        dl.addRectFilled(x, y, x + w, y + bh, EgyptDraw.col(any ? GOLD : BLACK, (any ? 0.08f : 0.22f) * a), 8.0f * s, 0);
        dl.addRect(x, y, x + w, y + bh, EgyptDraw.col(any ? GOLD : TEXT, (any ? 0.3f : 0.06f) * a), 8.0f * s, 0, Math.max(1.0f, s));
        float cy = y + bh * 0.5f;
        float ty = cy - this.frame.textHeight(font) * 0.5f;
        float gap = 26.0f * s;
        boolean allShown = !shown.isEmpty() && this.selected.containsAll(shown);
        if (this.checkbox("select-all", allShown, x + 12.0f * s, cy, s, a)) {
            if (allShown) {
                this.selected.removeAll(shown);
            } else {
                this.selected.addAll(shown);
            }
        }
        float lx = x + 12.0f * s + 16.0f * s + 14.0f * s;
        if (!any) {
            this.text("Select all", lx, ty, MUTED, 0.7f * a);
            lx += this.frame.textWidth(font, "Select all") + gap;
            dl.addLine(lx - gap * 0.5f, y + 9.0f * s, lx - gap * 0.5f, y + bh - 9.0f * s, EgyptDraw.col(TEXT, 0.12f * a), Math.max(1.0f, s));
            if (this.link("check-all", "Check all", lx, ty, !shown.isEmpty(), a)) {
                ProxyChecker.get().check(shown);
            }
            lx += this.frame.textWidth(font, "Check all") + gap;
            List<Proxy> dead = all.stream().filter(proxy -> proxy.ping == -1).toList();
            if (!dead.isEmpty()) {
                Key removeDead = new Key("bulk", "remove-dead");
                boolean armedNow = this.armed(removeDead);
                String label = armedNow ? "Remove " + dead.size() + " dead?" : "Remove dead (" + dead.size() + ")";
                if (this.link(removeDead, label, lx, ty, true, a, armedNow ? -1733516 : MUTED) && this.confirm(removeDead)) {
                    Proxies.get().removeAll(dead);
                    this.message("Removed " + dead.size() + " dead", false);
                }
            }
            return;
        }
        List<Proxy> picked = List.copyOf(this.selected);
        String count = picked.size() + " selected";
        this.text(count, lx, ty, GOLD_TEXT, a);
        lx += this.frame.textWidth(font, count) + gap;
        dl.addLine(lx - gap * 0.5f, y + 9.0f * s, lx - gap * 0.5f, y + bh - 9.0f * s, EgyptDraw.col(TEXT, 0.12f * a), Math.max(1.0f, s));
        if (this.link("check-selected", "Check", lx, ty, true, a)) {
            ProxyChecker.get().check(picked);
        }
        lx += this.frame.textWidth(font, "Check") + gap;
        if (this.link("copy-selected", "Copy", lx, ty, true, a)) {
            class_310.method_1551().field_1774.method_1455(String.join((CharSequence)"\n", picked.stream().map(ConnectionsPanel::line).toList()));
            this.message("Copied " + picked.size() + (picked.size() == 1 ? " proxy" : " proxies"), false);
        }
        lx += this.frame.textWidth(font, "Copy") + gap;
        Key removeSelected = new Key("bulk", "remove-selected");
        boolean armedNow = this.armed(removeSelected);
        String remove = armedNow ? "Remove " + picked.size() + "?" : "Remove";
        if (this.link(removeSelected, remove, lx, ty, true, a, armedNow ? -1733516 : MUTED) && this.confirm(removeSelected)) {
            Proxies.get().removeAll(picked);
            this.selected.clear();
            this.message("Removed " + picked.size(), false);
        }
        float clearW = this.frame.textWidth(font, "Clear selection");
        if (this.link("clear-selection", "Clear selection", x + w - 14.0f * s - clearW, ty, true, a)) {
            this.selected.clear();
        }
    }

    private void proxyRow(Proxy proxy, float x, float y, float w, float h, float s, float a) {
        ImDrawList dl = this.frame.bg();
        boolean switchable = proxy.enabled || proxy.isValid();
        boolean over = this.ui.hovered(x, y, w, h);
        float k = this.ui.hover(proxy, over);
        boolean picked = this.selected.contains(proxy);
        float r = 7.0f * s;
        dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(BLACK, 0.2f * a), r, 0);
        if (proxy.enabled) {
            dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.07f * a), r, 0);
            dl.addRect(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.35f * a), r, 0, Math.max(1.0f, s));
            dl.addRectFilled(x, y + 9.0f * s, x + 3.0f * s, y + h - 9.0f * s, EgyptDraw.col(GOLD, a), 1.5f * s, 0);
        } else if (picked) {
            dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.06f * a), r, 0);
            dl.addRect(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.18f * a), r, 0, Math.max(1.0f, s));
        } else {
            if (k > 0.01f && switchable) {
                dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(TEXT, 0.05f * k * a), r, 0);
            }
            dl.addRect(x, y, x + w, y + h, EgyptDraw.col(TEXT, (0.05f + 0.08f * k) * a), r, 0, Math.max(1.0f, s));
        }
        float cy = y + h * 0.5f;
        if (this.checkbox(new Key(proxy, "select"), picked, x + 14.0f * s, cy, s, a)) {
            if (picked) {
                this.selected.remove(proxy);
            } else {
                this.selected.add(proxy);
            }
        }
        ConnectionsPanel.proxyDot(dl, x + 54.0f * s, cy, proxy.enabled, 1.3f * s, a);
        float right = this.removeCross(new Key(proxy, "remove"), x + w - 10.0f * s, y, h, k, s, a);
        if (right < 0.0f) {
            Proxies.get().remove(proxy);
            this.selected.remove(proxy);
            return;
        }
        if (proxy.enabled) {
            right = this.tag("In use", ACTIVE, right, y, h, a);
        }
        right = this.ping(proxy, right, y, h, a);
        String login = proxy.username.isEmpty() ? "" : " · " + proxy.username;
        String detail = proxy.name.equals(proxy.displayAddress()) ? proxy.type.label() + login : proxy.type.label() + " · " + proxy.displayAddress() + login;
        this.entry(this.frame.bodyFont(), this.frame.detailFont(), x + 74.0f * s, y, h, right - 12.0f * s, proxy.name, detail, a);
        if (this.ui.pressed(x, y, w, h) && switchable) {
            Proxies.get().setEnabled(proxy, !proxy.enabled);
            this.message(null, false);
        }
    }

    private float ping(Proxy proxy, float right, float y, float h, float a) {
        float column = right - 96.0f * this.frame.scale();
        if (ProxyChecker.get().isChecking(proxy)) {
            int dots = (int)(this.frame.time() * 3.0f) % 4;
            this.tag("Checking" + ".".repeat(dots) + " ".repeat(3 - dots), -7372954, right, y, h, a);
        } else if (proxy.ping >= 0) {
            this.tag(proxy.ping + " ms", -6501498, right, y, h, a);
        } else if (proxy.ping == -1) {
            this.tag("Dead", -1733516, right, y, h, a);
        }
        return column;
    }

    private static String line(Proxy proxy) {
        String login = proxy.username.isEmpty() ? "" : proxy.username + (proxy.password.isEmpty() ? "" : ":" + proxy.password) + "@";
        String scheme = proxy.type == ProxyType.SOCKS4 ? "socks4://" : (login.isEmpty() ? "" : "socks5://");
        return scheme + login + proxy.displayAddress();
    }

    private void imported(int added, String none) {
        this.message((String)(added > 0 ? "Added " + added + (added == 1 ? " proxy" : " proxies") : none), added == 0);
    }

    private void importFile() {
        this.fileDialog = true;
        Thread thread = new Thread(() -> {
            String chosen = null;
            try {
                chosen = TinyFileDialogs.tinyfd_openFileDialog((CharSequence)"Import proxies", null, null, null, (boolean)false);
            }
            finally {
                String path = chosen;
                class_310.method_1551().execute(() -> {
                    this.fileDialog = false;
                    if (path != null) {
                        this.importFrom(Path.of(path, new String[0]));
                    }
                });
            }
        }, "Caesar proxy import");
        thread.setDaemon(true);
        thread.start();
    }

    private void importFrom(Path file) {
        try {
            this.imported(Proxies.get().importText(Files.readString(file)), "No proxies found in " + String.valueOf(file.getFileName()));
        }
        catch (IOException e) {
            this.message("Couldn't read " + String.valueOf(file.getFileName()), true);
        }
    }

    private void message(String text, boolean error) {
        this.proxyMessage = text;
        this.proxyError = error;
    }

    private static String route() {
        Proxy proxy = Proxies.get().enabled();
        if (proxy == null) {
            return "";
        }
        return String.valueOf((Object)proxy.type) + " " + proxy.displayAddress() + " " + proxy.username + " " + proxy.password;
    }

    private void entry(ImFont nameFont, ImFont detailFont, float x, float y, float h, float right, String name, String detail, float a) {
        float nh = this.frame.textHeight(nameFont);
        float gap = 3.0f * this.frame.scale();
        boolean oneLine = detail.isEmpty();
        float ty = oneLine ? y + (h - nh) * 0.5f : y + (h - nh - gap - this.frame.textHeight(detailFont)) * 0.5f;
        this.frame.text(this.frame.bg(), nameFont, x, ty, -923950, a, DuskWidgets.fit(nameFont, name, right - x));
        if (!oneLine) {
            this.frame.text(this.frame.bg(), detailFont, x, ty + nh + gap, -7372954, a, DuskWidgets.fit(detailFont, detail, right - x));
        }
    }

    private float tag(String text, int color, float right, float y, float h, float a) {
        ImDrawList dl = this.frame.bg();
        ImFont font = this.frame.detailFont();
        float s = this.frame.scale();
        float padX = 9.0f * s;
        float tw = this.frame.textWidth(font, text);
        float th = this.frame.textHeight(font);
        float ph = th + 8.0f * s;
        float x = right - tw - 2.0f * padX;
        float py = y + (h - ph) * 0.5f;
        dl.addRectFilled(x, py, right, py + ph, EgyptDraw.col(color, 0.12f * a), ph * 0.5f, 0);
        dl.addRect(x, py, right, py + ph, EgyptDraw.col(color, 0.45f * a), ph * 0.5f, 0, Math.max(1.0f, s));
        this.frame.text(dl, font, x + padX, py + 4.0f * s, color, a, text);
        return x - 10.0f * s;
    }

    private float removeCross(Key key, float right, float y, float h, float k, float s, float a) {
        boolean over;
        ImDrawList dl = this.frame.bg();
        if (this.armed(key)) {
            ImFont font = this.frame.bodyFont();
            String text = "Remove?";
            float tw = this.frame.textWidth(font, text);
            float x = right - tw;
            float th = this.frame.textHeight(font);
            boolean over2 = this.ui.hovered(x - 6.0f * s, y, tw + 12.0f * s, h);
            if (this.ui.pressed(x - 6.0f * s, y, tw + 12.0f * s, h)) {
                this.armed = null;
                return -1.0f;
            }
            this.frame.text(dl, font, x, y + (h - th) * 0.5f, -1733516, over2 ? a : 0.85f * a, text);
            return x - 14.0f * s;
        }
        float size = 28.0f * s;
        float x = right - size;
        float cy = y + h * 0.5f;
        boolean bl = over = k > 0.5f && this.ui.hovered(x, cy - size * 0.5f, size, size);
        if (over && this.ui.pressed(x, cy - size * 0.5f, size, size)) {
            this.confirm(key);
        }
        float kc = this.ui.hover(key, over);
        if (k > 0.01f) {
            float cx = x + size * 0.5f;
            float c = 5.0f * s;
            float line = Math.max(1.2f, 1.5f * s);
            int color = EgyptDraw.col(EgyptDraw.mix(-7372954, -1733516, kc), k * a);
            dl.addLine(cx - c, cy - c, cx + c, cy + c, color, line);
            dl.addLine(cx - c, cy + c, cx + c, cy - c, color, line);
        }
        return x - 6.0f * s;
    }

    private boolean checkbox(Object key, boolean checked, float x, float cy, float s, float a) {
        ImDrawList dl = this.frame.bg();
        float reach = 8.0f * s;
        float size = 16.0f * s;
        float y = cy - size * 0.5f;
        boolean over = this.ui.hovered(x - reach, y - reach, size + 2.0f * reach, size + 2.0f * reach);
        boolean clicked = over && this.ui.pressed(x - reach, y - reach, size + 2.0f * reach, size + 2.0f * reach);
        float k = this.ui.hover(key, over);
        if (checked) {
            dl.addRectFilled(x, y, x + size, y + size, EgyptDraw.col(-871878, a));
            dl.pathClear();
            dl.pathLineTo(x + size * 0.22f, y + size * 0.52f);
            dl.pathLineTo(x + size * 0.42f, y + size * 0.72f);
            dl.pathLineTo(x + size * 0.78f, y + size * 0.3f);
            dl.pathStroke(EgyptDraw.col(-16777216, a), 0, Math.max(1.4f, 2.0f * s));
        } else {
            dl.addRectFilled(x, y, x + size, y + size, EgyptDraw.col(-16777216, 0.3f * a));
            dl.addRect(x, y, x + size, y + size, EgyptDraw.col(EgyptDraw.mix(-923950, -871878, k), (0.3f + 0.4f * k) * a), 0.0f, 0, Math.max(1.0f, s));
        }
        return clicked;
    }

    private float chipWidth(String label, int count) {
        float s = this.frame.scale();
        return 12.0f * s + this.frame.textWidth(this.frame.bodyFont(), label) + 7.0f * s + this.frame.textWidth(this.frame.bodyFont(), Integer.toString(count)) + 12.0f * s;
    }

    private boolean chip(Object key, String label, int count, boolean on, float x, float y, float a) {
        ImDrawList dl = this.frame.bg();
        ImFont font = this.frame.bodyFont();
        float s = this.frame.scale();
        float w = this.chipWidth(label, count);
        float h = 30.0f * s;
        boolean over = this.ui.hovered(x, y, w, h);
        boolean clicked = over && this.ui.pressed(x, y, w, h);
        float k = this.ui.hover(key, over);
        float r = h * 0.5f;
        if (on) {
            dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.18f * a), r, 0);
            dl.addRect(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.6f * a), r, 0, Math.max(1.0f, s));
        } else {
            dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(BLACK, (0.22f + 0.08f * k) * a), r, 0);
            dl.addRect(x, y, x + w, y + h, EgyptDraw.col(TEXT, (0.08f + 0.14f * k) * a), r, 0, Math.max(1.0f, s));
        }
        float ty = y + (h - this.frame.textHeight(font)) * 0.5f;
        this.frame.text(dl, font, x + 12.0f * s, ty, on ? GOLD_TEXT : EgyptDraw.mix(MUTED, TEXT, k), a, label);
        float lw = this.frame.textWidth(font, label) + 7.0f * s;
        this.frame.text(dl, font, x + 12.0f * s + lw, ty, on ? GOLD : MUTED, 0.75f * a, Integer.toString(count));
        return clicked;
    }

    private boolean box(Object key, String label, float x, float y, float w, float h, boolean enabled, float a) {
        ImDrawList dl = this.frame.bg();
        float s = this.frame.scale();
        float alpha = enabled ? a : 0.5f * a;
        boolean over = enabled && this.ui.hovered(x, y, w, h);
        boolean clicked = over && this.ui.pressed(x, y, w, h);
        float k = this.ui.hover(key, over);
        float r = 8.0f * s;
        dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(GOLD, (0.12f + 0.1f * k) * alpha), r, 0);
        dl.addRect(x, y, x + w, y + h, EgyptDraw.col(GOLD, (0.4f + 0.4f * k) * alpha), r, 0, Math.max(1.0f, s));
        ImFont font = this.frame.menuFont();
        this.frame.text(dl, font, x + (w - this.frame.textWidth(font, label)) * 0.5f, y + (h - this.frame.textHeight(font)) * 0.5f, EgyptDraw.mix(TEXT, GOLD_TEXT, k), alpha, label);
        return clicked;
    }

    private boolean pasteButton(float x, float y, float size, float a) {
        ImDrawList dl = this.frame.bg();
        float s = this.frame.scale();
        boolean over = this.ui.hovered(x, y, size, size);
        boolean clicked = over && this.ui.pressed(x, y, size, size);
        float k = this.ui.hover("paste", over);
        dl.addRectFilled(x, y, x + size, y + size, EgyptDraw.col(-16777216, 0.35f * a));
        if (k > 0.01f) {
            dl.addRectFilled(x, y, x + size, y + size, EgyptDraw.col(-871878, 0.08f * k * a));
        }
        dl.addRect(x, y, x + size, y + size, EgyptDraw.col(EgyptDraw.mix(-923950, -871878, k), (0.12f + 0.5f * k) * a), 0.0f, 0, Math.max(1.0f, s));
        float cx = x + size * 0.5f;
        float cy = y + size * 0.5f + s;
        float line = Math.max(1.2f, 1.5f * s);
        int color = EgyptDraw.col(EgyptDraw.mix(-7372954, -11654, k), a);
        dl.addRect(cx - 7.0f * s, cy - 8.0f * s, cx + 7.0f * s, cy + 9.0f * s, color, 2.0f * s, 0, line);
        dl.addRectFilled(cx - 3.5f * s, cy - 10.5f * s, cx + 3.5f * s, cy - 6.0f * s, color, s);
        dl.addLine(cx - 3.5f * s, cy - 1.0f * s, cx + 3.5f * s, cy - 1.0f * s, color, line);
        dl.addLine(cx - 3.5f * s, cy + 3.5f * s, cx + 2.0f * s, cy + 3.5f * s, color, line);
        return clicked;
    }

    private boolean link(Object key, String text, float x, float y, boolean enabled, float a) {
        return this.link(key, text, x, y, enabled, a, -7372954);
    }

    private boolean link(Object key, String text, float x, float y, boolean enabled, float a, int color) {
        ImFont font = this.frame.bodyFont();
        float s = this.frame.scale();
        float w = this.frame.textWidth(font, text);
        float h = this.frame.textHeight(font);
        boolean over = enabled && this.ui.hovered(x, y - 4.0f * s, w, h + 8.0f * s);
        boolean clicked = over && this.ui.pressed(x, y - 4.0f * s, w, h + 8.0f * s);
        float k = this.ui.hover(key, over);
        float alpha = enabled ? a : 0.4f * a;
        this.frame.text(this.frame.bg(), font, x, y, EgyptDraw.mix(color, -923950, k), alpha, text);
        if (k > 0.01f) {
            this.frame.bg().addLine(x, y + h + s, x + w * k, y + h + s, EgyptDraw.col(-923950, 0.6f * k * alpha), Math.max(1.0f, s));
        }
        return clicked;
    }

    private void statusRight(String status, boolean error, float left, float right, float y, float a) {
        ImFont font = this.frame.bodyFont();
        String shown = DuskWidgets.fit(font, status, right - left);
        this.text(shown, right - this.frame.textWidth(font, shown), y, error ? -1733516 : -7372954, a);
    }

    private void text(String text, float x, float y, int color, float a) {
        this.frame.text(this.frame.bg(), this.frame.bodyFont(), x, y, color, a, text);
    }

    private void centered(String text, float x, float y, float w, float h, float a) {
        ImFont font = this.frame.bodyFont();
        this.frame.text(this.frame.bg(), font, x + (w - this.frame.textWidth(font, text)) * 0.5f, y + (h - this.frame.textHeight(font)) * 0.5f, -7372954, a, text);
    }

    private void drawTooltip() {
        String text = this.frame.pendingTooltip();
        if (text == null) {
            return;
        }
        ImDrawList dl = this.frame.fg();
        ImFont font = this.frame.detailFont();
        float s = this.frame.scale();
        float w = this.frame.textWidth(font, text) + 18.0f * s;
        float h = this.frame.textHeight(font) + 10.0f * s;
        float x = Math.max(6.0f * s, Math.min(this.frame.width() - w - 6.0f * s, this.frame.tooltipX() - w * 0.5f));
        float y = this.frame.tooltipY();
        dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(-16053748, 0.96f));
        dl.addRect(x, y, x + w, y + h, EgyptDraw.col(-923950, 0.14f), 0.0f, 0, Math.max(1.0f, s));
        this.frame.text(dl, font, x + 9.0f * s, y + 5.0f * s, -923950, 1.0f, text);
    }

    private boolean armed(Object key) {
        return key.equals(this.armed) && this.frame.time() < this.armedUntil;
    }

    private boolean confirm(Object key) {
        if (this.armed(key)) {
            this.armed = null;
            return true;
        }
        this.armed = key;
        this.armedUntil = this.frame.time() + 3.0f;
        return false;
    }

    static void proxyDot(ImDrawList dl, float cx, float cy, boolean on, float s, float a) {
        if (on) {
            dl.addCircleFilled(cx, cy, 7.0f * s, EgyptDraw.col(-871878, 0.16f * a), 20);
            dl.addCircleFilled(cx, cy, 3.5f * s, EgyptDraw.col(-871878, a), 12);
        } else {
            dl.addCircle(cx, cy, 3.5f * s, EgyptDraw.col(-7372954, 0.8f * a), 12, Math.max(1.0f, s));
        }
    }

    @Environment(value=EnvType.CLIENT)
    public static enum Tab {
        ACCOUNTS,
        PROXIES;

    }

    @Environment(value=EnvType.CLIENT)
    private static enum Filter {
        ALL("All"),
        WORKING("Working"),
        DEAD("Dead"),
        UNCHECKED("Unchecked");

        final String label;

        private Filter(String label) {
            this.label = label;
        }

        boolean matches(Proxy proxy) {
            return switch (this.ordinal()) {
                default -> throw new MatchException(null, null);
                case 0 -> true;
                case 1 -> {
                    if (proxy.ping >= 0) {
                        yield true;
                    }
                    yield false;
                }
                case 2 -> {
                    if (proxy.ping == -1) {
                        yield true;
                    }
                    yield false;
                }
                case 3 -> proxy.ping == -2;
            };
        }
    }

    @Environment(value=EnvType.CLIENT)
    private static enum Sort {
        ADDED("Added", null),
        PING("Ping", Comparator.comparingInt(ConnectionsPanel::pingOrder)),
        NAME("Name", Comparator.comparing(proxy -> proxy.name.toLowerCase(Locale.ROOT)));

        final String label;
        final Comparator<Proxy> order;

        private Sort(String label, Comparator<Proxy> order) {
            this.label = label;
            this.order = order;
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record Key(Object owner, String what) {
    }
}
