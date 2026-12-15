package net.caesar.addon.advanced.mixin;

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
 * settings under "Spotify", and a new "Keystrokes" element.
 */
@Mixin(value = ClickGuiRenderer.class, remap = false)
public abstract class HudTabMixin {
    private static Constructor<?> caesar$item;

    @Inject(method = "renderHudGeneralOptions", at = @At("HEAD"), require = 0)
    private void caesar$hudSwitch(float x, float w, CallbackInfo ci) {
        ClientModule hud = SettingsTab.available() ? SettingsTab.byId("hud") : null;
        if (hud != null) {
            ClickGuiInvoker g = (ClickGuiInvoker) this;
            g.caesar$sectionLabel("HUD", x);
            imgui.ImGui.pushID("caesar_hud_toggle");
            g.caesar$moduleToggle(hud, x, w);
            imgui.ImGui.popID();
        }
    }

    @Inject(method = "renderHudElementOptions", at = @At("TAIL"), require = 0)
    private void caesar$moreElements(String id, float x, float w, CallbackInfo ci) {
        if (!SettingsTab.available()) {
            return;
        }
        ClientModule m = "spotify".equals(id) ? SettingsTab.byId("spotify-hud") : "keystrokes".equals(id) ? SettingsTab.byId("keystrokes") : null;
        if (m == null) {
            return;
        }
        ClickGuiInvoker g = (ClickGuiInvoker) this;
        imgui.ImGui.pushID("caesar_el_" + id);
        g.caesar$sectionLabel("Module", x);
        g.caesar$moduleToggle(m, x, w);
        if (!m.settings().isEmpty()) {
            g.caesar$sectionLabel("Settings", x);
            g.caesar$settingRows(x, w, m.settings().toArray(new Setting[0]));
        }
        imgui.ImGui.popID();
    }

    @ModifyVariable(method = "renderHudElementTabs", at = @At("STORE"), ordinal = 0, require = 0)
    private List<Object> caesar$keystrokesTab(List<Object> items) {
        if (!SettingsTab.available() || SettingsTab.byId("keystrokes") == null) {
            return items;
        }
        try {
            if (caesar$item == null) {
                Constructor<?> c = Class.forName("net.anubis.client.gui.ClickGuiRenderer$1Item").getDeclaredConstructor(String.class, String.class);
                c.setAccessible(true);
                caesar$item = c;
            }
            List<Object> out = new ArrayList<>(items);
            out.add(caesar$item.newInstance("keystrokes", "Keystrokes"));
            return out;
        } catch (Throwable e) {
            return items;
        }
    }
}
