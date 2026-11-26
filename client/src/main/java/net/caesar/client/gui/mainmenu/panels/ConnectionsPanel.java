/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu.panels;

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
import net.caesar.client.gui.mainmenu.ForumScene;
import net.caesar.client.gui.mainmenu.ForumWidgets;
import net.caesar.client.gui.mainmenu.MenuFrame;
import net.caesar.client.gui.mainmenu.PlayerFaces;
import net.caesar.client.gui.mainmenu.RomanIcons;
import net.caesar.client.gui.render.RomanDraw;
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
    private final ForumWidgets ui = new ForumWidgets();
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
    private final ForumWidgets.TextField crackedName = new ForumWidgets.TextField(16).placeholder("Username").allowedChars("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_");
    private final ForumWidgets.TextField token = new ForumWidgets.TextField(4096).placeholder("Minecraft access token").password(true);
    private CompletableFuture<?> microsoft;
    private String accountError;
    private final ForumWidgets.TextField proxyInput = new ForumWidgets.TextField(512).placeholder("host:port or socks5://user:pass@host:port");
    private String proxyMessage;
    private boolean proxyError;
    private Filter filter = Filter.ALL;
    private ProxyType typeFilter;
    private Sort sort = Sort.ADDED;
    private final Set<Proxy> selected = new HashSet<Proxy>();
    private boolean fileDialog;
    private static final int TEXT = -923950;
    private static final int MUTED = -7372954;
    private static final int GOLD = -871878;
    private static final int GOLD_TEXT = -11654;
    private static final int ACTIVE = -1326998;
    private static final int BLACK = -16777216;
    private static final int ROUND_TOP = 48;

    public ConnectionsPanel(Runnable runnable) {
        this.onProxyChange = runnable;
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

    public boolean keyPressed(int n) {
        if (!this.open) {
            return false;
        }
        if (n == 256) {
            this.close();
        }
        return true;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render(float f, float f2, float f3, float f4) {
        if (!this.open) {
            return;
        }
        ImGuiIO imGuiIO = ImGui.getIO();
        boolean bl = !this.opening && ImGui.isMouseClicked(0);
        this.opening = false;
        ImGui.setNextWindowPos(0.0f, 0.0f);
        ImGui.setNextWindowSize(f, f2);
        ImGui.pushStyleVar(2, 0.0f, 0.0f);
        ImGui.pushStyleVar(4, 0.0f);
        ImGui.begin("##caesar_connections", 447);
        ImGui.popStyleVar(2);
        try {
            this.frame.begin(ImGui.getWindowDrawList(), ImGui.getForegroundDrawList(), f, f2, f3, (float)(System.nanoTime() - this.openedAt) / 1.0E9f, f4, imGuiIO.getMousePosX(), imGuiIO.getMousePosY(), bl);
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

    private void draw() {
        float f;
        ImDrawList imDrawList = this.frame.bg();
        float f2 = this.frame.scale();
        float f3 = this.frame.width();
        float f4 = this.frame.height();
        float f5 = Math.min(1.0f, this.frame.time() / 0.22f);
        float f6 = 1.0f - (1.0f - f5) * (1.0f - f5) * (1.0f - f5);
        this.ui.alpha(f6);
        ForumScene.veil(imDrawList, f3, f4, 0.55f * f6);
        boolean bl = this.tab == Tab.ACCOUNTS;
        List<Object> list = bl ? List.of() : this.shownProxies();
        List<Object> list2 = bl ? this.shownAccounts() : List.of();
        float f7 = this.frame.textHeight(this.frame.bodyFont());
        float f8 = this.frame.textHeight(this.frame.detailFont()) + 10.0f * f2;
        float f9 = this.headerHeight(f2);
        float f10 = bl ? (float)Math.max(3, Math.min(list2.size(), 5)) * 70.0f * f2 : (float)Math.max(2, Math.min(list.size(), 7)) * 48.0f * f2;
        float f11 = Math.min((bl ? 760.0f : 880.0f) * f2, f3 - 32.0f * f2);
        float f12 = bl ? 18.0f * f2 + f8 + (this.inlineAdd(f11 - 48.0f * f2, f2) ? 0.0f : 50.0f * f2) + 60.0f * f2 + f7 + 22.0f * f2 + 40.0f * f2 + 18.0f * f2 : 18.0f * f2 + f8 + 60.0f * f2 + f7 + 22.0f * f2 + 38.0f * f2 + 40.0f * f2 + 46.0f * f2 + 18.0f * f2;
        float f13 = Math.min((bl ? 760.0f : 880.0f) * f2, f3 - 32.0f * f2);
        float f14 = Math.min(f9 + f12 + f10, f4 - 32.0f * f2);
        float f15 = Math.round((f3 - f13) * 0.5f + (1.0f - f6) * 22.0f * f2 * (bl ? -1.0f : 1.0f));
        float f16 = Math.round((f4 - f14) * 0.5f);
        float f17 = 10.0f * f2;
        for (int i = 1; i <= 4; ++i) {
            f = (float)i * 4.0f * f2;
            imDrawList.addRectFilled(f15 - f, f16 - f + 6.0f * f2, f15 + f13 + f, f16 + f14 + f + 6.0f * f2, RomanDraw.col(-16777216, 0.07f * f6), f17 + f, 0);
        }
        imDrawList.addRectFilled(f15, f16, f15 + f13, f16 + f14, RomanDraw.col(-15264993, f6), f17, 0);
        imDrawList.addRectFilled(f15, f16, f15 + f13, f16 + f9, RomanDraw.col(-724759, 0.035f * f6), f17, 48);
        imDrawList.addRect(f15, f16, f15 + f13, f16 + f14, RomanDraw.col(-3653558, 0.16f * f6), f17, 0, Math.max(1.0f, f2));
        this.header(bl, f15, f16, f13, f9, f2, f6);
        float f18 = f16 + f9 + 18.0f * f2;
        f = f16 + f14 - 18.0f * f2;
        if (bl) {
            this.accounts(list2, f15, f18, f13, f, f2, f6);
        } else {
            this.proxies(list, f15, f18, f13, f, f2, f6);
        }
    }

    private float headerHeight(float f) {
        return 20.0f * f + this.frame.textHeight(this.frame.itemFont()) + 4.0f * f + this.frame.textHeight(this.frame.detailFont()) + 16.0f * f;
    }

    private void header(boolean bl, float f, float f2, float f3, float f4, float f5, float f6) {
        String string;
        ImDrawList imDrawList = this.frame.bg();
        float f7 = 24.0f * f5;
        float f8 = f2 + f4 * 0.5f;
        float f9 = 20.0f * f5;
        float f10 = f + f7 + f9;
        imDrawList.addCircleFilled(f10, f8, f9, RomanDraw.col(-16777216, 0.3f * f6), 32);
        imDrawList.addCircle(f10, f8, f9, RomanDraw.col(-3653558, 0.45f * f6), 32, Math.max(1.0f, f5));
        int n = RomanDraw.col(-996488, f6);
        float f11 = Math.max(1.2f, 1.5f * f5);
        if (bl) {
            RomanIcons.person(imDrawList, f10, f8, 10.0f * f5, n, f11);
        } else {
            RomanIcons.globe(imDrawList, f10, f8, 10.0f * f5, n, f11);
        }
        ImFont imFont = this.frame.itemFont();
        ImFont imFont2 = this.frame.detailFont();
        float f12 = f10 + f9 + 16.0f * f5;
        float f13 = this.frame.textHeight(imFont);
        float f14 = f8 - (f13 + 4.0f * f5 + this.frame.textHeight(imFont2)) * 0.5f;
        this.frame.text(imDrawList, imFont, f12, f14, -724759, f6, bl ? "Accounts" : "Proxies");
        int n2 = -7173214;
        if (bl) {
            var22_21 = Accounts.get().list().size();
            Account account = Accounts.get().active();
            string = var22_21 + (var22_21 == 1 ? " account saved" : " accounts saved");
            if (account != null) {
                string = string + "   \u00b7   Playing as " + (account.name().isEmpty() ? account.type().label() : account.name());
            }
        } else {
            var22_21 = Proxies.get().list().size();
            Proxy proxy = Proxies.get().enabled();
            string = var22_21 + (var22_21 == 1 ? " proxy saved" : " proxies saved") + "   \u00b7   " + (String)(proxy != null ? "Routing through " + proxy.displayAddress() : "Direct connection");
            if (proxy != null) {
                n2 = -1655186;
            }
        }
        float f15 = f + f3 - 20.0f * f5 - 32.0f * f5;
        this.frame.text(imDrawList, imFont2, f12, f14 + f13 + 4.0f * f5, n2, f6, ForumWidgets.fit(imFont2, string, f15 - f12 - 12.0f * f5));
        this.closeCross(f15, f8 - 16.0f * f5, 32.0f * f5, f5, f6);
        imDrawList.addLine(f, f2 + f4, f + f3, f2 + f4, RomanDraw.col(-724759, 0.08f * f6), Math.max(1.0f, f5));
        imDrawList.addRectFilled(f + f7, f2 + f4 - Math.max(1.0f, f5), f + f7 + 72.0f * f5, f2 + f4 + Math.max(1.0f, f5), RomanDraw.col(-3653558, 0.9f * f6));
    }

    private float section(String string, float f, float f2, float f3, boolean bl, float f4) {
        ImDrawList imDrawList = this.frame.bg();
        ImFont imFont = this.frame.detailFont();
        float f5 = this.frame.scale();
        float f6 = 1.6f * f5;
        String string2 = string.toUpperCase(Locale.ROOT);
        float f7 = f;
        for (int i = 0; i < string2.length(); ++i) {
            String string3 = String.valueOf(string2.charAt(i));
            this.frame.text(imDrawList, imFont, f7, f2, -3653558, 0.8f * f4, string3);
            f7 += this.frame.textWidth(imFont, string3) + f6;
        }
        if (bl && f3 > f7 + 20.0f * f5) {
            float f8 = f2 + this.frame.textHeight(imFont) * 0.5f;
            imDrawList.addLine(f7 + 10.0f * f5, f8, f3, f8, RomanDraw.col(-724759, 0.07f * f4), Math.max(1.0f, f5));
        }
        return f7;
    }

    private void closeCross(float f, float f2, float f3, float f4, float f5) {
        ImDrawList imDrawList = this.frame.bg();
        boolean bl = this.ui.hovered(f, f2, f3, f3);
        if (this.ui.pressed(f, f2, f3, f3)) {
            this.close();
        }
        float f6 = this.ui.hover("close", bl);
        float f7 = f + f3 * 0.5f;
        float f8 = f2 + f3 * 0.5f;
        float f9 = 6.0f * f4;
        int n = RomanDraw.col(RomanDraw.mix(-7173214, -724759, f6), f5);
        float f10 = Math.max(1.2f, 1.6f * f4);
        imDrawList.addLine(f7 - f9, f8 - f9, f7 + f9, f8 + f9, n, f10);
        imDrawList.addLine(f7 - f9, f8 + f9, f7 + f9, f8 - f9, n, f10);
    }

    private List<Account> shownAccounts() {
        List<Account> list = Accounts.get().list();
        return this.accountFilter == null ? list : list.stream().filter(account -> account.type() == this.accountFilter).toList();
    }

    private void accounts(List<Account> list, float f, float f2, float f3, float f4, float f5, float f6) {
        String string;
        float f7 = 24.0f * f5;
        float f8 = f + f7;
        float f9 = f3 - 2.0f * f7;
        boolean bl = Accounts.get().busy();
        this.section("Add account", f8, f2, f8 + f9, true, f6);
        float f10 = this.segmentWidth(f9, f5);
        this.addTabs(f8, f2 += this.frame.textHeight(this.frame.detailFont()) + 10.0f * f5, f10, f5, f6);
        float f11 = 50.0f * f5;
        float f12 = f8 + f10 + 12.0f * f5;
        float f13 = f8 + f9 - f12;
        boolean bl2 = this.inlineAdd(f9, f5);
        if (!bl2) {
            f2 += 50.0f * f5;
            f12 = f8;
            f13 = f9;
        }
        ImFont imFont = this.frame.bodyFont();
        if (this.adding == AccountType.MICROSOFT) {
            var19_18 = this.microsoft != null ? "Waiting for the browser..." : "Sign in with Microsoft";
            if (this.box("microsoft", (String)var19_18, f12, f2, f13, f11, this.microsoft == null && !bl, f6)) {
                this.signInMicrosoft();
            }
            string = "Opens Microsoft's sign-in in your browser";
        } else {
            var19_18 = this.field(this.adding);
            if (this.ui.textField((ForumWidgets.TextField)var19_18, f12, f2, f13, f11) && !((ForumWidgets.TextField)var19_18).text().isBlank() && !bl) {
                this.add((ForumWidgets.TextField)var19_18);
            }
            string = this.adding == AccountType.CRACKED ? "Press Enter to add. Works on servers that don't check accounts." : "Press Enter to add. A token stays valid for about a day.";
        }
        f2 += f11 + 10.0f * f5;
        if (this.microsoft != null) {
            float f14 = this.frame.textWidth(imFont, "Cancel");
            this.text(ForumWidgets.fit(imFont, Accounts.get().status(), f9 - f14 - 16.0f * f5), f8, f2, -724759, f6);
            if (this.link("cancel", "Cancel", f8 + f9 - f14, f2, true, f6)) {
                Accounts.get().cancelMicrosoft();
            }
        } else if (bl) {
            this.text(ForumWidgets.fit(imFont, Accounts.get().status(), f9), f8, f2, -7173214, f6);
        } else if (this.accountError != null) {
            this.text(ForumWidgets.fit(imFont, this.accountError, f9), f8, f2, -1733516, f6);
        } else {
            this.text(ForumWidgets.fit(imFont, string, f9), f8, f2, -7173214, f6);
        }
        float f15 = this.section("Saved accounts", f8, (f2 += this.frame.textHeight(imFont) + 22.0f * f5) + (30.0f * f5 - this.frame.textHeight(this.frame.detailFont())) * 0.5f, f8, false, f6);
        this.accountFilters(f15 + 20.0f * f5, f8 + f9, f2, f5, f6);
        float f16 = f4 - (f2 += 40.0f * f5);
        if (list.isEmpty()) {
            this.centered((String)(this.accountFilter == null ? "No accounts yet. Add one above." : "No " + this.accountFilter.label() + " accounts"), f, f2, f3, f16, f6);
            return;
        }
        Account account = Accounts.get().active();
        float f17 = f + 16.0f * f5;
        float f18 = f3 - 32.0f * f5;
        float f19 = 70.0f * f5;
        float f20 = 64.0f * f5;
        float f21 = this.ui.beginScroll("accounts", f17, f2, f18, f16, (float)list.size() * f19 - 6.0f * f5);
        for (int i = 0; i < list.size(); ++i) {
            Account account2 = list.get(i);
            this.accountRow(account2, account2.equals(account), f17, f2 - f21 + (float)i * f19, f18 - 10.0f * f5, f20, f5, f6);
        }
        this.ui.endScroll();
    }

    private void addTabs(float f, float f2, float f3, float f4, float f5) {
        ImDrawList imDrawList = this.frame.bg();
        ImFont imFont = this.frame.menuFont();
        float f6 = 50.0f * f4;
        AccountType[] accountTypeArray = AccountType.values();
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f6, RomanDraw.col(-16777216, 0.3f * f5), 8.0f * f4, 0);
        imDrawList.addRect(f, f2, f + f3, f2 + f6, RomanDraw.col(-724759, 0.08f * f5), 8.0f * f4, 0, Math.max(1.0f, f4));
        float f7 = f3 / (float)accountTypeArray.length;
        float f8 = 4.0f * f4;
        float f9 = f2 + (f6 - this.frame.textHeight(imFont)) * 0.5f;
        for (int i = 0; i < accountTypeArray.length; ++i) {
            AccountType accountType = accountTypeArray[i];
            float f10 = f + f7 * (float)i;
            boolean bl = accountType == this.adding;
            boolean bl2 = this.ui.hovered(f10, f2, f7, f6);
            if (this.ui.pressed(f10, f2, f7, f6) && this.microsoft == null && !bl) {
                this.adding = accountType;
                this.accountError = null;
                if (accountType != AccountType.MICROSOFT) {
                    this.field(accountType).focus();
                }
            }
            float f11 = this.ui.hover(new Key("add", accountType.label()), bl2);
            if (bl) {
                imDrawList.addRectFilled(f10 + f8, f2 + f8, f10 + f7 - f8, f2 + f6 - f8, RomanDraw.col(-3653558, 0.2f * f5), 6.0f * f4, 0);
                imDrawList.addRect(f10 + f8, f2 + f8, f10 + f7 - f8, f2 + f6 - f8, RomanDraw.col(-3653558, 0.55f * f5), 6.0f * f4, 0, Math.max(1.0f, f4));
            } else if (f11 > 0.01f) {
                imDrawList.addRectFilled(f10 + f8, f2 + f8, f10 + f7 - f8, f2 + f6 - f8, RomanDraw.col(-724759, 0.05f * f11 * f5), 6.0f * f4, 0);
            }
            String string = ForumWidgets.fit(imFont, accountType.label(), f7 - 2.0f * f8 - 8.0f * f4);
            float f12 = this.frame.textWidth(imFont, string);
            this.frame.text(imDrawList, imFont, f10 + (f7 - f12) * 0.5f, f9, bl ? -996488 : RomanDraw.mix(-7173214, -724759, f11), f5, string);
        }
    }

    private void accountFilters(float f, float f2, float f3, float f4, float f5) {
        List<Account> list = Accounts.get().list();
        AccountType[] accountTypeArray = AccountType.values();
        int[] nArray = new int[accountTypeArray.length];
        for (Account account : list) {
            int n = account.type().ordinal();
            nArray[n] = nArray[n] + 1;
        }
        float f6 = 8.0f * f4;
        float f7 = this.chipWidth("All", list.size());
        for (AccountType accountType : accountTypeArray) {
            f7 += f6 + this.chipWidth(accountType.label(), nArray[accountType.ordinal()]);
        }
        float f8 = Math.max(f, f2 - f7);
        if (this.chip("all-accounts", "All", list.size(), this.accountFilter == null, f8, f3, f5)) {
            this.accountFilter = null;
        }
        f8 += this.chipWidth("All", list.size()) + f6;
        for (AccountType accountType : accountTypeArray) {
            int n = nArray[accountType.ordinal()];
            if (this.chip((Object)accountType, accountType.label(), n, this.accountFilter == accountType, f8, f3, f5)) {
                this.accountFilter = accountType;
            }
            f8 += this.chipWidth(accountType.label(), n) + f6;
        }
    }

    private void accountRow(Account account, boolean bl, float f, float f2, float f3, float f4, float f5, float f6) {
        ImDrawList imDrawList = this.frame.bg();
        boolean bl2 = this.ui.hovered(f, f2, f3, f4);
        float f7 = this.ui.hover(account, bl2);
        float f8 = 8.0f * f5;
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-16777216, 0.22f * f6), f8, 0);
        if (bl) {
            imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, 0.07f * f6), f8, 0);
            imDrawList.addRect(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, 0.35f * f6), f8, 0, Math.max(1.0f, f5));
            imDrawList.addRectFilled(f, f2 + 12.0f * f5, f + 3.0f * f5, f2 + f4 - 12.0f * f5, RomanDraw.col(-3653558, f6), 1.5f * f5, 0);
        } else {
            if (f7 > 0.01f) {
                imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-724759, 0.05f * f7 * f6), f8, 0);
            }
            imDrawList.addRect(f, f2, f + f3, f2 + f4, RomanDraw.col(-724759, (0.05f + 0.1f * f7) * f6), f8, 0, Math.max(1.0f, f5));
        }
        float f9 = 42.0f * f5;
        float f10 = f + 16.0f * f5;
        PlayerFaces.draw(imDrawList, account, f10, f2 + (f4 - f9) * 0.5f, f9, f5, f6);
        String string = account.name().isEmpty() ? account.type().label() + " account" : account.name();
        float f11 = this.removeCross(new Key(account, "remove"), f + f3 - 10.0f * f5, f2, f4, f7, f5, f6);
        if (f11 < 0.0f) {
            Accounts.get().remove(account);
            return;
        }
        if (bl) {
            f11 = this.tag("Active", -1655186, f11, f2, f4, f6);
        } else if (f7 > 0.3f) {
            f11 = this.tag("Click to use", -7173214, f11, f2, f4, f6 * f7);
        }
        this.entry(this.frame.menuFont(), this.frame.listFont(), f10 + f9 + 16.0f * f5, f2, f4, f11 - 12.0f * f5, string, account.type().label(), f6);
        if (this.ui.pressed(f, f2, f3, f4) && !bl) {
            this.login(account);
        }
    }

    private float segmentWidth(float f, float f2) {
        return Math.min(f, 360.0f * f2);
    }

    private boolean inlineAdd(float f, float f2) {
        return f - this.segmentWidth(f, f2) - 12.0f * f2 >= 220.0f * f2;
    }

    private ForumWidgets.TextField field(AccountType accountType) {
        return accountType == AccountType.SESSION ? this.token : this.crackedName;
    }

    private void add(ForumWidgets.TextField textField) {
        CompletableFuture<Account> completableFuture = textField == this.token ? Accounts.get().addSession(textField.text()) : Accounts.get().addCracked(textField.text());
        this.track(completableFuture);
        completableFuture.thenRun(() -> textField.setText(""));
    }

    private void login(Account account) {
        if (!Accounts.get().busy()) {
            this.track(Accounts.get().login(account));
        }
    }

    private void signInMicrosoft() {
        CompletableFuture<Account> completableFuture = Accounts.get().addMicrosoft();
        this.microsoft = completableFuture;
        this.track(completableFuture);
        completableFuture.whenComplete((account, throwable) -> {
            this.microsoft = null;
        });
    }

    private void track(CompletableFuture<?> completableFuture) {
        this.accountError = null;
        completableFuture.whenComplete((object, throwable) -> {
            this.accountError = throwable == null ? null : ConnectionsPanel.messageOf(throwable);
        });
    }

    private static String messageOf(Throwable throwable) {
        Throwable throwable2 = throwable instanceof CompletionException && throwable.getCause() != null ? throwable.getCause() : throwable;
        String string = throwable2.getMessage();
        return string == null || string.isBlank() ? "Login failed" : string;
    }

    private List<Proxy> shownProxies() {
        ArrayList<Proxy> arrayList = new ArrayList<Proxy>();
        for (Proxy proxy : Proxies.get().list()) {
            if (!this.filter.matches(proxy) || this.typeFilter != null && proxy.type != this.typeFilter) continue;
            arrayList.add(proxy);
        }
        if (this.sort.order != null) {
            arrayList.sort(this.sort.order);
        }
        return arrayList;
    }

    private static int pingOrder(Proxy proxy) {
        if (proxy.ping >= 0) {
            return proxy.ping;
        }
        return proxy.ping == -2 ? 0x7FFFFFFE : Integer.MAX_VALUE;
    }

    private void proxies(List<Proxy> list, float f, float f2, float f3, float f4, float f5, float f6) {
        Object object;
        float f7;
        float f8 = 24.0f * f5;
        float f9 = f + f8;
        float f10 = f3 - 2.0f * f8;
        List<Proxy> list2 = Proxies.get().list();
        this.selected.retainAll(new HashSet<Proxy>(list2));
        this.section("Add proxy", f9, f2, f9 + f10, true, f6);
        float f11 = 50.0f * f5;
        float f12 = f10 - f11 - 8.0f * f5;
        if (this.ui.textField(this.proxyInput, f9, f2 += this.frame.textHeight(this.frame.detailFont()) + 10.0f * f5, f12, f11) && !this.proxyInput.text().isBlank()) {
            int n = Proxies.get().importText(this.proxyInput.text());
            this.message(n == 0 ? "Not added: already saved, or not host:port" : null, n == 0);
            if (n > 0) {
                this.proxyInput.setText("");
            }
        }
        if (this.pasteButton(f7 = f9 + f10 - f11, f2, f11, f6)) {
            object = class_310.method_1551().field_1774.method_1460();
            this.imported(Proxies.get().importText((String)object), ((String)object).isBlank() ? "The clipboard is empty" : "Nothing new on the clipboard");
        }
        if (this.ui.hoverOf("paste") > 0.5f) {
            this.frame.tooltip("Paste proxies from the clipboard", f7 + f11 * 0.5f, f2 + f11 + 6.0f * f5);
        }
        object = this.frame.bodyFont();
        String string = "+ Import from file";
        float f13 = f9;
        if (this.link("file", string, f13, f2 += f11 + 10.0f * f5, !this.fileDialog, f6, -996488)) {
            this.importFile();
        }
        if (this.ui.hoverOf("file") > 0.5f) {
            this.frame.tooltip("A text file with one proxy per line", f13 + this.frame.textWidth((ImFont)object, string) * 0.5f, f2 + this.frame.textHeight((ImFont)object) + 8.0f * f5);
        }
        f13 += this.frame.textWidth((ImFont)object, string) + 24.0f * f5;
        int n = ProxyChecker.get().pending();
        if (n > 0) {
            this.statusRight("Checking, " + n + " left", false, f13, f9 + f10, f2, f6);
        } else if (this.proxyMessage != null) {
            this.statusRight(this.proxyMessage, this.proxyError, f13, f9 + f10, f2, f6);
        }
        this.section("Saved proxies", f9, (f2 += this.frame.textHeight((ImFont)object) + 22.0f * f5) + (30.0f * f5 - this.frame.textHeight(this.frame.detailFont())) * 0.5f, f9, false, f6);
        String string2 = "Sort: " + this.sort.label;
        float f14 = this.frame.textWidth((ImFont)object, string2);
        if (this.link("sort", string2, f9 + f10 - f14, f2 + (30.0f * f5 - this.frame.textHeight((ImFont)object)) * 0.5f, true, f6)) {
            this.sort = Sort.values()[(this.sort.ordinal() + 1) % Sort.values().length];
        }
        this.filters(list2, f9, f2 += 38.0f * f5, f10, f5, f6);
        this.actions(list, list2, f9, f2 += 40.0f * f5, f10, f5, f6);
        float f15 = f4 - (f2 += 46.0f * f5);
        if (list.isEmpty()) {
            this.centered(list2.isEmpty() ? "No proxies yet. Paste or type one above." : "No proxies match this filter", f, f2, f3, f15, f6);
            return;
        }
        float f16 = f + 16.0f * f5;
        float f17 = f3 - 32.0f * f5;
        float f18 = 48.0f * f5;
        float f19 = 44.0f * f5;
        float f20 = this.ui.beginScroll("proxies", f16, f2, f17, f15, (float)list.size() * f18 - 4.0f * f5);
        int n2 = Math.max(0, (int)(f20 / f18));
        int n3 = Math.min(list.size(), (int)((f20 + f15) / f18) + 1);
        for (int i = n2; i < n3; ++i) {
            this.proxyRow(list.get(i), f16, f2 - f20 + (float)i * f18, f17 - 10.0f * f5, f19, f5, f6);
        }
        this.ui.endScroll();
    }

    private void filters(List<Proxy> list, float f, float f2, float f3, float f4, float f5) {
        int[] nArray = new int[Filter.values().length];
        int[] nArray2 = new int[ProxyType.values().length];
        for (Proxy proxy : list) {
            for (Filter enum_ : Filter.values()) {
                if (!enum_.matches(proxy)) continue;
                int n = enum_.ordinal();
                nArray[n] = nArray[n] + 1;
            }
            int n = proxy.type.ordinal();
            nArray2[n] = nArray2[n] + 1;
        }
        float f6 = 8.0f * f4;
        float f7 = f;
        for (Filter filter : Filter.values()) {
            if (this.chip((Object)filter, filter.label, nArray[filter.ordinal()], this.filter == filter, f7, f2, f5)) {
                this.filter = filter;
            }
            f7 += this.chipWidth(filter.label, nArray[filter.ordinal()]) + f6;
        }
        this.frame.bg().addLine(f7 += 8.0f * f4, f2 + 6.0f * f4, f7, f2 + 24.0f * f4, RomanDraw.col(-724759, 0.14f * f5), Math.max(1.0f, f4));
        f7 += 16.0f * f4;
        for (Enum enum_ : ProxyType.values()) {
            boolean bl;
            boolean bl2 = bl = this.typeFilter == enum_;
            if (this.chip(enum_, ((ProxyType)enum_).label(), nArray2[enum_.ordinal()], bl, f7, f2, f5)) {
                this.typeFilter = bl ? null : enum_;
            }
            f7 += this.chipWidth(((ProxyType)enum_).label(), nArray2[enum_.ordinal()]) + f6;
        }
    }

    private void actions(List<Proxy> list, List<Proxy> list2, float f, float f2, float f3, float f4, float f5) {
        float f6;
        boolean bl;
        String string;
        Key key;
        boolean bl2;
        ImDrawList imDrawList = this.frame.bg();
        ImFont imFont = this.frame.bodyFont();
        float f7 = 36.0f * f4;
        boolean bl3 = !this.selected.isEmpty();
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f7, RomanDraw.col(bl3 ? -3653558 : -16777216, (bl3 ? 0.08f : 0.22f) * f5), 8.0f * f4, 0);
        imDrawList.addRect(f, f2, f + f3, f2 + f7, RomanDraw.col(bl3 ? -3653558 : -724759, (bl3 ? 0.3f : 0.06f) * f5), 8.0f * f4, 0, Math.max(1.0f, f4));
        float f8 = f2 + f7 * 0.5f;
        float f9 = f8 - this.frame.textHeight(imFont) * 0.5f;
        float f10 = 26.0f * f4;
        boolean bl4 = bl2 = !list.isEmpty() && this.selected.containsAll(list);
        if (this.checkbox("select-all", bl2, f + 12.0f * f4, f8, f4, f5)) {
            if (bl2) {
                this.selected.removeAll(list);
            } else {
                this.selected.addAll(list);
            }
        }
        float f11 = f + 12.0f * f4 + 16.0f * f4 + 14.0f * f4;
        if (!bl3) {
            boolean bl5;
            String string2;
            Key key2;
            List<Proxy> list3;
            this.text("Select all", f11, f9, -7173214, 0.7f * f5);
            imDrawList.addLine((f11 += this.frame.textWidth(imFont, "Select all") + f10) - f10 * 0.5f, f2 + 9.0f * f4, f11 - f10 * 0.5f, f2 + f7 - 9.0f * f4, RomanDraw.col(-724759, 0.12f * f5), Math.max(1.0f, f4));
            if (this.link("check-all", "Check all", f11, f9, !list.isEmpty(), f5)) {
                ProxyChecker.get().check(list);
            }
            if (!(list3 = list2.stream().filter(proxy -> proxy.ping == -1).toList()).isEmpty() && this.link(key2, string2 = (bl5 = this.armed(key2 = new Key("bulk", "remove-dead"))) ? "Remove " + list3.size() + " dead?" : "Remove dead (" + list3.size() + ")", f11 += this.frame.textWidth(imFont, "Check all") + f10, f9, true, f5, bl5 ? -1733516 : -7173214) && this.confirm(key2)) {
                Proxies.get().removeAll(list3);
                this.message("Removed " + list3.size() + " dead", false);
            }
            return;
        }
        List<Proxy> list4 = List.copyOf(this.selected);
        String string3 = list4.size() + " selected";
        this.text(string3, f11, f9, -996488, f5);
        imDrawList.addLine((f11 += this.frame.textWidth(imFont, string3) + f10) - f10 * 0.5f, f2 + 9.0f * f4, f11 - f10 * 0.5f, f2 + f7 - 9.0f * f4, RomanDraw.col(-724759, 0.12f * f5), Math.max(1.0f, f4));
        if (this.link("check-selected", "Check", f11, f9, true, f5)) {
            ProxyChecker.get().check(list4);
        }
        if (this.link("copy-selected", "Copy", f11 += this.frame.textWidth(imFont, "Check") + f10, f9, true, f5)) {
            class_310.method_1551().field_1774.method_1455(String.join((CharSequence)"\n", list4.stream().map(ConnectionsPanel::line).toList()));
            this.message("Copied " + list4.size() + (list4.size() == 1 ? " proxy" : " proxies"), false);
        }
        if (this.link(key, string = (bl = this.armed(key = new Key("bulk", "remove-selected"))) ? "Remove " + list4.size() + "?" : "Remove", f11 += this.frame.textWidth(imFont, "Copy") + f10, f9, true, f5, bl ? -1733516 : -7173214) && this.confirm(key)) {
            Proxies.get().removeAll(list4);
            this.selected.clear();
            this.message("Removed " + list4.size(), false);
        }
        if (this.link("clear-selection", "Clear selection", f + f3 - 14.0f * f4 - (f6 = this.frame.textWidth(imFont, "Clear selection")), f9, true, f5)) {
            this.selected.clear();
        }
    }

    private void proxyRow(Proxy proxy, float f, float f2, float f3, float f4, float f5, float f6) {
        ImDrawList imDrawList = this.frame.bg();
        boolean bl = proxy.enabled || proxy.isValid();
        boolean bl2 = this.ui.hovered(f, f2, f3, f4);
        float f7 = this.ui.hover(proxy, bl2);
        boolean bl3 = this.selected.contains(proxy);
        float f8 = 7.0f * f5;
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-16777216, 0.2f * f6), f8, 0);
        if (proxy.enabled) {
            imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, 0.07f * f6), f8, 0);
            imDrawList.addRect(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, 0.35f * f6), f8, 0, Math.max(1.0f, f5));
            imDrawList.addRectFilled(f, f2 + 9.0f * f5, f + 3.0f * f5, f2 + f4 - 9.0f * f5, RomanDraw.col(-3653558, f6), 1.5f * f5, 0);
        } else if (bl3) {
            imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, 0.06f * f6), f8, 0);
            imDrawList.addRect(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, 0.18f * f6), f8, 0, Math.max(1.0f, f5));
        } else {
            if (f7 > 0.01f && bl) {
                imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-724759, 0.05f * f7 * f6), f8, 0);
            }
            imDrawList.addRect(f, f2, f + f3, f2 + f4, RomanDraw.col(-724759, (0.05f + 0.08f * f7) * f6), f8, 0, Math.max(1.0f, f5));
        }
        float f9 = f2 + f4 * 0.5f;
        if (this.checkbox(new Key(proxy, "select"), bl3, f + 14.0f * f5, f9, f5, f6)) {
            if (bl3) {
                this.selected.remove(proxy);
            } else {
                this.selected.add(proxy);
            }
        }
        ConnectionsPanel.proxyDot(imDrawList, f + 54.0f * f5, f9, proxy.enabled, 1.3f * f5, f6);
        float f10 = this.removeCross(new Key(proxy, "remove"), f + f3 - 10.0f * f5, f2, f4, f7, f5, f6);
        if (f10 < 0.0f) {
            Proxies.get().remove(proxy);
            this.selected.remove(proxy);
            return;
        }
        if (proxy.enabled) {
            f10 = this.tag("In use", -1655186, f10, f2, f4, f6);
        }
        f10 = this.ping(proxy, f10, f2, f4, f6);
        String string = proxy.username.isEmpty() ? "" : " \u00b7 " + proxy.username;
        String string2 = proxy.name.equals(proxy.displayAddress()) ? proxy.type.label() + string : proxy.type.label() + " \u00b7 " + proxy.displayAddress() + string;
        this.entry(this.frame.bodyFont(), this.frame.detailFont(), f + 74.0f * f5, f2, f4, f10 - 12.0f * f5, proxy.name, string2, f6);
        if (this.ui.pressed(f, f2, f3, f4) && bl) {
            Proxies.get().setEnabled(proxy, !proxy.enabled);
            this.message(null, false);
        }
    }

    private float ping(Proxy proxy, float f, float f2, float f3, float f4) {
        float f5 = f - 96.0f * this.frame.scale();
        if (ProxyChecker.get().isChecking(proxy)) {
            int n = (int)(this.frame.time() * 3.0f) % 4;
            this.tag("Checking" + ".".repeat(n) + " ".repeat(3 - n), -7173214, f, f2, f3, f4);
        } else if (proxy.ping >= 0) {
            this.tag(proxy.ping + " ms", -6501498, f, f2, f3, f4);
        } else if (proxy.ping == -1) {
            this.tag("Dead", -1733516, f, f2, f3, f4);
        }
        return f5;
    }

    private static String line(Proxy proxy) {
        String string;
        String string2 = proxy.username.isEmpty() ? "" : (string = proxy.username + (String)(proxy.password.isEmpty() ? "" : ":" + proxy.password) + "@");
        String string3 = proxy.type == ProxyType.SOCKS4 ? "socks4://" : (string.isEmpty() ? "" : "socks5://");
        return string3 + string + proxy.displayAddress();
    }

    private void imported(int n, String string) {
        this.message((String)(n > 0 ? "Added " + n + (n == 1 ? " proxy" : " proxies") : string), n == 0);
    }

    private void importFile() {
        this.fileDialog = true;
        Thread thread = new Thread(() -> {
            String string = null;
            try {
                string = TinyFileDialogs.tinyfd_openFileDialog("Import proxies", null, null, null, false);
            }
            finally {
                String string2 = string;
                class_310.method_1551().execute(() -> {
                    this.fileDialog = false;
                    if (string2 != null) {
                        this.importFrom(Path.of(string2, new String[0]));
                    }
                });
            }
        }, "Caesar proxy import");
        thread.setDaemon(true);
        thread.start();
    }

    private void importFrom(Path path) {
        try {
            this.imported(Proxies.get().importText(Files.readString(path)), "No proxies found in " + String.valueOf(path.getFileName()));
        }
        catch (IOException iOException) {
            this.message("Couldn't read " + String.valueOf(path.getFileName()), true);
        }
    }

    private void message(String string, boolean bl) {
        this.proxyMessage = string;
        this.proxyError = bl;
    }

    private static String route() {
        Proxy proxy = Proxies.get().enabled();
        if (proxy == null) {
            return "";
        }
        return String.valueOf((Object)proxy.type) + " " + proxy.displayAddress() + " " + proxy.username + " " + proxy.password;
    }

    private void entry(ImFont imFont, ImFont imFont2, float f, float f2, float f3, float f4, String string, String string2, float f5) {
        float f6 = this.frame.textHeight(imFont);
        float f7 = 3.0f * this.frame.scale();
        boolean bl = string2.isEmpty();
        float f8 = bl ? f2 + (f3 - f6) * 0.5f : f2 + (f3 - f6 - f7 - this.frame.textHeight(imFont2)) * 0.5f;
        this.frame.text(this.frame.bg(), imFont, f, f8, -724759, f5, ForumWidgets.fit(imFont, string, f4 - f));
        if (!bl) {
            this.frame.text(this.frame.bg(), imFont2, f, f8 + f6 + f7, -7173214, f5, ForumWidgets.fit(imFont2, string2, f4 - f));
        }
    }

    private float tag(String string, int n, float f, float f2, float f3, float f4) {
        ImDrawList imDrawList = this.frame.bg();
        ImFont imFont = this.frame.detailFont();
        float f5 = this.frame.scale();
        float f6 = 9.0f * f5;
        float f7 = this.frame.textWidth(imFont, string);
        float f8 = this.frame.textHeight(imFont);
        float f9 = f8 + 8.0f * f5;
        float f10 = f - f7 - 2.0f * f6;
        float f11 = f2 + (f3 - f9) * 0.5f;
        imDrawList.addRectFilled(f10, f11, f, f11 + f9, RomanDraw.col(n, 0.12f * f4), f9 * 0.5f, 0);
        imDrawList.addRect(f10, f11, f, f11 + f9, RomanDraw.col(n, 0.45f * f4), f9 * 0.5f, 0, Math.max(1.0f, f5));
        this.frame.text(imDrawList, imFont, f10 + f6, f11 + 4.0f * f5, n, f4, string);
        return f10 - 10.0f * f5;
    }

    private float removeCross(Key key, float f, float f2, float f3, float f4, float f5, float f6) {
        ImDrawList imDrawList = this.frame.bg();
        if (this.armed(key)) {
            ImFont imFont = this.frame.bodyFont();
            String string = "Remove?";
            float f7 = this.frame.textWidth(imFont, string);
            float f8 = f - f7;
            float f9 = this.frame.textHeight(imFont);
            boolean bl = this.ui.hovered(f8 - 6.0f * f5, f2, f7 + 12.0f * f5, f3);
            if (this.ui.pressed(f8 - 6.0f * f5, f2, f7 + 12.0f * f5, f3)) {
                this.armed = null;
                return -1.0f;
            }
            this.frame.text(imDrawList, imFont, f8, f2 + (f3 - f9) * 0.5f, -1733516, bl ? f6 : 0.85f * f6, string);
            return f8 - 14.0f * f5;
        }
        float f10 = 28.0f * f5;
        float f11 = f - f10;
        float f12 = f2 + f3 * 0.5f;
        boolean bl = f4 > 0.5f && this.ui.hovered(f11, f12 - f10 * 0.5f, f10, f10);
        boolean bl2 = bl;
        if (bl && this.ui.pressed(f11, f12 - f10 * 0.5f, f10, f10)) {
            this.confirm(key);
        }
        float f13 = this.ui.hover(key, bl);
        if (f4 > 0.01f) {
            float f14 = f11 + f10 * 0.5f;
            float f15 = 5.0f * f5;
            float f16 = Math.max(1.2f, 1.5f * f5);
            int n = RomanDraw.col(RomanDraw.mix(-7173214, -1733516, f13), f4 * f6);
            imDrawList.addLine(f14 - f15, f12 - f15, f14 + f15, f12 + f15, n, f16);
            imDrawList.addLine(f14 - f15, f12 + f15, f14 + f15, f12 - f15, n, f16);
        }
        return f11 - 6.0f * f5;
    }

    private boolean checkbox(Object object, boolean bl, float f, float f2, float f3, float f4) {
        ImDrawList imDrawList = this.frame.bg();
        float f5 = 8.0f * f3;
        float f6 = 16.0f * f3;
        float f7 = f2 - f6 * 0.5f;
        boolean bl2 = this.ui.hovered(f - f5, f7 - f5, f6 + 2.0f * f5, f6 + 2.0f * f5);
        boolean bl3 = bl2 && this.ui.pressed(f - f5, f7 - f5, f6 + 2.0f * f5, f6 + 2.0f * f5);
        float f8 = this.ui.hover(object, bl2);
        if (bl) {
            imDrawList.addRectFilled(f, f7, f + f6, f7 + f6, RomanDraw.col(-3653558, f4));
            imDrawList.pathClear();
            imDrawList.pathLineTo(f + f6 * 0.22f, f7 + f6 * 0.52f);
            imDrawList.pathLineTo(f + f6 * 0.42f, f7 + f6 * 0.72f);
            imDrawList.pathLineTo(f + f6 * 0.78f, f7 + f6 * 0.3f);
            imDrawList.pathStroke(RomanDraw.col(-16777216, f4), 0, Math.max(1.4f, 2.0f * f3));
        } else {
            imDrawList.addRectFilled(f, f7, f + f6, f7 + f6, RomanDraw.col(-16777216, 0.3f * f4));
            imDrawList.addRect(f, f7, f + f6, f7 + f6, RomanDraw.col(RomanDraw.mix(-724759, -3653558, f8), (0.3f + 0.4f * f8) * f4), 0.0f, 0, Math.max(1.0f, f3));
        }
        return bl3;
    }

    private float chipWidth(String string, int n) {
        float f = this.frame.scale();
        return 12.0f * f + this.frame.textWidth(this.frame.bodyFont(), string) + 7.0f * f + this.frame.textWidth(this.frame.bodyFont(), Integer.toString(n)) + 12.0f * f;
    }

    private boolean chip(Object object, String string, int n, boolean bl, float f, float f2, float f3) {
        float f4;
        ImDrawList imDrawList = this.frame.bg();
        ImFont imFont = this.frame.bodyFont();
        float f5 = this.frame.scale();
        float f6 = this.chipWidth(string, n);
        boolean bl2 = this.ui.hovered(f, f2, f6, f4 = 30.0f * f5);
        boolean bl3 = bl2 && this.ui.pressed(f, f2, f6, f4);
        float f7 = this.ui.hover(object, bl2);
        float f8 = f4 * 0.5f;
        if (bl) {
            imDrawList.addRectFilled(f, f2, f + f6, f2 + f4, RomanDraw.col(-3653558, 0.18f * f3), f8, 0);
            imDrawList.addRect(f, f2, f + f6, f2 + f4, RomanDraw.col(-3653558, 0.6f * f3), f8, 0, Math.max(1.0f, f5));
        } else {
            imDrawList.addRectFilled(f, f2, f + f6, f2 + f4, RomanDraw.col(-16777216, (0.22f + 0.08f * f7) * f3), f8, 0);
            imDrawList.addRect(f, f2, f + f6, f2 + f4, RomanDraw.col(-724759, (0.08f + 0.14f * f7) * f3), f8, 0, Math.max(1.0f, f5));
        }
        float f9 = f2 + (f4 - this.frame.textHeight(imFont)) * 0.5f;
        this.frame.text(imDrawList, imFont, f + 12.0f * f5, f9, bl ? -996488 : RomanDraw.mix(-7173214, -724759, f7), f3, string);
        float f10 = this.frame.textWidth(imFont, string) + 7.0f * f5;
        this.frame.text(imDrawList, imFont, f + 12.0f * f5 + f10, f9, bl ? -3653558 : -7173214, 0.75f * f3, Integer.toString(n));
        return bl3;
    }

    private boolean box(Object object, String string, float f, float f2, float f3, float f4, boolean bl, float f5) {
        ImDrawList imDrawList = this.frame.bg();
        float f6 = this.frame.scale();
        float f7 = bl ? f5 : 0.5f * f5;
        boolean bl2 = bl && this.ui.hovered(f, f2, f3, f4);
        boolean bl3 = bl2 && this.ui.pressed(f, f2, f3, f4);
        float f8 = this.ui.hover(object, bl2);
        float f9 = 8.0f * f6;
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, (0.12f + 0.1f * f8) * f7), f9, 0);
        imDrawList.addRect(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, (0.4f + 0.4f * f8) * f7), f9, 0, Math.max(1.0f, f6));
        ImFont imFont = this.frame.menuFont();
        this.frame.text(imDrawList, imFont, f + (f3 - this.frame.textWidth(imFont, string)) * 0.5f, f2 + (f4 - this.frame.textHeight(imFont)) * 0.5f, RomanDraw.mix(-724759, -996488, f8), f7, string);
        return bl3;
    }

    private boolean pasteButton(float f, float f2, float f3, float f4) {
        ImDrawList imDrawList = this.frame.bg();
        float f5 = this.frame.scale();
        boolean bl = this.ui.hovered(f, f2, f3, f3);
        boolean bl2 = bl && this.ui.pressed(f, f2, f3, f3);
        float f6 = this.ui.hover("paste", bl);
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f3, RomanDraw.col(-16777216, 0.35f * f4));
        if (f6 > 0.01f) {
            imDrawList.addRectFilled(f, f2, f + f3, f2 + f3, RomanDraw.col(-3653558, 0.08f * f6 * f4));
        }
        imDrawList.addRect(f, f2, f + f3, f2 + f3, RomanDraw.col(RomanDraw.mix(-724759, -3653558, f6), (0.12f + 0.5f * f6) * f4), 0.0f, 0, Math.max(1.0f, f5));
        float f7 = f + f3 * 0.5f;
        float f8 = f2 + f3 * 0.5f + f5;
        float f9 = Math.max(1.2f, 1.5f * f5);
        int n = RomanDraw.col(RomanDraw.mix(-7173214, -996488, f6), f4);
        imDrawList.addRect(f7 - 7.0f * f5, f8 - 8.0f * f5, f7 + 7.0f * f5, f8 + 9.0f * f5, n, 2.0f * f5, 0, f9);
        imDrawList.addRectFilled(f7 - 3.5f * f5, f8 - 10.5f * f5, f7 + 3.5f * f5, f8 - 6.0f * f5, n, f5);
        imDrawList.addLine(f7 - 3.5f * f5, f8 - 1.0f * f5, f7 + 3.5f * f5, f8 - 1.0f * f5, n, f9);
        imDrawList.addLine(f7 - 3.5f * f5, f8 + 3.5f * f5, f7 + 2.0f * f5, f8 + 3.5f * f5, n, f9);
        return bl2;
    }

    private boolean link(Object object, String string, float f, float f2, boolean bl, float f3) {
        return this.link(object, string, f, f2, bl, f3, -7173214);
    }

    private boolean link(Object object, String string, float f, float f2, boolean bl, float f3, int n) {
        ImFont imFont = this.frame.bodyFont();
        float f4 = this.frame.scale();
        float f5 = this.frame.textWidth(imFont, string);
        float f6 = this.frame.textHeight(imFont);
        boolean bl2 = bl && this.ui.hovered(f, f2 - 4.0f * f4, f5, f6 + 8.0f * f4);
        boolean bl3 = bl2 && this.ui.pressed(f, f2 - 4.0f * f4, f5, f6 + 8.0f * f4);
        float f7 = this.ui.hover(object, bl2);
        float f8 = bl ? f3 : 0.4f * f3;
        this.frame.text(this.frame.bg(), imFont, f, f2, RomanDraw.mix(n, -724759, f7), f8, string);
        if (f7 > 0.01f) {
            this.frame.bg().addLine(f, f2 + f6 + f4, f + f5 * f7, f2 + f6 + f4, RomanDraw.col(-724759, 0.6f * f7 * f8), Math.max(1.0f, f4));
        }
        return bl3;
    }

    private void statusRight(String string, boolean bl, float f, float f2, float f3, float f4) {
        ImFont imFont = this.frame.bodyFont();
        String string2 = ForumWidgets.fit(imFont, string, f2 - f);
        this.text(string2, f2 - this.frame.textWidth(imFont, string2), f3, bl ? -1733516 : -7173214, f4);
    }

    private void text(String string, float f, float f2, int n, float f3) {
        this.frame.text(this.frame.bg(), this.frame.bodyFont(), f, f2, n, f3, string);
    }

    private void centered(String string, float f, float f2, float f3, float f4, float f5) {
        ImFont imFont = this.frame.bodyFont();
        this.frame.text(this.frame.bg(), imFont, f + (f3 - this.frame.textWidth(imFont, string)) * 0.5f, f2 + (f4 - this.frame.textHeight(imFont)) * 0.5f, -7173214, f5, string);
    }

    private void drawTooltip() {
        String string = this.frame.pendingTooltip();
        if (string == null) {
            return;
        }
        ImDrawList imDrawList = this.frame.fg();
        ImFont imFont = this.frame.detailFont();
        float f = this.frame.scale();
        float f2 = this.frame.textWidth(imFont, string) + 18.0f * f;
        float f3 = this.frame.textHeight(imFont) + 10.0f * f;
        float f4 = Math.max(6.0f * f, Math.min(this.frame.width() - f2 - 6.0f * f, this.frame.tooltipX() - f2 * 0.5f));
        float f5 = this.frame.tooltipY();
        imDrawList.addRectFilled(f4, f5, f4 + f2, f5 + f3, RomanDraw.col(-16053748, 0.96f));
        imDrawList.addRect(f4, f5, f4 + f2, f5 + f3, RomanDraw.col(-724759, 0.14f), 0.0f, 0, Math.max(1.0f, f));
        this.frame.text(imDrawList, imFont, f4 + 9.0f * f, f5 + 5.0f * f, -724759, 1.0f, string);
    }

    private boolean armed(Object object) {
        return object.equals(this.armed) && this.frame.time() < this.armedUntil;
    }

    private boolean confirm(Object object) {
        if (this.armed(object)) {
            this.armed = null;
            return true;
        }
        this.armed = object;
        this.armedUntil = this.frame.time() + 3.0f;
        return false;
    }

    static void proxyDot(ImDrawList imDrawList, float f, float f2, boolean bl, float f3, float f4) {
        if (bl) {
            imDrawList.addCircleFilled(f, f2, 7.0f * f3, RomanDraw.col(-3653558, 0.16f * f4), 20);
            imDrawList.addCircleFilled(f, f2, 3.5f * f3, RomanDraw.col(-3653558, f4), 12);
        } else {
            imDrawList.addCircle(f, f2, 3.5f * f3, RomanDraw.col(-7173214, 0.8f * f4), 12, Math.max(1.0f, f3));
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

        private Filter(String string2) {
            this.label = string2;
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

        private Sort(String string2, Comparator<Proxy> comparator) {
            this.label = string2;
            this.order = comparator;
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record Key(Object owner, String what) {
    }
}
