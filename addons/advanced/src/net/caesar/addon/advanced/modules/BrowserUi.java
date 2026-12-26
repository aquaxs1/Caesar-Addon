package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiInputTextFlags;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiMouseCursor;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import java.util.ArrayList;
import java.util.List;

/** Small parts all windows of the browser share: glass sheets, round buttons, rows, the icon of a site. */
final class BrowserUi {
    /** Colours for sites whose icon is not known yet: top, bottom. */
    private static final int[][] INKS = {{0xFFFF7A6B, 0xFFC0263C}, {0xFFFFB35C, 0xFFD9622B}, {0xFF6FD3A8, 0xFF1E8A6A}, {0xFF6EB6FF, 0xFF2B5FD0}, {0xFFB79BFF, 0xFF6B45D6},
        {0xFFFF8FC0, 0xFFC03A86}, {0xFF7FD9E8, 0xFF217F9E}};
    /** Boxes of open sheets this frame (x, y, w, h); the page below gets no mouse there. */
    private static List<float[]> covers = new ArrayList<>(), growing = new ArrayList<>();

    static float z = 1;
    /** 1 while a web page lies below: white pages need darker glass than our own backgrounds. */
    static float dark;

    private BrowserUi() {
    }

    static void frame(float unit) {
        z = unit;
        covers = growing;
        growing = new ArrayList<>();
    }

    /** All sheets are drawn: from now on they count. */
    static void done() {
        covers = growing;
    }

    static boolean covered(float x, float y) {
        for (float[] c : covers) {
            if (x >= c[0] && y >= c[1] && x < c[0] + c[2] && y < c[1] + c[3]) {
                return true;
            }
        }
        return false;
    }

    static void cover(float x, float y, float w, float h) {
        growing.add(new float[]{x, y, w, h});
    }

    // ---- sheets ----

    /** Window of glass; end() in any case. */
    static boolean begin(String id, float x, float y, float w, float h, float r, float a) {
        return begin(id, x, y, w, h, r, a, 0);
    }

    /** Same without taking the keyboard from a field, always on top; for lists below a field and for notes. */
    static boolean quiet(String id, float x, float y, float w, float h, float r, float a, boolean mouse) {
        boolean open = begin(id, x, y, w, h, r, a, ImGuiWindowFlags.NoFocusOnAppearing | (mouse ? 0 : ImGuiWindowFlags.NoInputs));
        imgui.internal.ImGui.bringWindowToDisplayFront(imgui.internal.ImGui.getCurrentWindow());
        return open;
    }

    private static boolean begin(String id, float x, float y, float w, float h, float r, float a, int more) {
        ImGui.setNextWindowPos(x, y);
        ImGui.setNextWindowSize(w, h);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.pushStyleVar(ImGuiStyleVar.WindowMinSize, 1, 1);
        boolean open = ImGui.begin(id, ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoScrollWithMouse | ImGuiWindowFlags.NoNav | more);
        ImGui.popStyleVar(2);
        if ((more & ImGuiWindowFlags.NoInputs) != ImGuiWindowFlags.NoInputs) {
            cover(x, y, w, h);
        }
        if (open && r >= 0) {
            ImDrawList dl = ImGui.getWindowDrawList();
            dl.pushClipRectFullScreen();
            sheet(dl, x, y, w, h, r, a);
            dl.popClipRect();
        }
        return open;
    }

    static void end() {
        ImGui.end();
    }

    static void sheet(ImDrawList dl, float x, float y, float w, float h, float r, float a) {
        Glass.pane(dl, x, y, w, h, r).tint(LiquidPanel.smoke(GuiStyles.lerp(0xA6141620, 0xC8101219, dark)), LiquidPanel.smoke(GuiStyles.lerp(0xBC0B0C12, 0xD808090D, dark))).lens(Math.min(18 * z, h * 0.3f), 36 * z * GuiStyleModule.bend())
            .shadow(30 * z, 0.46f, 9 * z).alpha(a).draw();
    }

    // ---- text ----

    static int white(float a) {
        return SoftUi.fade(0xFFFFFFFF, Math.max(0, Math.min(1, a)));
    }

    /** Text whose middle is at cy. */
    static void text(ImDrawList dl, String s, boolean bold, float x, float cy, float em, int argb) {
        SoftUi.text(dl, s, bold, x, cy + em * 0.36f, em, argb);
    }

    static void centered(ImDrawList dl, String s, boolean bold, float cx, float cy, float em, int argb) {
        text(dl, s, bold, cx - SoftUi.width(s, bold, em) / 2, cy, em, argb);
    }

    // ---- letters ----

    /** Text field without a box of its own; true when Enter was pressed. The caller draws what lies around it. */
    static boolean input(String id, String hint, ImString text, float x, float y, float w, float h, float em, float a, boolean grab) {
        ImFont f = SoftUi.font(false, Math.round(em * SoftUi.LINE));
        ImGui.pushFont(f);
        ImGui.pushStyleColor(ImGuiCol.FrameBg, 0);
        ImGui.pushStyleColor(ImGuiCol.Border, 0);
        ImGui.pushStyleColor(ImGuiCol.Text, SoftUi.abgr(white(a)));
        ImGui.pushStyleColor(ImGuiCol.TextDisabled, SoftUi.abgr(SoftUi.fade(0x99EBEBF5, a)));
        ImGui.pushStyleColor(ImGuiCol.TextSelectedBg, SoftUi.abgr(SoftUi.fade(SoftUi.accent(), 0.75f)));
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 0, 0);
        ImGui.setCursorScreenPos(x, Math.round(y + (h - f.getFontSize()) / 2));
        ImGui.setNextItemWidth(Math.max(10, w));
        if (grab) {
            ImGui.setKeyboardFocusHere();
        }
        // not "EnterReturnsTrue": with that flag the Java side sees the letters only after Enter
        ImGui.inputTextWithHint(id, hint, text, ImGuiInputTextFlags.AutoSelectAll);
        boolean enter = ImGui.isItemDeactivated() && (ImGui.isKeyPressed(ImGuiKey.Enter, false) || ImGui.isKeyPressed(ImGuiKey.KeypadEnter, false));
        ImGui.popStyleVar();
        ImGui.popStyleColor(5);
        ImGui.popFont();
        return enter;
    }

    // ---- buttons ----

    private static void hand() {
        ImGui.setMouseCursor(ImGuiMouseCursor.Hand);
    }

    /** Round button with a sign (ModuleIcons); size is its diameter. lit = switched on. */
    static boolean round(ImDrawList dl, String id, String icon, float x, float y, float size, boolean works, boolean lit, float a) {
        ImGui.setCursorScreenPos(x, y);
        boolean hit = ImGui.invisibleButton(id, size, size) && works, over = works && ImGui.isItemHovered();
        float hv = Spring.to("web" + id + "h", over, 0.26f, 0.75f), dip = Spring.to("web" + id + "d", works && ImGui.isItemActive(), 0.2f, 0.6f);
        float on = Spring.to("web" + id + "o", lit, 0.3f, 1), can = Spring.to("web" + id + "c", works, 0.3f, 1);
        int from = dl.getVtxCurrentIdx();
        if (hv > 0.01f || on > 0.01f) {
            Glass.tile(dl, x, y, size, size, size / 2).tint(SoftUi.fade(0x40FFFFFF, Math.max(hv * 0.8f, on)), SoftUi.fade(0x26FFFFFF, Math.max(hv * 0.8f, on)))
                .edge(SoftUi.fade(0x3CFFFFFF, Math.max(hv, on))).mouse(0.4f).alpha(a).draw();
        }
        ModuleIcons.draw(dl, icon, x + size / 2, y + size / 2, size * 0.2f, white((0.26f + 0.5f * can + 0.24f * Math.max(hv, on)) * a), Math.max(1.1f, size * 0.052f));
        SoftUi.zoom(dl, from, x + size / 2, y + size / 2, 1 + 0.06f * hv - 0.12f * dip);
        if (over) {
            hand();
            SoftUi.hover("web" + id);
        }
        if (hit) {
            SoftUi.click();
        }
        return hit;
    }

    /** Pill with a word. strong = in the accent colour. */
    static boolean pill(ImDrawList dl, String id, String label, float x, float y, float w, float h, boolean strong, float a) {
        ImGui.setCursorScreenPos(x, y);
        boolean hit = ImGui.invisibleButton(id, w, h), over = ImGui.isItemHovered();
        float hv = Spring.to("web" + id + "h", over, 0.26f, 0.75f), dip = Spring.to("web" + id + "d", ImGui.isItemActive(), 0.2f, 0.6f), em = h * 0.4f;
        int from = dl.getVtxCurrentIdx();
        SoftRows.liquidBox(dl, x, y, w, h, h / 2, Math.max(0, Math.min(1, hv)), strong ? 1 : 0, a);
        centered(dl, SoftUi.fit(label, true, em, w - h * 0.6f), true, x + w / 2, y + h / 2, em, white(a));
        SoftUi.zoom(dl, from, x + w / 2, y + h / 2, 1 + 0.02f * hv - 0.05f * dip);
        if (over) {
            hand();
            SoftUi.hover("web" + id);
        }
        if (hit) {
            SoftUi.click();
        }
        return hit;
    }

    /** Line of a menu or list: 1 left click, 2 middle click, 3 right click, 0 nothing. The background lights up below the mouse. */
    static int row(ImDrawList dl, String id, float x, float y, float w, float h, boolean chosen, float a) {
        ImGui.setCursorScreenPos(x, y);
        boolean hit = ImGui.invisibleButton(id, w, h), over = ImGui.isItemHovered();
        float hv = Spring.to("web" + id + "h", over || chosen, 0.22f, 1);
        if (hv > 0.01f) {
            Glass.tile(dl, x, y + 0.5f * z, w, h - z, Math.min(h / 2, 11 * z)).tint(0x2CFFFFFF, 0x1CFFFFFF).edge(0x24FFFFFF).mouse(0.4f).alpha(hv * a).draw();
        }
        if (over) {
            hand();
            if (ImGui.isMouseClicked(2)) {
                return 2;
            }
            if (ImGui.isMouseClicked(1)) {
                return 3;
            }
        }
        if (hit) {
            SoftUi.click();
        }
        return hit ? 1 : 0;
    }

    // ---- icon of a site ----

    static void site(ImDrawList dl, String url, float cx, float cy, float size, float a) {
        float x = cx - size / 2, y = cy - size / 2, r = size * 0.26f;
        if (url.isEmpty()) {
            ModuleIcons.draw(dl, "spark", cx, cy, size * 0.42f, white(0.8f * a), Math.max(1, size * 0.08f));
            return;
        }
        int picture = BrowserStore.icon(url);
        if (picture != 0) {
            dl.addImageRounded(picture, x, y, x + size, y + size, 0, 0, 1, 1, SoftUi.abgr(white(a)), r);
            return;
        }
        String host = BrowserStore.host(url);
        int[] ink = INKS[Math.floorMod(host.hashCode(), INKS.length)];
        Glass.gel(dl, x, y, size, size, r, ink[0], ink[1]).alpha(a).draw();
        String letter = host.isEmpty() ? "?" : host.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        centered(dl, letter, true, cx, cy, size * 0.56f, white(a));
    }

    /** Turning ring while something loads. */
    static void spinner(ImDrawList dl, float cx, float cy, float r, float a) {
        float t = (System.nanoTime() / 1_000_000L % 100000) / 1000.0f, from = t * 6.2f, len = 1.6f + 1.1f * (float) Math.sin(t * 2.4f);
        dl.addCircle(cx, cy, r, SoftUi.abgr(white(0.16f * a)), 0, Math.max(1, r * 0.26f));
        dl.pathArcTo(cx, cy, r, from, from + len);
        dl.pathStroke(SoftUi.abgr(white(0.95f * a)), 0, Math.max(1, r * 0.26f));
    }
}
