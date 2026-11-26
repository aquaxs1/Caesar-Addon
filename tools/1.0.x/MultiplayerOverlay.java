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
 *  net.minecraft.class_1041
 *  net.minecraft.class_310
 *  net.minecraft.class_500
 *  net.minecraft.class_5348
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.ImGuiIO;
import net.caesar.client.account.Account;
import net.caesar.client.account.Accounts;
import net.caesar.client.gui.EgyptDraw;
import net.caesar.client.gui.mainmenu.ConnectionsPanel;
import net.caesar.client.gui.mainmenu.DuskWidgets;
import net.caesar.client.gui.mainmenu.MenuFrame;
import net.caesar.client.gui.mainmenu.PlayerFaces;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.mixin.AccessorMenusJoinMultiplayerScreen;
import net.caesar.client.proxy.Proxies;
import net.caesar.client.proxy.Proxy;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1041;
import net.minecraft.class_310;
import net.minecraft.class_500;
import net.minecraft.class_5348;

@Environment(value=EnvType.CLIENT)
public final class MultiplayerOverlay {
    private static final int HEADER_HEIGHT = 33;
    private static final float NOWHERE = -10000.0f;
    private static final float BUTTON_H = 62.0f;
    private static final float ICON = 34.0f;
    private static final float MARGIN = 16.0f;
    private final class_500 screen;
    private final ConnectionsPanel panel;
    private final DuskWidgets ui = new DuskWidgets();
    private final MenuFrame frame = new MenuFrame();
    private long shownAt;
    private boolean overButton;

    public MultiplayerOverlay(class_500 screen) {
        this.screen = screen;
        class_310 mc = class_310.method_1551();
        this.panel = new ConnectionsPanel(() -> mc.method_63588(((AccessorMenusJoinMultiplayerScreen)screen)::caesar$refreshServerList));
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

    public boolean keyPressed(int key) {
        return this.panel.keyPressed(key);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void render() {
        ImGuiIO io = ImGui.getIO();
        float width = io.getDisplaySizeX();
        float height = io.getDisplaySizeY();
        float scale = ImGuiManager.getInstance().uiScale();
        float dt = Math.max(0.001f, io.getDeltaTime());
        boolean free = !this.panel.isOpen();
        this.frame.begin(ImGui.getBackgroundDrawList(), ImGui.getForegroundDrawList(), width, height, scale, (float)(System.nanoTime() - this.shownAt) / 1.0E9f, dt, free ? io.getMousePosX() : -10000.0f, free ? io.getMousePosY() : -10000.0f, free && ImGui.isMouseClicked((int)0));
        this.ui.begin(this.frame);
        try {
            this.header();
        }
        finally {
            this.ui.end();
        }
        this.panel.render(width, height, scale, dt);
    }

    private static final float FOOTER = 60.0f;
    private static final float CENTER_W = 324.0f;
    private static final int TEXT = -923950;
    private static final int MUTED = -7372954;
    private static final int GOLD = -871878;
    private static final int GOLD_TEXT = -11654;
    private static final int ACTIVE = -1326998;

    private void header() {
        class_1041 window = class_310.method_1551().method_22683();
        double gui = window.method_4495();
        float s = this.frame.scale();
        float sw = this.frame.width();
        float sh = this.frame.height();
        float margin = 16.0f * s;
        float h = 56.0f * s;
        float footer = (float)(FOOTER * gui);
        float side = (sw - (float)(CENTER_W * gui)) * 0.5f - 2.0f * margin;
        Proxy proxy = Proxies.get().enabled();
        Account active = Accounts.get().active();
        String who = active != null ? (active.name().isEmpty() ? active.type().label() + " account" : active.name()) : this.frame.displayName();
        String route = proxy != null ? proxy.displayAddress() : "Direct connection";
        ImFont font = this.frame.menuFont();
        ImFont sub = this.frame.detailFont();
        float full = Math.max(this.frame.textWidth(font, "Proxies"), this.frame.textWidth(font, "Accounts"));
        full = Math.max(full, Math.min(170.0f * s, Math.max(this.frame.textWidth(sub, who), this.frame.textWidth(sub, route))));
        float w = full + 34.0f * s + 46.0f * s;
        boolean compact = w > side;
        if (compact) {
            w = h;
        }
        float y = Math.round(sh - footer * 0.5f - h * 0.5f);
        if (w > side || y + h > sh - 4.0f * s) {
            y = Math.round(sh - footer - h - 10.0f * s);
        }
        y = Math.min(y, sh - h - 6.0f * s);
        boolean over = this.button(ConnectionsPanel.Tab.ACCOUNTS, "Accounts", who, false, compact, null, margin, y, w, h, s, this.frame.intro(0.05f));
        this.overButton = over |= this.button(ConnectionsPanel.Tab.PROXIES, "Proxies", route, true, compact, proxy, sw - margin - w, y, w, h, s, this.frame.intro(0.15f));
    }

    private boolean button(ConnectionsPanel.Tab tab, String label, String detail, boolean mirrored, boolean compact, Proxy proxy, float x, float y, float w, float h, float s, float a) {
        ImDrawList dl = this.frame.bg();
        float ease = 1.0f - (1.0f - a) * (1.0f - a) * (1.0f - a);
        x += (1.0f - ease) * 26.0f * s * (mirrored ? 1.0f : -1.0f);
        boolean over = this.ui.hovered(x, y, w, h);
        if (this.ui.pressed(x, y, w, h)) {
            this.panel.open(tab);
        }
        float k = this.ui.hover((Object)tab, over);
        y -= 2.0f * s * k;
        float r = 10.0f * s;
        dl.addRectFilled(x + 2.0f * s, y + 4.0f * s, x + w + 2.0f * s, y + h + 4.0f * s, EgyptDraw.col(-16777216, 0.25f * a), r, 0);
        dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(-15461610, 0.9f * a), r, 0);
        if (k > 0.01f) {
            dl.addRectFilled(x, y, x + w, y + h, EgyptDraw.col(GOLD, 0.07f * k * a), r, 0);
        }
        dl.addRect(x, y, x + w, y + h, EgyptDraw.col(EgyptDraw.mix(TEXT, GOLD, 0.5f + 0.5f * k), (0.2f + 0.45f * k) * a), r, 0, Math.max(1.0f, s));
        float bar = (3.0f + 1.5f * k) * s;
        float bx = mirrored ? x + w - bar : x;
        dl.addRectFilled(bx, y + 14.0f * s, bx + bar, y + h - 14.0f * s, EgyptDraw.col(GOLD, (0.6f + 0.4f * k) * a), bar * 0.5f, 0);
        float icon = 34.0f * s;
        float ix = compact ? x + (w - icon) * 0.5f : (mirrored ? x + w - 17.0f * s - icon : x + 17.0f * s);
        float iy = y + (h - icon) * 0.5f;
        if (tab == ConnectionsPanel.Tab.ACCOUNTS) {
            Account active = Accounts.get().active();
            if (active != null) {
                PlayerFaces.draw(dl, active, ix, iy, icon, s, a);
            } else {
                PlayerFaces.draw(dl, class_310.method_1551().method_1548().method_44717(), false, ix, iy, icon, s, a);
            }
        } else {
            float cx = ix + icon * 0.5f;
            float cy = iy + icon * 0.5f;
            dl.addCircleFilled(cx, cy, icon * 0.5f, EgyptDraw.col(-16777216, 0.3f * a), 28);
            dl.addCircle(cx, cy, icon * 0.5f, EgyptDraw.col(proxy != null ? GOLD : MUTED, (proxy != null ? 0.7f : 0.4f) * a), 28, Math.max(1.0f, s));
            ConnectionsPanel.proxyDot(dl, cx, cy, proxy != null, 1.6f * s, a);
        }
        if (compact) {
            return over;
        }
        ImFont font = this.frame.menuFont();
        ImFont sub = this.frame.detailFont();
        float gap = 3.0f * s;
        float textW = w - icon - 34.0f * s - 12.0f * s;
        float th = this.frame.textHeight(font) + gap + this.frame.textHeight(sub);
        float ty = y + (h - th) * 0.5f;
        String shown = DuskWidgets.fit(sub, detail, textW);
        float lx;
        float dx;
        if (mirrored) {
            float right = ix - 12.0f * s;
            lx = right - this.frame.textWidth(font, label);
            dx = right - this.frame.textWidth(sub, shown);
        } else {
            lx = ix + icon + 12.0f * s;
            dx = lx;
        }
        this.frame.text(dl, font, lx, ty, EgyptDraw.mix(TEXT, GOLD_TEXT, k), a, label);
        int detailCol = tab == ConnectionsPanel.Tab.PROXIES && proxy != null ? ACTIVE : MUTED;
        this.frame.text(dl, sub, dx, ty + this.frame.textHeight(font) + gap, detailCol, a, shown);
        return over;
    }
}
