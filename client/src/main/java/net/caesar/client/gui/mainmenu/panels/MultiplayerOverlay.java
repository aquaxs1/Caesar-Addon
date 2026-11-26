/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu.panels;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.ImGuiIO;
import net.caesar.client.account.Account;
import net.caesar.client.account.Accounts;
import net.caesar.client.gui.mainmenu.ForumWidgets;
import net.caesar.client.gui.mainmenu.MenuFrame;
import net.caesar.client.gui.mainmenu.PlayerFaces;
import net.caesar.client.gui.mainmenu.panels.ConnectionsPanel;
import net.caesar.client.gui.render.RomanDraw;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.mixin.AccessorMenusJoinMultiplayerScreen;
import net.caesar.client.proxy.Proxies;
import net.caesar.client.proxy.Proxy;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1041;
import net.minecraft.class_310;
import net.minecraft.class_500;

@Environment(value=EnvType.CLIENT)
public final class MultiplayerOverlay {
    private static final int HEADER_HEIGHT = 33;
    private static final float NOWHERE = -10000.0f;
    private static final float BUTTON_H = 62.0f;
    private static final float ICON = 34.0f;
    private static final float MARGIN = 16.0f;
    private final class_500 screen;
    private final ConnectionsPanel panel;
    private final ForumWidgets ui = new ForumWidgets();
    private final MenuFrame frame = new MenuFrame();
    private long shownAt;
    private boolean overButton;
    private static final float FOOTER = 60.0f;
    private static final float CENTER_W = 324.0f;
    private static final int TEXT = -923950;
    private static final int MUTED = -7372954;
    private static final int GOLD = -871878;
    private static final int GOLD_TEXT = -11654;
    private static final int ACTIVE = -1326998;

    public MultiplayerOverlay(class_500 class_5002) {
        this.screen = class_5002;
        class_310 class_3102 = class_310.method_1551();
        this.panel = new ConnectionsPanel(() -> class_3102.method_63588(((AccessorMenusJoinMultiplayerScreen)((Object)class_5002))::caesar$refreshServerList));
    }

    public void show() {
        this.shownAt = System.nanoTime();
        ImGuiManager.getInstance().activate(this::render);
    }

    public void hide() {
        ImGuiManager.getInstance().deactivate();
    }

    public boolean takesPointer() {
        return this.overButton || this.panel.isOpen();
    }

    public boolean keyPressed(int n) {
        return this.panel.keyPressed(n);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void render() {
        ImGuiIO imGuiIO = ImGui.getIO();
        float f = imGuiIO.getDisplaySizeX();
        float f2 = imGuiIO.getDisplaySizeY();
        float f3 = ImGuiManager.getInstance().uiScale();
        float f4 = Math.max(0.001f, imGuiIO.getDeltaTime());
        boolean bl = !this.panel.isOpen();
        this.frame.begin(ImGui.getBackgroundDrawList(), ImGui.getForegroundDrawList(), f, f2, f3, (float)(System.nanoTime() - this.shownAt) / 1.0E9f, f4, bl ? imGuiIO.getMousePosX() : -10000.0f, bl ? imGuiIO.getMousePosY() : -10000.0f, bl && ImGui.isMouseClicked(0));
        this.ui.begin(this.frame);
        try {
            this.header();
        }
        finally {
            this.ui.end();
        }
        this.panel.render(f, f2, f3, f4);
    }

    private void header() {
        boolean bl;
        class_1041 class_10412 = class_310.method_1551().method_22683();
        double d = class_10412.method_4495();
        float f = this.frame.scale();
        float f2 = this.frame.width();
        float f3 = this.frame.height();
        float f4 = 16.0f * f;
        float f5 = 56.0f * f;
        float f6 = (float)(60.0 * d);
        float f7 = (f2 - (float)(324.0 * d)) * 0.5f - 2.0f * f4;
        Proxy proxy = Proxies.get().enabled();
        Account account = Accounts.get().active();
        String string = account != null ? (account.name().isEmpty() ? account.type().label() + " account" : account.name()) : this.frame.displayName();
        String string2 = proxy != null ? proxy.displayAddress() : "Direct connection";
        ImFont imFont = this.frame.menuFont();
        ImFont imFont2 = this.frame.detailFont();
        float f8 = Math.max(this.frame.textWidth(imFont, "Proxies"), this.frame.textWidth(imFont, "Accounts"));
        f8 = Math.max(f8, Math.min(170.0f * f, Math.max(this.frame.textWidth(imFont2, string), this.frame.textWidth(imFont2, string2))));
        float f9 = f8 + 34.0f * f + 46.0f * f;
        boolean bl2 = bl = f9 > f7;
        if (bl) {
            f9 = f5;
        }
        float f10 = Math.round(f3 - f6 * 0.5f - f5 * 0.5f);
        if (f9 > f7 || f10 + f5 > f3 - 4.0f * f) {
            f10 = Math.round(f3 - f6 - f5 - 10.0f * f);
        }
        f10 = Math.min(f10, f3 - f5 - 6.0f * f);
        boolean bl3 = this.button(ConnectionsPanel.Tab.ACCOUNTS, "Accounts", string, false, bl, null, f4, f10, f9, f5, f, this.frame.intro(0.05f));
        this.overButton = bl3 |= this.button(ConnectionsPanel.Tab.PROXIES, "Proxies", string2, true, bl, proxy, f2 - f4 - f9, f10, f9, f5, f, this.frame.intro(0.15f));
    }

    private boolean button(ConnectionsPanel.Tab tab, String string, String string2, boolean bl, boolean bl2, Proxy proxy, float f, float f2, float f3, float f4, float f5, float f6) {
        float f7;
        float f8;
        Object object;
        ImDrawList imDrawList = this.frame.bg();
        float f9 = 1.0f - (1.0f - f6) * (1.0f - f6) * (1.0f - f6);
        boolean bl3 = this.ui.hovered(f += (1.0f - f9) * 26.0f * f5 * (bl ? 1.0f : -1.0f), f2, f3, f4);
        if (this.ui.pressed(f, f2, f3, f4)) {
            this.panel.open(tab);
        }
        float f10 = this.ui.hover((Object)tab, bl3);
        float f11 = 10.0f * f5;
        imDrawList.addRectFilled(f + 2.0f * f5, (f2 -= 2.0f * f5 * f10) + 4.0f * f5, f + f3 + 2.0f * f5, f2 + f4 + 4.0f * f5, RomanDraw.col(-16777216, 0.25f * f6), f11, 0);
        imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-15264993, 0.9f * f6), f11, 0);
        if (f10 > 0.01f) {
            imDrawList.addRectFilled(f, f2, f + f3, f2 + f4, RomanDraw.col(-3653558, 0.07f * f10 * f6), f11, 0);
        }
        imDrawList.addRect(f, f2, f + f3, f2 + f4, RomanDraw.col(RomanDraw.mix(-724759, -3653558, 0.5f + 0.5f * f10), (0.2f + 0.45f * f10) * f6), f11, 0, Math.max(1.0f, f5));
        float f12 = (3.0f + 1.5f * f10) * f5;
        float f13 = bl ? f + f3 - f12 : f;
        imDrawList.addRectFilled(f13, f2 + 14.0f * f5, f13 + f12, f2 + f4 - 14.0f * f5, RomanDraw.col(-3653558, (0.6f + 0.4f * f10) * f6), f12 * 0.5f, 0);
        float f14 = 34.0f * f5;
        float f15 = bl2 ? f + (f3 - f14) * 0.5f : (bl ? f + f3 - 17.0f * f5 - f14 : f + 17.0f * f5);
        float f16 = f2 + (f4 - f14) * 0.5f;
        if (tab == ConnectionsPanel.Tab.ACCOUNTS) {
            object = Accounts.get().active();
            if (object != null) {
                PlayerFaces.draw(imDrawList, (Account)object, f15, f16, f14, f5, f6);
            } else {
                PlayerFaces.draw(imDrawList, class_310.method_1551().method_1548().method_44717(), false, f15, f16, f14, f5, f6);
            }
        } else {
            float f17 = f15 + f14 * 0.5f;
            float f18 = f16 + f14 * 0.5f;
            imDrawList.addCircleFilled(f17, f18, f14 * 0.5f, RomanDraw.col(-16777216, 0.3f * f6), 28);
            imDrawList.addCircle(f17, f18, f14 * 0.5f, RomanDraw.col(proxy != null ? -3653558 : -7173214, (proxy != null ? 0.7f : 0.4f) * f6), 28, Math.max(1.0f, f5));
            ConnectionsPanel.proxyDot(imDrawList, f17, f18, proxy != null, 1.6f * f5, f6);
        }
        if (bl2) {
            return bl3;
        }
        object = this.frame.menuFont();
        ImFont imFont = this.frame.detailFont();
        float f19 = 3.0f * f5;
        float f20 = f3 - f14 - 34.0f * f5 - 12.0f * f5;
        float f21 = this.frame.textHeight((ImFont)object) + f19 + this.frame.textHeight(imFont);
        float f22 = f2 + (f4 - f21) * 0.5f;
        String string3 = ForumWidgets.fit(imFont, string2, f20);
        if (bl) {
            float f23 = f15 - 12.0f * f5;
            f8 = f23 - this.frame.textWidth((ImFont)object, string);
            f7 = f23 - this.frame.textWidth(imFont, string3);
        } else {
            f7 = f8 = f15 + f14 + 12.0f * f5;
        }
        this.frame.text(imDrawList, (ImFont)object, f8, f22, RomanDraw.mix(-724759, -996488, f10), f6, string);
        int n = tab == ConnectionsPanel.Tab.PROXIES && proxy != null ? -1655186 : -7173214;
        this.frame.text(imDrawList, imFont, f7, f22 + this.frame.textHeight((ImFont)object) + f19, n, f6, string3);
        return bl3;
    }
}
