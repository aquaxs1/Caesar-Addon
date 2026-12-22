package net.caesar.addon.advanced.modules;

import imgui.ImGui;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.Setting;

/**
 * Calls the ClickGUI's own drawing helpers (card, section labels, rows, switches) by reflection. Not a mixin accessor on
 * purpose: the Anubis build of the ClickGUI lacks some of these helpers, and an accessor mixin that does not match makes
 * the whole menu fail to load. A missing helper is simply skipped here.
 */
public final class GuiCalls {
    private static final Map<String, Method> CACHE = new HashMap<>();
    private static final Method MISSING;

    static {
        try {
            MISSING = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    private final Object renderer;

    public GuiCalls(Object renderer) {
        this.renderer = renderer;
    }

    private static synchronized Method find(Class<?> owner, String name, Class<?>... args) {
        String key = owner.getName() + "#" + name;
        Method m = CACHE.get(key);
        if (m == null) {
            m = MISSING;
            for (Class<?> c = owner; c != null && m == MISSING; c = c.getSuperclass()) {
                try {
                    m = c.getDeclaredMethod(name, args);
                    m.setAccessible(true);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // not in this build of the ClickGUI
                }
            }
            CACHE.put(key, m);
        }
        return m == MISSING ? null : m;
    }

    private Object call(String name, Class<?>[] types, Object... args) {
        if (this.renderer == null) {
            return null;
        }
        Method m = find(this.renderer.getClass(), name, types);
        if (m == null) {
            return null;
        }
        try {
            return m.invoke(this.renderer, args);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** True when the ClickGUI has the helpers the Settings and HUD tab additions need. */
    public boolean available() {
        return this.renderer != null && find(this.renderer.getClass(), "sectionLabel", String.class, float.class) != null
            && find(this.renderer.getClass(), "renderInlineModuleToggle", ClientModule.class, float.class, float.class) != null;
    }

    public float[] beginCard(String id, float alpha, float view) {
        return (float[]) this.call("beginCard", new Class<?>[]{String.class, float.class, float.class}, id, alpha, view);
    }

    public void endCard() {
        this.call("endCard", new Class<?>[0]);
    }

    public void sectionLabel(String text, float x) {
        this.call("sectionLabel", new Class<?>[]{String.class, float.class}, text, x);
    }

    public void settingRows(float x, float w, Setting... settings) {
        this.call("settingRows", new Class<?>[]{float.class, float.class, Setting[].class}, x, w, settings);
    }

    public void renderSetting(ClientModule module, Setting setting, float x, float w) {
        this.call("renderSetting", new Class<?>[]{ClientModule.class, Setting.class, float.class, float.class}, module, setting, x, w);
    }

    public void keybindRow(ClientModule module, float x, float w) {
        this.call("renderKeybindRow", new Class<?>[]{ClientModule.class, float.class, float.class}, module, x, w);
    }

    public void configActions(ClientModule module, float x, float w) {
        this.call("renderModuleConfigActions", new Class<?>[]{ClientModule.class, float.class, float.class}, module, x, w);
    }

    public void moduleToggle(ClientModule module, float x, float w) {
        this.call("renderInlineModuleToggle", new Class<?>[]{ClientModule.class, float.class, float.class}, module, x, w);
    }

    /** The menu's name of a key, or "Key" where the client has no such helper. */
    public String keyName(int key) {
        Method m = this.renderer == null ? null : find(this.renderer.getClass(), "keyName", int.class);
        try {
            return m == null ? "Key" : String.valueOf(m.invoke(null, key));
        } catch (ReflectiveOperationException e) {
            return "Key";
        }
    }

    /** True while the menu waits for a key for this module. */
    public boolean listening(ClientModule module) {
        try {
            java.lang.reflect.Field f = this.renderer.getClass().getDeclaredField("listeningModule");
            f.setAccessible(true);
            return f.get(this.renderer) == module;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Starts waiting for a key for this module, like a click on its Key button (its keybind row must be drawn); null stops. */
    public void listenForKey(ClientModule module) {
        this.set("listeningModule", module);
        this.set("listeningFirstFrame", module != null);
    }

    private void set(String field, Object value) {
        try {
            java.lang.reflect.Field f = this.renderer.getClass().getDeclaredField(field);
            f.setAccessible(true);
            f.set(this.renderer, value);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // not in this build of the ClickGUI
        }
    }

    /** The menu's card title; plain text where the client has no title helper. */
    public void title(String text, float x, float y) {
        Method m = this.renderer == null ? null : find(this.renderer.getClass(), "drawCaesarTitle", String.class, float.class, float.class, boolean.class);
        if (m != null) {
            try {
                m.invoke(null, text, x, y, false);
                return;
            } catch (ReflectiveOperationException ignored) {
                // fall through to plain text
            }
        }
        ImGui.getWindowDrawList().addText(x, y - ImGui.getFontSize() * 0.5f, 0xFFF2F0F0, text);
    }
}
