package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.GuiCalls;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import net.anubis.client.gui.ClickGuiRenderer;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.Setting;
import net.caesar.addon.advanced.modules.SettingsTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The HUD tab takes over the HUD modules that left the module lists: an on/off switch for the HUD itself, the Spotify HUD
 * settings under "Spotify", and the "Keystrokes" and "Anticheat" (Anticheat Status card) elements.
 */
@Mixin(value = ClickGuiRenderer.class, remap = false)
public abstract class HudTabMixin {
    private static Constructor<?> caesar$item;

    @Inject(method = "renderHudGeneralOptions", at = @At("HEAD"), require = 0)
    private void caesar$hudSwitch(float x, float w, CallbackInfo ci) {
        ClientModule hud = SettingsTab.available() ? SettingsTab.byId("hud") : null;
        if (hud != null) {
            GuiCalls g = new GuiCalls(this);
            g.sectionLabel("HUD", x);
            imgui.ImGui.pushID("caesar_hud_toggle");
            g.moduleToggle(hud, x, w);
            imgui.ImGui.popID();
        }
    }

    @Inject(method = "renderHudElementOptions", at = @At("TAIL"), require = 0)
    private void caesar$moreElements(String id, float x, float w, CallbackInfo ci) {
        if (!SettingsTab.available()) {
            return;
        }
        ClientModule m = "spotify".equals(id) ? SettingsTab.byId("spotify-hud") : "keystrokes".equals(id) ? SettingsTab.byId("keystrokes")
            : "anticheat".equals(id) ? SettingsTab.byId("anticheat-status") : null;
        if (m == null) {
            return;
        }
        GuiCalls g = new GuiCalls(this);
        imgui.ImGui.pushID("caesar_el_" + id);
        g.sectionLabel("Module", x);
        g.moduleToggle(m, x, w);
        if (!m.settings().isEmpty()) {
            g.sectionLabel("Settings", x);
            g.settingRows(x, w, m.settings().toArray(new Setting[0]));
        }
        imgui.ImGui.popID();
    }

    @ModifyVariable(method = "renderHudElementTabs", at = @At("STORE"), ordinal = 0, require = 0)
    private List<Object> caesar$keystrokesTab(List<Object> items) {
        if (!SettingsTab.available()) {
            return items;
        }
        try {
            if (caesar$item == null) {
                Constructor<?> c = Class.forName("net.anubis.client.gui.ClickGuiRenderer$1Item").getDeclaredConstructor(String.class, String.class);
                c.setAccessible(true);
                caesar$item = c;
            }
            List<Object> out = new ArrayList<>(items);
            if (SettingsTab.byId("keystrokes") != null) {
                out.add(caesar$item.newInstance("keystrokes", "Keystrokes"));
            }
            if (SettingsTab.byId("anticheat-status") != null) {
                out.add(caesar$item.newInstance("anticheat", "Anticheat"));
            }
            return out;
        } catch (Throwable e) {
            return items;
        }
    }
}
