package net.caesar.addon.advanced.modules;

import imgui.ImGui;
import java.util.ArrayList;
import java.util.List;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.Setting;

/** Every module has "Show in HUD" and "Toggle Message". All menu styles list them last, below everything else. */
public final class SettingOrder {
    /** True once the module card draws the two at its end (GuiStyleMixin); until then they only move to the end of the list. */
    private static boolean footerWorks;

    private SettingOrder() {
    }

    public static boolean general(Setting s) {
        return "show-in-hud".equals(s.id()) || "toggle-message".equals(s.id());
    }

    /** The module's own settings, without the two general ones. */
    public static List<Setting> own(List<Setting> all) {
        List<Setting> out = new ArrayList<>();
        for (Setting s : all) {
            if (!general(s)) {
                out.add(s);
            }
        }
        return out;
    }

    /** The two general settings of a module, as far as they show. */
    public static List<Setting> footer(ClientModule m) {
        List<Setting> out = new ArrayList<>();
        for (Setting s : m.settings()) {
            if (general(s) && s.isVisible() && !(m.isAction() && s == m.showInHud())) {
                out.add(s);
            }
        }
        return out;
    }

    /** The same settings with the two general ones at the end. */
    public static List<Setting> last(List<Setting> all) {
        List<Setting> out = own(all);
        for (Setting s : all) {
            if (general(s)) {
                out.add(s);
            }
        }
        return out;
    }

    /** What the list of the module card shows. */
    public static List<Setting> card(List<Setting> all) {
        return footerWorks ? own(all) : last(all);
    }

    /** End of the module card, below key and config. */
    public static void cardFooter(Object renderer, ClientModule m) {
        if (!footerWorks) {
            footerWorks = true;
            return; // this frame the list still had them
        }
        float pad = ImGui.getWindowWidth() * 24.0f / 460.0f;
        draw(new GuiCalls(renderer), m, pad, ImGui.getWindowWidth() - pad * 2);
        ImGui.dummy(1.0f, pad * 0.75f);
    }

    /** The two rows with a heading, in the client's look. */
    static void draw(GuiCalls g, ClientModule m, float x, float w) {
        List<Setting> rows = footer(m);
        if (rows.isEmpty()) {
            return;
        }
        g.sectionLabel("General", x);
        for (Setting s : rows) {
            ImGui.pushID(s.id());
            g.renderSetting(m, s, x, w);
            ImGui.popID();
        }
    }
}
