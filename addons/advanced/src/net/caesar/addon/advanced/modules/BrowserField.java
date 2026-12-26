package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiKey;
import imgui.type.ImString;
import java.util.ArrayList;
import java.util.List;

/** The field for addresses and searches, with fitting bookmarks and visited pages below it while you type. */
final class BrowserField {
    /** url null = search for the typed words. */
    private record Hit(String title, String sub, String url) {
    }

    private final ImString text = new ImString(2048);
    private final List<Hit> hits = new ArrayList<>();
    private String listed = "";
    private int chosen = -1, grab;
    private boolean typed;
    /** Letters go into the field. */
    boolean active;

    /** Puts the cursor in, with everything selected. */
    void start(String with) {
        this.text.set(with);
        this.listed = with;
        this.hits.clear();
        this.chosen = -1;
        this.typed = false;
        this.active = true;
        this.grab = 2;
    }

    void stop() {
        this.active = false;
        this.hits.clear();
        this.chosen = -1;
    }

    boolean lists() {
        return this.active && this.typed && !this.hits.isEmpty();
    }

    /** Draws the letters and the cursor; the box around them belongs to the caller. Returns an address to open, or null. */
    String draw(ImDrawList dl, String id, String hint, float x, float y, float w, float h, float em, float a) {
        boolean enter = BrowserUi.input(id, hint, this.text, x, y, w, h, em, a, this.grab > 0);
        this.grab = Math.max(0, this.grab - 1);
        boolean in = ImGui.isItemActive();
        if (in) {
            this.active = true;
        } else if (this.active && this.grab == 0 && !enter && !ImGui.isMouseClicked(0)) {
            this.active = false; // clicked somewhere else; one frame later, because the click may be for the list below
        }
        String now = this.text.get();
        if (!now.equals(this.listed)) {
            this.listed = now;
            this.typed = true;
            this.chosen = -1;
            this.look(now);
            SoftUi.sound("glass_type", 0.95f + (float) Math.random() * 0.1f, 0.3f);
        }
        if (this.lists()) {
            int n = this.hits.size();
            if (ImGui.isKeyPressed(ImGuiKey.DownArrow)) {
                this.chosen = this.chosen + 1 >= n ? -1 : this.chosen + 1;
            } else if (ImGui.isKeyPressed(ImGuiKey.UpArrow)) {
                this.chosen = this.chosen < 0 ? n - 1 : this.chosen - 1;
            }
        }
        if (enter) {
            String url = this.chosen >= 0 && this.chosen < this.hits.size() ? this.address(this.hits.get(this.chosen)) : BrowserStore.address(now, BrowserModule.searchUrl());
            if (url != null) {
                this.stop();
                return url;
            }
        }
        return null;
    }

    private String address(Hit hit) {
        return hit.url != null ? hit.url : BrowserStore.search(this.listed, BrowserModule.searchUrl());
    }

    private void look(String now) {
        this.hits.clear();
        String s = now.strip();
        if (s.isEmpty()) {
            return;
        }
        for (BrowserStore.Site site : BrowserStore.find(s, 6)) {
            this.hits.add(new Hit(SoftUi.clean(site.name()), BrowserStore.brief(site.url), site.url));
        }
        this.hits.add(new Hit(SoftUi.clean(s), "Search with " + BrowserModule.searchName(), null));
    }

    /** The list below the field; returns an address to open, or null. */
    String list(float x, float y, float w) {
        float z = BrowserUi.z, open = Spring.to("web.hits", this.lists(), 0.26f, 0.85f);
        if (!this.lists()) {
            return null;
        }
        float row = 40 * z, pad = 7 * z, h = this.hits.size() * row + pad * 2, a = Math.min(1, open * 1.4f);
        String out = null;
        if (BrowserUi.quiet("##web_hits", x, y, w, h, 20 * z, a, true)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            for (int i = 0; i < this.hits.size(); i++) {
                Hit hit = this.hits.get(i);
                float ry = y + pad + i * row, cy = ry + row / 2, em = 13.5f * z, tx = x + pad + 42 * z, right = x + w - pad - 14 * z;
                BrowserUi.row(dl, "##hit" + i, x + pad, ry, w - pad * 2, row, i == this.chosen, a);
                if (hit.url == null) {
                    ModuleIcons.draw(dl, "search", x + pad + 21 * z, cy, 7 * z, BrowserUi.white(0.8f * a), 1.5f * z);
                } else {
                    BrowserUi.site(dl, hit.url, x + pad + 21 * z, cy, 20 * z, a);
                }
                String title = SoftUi.fit(hit.title, true, em, (right - tx) * 0.6f);
                float used = SoftUi.width(title, true, em) + 12 * z;
                BrowserUi.text(dl, title, true, tx, cy, em, BrowserUi.white(0.96f * a));
                BrowserUi.text(dl, SoftUi.fit(hit.sub, false, em * 0.92f, right - tx - used), false, tx + used, cy, em * 0.92f, BrowserUi.white(0.5f * a));
                // on the press already: the field loses the keyboard with it and takes the list away
                if (ImGui.isItemHovered() && ImGui.isMouseClicked(0)) {
                    out = this.address(hit);
                }
            }
        }
        BrowserUi.end();
        if (out != null) {
            this.stop();
        }
        return out;
    }
}
