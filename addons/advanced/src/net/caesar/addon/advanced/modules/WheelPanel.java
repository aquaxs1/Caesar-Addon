package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiMouseCursor;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import java.util.ArrayList;
import java.util.List;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;

/**
 * Menu style "Spin Wheel": the modules are the segments of a big wheel that turns under a pointer. Mouse wheel or
 * dragging spins it (it keeps its momentum and clicks into place), the inner ring holds the categories, a click on the
 * middle gives it a random spin. The module under the pointer shows its description and settings on the right.
 * Own design for Caesar; the client that gave the idea ("a wheel instead of a panel") is proprietary, none of it is used.
 */
final class WheelPanel {
    private static final double TAU = Math.PI * 2;
    /** Wheel position in segments (the segment at the pointer), its speed per second and where it rests. */
    private static double pos, speed, target;
    private static boolean dragging, moved, free;
    private static double dragAngle;
    private static int ticked;
    private static double inner;
    private static String listKey = "";
    private static long listTime;
    private static float a = 1, z = 1;
    private static boolean input;

    private WheelPanel() {
    }

    static void draw(Object renderer, float sw, float sh, float alpha) {
        GuiStyles.ownMotion = true;
        float open = SoftUi.opening();
        a = SoftUi.openAlpha(open);
        input = !GuiStyles.passive;
        z = Math.min(sw / 770.0f, sh / 358.0f) * Math.min(1.12f, GuiStyleModule.size());
        float r = 146 * z, cx = Math.max(r + 14 * z, sw / 2 - 118 * z), cy = Math.max(r + 8 * z, sh / 2 - 16 * z);
        List<ClientModule> mods = GuiStyles.current();
        String key = GuiStyles.tab + "|" + GuiStyles.SEARCH_BUF.get();
        if (!key.equals(listKey)) {
            listKey = key;
            listTime = System.nanoTime();
            pos = -3;
            target = 0;
            speed = 0;
            free = false;
        }
        spin(mods.size());
        if (GuiStyles.begin("##gs_wheel", cx - r - 14 * z, cy - r - 14 * z, (r + 14 * z) * 2 + 10 * z, (r + 14 * z) * 2)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            wheel(renderer, dl, mods, cx, cy, r, open);
            SoftUi.zoom(dl, cx, cy, SoftUi.openScale(open) - (1 - a) * 0.25f);
        }
        GuiStyles.endWin();
        float px = cx + r + 26 * z, pw = Math.min(236 * z, sw - px - 10 * z), ph = 236 * z;
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        boolean on = GuiStyles.begin("##gs_wheel_info", px, cy - ph / 2, pw, ph);
        ImGui.popStyleVar();
        if (on) {
            info(renderer, mods, px, cy - ph / 2 + (1 - a) * 14 * z, pw, ph);
        }
        GuiStyles.endWin();
    }

    // ---- movement ----

    private static void spin(int n) {
        if (n == 0) {
            pos = target = speed = 0;
            return;
        }
        float dt = SoftUi.delta();
        if (!dragging) {
            if (free) {
                pos += speed * dt;
                speed *= Math.exp(-dt * 1.5);
                if (Math.abs(speed) < 2.2) {
                    free = false;
                    target = Math.round(pos + speed * 0.25);
                }
            } else {
                // spring into the segment
                speed += ((target - pos) * 190 - speed * 22) * dt;
                pos += speed * dt;
                if (Math.abs(target - pos) < 0.001 && Math.abs(speed) < 0.01) {
                    pos = target = Math.floorMod(Math.round(target), n);
                    speed = 0;
                }
            }
        }
        int at = (int) Math.round(pos);
        if (at != ticked) {
            ticked = at;
            SoftUi.sound("glass_type", 0.95f + 0.25f * (float) Math.min(1, Math.abs(speed) / 40), 0.3f);
        }
    }

    private static int pointed(int n) {
        return n == 0 ? -1 : Math.floorMod(Math.round(free || dragging ? pos : target), n);
    }

    private static void turnTo(int index, int n) {
        double d = Math.floorMod(index - Math.round(pos), n);
        if (d > n / 2.0) {
            d -= n;
        }
        target = Math.round(pos) + d;
        free = false;
    }

    // ---- wheel ----

    private static void wheel(Object renderer, ImDrawList dl, List<ClientModule> mods, float cx, float cy, float r, float open) {
        float r1 = 62 * z, r0 = 33 * z;
        int n = mods.size();
        // more modules than fit in one turn: the list runs through behind the pointer's far side
        double step = n == 0 ? TAU : Math.max(TAU / 26, Math.min(TAU / 12, TAU / Math.max(n, 1)));
        boolean closed = n > 0 && Math.abs(step * n - TAU) < 1e-6;
        int seen = closed ? n : Math.min(n, (int) Math.floor(TAU / step));

        float mx = ImGui.getMousePosX() - cx, my = ImGui.getMousePosY() - cy;
        double md = Math.hypot(mx, my), ma = Math.atan2(my, mx);
        ImGui.setCursorScreenPos(cx - r, cy - r);
        boolean hit = ImGui.invisibleButton("##wheel", r * 2, r * 2) && input;
        boolean over = ImGui.isItemHovered() && input && md < r + 4 * z;
        if (over && ImGui.getIO().getMouseWheel() != 0 && n > 0) {
            if (free) {
                speed -= ImGui.getIO().getMouseWheel() * 6;
            } else {
                target -= Math.round(ImGui.getIO().getMouseWheel());
            }
        }
        if (input && ImGui.isItemActivated()) {
            moved = false;
            dragAngle = ma;
        }
        if (input && ImGui.isItemActive() && n > 0) {
            double d = Math.IEEEremainder(ma - dragAngle, TAU);
            if (dragging || md > r1 && Math.abs(d) > 0.05) {
                if (dragging) {
                    pos -= d / step;
                    speed += (-d / step / SoftUi.delta() - speed) * 0.35;
                }
                dragging = moved = true;
                dragAngle = ma;
            }
            ImGui.setMouseCursor(ImGuiMouseCursor.Hand);
        } else if (dragging) {
            dragging = false;
            free = true;
        }

        // body
        SoftUi.dot(dl, cx, cy + 6 * z, r * 1.12f, SoftUi.fade(0x90000000, a));
        if (GuiStyleModule.frost()) {
            FrostGlass.draw(dl, cx - r, cy - r, r * 2, r * 2, r, a);
        }
        float op = GuiStyleModule.panelOpacity();
        int accent = SoftUi.accent(), base = Math.round(255 * op) << 24;
        dl.addCircleFilled(cx, cy, r, col(base | 0x121116), 96);

        int at = pointed(n), hover = -1;
        double keep = a, age = (System.nanoTime() - listTime) / 1.0e9;
        int first = (int) Math.round(pos) - (seen - 1) / 2;
        for (int k = 0; k < seen; k++) {
            int slot = first + k, i = Math.floorMod(slot, n);
            if (!closed && n > seen && (slot < Math.round(pos) - n / 2 || slot > Math.round(pos) + (n + 1) / 2)) {
                continue;
            }
            double mid = (slot - pos) * step;
            ClientModule m = mods.get(i);
            boolean mine = over && !dragging && md > r1 && md < r && Math.abs(Math.IEEEremainder(ma - mid, TAU)) < step / 2;
            if (mine) {
                hover = i;
            }
            float in = (float) Math.max(0, Math.min(1, (age - Math.abs(slot - pos) * 0.018) / 0.3));
            a = (float) (keep * in);
            segment(dl, m, cx, cy, r1, r, mid, step, i == at && Math.abs(slot - pos) < seen / 2.0, mine, slot, accent);
            a = (float) keep;
        }
        if (n == 0) {
            String t = GuiStyles.SEARCH_BUF.get().isBlank() ? "Nothing here yet" : "No results";
            SoftUi.text(dl, t, true, cx + r1 + 8 * z, cy + 3 * z, 7.5f * z, SoftUi.fade(0xCCFFFFFF, a));
        }
        dl.addCircle(cx, cy, r, col(0x4CFFFFFF), 96, Math.max(1, 1.2f * z));
        dl.addCircle(cx, cy, r + 3 * z, col(SoftUi.fade(accent, 0.55f)), 96, Math.max(1, 0.9f * z));
        // pegs on the rim turn with the wheel
        int pegs = Math.max(12, (int) Math.round(TAU / step));
        for (int i = 0; i < pegs; i++) {
            double an = (i + 0.5 - pos) * TAU / pegs;
            dl.addCircleFilled(cx + (float) Math.cos(an) * (r - 3.4f * z), cy + (float) Math.sin(an) * (r - 3.4f * z), 1.2f * z, col(0x9CFFFFFF), 8);
        }

        String category = ring(dl, cx, cy, r0, r1, over && !dragging ? md : -1, ma);
        // hub
        boolean hub = over && !dragging && md < r0;
        float hv = SoftUi.anim("wheel.hub", hub, 10), hr = r0 - 3 * z + hv * 1.5f * z;
        SoftUi.dot(dl, cx, cy, r0 * 1.8f, SoftUi.fade(accent, (0.35f + 0.3f * hv) * a));
        dl.addCircleFilled(cx, cy, hr, col(0xF01A181D), 48);
        dl.addCircle(cx, cy, hr, col(GuiStyles.lerp(0x55FFFFFF, accent, hv)), 48, Math.max(1, 1.1f * z));
        SoftUi.fitted(dl, "caesar_mark.png", cx - 17 * z, cy - 17 * z, 34 * z, 34 * z, SoftUi.fade(0xFFFFFFFF, a));
        // pointer: bends a little while pegs pass
        float bend = (float) (Math.max(-1, Math.min(1, speed / 25)) * 4 * (0.6 + 0.4 * Math.sin(pos * TAU))) * z, tip = cx + r - 7 * z;
        dl.addTriangleFilled(tip, cy - bend, cx + r + 11 * z, cy - 7 * z, cx + r + 11 * z, cy + 7 * z, col(0x90000000));
        dl.addTriangleFilled(tip + 1.5f * z, cy - bend, cx + r + 10 * z, cy - 5.6f * z, cx + r + 10 * z, cy + 5.6f * z, col(GuiStyles.lerp(accent, 0xFFFFFFFF, 0.3f)));

        boolean right = over && ImGui.isItemClicked(1), middle = over && ImGui.isItemClicked(2);
        if (hub) {
            ImGui.setTooltip("Click to spin the wheel");
            SoftUi.hover("wheel.hub");
            if (hit && !moved && n > 1) {
                SoftUi.sound("glass_open", 1.15f, 0.45f);
                speed = 34 + Math.random() * 40;
                free = true;
            }
        } else if (category != null) {
            SoftUi.hover("wheel.cat" + category);
            if (hit && !moved) {
                GuiStyles.select(category);
                SoftUi.select();
            }
        } else if (hover >= 0) {
            ClientModule m = mods.get(hover);
            SoftUi.hover("wheel.mod" + m.id());
            if (hit && !moved) {
                if (ImGui.getIO().getKeyShift()) {
                    GuiStyleModule.toggleFavorite(m);
                    SoftUi.select();
                } else if (m.isAction()) {
                    SoftUi.click();
                    m.onClick();
                } else {
                    m.toggle();
                    SoftUi.toggled(m.isEnabled());
                }
            } else if (right || middle) {
                SoftUi.click();
                turnTo(hover, n);
                if (middle) {
                    new GuiCalls(renderer).listenForKey(m);
                }
            }
        }
    }

    private static int col(int argb) {
        return SoftUi.abgr(SoftUi.fade(argb, a));
    }

    private static void slice(ImDrawList dl, float cx, float cy, float r1, float r2, double from, double to, int argb) {
        if ((argb >>> 24) == 0) {
            return;
        }
        int c = col(argb), parts = Math.max(2, (int) Math.ceil((to - from) / 0.07));
        for (int i = 0; i < parts; i++) {
            double p = from + (to - from) * i / parts, q = from + (to - from) * (i + 1) / parts;
            float cp = (float) Math.cos(p), sp = (float) Math.sin(p), cq = (float) Math.cos(q), sq = (float) Math.sin(q);
            dl.pathClear();
            dl.pathLineTo(cx + cp * r1, cy + sp * r1);
            dl.pathLineTo(cx + cp * r2, cy + sp * r2);
            dl.pathLineTo(cx + cq * r2, cy + sq * r2);
            dl.pathLineTo(cx + cq * r1, cy + sq * r1);
            // drawn without antialiased edges, or thin seams would show between the parts
            int flags = dl.getFlags();
            dl.setFlags(flags & ~imgui.flag.ImDrawListFlags.AntiAliasedFill);
            dl.pathFillConvex(c);
            dl.setFlags(flags);
        }
    }

    private static void segment(ImDrawList dl, ClientModule m, float cx, float cy, float r1, float r, double mid, double step, boolean pointed,
        boolean hovered, int slot, int accent) {
        float hv = SoftUi.anim("wheel.h" + m.id(), hovered, 14), on = SoftUi.anim("wheel.on" + m.id(), m.isEnabled(), 10), pt = SoftUi.anim("wheel.p" + m.id(), pointed, 14);
        double from = mid - step / 2, to = mid + step / 2;
        slice(dl, cx, cy, r1, r, from, to, Math.floorMod(slot, 2) == 0 ? 0x0EFFFFFF : 0x03FFFFFF);
        slice(dl, cx, cy, r1, r, from, to, SoftUi.fade(accent, 0.5f * on));
        slice(dl, cx, cy, r1, r, from, to, SoftUi.fade(0xFFFFFFFF, 0.1f * hv + 0.13f * pt));
        float c1 = (float) Math.cos(from), s1 = (float) Math.sin(from);
        dl.addLine(cx + c1 * r1, cy + s1 * r1, cx + c1 * r, cy + s1 * r, col(0x24FFFFFF), 1);
        // name along the segment, always upright
        double an = Math.IEEEremainder(mid, TAU);
        boolean flip = Math.abs(an) > Math.PI / 2;
        float em = (6.4f + 0.7f * pt) * z, inset = 9 * z, space = r - r1 - inset * 2 - 5 * z;
        String s = SoftUi.fit(m.name(), on > 0.5f || pt > 0.5f, em, space);
        float w = SoftUi.width(s, on > 0.5f || pt > 0.5f, em), at = r - inset - 2 * z;
        int start = dl.getVtxCurrentIdx();
        float tx = Math.round(flip ? cx - at : cx + at - w), ty = Math.round(cy + em * 0.36f);
        SoftUi.text(dl, s, on > 0.5f || pt > 0.5f, tx, ty, em, SoftUi.fade(GuiStyles.lerp(0xC4FFFFFF, 0xFFFFFFFF, Math.max(on, Math.max(hv, pt))), a));
        double turn = flip ? an - Math.PI : an;
        try {
            imgui.internal.ImGui.shadeVertsTransformPos(dl, start, dl.getVtxCurrentIdx(), cx, cy, (float) Math.cos(turn), (float) Math.sin(turn), cx, cy);
        } catch (Throwable ignored) {
            // binding without it: names stay level
        }
        if (GuiStyleModule.isFavorite(m)) {
            float fr = r1 + 6 * z;
            GuiStyles.star(dl, cx + (float) Math.cos(mid) * fr, cy + (float) Math.sin(mid) * fr, 2.6f * z, col(0xFFFFFFFF));
        }
    }

    /** The categories around the hub; the chosen one turns to the pointer's side. Returns the one under the mouse. */
    private static String ring(ImDrawList dl, float cx, float cy, float r0, float r1, double md, double ma) {
        List<String> ids = new ArrayList<>(), names = new ArrayList<>();
        List<ModuleCategory> cats = new ArrayList<>();
        ids.add(GuiStyles.FAV);
        names.add("Favorites");
        cats.add(null);
        for (ModuleCategory c : GuiStyles.categories()) {
            ids.add(c.name());
            names.add(c.displayName());
            cats.add(c);
        }
        if (GuiStyleModule.clientTab() && GuiStyles.hasClient()) {
            ids.add(GuiStyles.CLIENT);
            names.add("Client");
            cats.add(GuiStyles.clientCategory());
        }
        int n = ids.size(), at = Math.max(0, ids.indexOf(GuiStyles.tab));
        double step = TAU / n, d = Math.IEEEremainder(at - inner, n);
        inner += d * (1 - Math.exp(-SoftUi.delta() * 9));
        dl.addCircleFilled(cx, cy, r1, col(0xE0100F13), 64);
        String hovered = null;
        int accent = SoftUi.accent();
        for (int i = 0; i < n; i++) {
            double mid = (i - inner) * step;
            boolean mine = md > r0 && md < r1 && Math.abs(Math.IEEEremainder(ma - mid, TAU)) < step / 2;
            float hv = SoftUi.anim("wheel.c" + i, mine, 12), sel = SoftUi.anim("wheel.cs" + i, ids.get(i).equals(GuiStyles.tab) && GuiStyles.SEARCH_BUF.get().isBlank(), 10);
            if (mine) {
                hovered = ids.get(i);
                ImGui.setTooltip(names.get(i));
            }
            slice(dl, cx, cy, r0, r1 - 1.5f * z, mid - step / 2 + 0.02, mid + step / 2 - 0.02, GuiStyles.lerp(GuiStyles.lerp(0x10FFFFFF, 0x34FFFFFF, hv), accent, sel));
            float rr = (r0 + r1) / 2, ix = cx + (float) Math.cos(mid) * rr, iy = cy + (float) Math.sin(mid) * rr;
            int c = col(GuiStyles.lerp(0xC0FFFFFF, 0xFFFFFFFF, Math.max(hv, sel)));
            if (cats.get(i) == null) {
                GuiStyles.star(dl, ix, iy, 6 * z, c);
            } else {
                GuiStyles.icon(dl, cats.get(i), ix, iy, 6 * z, c);
            }
        }
        dl.addCircle(cx, cy, r1, col(0x40FFFFFF), 64, Math.max(1, z));
        return hovered;
    }

    // ---- info panel ----

    private static void info(Object renderer, List<ClientModule> mods, float x, float y, float w, float h) {
        ImDrawList dl = ImGui.getWindowDrawList();
        float line = Math.max(1, 0.7f * z);
        SoftUi.rect(dl, x, y, w, 24 * z, 12 * z, SoftUi.fade(0x90121116, a));
        SoftUi.rim(dl, x, y, w, 24 * z, 12 * z, a, line);
        SoftUi.searchField("wheel", dl, x, y, w, 24 * z, z, a, input);
        float cy = y + 31 * z, ch = h - 31 * z, pad = 14 * z;
        if (GuiStyleModule.frost()) {
            FrostGlass.draw(dl, x, cy, w, ch, 16 * z, a);
        }
        SoftUi.rect(dl, x, cy, w, ch, 16 * z, SoftUi.fade(Math.round(255 * GuiStyleModule.panelOpacity()) << 24 | 0x121116, a));
        SoftUi.rim(dl, x, cy, w, ch, 16 * z, a, line);
        SoftUi.text(dl, GuiStyles.tabTitle().toUpperCase(java.util.Locale.ROOT), true, x + pad, cy + 14 * z, 5.4f * z, SoftUi.fade(GuiStyles.lerp(SoftUi.accent(), 0xFFFFFFFF, 0.4f), a));
        int at = pointed(mods.size());
        if (at < 0) {
            SoftUi.text(dl, SoftUi.fit(GuiStyles.emptyText(), false, 6.6f * z, w - pad * 2), false, x + pad, cy + 30 * z, 6.6f * z, SoftUi.fade(0xA0FFFFFF, a));
            return;
        }
        ClientModule m = mods.get(at);
        String count = at + 1 + " / " + mods.size();
        SoftUi.text(dl, count, false, x + w - pad - SoftUi.width(count, false, 5.8f * z), cy + 14 * z, 5.8f * z, SoftUi.fade(0x99FFFFFF, a));
        SoftUi.text(dl, SoftUi.fit(m.name(), true, 11 * z, w - pad * 2 - 32 * z), true, x + pad, cy + 30 * z, 11 * z, SoftUi.fade(0xFFFFFFFF, a));
        if (!m.isAction()) {
            float tx = x + w - pad - 26 * z, ty = cy + 19 * z;
            ImGui.setCursorScreenPos(tx, ty);
            if (ImGui.invisibleButton("##wtoggle", 26 * z, 15 * z) && input) {
                m.toggle();
                SoftUi.toggled(m.isEnabled());
            }
            SoftUi.toggle(dl, tx, ty, 26 * z, 15 * z, SoftUi.anim("wheel.on" + m.id(), m.isEnabled(), 10), SoftUi.accent(), a);
        }
        String d = m.description() == null ? "" : m.description();
        float dy = cy + 41 * z;
        for (int i = 0; i < 2 && !d.isEmpty(); i++) {
            int cut = d.length();
            while (i == 0 && cut > 0 && SoftUi.width(d.substring(0, cut), false, 6 * z) > w - pad * 2) {
                cut = d.lastIndexOf(' ', cut - 1);
            }
            if (cut <= 0) {
                cut = d.length();
            }
            SoftUi.text(dl, SoftUi.fit(d.substring(0, cut), false, 6 * z, w - pad * 2), false, x + pad, dy, 6 * z, SoftUi.fade(0x99EBEBF5, a));
            d = d.substring(cut).trim();
            dy += 8.5f * z;
        }
        dl.addLine(x + pad, cy + 55 * z, x + w - pad, cy + 55 * z, col(0x26FFFFFF), 1);
        if (free || dragging) {
            return; // the settings appear once the wheel rests
        }
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.pushStyleVar(ImGuiStyleVar.ScrollbarSize, 1);
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0);
        ImGui.setCursorScreenPos(x + pad - 5 * z, cy + 58 * z);
        int flags = ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse;
        if (ImGui.beginChild("##wheel_set", w - pad * 2 + 10 * z, ch - 66 * z, false, flags)) {
            float end = SoftRows.draw(renderer, m, 5 * z, 0, w - pad * 2, z, a, input);
            ImGui.setCursorPos(0, end);
            ImGui.dummy(1, 8 * z);
            SoftUi.scroll("wheel.set." + m.id(), 34 * z, input);
        }
        ImGui.endChild();
        ImGui.popStyleColor();
        ImGui.popStyleVar(2);
    }
}
