package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.anubis.client.gui.GuiPalette;
import net.anubis.client.imgui.ImGuiManager;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.caesar.addon.advanced.PanelView;

/**
 * The Window, Sidebar and Compact looks of the module menu. Draws the module list in place of the floating category
 * panels; settings still open in the menu's own settings card (right-click a module), and the dock at the bottom
 * (HUD, Theme, Configs, Friends) stays as it is. Colours are ImGui ABGR.
 */
public final class GuiStyles {
    static final String FAV = "\u0001fav", CLIENT = "\u0001client", SEARCH = "\u0001search";
    private static final int TEXT = 0xFFF4F2F2, MUTED = 0xFF9C9494, FAINT = 0x40FFFFFF;
    private static final int WIN = 0xF2141012, RAIL = 0xFF0D0A0B, CARD = 0xFF1E191A, CARD_HOVER = 0xFF28211F, LINE = 0x1AFFFFFF;
    static final ImString SEARCH_BUF = new ImString(64);
    private static final Map<String, Float> ANIM = new HashMap<>();
    static String tab;
    private static long lastPanels;
    static boolean passive;
    /** Set by styles that open with their own motion: Menu Animations leaves the next windows alone. */
    static boolean ownMotion;
    private static Object lastCard;
    private static Method openSettings, drawIcon;
    private static float u = 1.0f;

    private GuiStyles() {
    }

    // ---- entry points (GuiStyleMixin) ----

    /** Draws the chosen look in place of the panels. Returns false for Classic Panels. */
    public static boolean panels(Object renderer, float alpha) {
        if (!GuiStyleModule.custom()) {
            return false;
        }
        lastPanels = System.currentTimeMillis();
        MenuAnimationModule.resetFrame();
        passive = false;
        lastCard = null;
        draw(renderer, alpha);
        return true;
    }

    /** While a settings card is open the list stays behind it, dimmed and without input. */
    public static void behindCard(Object renderer, Object card) {
        if (!GuiStyleModule.custom() || System.currentTimeMillis() - lastPanels > 60_000L) {
            return;
        }
        lastCard = card;
        passive = true;
        ImFont font = ImGuiManager.getInstance().moduleFont();
        boolean pushed = font != null;
        if (pushed) {
            ImGui.pushFont(font);
        }
        try {
            draw(renderer, 1.0f);
        } finally {
            if (pushed) {
                ImGui.popFont();
            }
            passive = false;
        }
    }

    /** Transparent Clarity is open in a world: no blur, and only a light dim (GuiStyleMixin, ClearWorldMixin). */
    public static boolean clearWorld() {
        net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
        return GuiStyleModule.CLARITY.equals(GuiStyleModule.style()) && mc.field_1687 != null && mc.field_1755 != null
            && mc.field_1755.getClass().getSimpleName().equals("ImGuiScreen");
    }

    /** The dock's tabs as the active style shows them; true when the client's own dock has to stay away. */
    public static boolean dock(Object renderer, float alpha) {
        if (GuiStyleModule.liquid() && SettingsTab.tabs().size() > 1) {
            LiquidDock.draw(renderer, alpha);
            return true;
        }
        return GuiStyleModule.SOBER.equals(GuiStyleModule.style()) && SoberPanel.replacesDock();
    }

    /** Order of the style windows this frame, for the cascade delay of Menu Animations. */
    private static int winIndex;

    private static void draw(Object renderer, float alpha) {
        float sw = ImGui.getIO().getDisplaySizeX(), sh = ImGui.getIO().getDisplaySizeY();
        u = Math.max(0.7f, sh / 720.0f) * GuiStyleModule.size();
        winIndex = 0;
        if (tab == null) {
            String last = GuiStyleModule.lastTab();
            tab = last.isEmpty() ? firstCategory() : last;
        }
        background(sw, sh, alpha);
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.Alpha, Math.max(0.02f, alpha));
        try {
            switch (GuiStyleModule.style()) {
                case GuiStyleModule.SIDEBAR -> sidebar(renderer, sw, sh);
                case GuiStyleModule.COMPACT -> compact(renderer, sw, sh);
                case GuiStyleModule.FLOATING -> floating(renderer, sw, sh);
                case GuiStyleModule.RAIL -> rail(renderer, sw, sh);
                case GuiStyleModule.WORKSPACE -> workspace(renderer, sw, sh);
                case GuiStyleModule.SOBER -> SoberPanel.draw(renderer, sw, sh, alpha);
                case GuiStyleModule.CLARITY -> ClarityPanel.draw(renderer, sw, sh, alpha);
                case GuiStyleModule.WHEEL -> WheelPanel.draw(renderer, sw, sh, alpha);
                case GuiStyleModule.LIQUID -> LiquidPanel.draw(renderer, sw, sh);
                default -> window(renderer, sw, sh);
            }
        } finally {
            ownMotion = false;
            ImGui.popStyleVar();
        }
    }

    /** Dock icons for the Settings and Browser tabs; false for the client's own tabs. Colours are ImGui ABGR. */
    public static boolean dockIcon(ImDrawList dl, String tab, float cx, float cy, float r, int color, int accent) {
        float t = Math.max(1.2f, r * 0.16f);
        if ("SETTINGS".equals(tab)) {
            int teeth = 8;
            for (int i = 0; i < teeth; i++) {
                double a = Math.PI * 2 * i / teeth;
                float ox = (float) Math.cos(a), oy = (float) Math.sin(a);
                dl.addLine(cx + ox * r * 0.62f, cy + oy * r * 0.62f, cx + ox * r * 0.98f, cy + oy * r * 0.98f, color, t * 1.6f);
            }
            dl.addCircle(cx, cy, r * 0.66f, color, 20, t);
            dl.addCircleFilled(cx, cy, r * 0.26f, accent, 14);
            return true;
        }
        if ("BROWSER".equals(tab)) {
            dl.addCircle(cx, cy, r * 0.92f, color, 24, t);
            dl.addLine(cx - r * 0.92f, cy, cx + r * 0.92f, cy, color, t);
            dl.addBezierCubic(cx, cy - r * 0.92f, cx - r * 0.55f, cy - r * 0.45f, cx - r * 0.55f, cy + r * 0.45f, cx, cy + r * 0.92f, color, t);
            dl.addBezierCubic(cx, cy - r * 0.92f, cx + r * 0.55f, cy - r * 0.45f, cx + r * 0.55f, cy + r * 0.45f, cx, cy + r * 0.92f, color, t);
            dl.addLine(cx, cy - r * 0.92f, cx, cy + r * 0.92f, accent, t);
            return true;
        }
        return false;
    }

    // ---- backgrounds ----

    private static void background(float sw, float sh, float alpha) {
        if (passive) {
            return;
        }
        ImDrawList dl = ImGui.getBackgroundDrawList();
        switch (GuiStyleModule.background()) {
            case "Dots" -> {
                float step = 22 * u, r = 1.1f * u;
                int col = alphaOf(0x30FFFFFF, alpha);
                for (float y = step / 2; y < sh; y += step) {
                    for (float x = step / 2; x < sw; x += step) {
                        dl.addCircleFilled(x, y, r, col, 6);
                    }
                }
            }
            case "Gradient" -> {
                int top = alphaOf(0xB0281A14, alpha), bottom = alphaOf(0xD0100A2A, alpha);
                dl.addRectFilledMultiColor(0, 0, sw, sh, top, top, bottom, bottom);
            }
            case "Plain" -> dl.addRectFilled(0, 0, sw, sh, alphaOf(0x90000000, alpha));
            default -> {
            }
        }
    }

    // ---- style A: one window with an icon rail ----

    private static void window(Object renderer, float sw, float sh) {
        float w = Math.min(sw - 40 * u, 820 * u), h = Math.min(sh - 120 * u, 500 * u);
        float x = (sw - w) / 2, y = Math.max(20 * u, (sh - 70 * u - h) / 2);
        if (!begin("##gs_window", x, y, w, h)) {
            endWin();
            return;
        }
        ImDrawList dl = ImGui.getWindowDrawList();
        float rail = 58 * u, rnd = 14 * u;
        shadow(x, y, w, h, rnd);
        dl.addRectFilled(x, y, x + w, y + h, GlassLook.fill(WIN), rnd);
        dl.addRectFilled(x, y, x + rail, y + h, GlassLook.fill(RAIL), rnd, imgui.flag.ImDrawFlags.RoundCornersLeft);
        GlassLook.finish(dl, x, y, x + w, y + h, rnd, 0);
        dl.addLine(x + rail, y, x + rail, y + h, LINE);
        // rail: logo, categories, favourites, client
        laurelMark(dl, x + rail / 2, y + 26 * u);
        List<ModuleCategory> cats = categories();
        int slots = cats.size() + 1 + (GuiStyleModule.clientTab() && hasClient() ? 1 : 0);
        float is = Math.min(40 * u, (h - 58 * u - 22 * u) / slots - 6 * u), iy = y + 58 * u;
        for (ModuleCategory c : cats) {
            railButton(dl, c.name(), c, null, x + (rail - is) / 2, iy, is, c.displayName());
            iy += is + 6 * u;
        }
        iy += 10 * u;
        float by = Math.max(iy, y + h - (is + 10 * u) * (slots - cats.size()));
        if (GuiStyleModule.clientTab() && hasClient()) {
            dl.addLine(x + 14 * u, by - 7 * u, x + rail - 14 * u, by - 7 * u, LINE);
            railButton(dl, FAV, null, "star", x + (rail - is) / 2, by, is, "Favorites");
            railButton(dl, CLIENT, clientCategory(), null, x + (rail - is) / 2, by + is + 6 * u, is, "Client Settings");
        } else {
            railButton(dl, FAV, null, "star", x + (rail - is) / 2, by, is, "Favorites");
        }
        // header
        float cx = x + rail + 22 * u, cw = w - rail - 44 * u;
        title(dl, tabTitle(), cx, y + 18 * u);
        searchBox(x + w - 22 * u - 200 * u, y + 16 * u, 200 * u);
        dl.addLine(cx, y + 56 * u, cx + cw, y + 56 * u, LINE);
        tiles(renderer, "##gs_wbody", cx - 4 * u, y + 64 * u, cw + 8 * u, h - 72 * u, 2);
        endWin();
    }

    // ---- style B: full-height sidebar + module cards ----

    private static void sidebar(Object renderer, float sw, float sh) {
        float side = 214 * u, h = sh - 70 * u;
        // the side bar runs the full height of the screen; only the module list stays clear of the dock
        if (begin("##gs_side", 0, 0, side, sh)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            dl.addRectFilled(0, 0, side, sh, GlassLook.fill(0xF60D0A0B), 0);
            GlassLook.finish(dl, 0, 0, side, sh, 0, imgui.flag.ImDrawFlags.RoundCornersNone);
            dl.addLine(side - 1, 0, side - 1, sh, LINE);
            if (!logo(dl, "caesar_wordmark", 14 * u, 12 * u, side - 28 * u, 40 * u)) {
                laurelMark(dl, 30 * u, 30 * u);
                text(dl, ImGuiManager.getInstance().titleFont(), 52 * u, 20 * u, TEXT, "CAESAR");
            }
            searchBox(14 * u, 62 * u, side - 28 * u);
            float iy = 104 * u;
            iy = sideLabel(dl, "MODULES", iy);
            iy = sideRow(dl, FAV, null, "Favorites", GuiStyleModule.favorites().size(), side, iy);
            for (ModuleCategory c : categories()) {
                iy = sideRow(dl, c.name(), c, c.displayName(), PanelView.inCategory(c).size(), side, iy);
            }
            if (GuiStyleModule.clientTab() && hasClient()) {
                iy = sideLabel(dl, "CLIENT", iy + 8 * u);
                ModuleCategory cc = clientCategory();
                sideRow(dl, CLIENT, cc, "Client Settings", PanelView.inCategory(cc).size(), side, iy);
            }
        }
        endWin();
        float x = side + 24 * u, w = Math.min(sw - x - 24 * u, 980 * u);
        if (begin("##gs_side_body", x, 18 * u, w, h - 18 * u)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            title(dl, tabTitle(), x + 4 * u, 22 * u);
            int n = current().size();
            text(dl, ImGuiManager.getInstance().smallFont(), x + 4 * u, 52 * u, MUTED, n + (n == 1 ? " module" : " modules") + "  |  left-click toggles, right-click opens settings");
            tiles(renderer, "##gs_sbody", x, 80 * u, w, h - 18 * u - 80 * u, w > 760 * u ? 3 : 2);
        }
        endWin();
    }

    // ---- style C: category chips on top, one tidy list ----

    private static void compact(Object renderer, float sw, float sh) {
        List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        ids.add(FAV);
        labels.add("Favorites");
        for (ModuleCategory c : categories()) {
            ids.add(c.name());
            labels.add(c.displayName());
        }
        if (GuiStyleModule.clientTab() && hasClient()) {
            ids.add(CLIENT);
            labels.add("Client");
        }
        ImFont f = ImGui.getFont();
        float pad = 14 * u, chipH = 30 * u, gap = 6 * u, total = 0;
        for (String l : labels) {
            total += ImGui.calcTextSizeX(l) + pad * 2 + gap;
        }
        float searchW = 170 * u, barW = Math.min(sw - 20 * u, total + searchW + 24 * u), barH = chipH + 16 * u;
        float bx = (sw - barW) / 2, by = 18 * u;
        if (begin("##gs_bar", bx, by, barW, barH)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            shadow(bx, by, barW, barH, barH / 2);
            dl.addRectFilled(bx, by, bx + barW, by + barH, GlassLook.fill(WIN), barH / 2);
            GlassLook.finish(dl, bx, by, bx + barW, by + barH, barH / 2, 0);
            float cx = bx + 8 * u;
            for (int i = 0; i < ids.size(); i++) {
                float cw = ImGui.calcTextSizeX(labels.get(i)) + pad * 2;
                if (cx + cw > bx + barW - searchW - 12 * u) {
                    break;
                }
                boolean sel = ids.get(i).equals(tab);
                ImGui.setCursorScreenPos(cx, by + 8 * u);
                if (ImGui.invisibleButton("##chip" + i, cw, chipH) && !passive) {
                    select(ids.get(i));
                }
                float hv = anim("chip" + i, ImGui.isItemHovered() && !passive);
                int bg = sel ? GuiPalette.accent() : alphaOf(0x26FFFFFF, hv);
                dl.addRectFilled(cx, by + 8 * u, cx + cw, by + 8 * u + chipH, bg, chipH / 2);
                dl.addText(f, (int) ImGui.getFontSize(), cx + pad, by + 8 * u + (chipH - ImGui.getFontSize()) / 2, sel ? 0xFFFFFFFF : lerp(MUTED, TEXT, hv), labels.get(i));
                cx += cw + gap;
            }
            searchBox(bx + barW - searchW - 10 * u, by + 9 * u, searchW);
        }
        endWin();
        float w = Math.min(sw - 40 * u, 470 * u), x = (sw - w) / 2, y = by + barH + 14 * u;
        int n = current().size();
        float rowH = 38 * u, listH = Math.min(sh - y - 80 * u, n * rowH + 64 * u + 10 * u);
        if (begin("##gs_list", x, y, w, Math.max(110 * u, listH))) {
            float h = Math.max(110 * u, listH);
            ImDrawList dl = ImGui.getWindowDrawList();
            shadow(x, y, w, h, 14 * u);
            dl.addRectFilled(x, y, x + w, y + h, GlassLook.fill(WIN), 14 * u);
            GlassLook.finish(dl, x, y, x + w, y + h, 14 * u, 0);
            title(dl, tabTitle(), x + 18 * u, y + 14 * u);
            dl.addLine(x + 18 * u, y + 52 * u, x + w - 18 * u, y + 52 * u, LINE);
            rows(renderer, "##gs_cbody", x + 8 * u, y + 58 * u, w - 16 * u, h - 64 * u);
        }
        endWin();
    }

    // ---- style D: Floating Panels (67Client layout) ----
    // One draggable panel per category (210 wide, 38 high header, rows 3 apart), a pill search bar at the top centre.
    // Header: drag moves, click or right-click folds. Panels start in the 222-wide grid of 67Client's ClickGuiLayout and
    // stay where they were dragged until the screen size changes. The Configs pill of the original is the dock's Configs tab here.

    private static final Map<String, float[]> FLOAT_POS = new HashMap<>();
    private static final java.util.Set<String> FLOAT_FOLDED = new java.util.HashSet<>();
    private static boolean floatCustom, floatMoved;
    private static float floatScreenW = -1, floatScreenH = -1;

    private static void floating(Object renderer, float sw, float sh) {
        float pillW = 280 * u;
        if (begin("##gs_fp_search", (sw - pillW) / 2, 19 * u, pillW, 30 * u)) {
            searchBox((sw - pillW) / 2, 20 * u, pillW);
        }
        endWin();
        List<String> ids = new ArrayList<>();
        List<ModuleCategory> cats = new ArrayList<>();
        for (ModuleCategory c : categories()) {
            ids.add(c.name());
            cats.add(c);
        }
        if (GuiStyleModule.clientTab() && hasClient()) {
            ids.add(CLIENT);
            cats.add(clientCategory());
        }
        boolean relayout = !floatCustom && (sw != floatScreenW || sh != floatScreenH);
        floatScreenW = sw;
        floatScreenH = sh;
        int cols = Math.max(1, (int) ((sw / u - 24) / 222));
        String q = SEARCH_BUF.get().trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            float[] p = FLOAT_POS.get(id);
            if (p == null || relayout) {
                p = new float[]{(12 + (i % cols) * 222) * u, 58 * u + (i / cols) * sh * 0.44f};
                FLOAT_POS.put(id, p);
                if (i / cols > 0) {
                    FLOAT_FOLDED.add(id);
                } else {
                    FLOAT_FOLDED.remove(id);
                }
            }
            List<ClientModule> mods = new ArrayList<>();
            for (ClientModule m : PanelView.inCategory(cats.get(i))) {
                if (q.isEmpty() || m.name().toLowerCase(Locale.ROOT).contains(q)) {
                    mods.add(m);
                }
            }
            floatingPanel(renderer, id, cats.get(i), mods, p, sw, sh);
        }
    }

    private static void floatingPanel(Object renderer, String id, ModuleCategory cat, List<ClientModule> mods, float[] p, float sw, float sh) {
        float pw = 210 * u, hh = 38 * u, rowH = 28 * u, gap = 3 * u, pad = 6 * u, rnd = 12 * u;
        float content = mods.isEmpty() ? 0 : pad * 2 + mods.size() * (rowH + gap) - gap;
        for (ClientModule m : mods) {
            if (m.id().equals(expanded)) {
                content += INLINE_H.getOrDefault(m.id(), 0f) + gap;
            }
        }
        float avail = Math.max(60 * u, sh - p[1] - hh - 24 * u);
        float open = anim("fpo" + id, !FLOAT_FOLDED.contains(id));
        float bodyH = Math.min(content, avail) * open;
        float totalH = hh + bodyH;
        float x = p[0], y = p[1];
        if (!begin("##gs_fp_" + id, x, y, pw, totalH)) {
            endWin();
            return;
        }
        ImDrawList dl = ImGui.getWindowDrawList();
        shadow(x, y, pw, totalH, rnd);
        dl.addRectFilled(x, y, x + pw, y + totalH, GlassLook.fill(WIN), rnd);
        GlassLook.finish(dl, x, y, x + pw, y + totalH, rnd, 0);
        int accent = GuiPalette.accent();
        dl.addRectFilled(x, y, x + pw, y + hh, alphaOf(accent, 0.22f), rnd, bodyH > 1 ? imgui.flag.ImDrawFlags.RoundCornersTop : 0);
        dl.addLine(x + 8 * u, y + hh, x + pw - 8 * u, y + hh, alphaOf(accent, 0.35f * open), 1.0f);
        // header: drag, click or right-click to fold
        ImGui.setCursorScreenPos(x, y);
        ImGui.invisibleButton("##hd", pw, hh);
        boolean hovered = ImGui.isItemHovered() && !passive;
        if (!passive) {
            if (ImGui.isItemActivated()) {
                floatMoved = false;
            }
            if (ImGui.isItemActive() && ImGui.isMouseDragging(0, 3.0f)) {
                floatMoved = true;
                floatCustom = true;
                p[0] = Math.max(0, Math.min(sw - pw, p[0] + ImGui.getIO().getMouseDeltaX()));
                p[1] = Math.max(0, Math.min(sh - hh, p[1] + ImGui.getIO().getMouseDeltaY()));
            }
            if (ImGui.isItemDeactivated() && !floatMoved && ImGui.isMouseReleased(0) || hovered && ImGui.isItemClicked(1)) {
                if (!FLOAT_FOLDED.remove(id)) {
                    FLOAT_FOLDED.add(id);
                }
            }
        }
        icon(dl, cat, x + 20 * u, y + hh / 2, 8 * u, lerp(TEXT, 0xFFFFFFFF, anim("fph" + id, hovered)));
        text(dl, ImGuiManager.getInstance().titleFont(), x + 38 * u, y + (hh - ImGui.getFontSize()) / 2 - 1 * u, TEXT, cat.displayName());
        String n = String.valueOf(mods.size());
        text(dl, ImGuiManager.getInstance().smallFont(), x + pw - 14 * u - ImGui.calcTextSizeX(n) * 0.85f, y + (hh - ImGui.getFontSize() * 0.85f) / 2, MUTED, n);
        // body
        if (bodyH > 2) {
            ImGui.setCursorScreenPos(x, y + hh);
            boolean body = ImGui.beginChild("##fpb_" + id, pw, bodyH, false, ImGuiWindowFlags.NoBackground);
            MenuAnimationModule.beginWindow(MenuAnimationModule.current(), x, y + hh, pw, bodyH, true);
            if (body) {
                ImDrawList cdl = ImGui.getWindowDrawList();
                float ox = ImGui.getWindowPosX() + pad, oy = ImGui.getCursorScreenPosY() + pad, rw = pw - pad * 2;
                float ry = oy;
                for (int i = 0; i < mods.size(); i++) {
                    floatingRow(renderer, cdl, mods.get(i), ox, ry, rw, rowH);
                    ry += rowH + gap;
                    if (mods.get(i).id().equals(expanded)) {
                        ry += inline(renderer, mods.get(i), ox, ry, rw) + gap;
                    }
                }
                ImGui.setCursorScreenPos(ox, oy + content - pad);
                ImGui.dummy(1, pad);
                dimChild();
            }
            MenuAnimationModule.endWindow();
            ImGui.endChild();
        }
        endWin();
    }

    private static void floatingRow(Object renderer, ImDrawList dl, ClientModule m, float x, float y, float w, float h) {
        ImGui.pushID(m.id());
        ImGui.setCursorScreenPos(x, y);
        boolean clicked = ImGui.invisibleButton("##row", w, h);
        boolean hovered = ImGui.isItemHovered() && !passive;
        float hv = anim("fr" + m.id(), hovered), on = anim("fo" + m.id(), m.isEnabled());
        int accent = GuiPalette.accent();
        dl.addRectFilled(x, y, x + w, y + h, GlassLook.tile(lerp(CARD, CARD_HOVER, hv), hv), 7 * u);
        if (on > 0.01f) {
            dl.addRectFilled(x, y, x + w, y + h, alphaOf(accent, 0.16f * on), 7 * u);
            dl.addRectFilled(x, y + 5 * u, x + 3 * u, y + h - 5 * u, alphaOf(accent, on), 2 * u);
        }
        float swW = 32 * u, swH = 16 * u;
        boolean fav = GuiStyleModule.isFavorite(m);
        dl.addText(ImGui.getFont(), (int) ImGui.getFontSize(), x + 12 * u, y + (h - ImGui.getFontSize()) / 2, lerp(lerp(MUTED, TEXT, hv), 0xFFFFFFFF, on), clip(m.name(), w - swW - (fav ? 46 : 32) * u));
        if (fav) {
            star(dl, x + w - swW - 22 * u, y + h / 2, 4.5f * u, accent);
        }
        if (m.isAction()) {
            chevron(dl, x + w - 14 * u, y + h / 2, 4 * u, lerp(MUTED, TEXT, hv));
        } else {
            toggleSwitch(dl, x + w - swW - 8 * u, y + (h - swH) / 2, swW, swH, on);
        }
        if (!passive) {
            if (clicked) {
                if (m.isAction()) {
                    m.onClick();
                } else {
                    m.toggle();
                }
            }
            if (hovered && ImGui.isItemClicked(1)) {
                open(renderer, m);
            }
            if (hovered && ImGui.isItemClicked(2)) {
                GuiStyleModule.toggleFavorite(m);
            }
        }
        if (hovered) {
            String d = m.description();
            ImGui.setTooltip((d == null || d.isBlank() ? "" : d + "\n") + "Right-click: settings  |  Middle-click: favorite");
        }
        ImGui.popID();
    }

    // ---- style E: Rail Groups (Goobaa layout) ----
    // One window; the left rail lists the categories in groups of three (icon with its name under it, groups
    // separated by a line), the right side shows the active category as three tile columns.

    private static void rail(Object renderer, float sw, float sh) {
        float w = Math.min(sw - 40 * u, 900 * u), h = Math.min(sh - 120 * u, 540 * u);
        float x = (sw - w) / 2, y = Math.max(20 * u, (sh - 70 * u - h) / 2);
        if (!begin("##gs_rail", x, y, w, h)) {
            endWin();
            return;
        }
        ImDrawList dl = ImGui.getWindowDrawList();
        float railW = 78 * u, rnd = 16 * u;
        shadow(x, y, w, h, rnd);
        dl.addRectFilled(x, y, x + w, y + h, GlassLook.fill(WIN), rnd);
        dl.addRectFilled(x, y, x + railW, y + h, GlassLook.fill(RAIL), rnd, imgui.flag.ImDrawFlags.RoundCornersLeft);
        GlassLook.finish(dl, x, y, x + w, y + h, rnd, 0);
        dl.addLine(x + railW, y, x + railW, y + h, LINE);
        laurelMark(dl, x + railW / 2, y + 28 * u);
        List<String> ids = new ArrayList<>();
        List<ModuleCategory> cats = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (ModuleCategory c : categories()) {
            ids.add(c.name());
            cats.add(c);
            labels.add(c.displayName());
        }
        ids.add(FAV);
        cats.add(null);
        labels.add("Favorites");
        if (GuiStyleModule.clientTab() && hasClient()) {
            ids.add(CLIENT);
            cats.add(clientCategory());
            labels.add("Client");
        }
        int n = ids.size(), groups = (n + 2) / 3;
        float groupGap = 14 * u, top = y + 60 * u;
        float itemH = Math.min(58 * u, (h - 72 * u - (groups - 1) * groupGap) / n);
        float iy = top;
        for (int i = 0; i < n; i++) {
            if (i > 0 && i % 3 == 0) {
                dl.addLine(x + 16 * u, iy + groupGap / 2 - 2 * u, x + railW - 16 * u, iy + groupGap / 2 - 2 * u, LINE);
                iy += groupGap;
            }
            railGroupItem(dl, ids.get(i), cats.get(i), labels.get(i), x, iy, railW, itemH);
            iy += itemH;
        }
        float cx = x + railW + 24 * u, cw = w - railW - 48 * u;
        title(dl, tabTitle(), cx, y + 18 * u);
        int count = current().size();
        String cnt = count + (count == 1 ? " module" : " modules");
        text(dl, ImGuiManager.getInstance().smallFont(), cx + 2 * u, y + 46 * u, MUTED, cnt);
        searchBox(x + w - 22 * u - 220 * u, y + 16 * u, 220 * u);
        dl.addLine(cx, y + 68 * u, cx + cw, y + 68 * u, LINE);
        tiles(renderer, "##gs_rbody", cx - 4 * u, y + 76 * u, cw + 8 * u, h - 84 * u, cw > 640 * u ? 3 : 2);
        endWin();
    }

    private static void railGroupItem(ImDrawList dl, String id, ModuleCategory c, String label, float railX, float y, float railW, float h) {
        boolean sel = id.equals(tab) && SEARCH_BUF.get().isBlank();
        float bx = railX + 8 * u, bw = railW - 16 * u, bh = h - 4 * u;
        ImGui.setCursorScreenPos(bx, y + 2 * u);
        if (ImGui.invisibleButton("##rg" + id, bw, bh) && !passive) {
            select(id);
        }
        boolean hovered = ImGui.isItemHovered() && !passive;
        float hv = anim("rg" + id, hovered), sv = anim("rgs" + id, sel);
        int accent = GuiPalette.accent();
        if (sv > 0.01f) {
            dl.addRectFilled(bx, y + 2 * u, bx + bw, y + 2 * u + bh, alphaOf(accent, 0.20f * sv), 10 * u);
            dl.addRectFilled(railX, y + 10 * u, railX + 3 * u, y + h - 10 * u, alphaOf(accent, sv), 2 * u);
        } else if (hv > 0.01f) {
            dl.addRectFilled(bx, y + 2 * u, bx + bw, y + 2 * u + bh, alphaOf(0x1CFFFFFF, hv), 10 * u);
        }
        int col = sel ? 0xFFFFFFFF : lerp(MUTED, TEXT, hv);
        float cy = y + h * 0.40f;
        if (c == null) {
            star(dl, railX + railW / 2, cy, 7.5f * u, col);
        } else {
            icon(dl, c, railX + railW / 2, cy, 9 * u, col);
        }
        ImFont small = ImGuiManager.getInstance().smallFont();
        String l = clipWith(small, label, railW - 10 * u);
        float scale = small == null ? 1.0f : small.getFontSize() / Math.max(1.0f, ImGui.getFontSize());
        text(dl, small, railX + (railW - ImGui.calcTextSizeX(l) * scale) / 2, y + h * 0.66f, col, l);
    }

    // ---- style F: Workspace (Larp layout) ----
    // One window with a text navigation on the left (FEATURES: categories, OTHERS: favourites and client settings)
    // and a single module list with a pill search bar; the footer carries the click hints of the original.

    private static void workspace(Object renderer, float sw, float sh) {
        float w = Math.min(sw - 50 * u, 1000 * u), h = Math.min(sh - 110 * u, 580 * u);
        float x = (sw - w) / 2, y = Math.max(20 * u, (sh - 70 * u - h) / 2);
        if (!begin("##gs_work", x, y, w, h)) {
            endWin();
            return;
        }
        ImDrawList dl = ImGui.getWindowDrawList();
        float nav = 210 * u, rnd = 16 * u;
        shadow(x, y, w, h, rnd);
        dl.addRectFilled(x, y, x + w, y + h, GlassLook.fill(WIN), rnd);
        dl.addRectFilled(x, y, x + nav, y + h, GlassLook.fill(RAIL), rnd, imgui.flag.ImDrawFlags.RoundCornersLeft);
        GlassLook.finish(dl, x, y, x + w, y + h, rnd, 0);
        dl.addLine(x + nav, y, x + nav, y + h, LINE);
        if (!logo(dl, "caesar_wordmark", x + 16 * u, y + 14 * u, nav - 32 * u, 36 * u)) {
            text(dl, ImGuiManager.getInstance().titleFont(), x + 18 * u, y + 20 * u, TEXT, "CAESAR");
        }
        float ny = y + 66 * u;
        ny = navLabel(dl, "FEATURES", x + 20 * u, ny);
        for (ModuleCategory c : categories()) {
            ny = navRow(dl, c.name(), c, c.displayName(), x + 10 * u, ny, nav - 20 * u);
        }
        ny = navLabel(dl, "OTHERS", x + 20 * u, ny + 10 * u);
        ny = navRow(dl, FAV, null, "Favorites", x + 10 * u, ny, nav - 20 * u);
        if (GuiStyleModule.clientTab() && hasClient()) {
            navRow(dl, CLIENT, clientCategory(), "Client Settings", x + 10 * u, ny, nav - 20 * u);
        }
        float cx = x + nav + 22 * u, cw = w - nav - 44 * u;
        title(dl, tabTitle(), cx, y + 20 * u);
        float pill = Math.min(280 * u, cw * 0.5f);
        searchBox(x + w - 22 * u - pill, y + 18 * u, pill);
        dl.addLine(cx, y + 62 * u, cx + cw, y + 62 * u, LINE);
        rows(renderer, "##gs_wbody", cx - 4 * u, y + 68 * u, cw + 8 * u, h - 68 * u - 36 * u);
        text(dl, ImGuiManager.getInstance().smallFont(), cx, y + h - 26 * u, MUTED,
            "Left click toggles  |  Right click opens settings  |  Middle click stars");
        endWin();
    }

    private static float navLabel(ImDrawList dl, String label, float x, float y) {
        text(dl, ImGuiManager.getInstance().smallFont(), x, y, 0xFF6E6868, label);
        return y + 22 * u;
    }

    private static float navRow(ImDrawList dl, String id, ModuleCategory c, String label, float x, float y, float w) {
        float h = 32 * u;
        boolean sel = id.equals(tab) && SEARCH_BUF.get().isBlank();
        ImGui.setCursorScreenPos(x, y);
        if (ImGui.invisibleButton("##nav" + id, w, h) && !passive) {
            select(id);
        }
        float hv = anim("nav" + id, ImGui.isItemHovered() && !passive), sv = anim("navs" + id, sel);
        int accent = GuiPalette.accent();
        if (sv > 0.01f) {
            dl.addRectFilled(x, y, x + w, y + h, alphaOf(accent, 0.18f * sv), 8 * u);
            dl.addRectFilled(x, y + 7 * u, x + 3 * u, y + h - 7 * u, alphaOf(accent, sv), 2 * u);
        } else if (hv > 0.01f) {
            dl.addRectFilled(x, y, x + w, y + h, alphaOf(0x16FFFFFF, hv), 8 * u);
        }
        int col = sel ? 0xFFFFFFFF : lerp(MUTED, TEXT, hv);
        if (c == null) {
            star(dl, x + 20 * u, y + h / 2, 6.5f * u, col);
        } else {
            icon(dl, c, x + 20 * u, y + h / 2, 8 * u, col);
        }
        dl.addText(ImGui.getFont(), (int) ImGui.getFontSize(), x + 40 * u, y + (h - ImGui.getFontSize()) / 2, col, label);
        return y + h + 3 * u;
    }

    // ---- module lists ----

    private static void tiles(Object renderer, String id, float x, float y, float w, float h, int cols) {
        List<ClientModule> mods = current();
        ImGui.setCursorScreenPos(x, y);
        boolean shown = ImGui.beginChild(id, w, Math.max(1, h), false, ImGuiWindowFlags.NoBackground);
        MenuAnimationModule.beginWindow(MenuAnimationModule.current(), x, y, w, Math.max(1, h), true);
        if (shown) {
            ImDrawList dl = ImGui.getWindowDrawList();
            boolean desc = GuiStyleModule.descriptions();
            float gap = 10 * u, tw = (w - 8 * u - gap * (cols - 1)) / cols, th = (desc ? 62 : 44) * u;
            float ox = ImGui.getWindowPosX() + 4 * u, oy = ImGui.getCursorScreenPosY() + 4 * u;
            if (mods.isEmpty()) {
                text(dl, null, ox + 6 * u, oy + 10 * u, MUTED, emptyText());
            }
            float rowY = oy;
            for (int start = 0; start < mods.size(); start += cols) {
                ClientModule open = null;
                for (int i = start; i < Math.min(mods.size(), start + cols); i++) {
                    ClientModule m = mods.get(i);
                    tile(renderer, dl, m, ox + (i - start) * (tw + gap), rowY, tw, th, desc);
                    if (m.id().equals(expanded)) {
                        open = m;
                    }
                }
                rowY += th + gap;
                if (open != null) {
                    rowY += inline(renderer, open, ox, rowY, w - 8 * u) + gap;
                }
            }
            ImGui.setCursorScreenPos(ox, rowY);
            ImGui.dummy(1, 8 * u);
            dimChild();
        }
        MenuAnimationModule.endWindow();
        ImGui.endChild();
    }

    private static void tile(Object renderer, ImDrawList dl, ClientModule m, float x, float y, float w, float h, boolean desc) {
        ImGui.pushID(m.id());
        ImGui.setCursorScreenPos(x, y);
        boolean clicked = ImGui.invisibleButton("##tile", w, h);
        boolean hovered = ImGui.isItemHovered() && !passive;
        boolean right = hovered && ImGui.isItemClicked(1);
        float hv = anim("t" + m.id(), hovered), on = anim("o" + m.id(), m.isEnabled());
        float r = 10 * u;
        dl.addRectFilled(x, y, x + w, y + h, GlassLook.tile(lerp(CARD, CARD_HOVER, hv), hv), r);
        if (GlassLook.on()) {
            dl.addRect(x, y, x + w, y + h, 0x1CFFFFFF, r, 0, 1.0f);
        }
        if (on > 0.01f) {
            dl.addRect(x, y, x + w, y + h, alphaOf(GuiPalette.accent(), on), r, 0, 1.5f * u);
        }
        float sx = 46 * u;
        String name = clip(m.name(), w - 28 * u - sx - 22 * u);
        dl.addText(ImGui.getFont(), (int) ImGui.getFontSize(), x + 14 * u, y + (desc ? 12 * u : (h - ImGui.getFontSize()) / 2), TEXT, name);
        if (desc) {
            ImFont small = ImGuiManager.getInstance().smallFont();
            String d = m.description() == null ? "" : m.description();
            text(dl, small, x + 14 * u, y + 36 * u, MUTED, clipWith(small, d, w - 28 * u - sx));
        }
        // star (favourite) shows on hover or when set
        boolean fav = GuiStyleModule.isFavorite(m);
        float stx = x + w - 14 * u - sx - 18 * u, sty = y + (desc ? 20 * u : h / 2);
        boolean starHover = hovered && Math.abs(ImGui.getMousePosX() - stx) < 9 * u && Math.abs(ImGui.getMousePosY() - sty) < 9 * u;
        if (fav || hovered) {
            star(dl, stx, sty, 6 * u, fav ? GuiPalette.accent() : starHover ? TEXT : FAINT);
        }
        float swY = desc ? y + 10 * u : y + (h - 22 * u) / 2;
        if (m.isAction()) {
            chevron(dl, x + w - 22 * u, swY + 11 * u, 4.5f * u, lerp(MUTED, TEXT, hv));
        } else {
            toggleSwitch(dl, x + w - 14 * u - sx, swY, sx, 22 * u, on);
        }
        if (clicked && !passive) {
            if (starHover) {
                GuiStyleModule.toggleFavorite(m);
            } else if (m.isAction()) {
                m.onClick();
            } else {
                m.toggle();
            }
        }
        if (right && !passive) {
            open(renderer, m);
        }
        if (hovered && !starHover && ImGui.isMouseDown(0) == false && desc == false && m.description() != null && !m.description().isBlank()) {
            ImGui.setTooltip(m.description());
        }
        ImGui.popID();
    }

    private static void rows(Object renderer, String id, float x, float y, float w, float h) {
        List<ClientModule> mods = current();
        ImGui.setCursorScreenPos(x, y);
        boolean shown = ImGui.beginChild(id, w, Math.max(1, h), false, ImGuiWindowFlags.NoBackground);
        MenuAnimationModule.beginWindow(MenuAnimationModule.current(), x, y, w, Math.max(1, h), true);
        if (shown) {
            ImDrawList dl = ImGui.getWindowDrawList();
            float rh = 34 * u, ox = ImGui.getWindowPosX() + 2 * u, oy = ImGui.getCursorScreenPosY(), rw = w - 4 * u;
            if (mods.isEmpty()) {
                text(dl, null, ox + 10 * u, oy + 10 * u, MUTED, emptyText());
            }
            float ry = oy;
            for (int i = 0; i < mods.size(); i++) {
                ClientModule m = mods.get(i);
                ImGui.pushID(m.id());
                ImGui.setCursorScreenPos(ox, ry);
                boolean clicked = ImGui.invisibleButton("##row", rw, rh);
                boolean hovered = ImGui.isItemHovered() && !passive;
                float hv = anim("r" + m.id(), hovered), on = anim("o" + m.id(), m.isEnabled());
                if (hv > 0.01f) {
                    dl.addRectFilled(ox, ry, ox + rw, ry + rh, alphaOf(0x14FFFFFF, hv), 8 * u);
                }
                dl.addText(ImGui.getFont(), (int) ImGui.getFontSize(), ox + 12 * u, ry + (rh - ImGui.getFontSize()) / 2, lerp(lerp(MUTED, TEXT, hv), 0xFFFFFFFF, on), clip(m.name(), rw - 90 * u));
                if (GuiStyleModule.isFavorite(m)) {
                    star(dl, ox + rw - 70 * u, ry + rh / 2, 5 * u, GuiPalette.accent());
                }
                if (m.isAction()) {
                    chevron(dl, ox + rw - 18 * u, ry + rh / 2, 4.5f * u, lerp(MUTED, TEXT, hv));
                } else {
                    toggleSwitch(dl, ox + rw - 52 * u, ry + (rh - 20 * u) / 2, 40 * u, 20 * u, on);
                }
                if (clicked && !passive) {
                    if (ImGui.getIO().getKeyShift()) {
                        GuiStyleModule.toggleFavorite(m);
                    } else if (m.isAction()) {
                        m.onClick();
                    } else {
                        m.toggle();
                    }
                }
                if (hovered && ImGui.isItemClicked(1)) {
                    open(renderer, m);
                }
                if (hovered && ImGui.isItemClicked(2)) {
                    GuiStyleModule.toggleFavorite(m);
                }
                if (hovered) {
                    String d = m.description();
                    ImGui.setTooltip((d == null || d.isBlank() ? "" : d + "\n") + "Right-click: settings  |  Shift- or middle-click: favorite");
                }
                ImGui.popID();
                ry += rh + 4 * u;
                if (m.id().equals(expanded)) {
                    ry += inline(renderer, m, ox, ry, rw) + 4 * u;
                }
            }
            ImGui.setCursorScreenPos(ox, ry);
            ImGui.dummy(1, 6 * u);
            dimChild();
        }
        MenuAnimationModule.endWindow();
        ImGui.endChild();
    }

    // ---- settings folded out under a module ----

    private static String expanded;
    private static final Map<String, Float> INLINE_H = new HashMap<>();

    /**
     * Draws the settings, keybind and config actions of a module under its row, at screen (x, y) inside the current
     * child window, with the client's own setting rows. Returns the height used.
     */
    private static float inline(Object renderer, ClientModule m, float x, float y, float w) {
        GuiCalls g = new GuiCalls(renderer);
        ImDrawList dl = ImGui.getWindowDrawList();
        float wx = ImGui.getWindowPosX(), wy = ImGui.getWindowPosY() - ImGui.getScrollY();
        float pad = 14 * u, lx = x - ImGui.getWindowPosX() + pad, lw = w - pad * 2;
        float open = anim("in" + m.id(), true);
        dl.channelsSplit(2);
        dl.channelsSetCurrent(1);
        ImGui.pushID("inline_" + m.id());
        ImGui.setCursorPos(lx, y - wy - 2 * u);
        boolean any = false;
        for (net.anubis.client.module.setting.Setting s : SettingOrder.own(m.settings())) {
            if (!s.isVisible()) {
                continue;
            }
            if (!any) {
                g.sectionLabel("Settings", lx);
                any = true;
            }
            ImGui.pushID(s.id());
            g.renderSetting(m, s, lx, lw);
            ImGui.popID();
        }
        if (!any) {
            ImGui.setCursorPosY(ImGui.getCursorPosY() + 8 * u);
            ImGui.setCursorPosX(lx);
            ImGui.textDisabled("This module has no settings.");
        }
        g.sectionLabel("Keybind", lx);
        g.keybindRow(m, lx, lw);
        if (m.inConfigs()) {
            g.sectionLabel("Config", lx);
            g.configActions(m, lx, lw);
        }
        SettingOrder.draw(g, m, lx, lw);
        float end = ImGui.getCursorPosY() + wy + 10 * u;
        ImGui.popID();
        float h = Math.max(30 * u, end - y);
        INLINE_H.put(m.id(), h);
        dl.channelsSetCurrent(0);
        int accent = GuiPalette.accent();
        dl.addRectFilled(x, y - 4 * u, x + w, y + h, alphaOf(0xFF000000 | (CARD & 0xFFFFFF), 0.92f * open), 10 * u);
        dl.addRect(x, y - 4 * u, x + w, y + h, alphaOf(accent, 0.45f * open), 10 * u, 0, Math.max(1, u));
        dl.channelsMerge();
        return h;
    }

    // ---- data ----

    static List<ModuleCategory> categories() {
        List<ModuleCategory> out = new ArrayList<>();
        boolean split = GuiStyleModule.clientTab();
        for (ModuleCategory c : ModuleCategory.values()) {
            if (split && "CLIENT".equals(c.name())) {
                continue;
            }
            if (!PanelView.inCategory(c).isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }

    static ModuleCategory clientCategory() {
        for (ModuleCategory c : ModuleCategory.values()) {
            if ("CLIENT".equals(c.name())) {
                return c;
            }
        }
        return null;
    }

    static boolean hasClient() {
        ModuleCategory c = clientCategory();
        return c != null && !PanelView.inCategory(c).isEmpty();
    }

    private static String firstCategory() {
        List<ModuleCategory> cs = categories();
        return cs.isEmpty() ? FAV : cs.get(0).name();
    }

    static List<ClientModule> current() {
        String q = SEARCH_BUF.get().trim().toLowerCase(Locale.ROOT);
        if (!q.isEmpty()) {
            List<ClientModule> out = new ArrayList<>();
            for (ClientModule m : PanelView.all()) {
                if (m.name().toLowerCase(Locale.ROOT).contains(q) || (m.description() != null && m.description().toLowerCase(Locale.ROOT).contains(q))) {
                    out.add(m);
                }
            }
            out.sort((a, b) -> Integer.compare(score(a, q), score(b, q)));
            return out;
        }
        if (FAV.equals(tab)) {
            List<ClientModule> out = new ArrayList<>();
            for (ClientModule m : PanelView.all()) {
                if (GuiStyleModule.isFavorite(m)) {
                    out.add(m);
                }
            }
            return out;
        }
        if (CLIENT.equals(tab)) {
            ModuleCategory c = clientCategory();
            return c == null ? List.of() : PanelView.inCategory(c);
        }
        for (ModuleCategory c : ModuleCategory.values()) {
            if (c.name().equals(tab)) {
                return PanelView.inCategory(c);
            }
        }
        tab = firstCategory();
        return FAV.equals(tab) ? List.of() : current();
    }

    private static int score(ClientModule m, String q) {
        String n = m.name().toLowerCase(Locale.ROOT);
        return n.startsWith(q) ? 0 : n.contains(q) ? 1 : 2;
    }

    static String tabTitle() {
        if (!SEARCH_BUF.get().isBlank()) {
            return "Search";
        }
        if (FAV.equals(tab)) {
            return "Favorites";
        }
        if (CLIENT.equals(tab)) {
            return "Client Settings";
        }
        for (ModuleCategory c : ModuleCategory.values()) {
            if (c.name().equals(tab)) {
                return c.displayName();
            }
        }
        return "";
    }

    static String emptyText() {
        if (!SEARCH_BUF.get().isBlank()) {
            return "No module matches \"" + SEARCH_BUF.get().trim() + "\".";
        }
        return FAV.equals(tab) ? "No favorites yet: click the star on a module to pin it here." : "Nothing here.";
    }

    static void select(String id) {
        tab = id;
        SEARCH_BUF.set("");
        GuiStyleModule.rememberTab(id);
    }

    // ---- widgets ----

    static boolean begin(String id, float x, float y, float w, float h) {
        // asked every frame, also behind a card, so closing a card does not count as opening the menu again
        float[] fly = MenuAnimationModule.offset(id, winIndex++);
        if (passive) {
            id = id + "_behind"; // created after the card, so ImGui keeps it below the card
        }
        ImGui.setNextWindowPos(x, y);
        ImGui.setNextWindowSize(w, h);
        int flags = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse | ImGuiWindowFlags.NoBringToFrontOnFocus;
        if (passive) {
            flags |= ImGuiWindowFlags.NoInputs;
        }
        boolean open = ImGui.begin(id, flags);
        MenuAnimationModule.beginWindow(open && !passive && !ownMotion ? fly : null, x, y, w, h, true);
        try {
            // keep the style windows at the back so the module settings card (and every popup) is always on top,
            // whatever order the client created its windows in
            imgui.internal.ImGui.bringWindowToDisplayBack(imgui.internal.ImGui.getCurrentWindow());
        } catch (Throwable ignored) {
            // older imgui binding without the internal API
        }
        return open;
    }

    static void dimChild() {
        if (passive) {
            float x = ImGui.getWindowPosX(), y = ImGui.getWindowPosY();
            ImGui.getWindowDrawList().addRectFilled(x, y, x + ImGui.getWindowWidth(), y + ImGui.getWindowHeight(), 0x70000000);
        }
    }

    /** Ends a style window; behind an open settings card it is dimmed like the rest of the screen. */
    static void endWin() {
        if (passive) {
            float x = ImGui.getWindowPosX(), y = ImGui.getWindowPosY();
            ImGui.getWindowDrawList().addRectFilled(x, y, x + ImGui.getWindowWidth(), y + ImGui.getWindowHeight(), 0x70000000, ownMotion ? 0 : 14 * u);
        }
        MenuAnimationModule.endWindow();
        ImGui.end();
    }

    private static void railButton(ImDrawList dl, String id, ModuleCategory c, String glyph, float x, float y, float s, String tip) {
        boolean sel = id.equals(tab) && SEARCH_BUF.get().isBlank();
        ImGui.setCursorScreenPos(x, y);
        if (ImGui.invisibleButton("##rail" + id, s, s) && !passive) {
            select(id);
        }
        boolean hovered = ImGui.isItemHovered() && !passive;
        float hv = anim("rail" + id, hovered), sv = anim("rails" + id, sel);
        if (sv > 0.01f) {
            dl.addRectFilled(x, y, x + s, y + s, alphaOf(GuiPalette.accent(), 0.9f * sv), 10 * u);
        } else if (hv > 0.01f) {
            dl.addRectFilled(x, y, x + s, y + s, alphaOf(0x1CFFFFFF, hv), 10 * u);
        }
        int col = sel ? 0xFFFFFFFF : lerp(MUTED, TEXT, hv);
        if (glyph != null) {
            star(dl, x + s / 2, y + s / 2, 7.5f * u, col);
        } else {
            icon(dl, c, x + s / 2, y + s / 2, 9 * u, col);
        }
        if (hovered) {
            ImGui.setTooltip(tip);
        }
    }

    private static float sideLabel(ImDrawList dl, String label, float y) {
        text(dl, ImGuiManager.getInstance().smallFont(), 20 * u, y, 0xFF6E6868, label);
        return y + 22 * u;
    }

    private static float sideRow(ImDrawList dl, String id, ModuleCategory c, String label, int count, float side, float y) {
        float x = 10 * u, w = side - 20 * u, h = 32 * u;
        boolean sel = id.equals(tab) && SEARCH_BUF.get().isBlank();
        ImGui.setCursorScreenPos(x, y);
        if (ImGui.invisibleButton("##side" + id, w, h) && !passive) {
            select(id);
        }
        float hv = anim("side" + id, ImGui.isItemHovered() && !passive), sv = anim("sides" + id, sel);
        if (sv > 0.01f) {
            dl.addRectFilled(x, y, x + w, y + h, alphaOf(GuiPalette.accent(), 0.85f * sv), 8 * u);
        } else if (hv > 0.01f) {
            dl.addRectFilled(x, y, x + w, y + h, alphaOf(0x16FFFFFF, hv), 8 * u);
        }
        int col = sel ? 0xFFFFFFFF : lerp(MUTED, TEXT, hv);
        if (c == null) {
            star(dl, x + 18 * u, y + h / 2, 6.5f * u, col);
        } else {
            icon(dl, c, x + 18 * u, y + h / 2, 8 * u, col);
        }
        dl.addText(ImGui.getFont(), (int) ImGui.getFontSize(), x + 38 * u, y + (h - ImGui.getFontSize()) / 2, col, label);
        String n = String.valueOf(count);
        ImFont small = ImGuiManager.getInstance().smallFont();
        text(dl, small, x + w - 10 * u - ImGui.calcTextSizeX(n) * 0.85f, y + (h - ImGui.getFontSize() * 0.85f) / 2, sel ? 0xD0FFFFFF : 0xFF6E6868, n);
        return y + h + 3 * u;
    }

    private static void searchBox(float x, float y, float w) {
        ImDrawList dl = ImGui.getWindowDrawList();
        float h = 28 * u;
        dl.addRectFilled(x, y, x + w, y + h, 0xFF0B0909, h / 2);
        dl.addRect(x, y, x + w, y + h, ImGui.isWindowFocused() && ImGui.isAnyItemActive() ? alphaOf(GuiPalette.accent(), 0.8f) : LINE, h / 2);
        float r = 5 * u, mx = x + 14 * u, my = y + h / 2 - 1 * u;
        dl.addCircle(mx, my, r, MUTED, 12, 1.5f * u);
        dl.addLine(mx + r * 0.7f, my + r * 0.7f, mx + r * 1.5f, my + r * 1.5f, MUTED, 1.5f * u);
        ImGui.setCursorScreenPos(x + 26 * u, y + (h - ImGui.getFrameHeight()) / 2);
        ImGui.pushItemWidth(w - 34 * u);
        ImGui.pushStyleColor(imgui.flag.ImGuiCol.FrameBg, 0);
        ImGui.inputTextWithHint("##gs_search", "Search modules", SEARCH_BUF);
        ImGui.popStyleColor();
        ImGui.popItemWidth();
    }

    private static void title(ImDrawList dl, String t, float x, float y) {
        ImFont f = ImGuiManager.getInstance().titleFont();
        text(dl, f, x, y, TEXT, t);
    }

    private static void text(ImDrawList dl, ImFont f, float x, float y, int col, String t) {
        if (f == null) {
            dl.addText(x, y, col, t);
        } else {
            dl.addText(f, (int) f.getFontSize(), x, y, col, t);
        }
    }

    private static void toggleSwitch(ImDrawList dl, float x, float y, float w, float h, float on) {
        int track = lerp(0xFF3A3334, GuiPalette.accent() | 0xFF000000, on);
        dl.addRectFilled(x, y, x + w, y + h, track, h / 2);
        float r = h / 2 - 3 * u, kx = x + h / 2 + (w - h) * on;
        dl.addCircleFilled(kx, y + h / 2, r, 0xFFFFFFFF, 20);
    }

    private static void chevron(ImDrawList dl, float x, float y, float s, int col) {
        dl.addLine(x - s / 2, y - s, x + s / 2, y, col, 1.6f * u);
        dl.addLine(x + s / 2, y, x - s / 2, y + s, col, 1.6f * u);
    }

    static void star(ImDrawList dl, float cx, float cy, float r, int col) {
        float[] px = new float[10], py = new float[10];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? r : r * 0.45f;
            px[i] = cx + (float) Math.cos(a) * rr;
            py[i] = cy + (float) Math.sin(a) * rr;
        }
        for (int i = 0; i < 10; i += 2) {
            dl.addTriangleFilled(cx, cy, px[i], py[i], px[(i + 1) % 10], py[(i + 1) % 10], col);
            dl.addTriangleFilled(cx, cy, px[(i + 9) % 10], py[(i + 9) % 10], px[i], py[i], col);
        }
    }

    private static final Map<String, net.anubis.client.gui.ThemeImages.Texture> LOGOS = new HashMap<>();

    // Draws a bundled Caesar logo (assets/caesar/textures/gui/<name>.png) fitted into the box, centred.
    static boolean logo(ImDrawList dl, String name, float x, float y, float w, float h) {
        net.anubis.client.gui.ThemeImages.Texture t = LOGOS.get(name);
        if (t == null && !LOGOS.containsKey(name)) {
            try (java.io.InputStream in = GuiStyles.class.getResourceAsStream("/assets/caesar/textures/gui/" + name + ".png")) {
                t = in == null ? null : net.anubis.client.gui.ThemeImages.decode(in.readAllBytes(), "logo " + name, false);
            } catch (Throwable ignored) {
                t = null;
            }
            LOGOS.put(name, t);
        }
        if (t == null) {
            return false;
        }
        float scale = Math.min(w / t.width(), h / t.height());
        float dw = t.width() * scale, dh = t.height() * scale;
        float ix = x + (w - dw) / 2, iy = y + (h - dh) / 2;
        dl.addImage(t.id(), ix, iy, ix + dw, iy + dh);
        return true;
    }

    private static void laurelMark(ImDrawList dl, float cx, float cy) {
        float s = 30 * u;
        if (logo(dl, "caesar_mark", cx - s / 2, cy - s / 2, s, s)) {
            return;
        }
        int col = GuiPalette.accent() | 0xFF000000;
        float r = 11 * u;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 5; i++) {
                double a = Math.PI / 2 + side * (0.5 + i * 0.42);
                float lx = cx + (float) Math.cos(a) * r, ly = cy + (float) Math.sin(a) * r;
                dl.addCircleFilled(lx, ly, 2.4f * u, col, 8);
            }
        }
        dl.addText(cx - ImGui.calcTextSizeX("C") / 2, cy - ImGui.getFontSize() / 2, 0xFFFFFFFF, "C");
    }

    private static void shadow(float x, float y, float w, float h, float r) {
        if (passive || GlassLook.real()) {
            return;
        }
        ImDrawList dl = ImGui.getBackgroundDrawList();
        for (int i = 1; i <= 4; i++) {
            float g = 3 * u * i;
            dl.addRectFilled(x - g, y - g + 4 * u, x + w + g, y + h + g + 4 * u, 0x12000000, r + g);
        }
    }

    static void icon(ImDrawList dl, ModuleCategory c, float cx, float cy, float s, int col) {
        if (c == null) {
            return;
        }
        try {
            if (drawIcon == null) {
                for (Method m : findRenderer().getDeclaredMethods()) {
                    if (m.getName().equals("drawCategoryIcon") && m.getParameterCount() == 6) {
                        m.setAccessible(true);
                        drawIcon = m;
                    }
                }
            }
            if (drawIcon != null) {
                drawIcon.invoke(null, dl, c, cx, cy, s, col);
                return;
            }
        } catch (Throwable ignored) {
        }
        String l = c.displayName().substring(0, 1);
        dl.addText(cx - ImGui.calcTextSizeX(l) / 2, cy - ImGui.getFontSize() / 2, col, l);
    }

    private static Class<?> rendererClass;

    private static Class<?> findRenderer() {
        return rendererClass;
    }

    /** Right-click on a module: its settings fold out under it (the pop-up card is not used by these styles any more). */
    private static void open(Object renderer, ClientModule m) {
        expanded = m.id().equals(expanded) ? null : m.id();
    }

    /** The client's own pop-up settings card (kept for reference, not used). */
    private static void openCard(Object renderer, ClientModule m) {
        try {
            if (openSettings == null) {
                for (Method x : renderer.getClass().getDeclaredMethods()) {
                    if (x.getName().equals("openSettings") && x.getParameterCount() == 1) {
                        x.setAccessible(true);
                        openSettings = x;
                    }
                }
            }
            openSettings.invoke(renderer, m);
        } catch (Throwable ignored) {
        }
    }

    /** Remembered by the mixin so the category icons can be borrowed from the menu itself. */
    public static void renderer(Class<?> c) {
        rendererClass = c;
    }

    // ---- helpers ----

    private static float anim(String key, boolean target) {
        float dt = Math.min(0.1f, Math.max(0.001f, ImGui.getIO().getDeltaTime()));
        float v = ANIM.getOrDefault(key, target ? 1.0f : 0.0f);
        v += ((target ? 1.0f : 0.0f) - v) * Math.min(1.0f, dt * 14.0f);
        if (Math.abs(v - (target ? 1 : 0)) < 0.002f) {
            v = target ? 1 : 0;
        }
        ANIM.put(key, v);
        return v;
    }

    private static String clip(String s, float w) {
        return clipWith(null, s, w);
    }

    private static String clipWith(ImFont f, String s, float w) {
        float scale = f == null ? 1.0f : f.getFontSize() / Math.max(1.0f, ImGui.getFontSize());
        if (ImGui.calcTextSizeX(s) * scale <= w) {
            return s;
        }
        String e = "...";
        int n = s.length();
        while (n > 0 && ImGui.calcTextSizeX(s.substring(0, n) + e) * scale > w) {
            n--;
        }
        return s.substring(0, n) + e;
    }

    static int alphaOf(int abgr, float a) {
        int al = Math.round(((abgr >>> 24) & 0xFF) * Math.max(0, Math.min(1, a)));
        return (abgr & 0x00FFFFFF) | (al << 24);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = 0;
        for (int sh = 0; sh < 32; sh += 8) {
            int ca = (a >>> sh) & 0xFF, cb = (b >>> sh) & 0xFF;
            r |= (Math.round(ca + (cb - ca) * t) & 0xFF) << sh;
        }
        return r;
    }
}
