package net.caesar.addon.advanced.modules;

import net.anubis.client.chat.ModuleChat;
import net.anubis.client.gui.ImGuiScreen;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.caesar.addon.advanced.PanelView;
import net.minecraft.class_310;

/**
 * Where the Caesar modules show up in the menu. Integrated: mixed into the normal panels. Split: a draggable switch
 * flips between the Anubis and the Caesar panels. Separate: the normal key opens Anubis, this module's keybind opens Caesar.
 */
public final class CaesarPanelModule extends ClientModule {
    public static final int INTEGRATED = 0, SPLIT = 1, SEPARATE = 2;
    private static CaesarPanelModule instance;

    private final ModeSetting mode = this.addSetting("panel-mode", new ModeSetting("Panel Mode", "Integrated", "Integrated", "Split", "Separate"));
    private final NumberSetting switchX = this.addSetting("switch-x", new NumberSetting("Switch X", 0.5f, 0.0f, 1.0f).step(0.001f));
    private final NumberSetting switchY = this.addSetting("switch-y", new NumberSetting("Switch Y", 0.02f, 0.0f, 1.0f).step(0.001f));

    public CaesarPanelModule() {
        super("caesar-panel", "Caesar Panel", "Right-click to change the mode. Integrated: Caesar modules in the normal panels. Split: a switch flips between Anubis and Caesar. Separate: set a keybind here to open the Caesar panel.", ModuleCategory.CLIENT);
        this.switchX.visibleWhen(() -> false);
        this.switchY.visibleWhen(() -> false);
        instance = this;
    }

    public static CaesarPanelModule instance() {
        return instance;
    }

    public int panelMode() {
        return this.mode.is("Split") ? SPLIT : this.mode.is("Separate") ? SEPARATE : INTEGRATED;
    }

    public float switchX() {
        return this.switchX.get();
    }

    public float switchY() {
        return this.switchY.get();
    }

    public void moveSwitch(float dx, float dy) {
        this.switchX.set(Math.max(0.0f, Math.min(1.0f, this.switchX.get() + dx)));
        this.switchY.set(Math.max(0.0f, Math.min(1.0f, this.switchY.get() + dy)));
    }

    @Override
    public boolean isAction() {
        return true;
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    public void onClick() {
        class_310 mc = class_310.method_1551();
        switch (this.panelMode()) {
            case SPLIT -> PanelView.setCaesarView(!PanelView.showingCaesar());
            case SEPARATE -> {
                if (mc.field_1755 instanceof ImGuiScreen) {
                    PanelView.setCaesarView(true);
                    return;
                }
                PanelView.openCaesarNext();
                try {
                    mc.method_1507(new ImGuiScreen());
                } catch (Throwable t) {
                    ModuleChat.send(this, ModuleChat.body().warn("Could not open the Caesar panel."));
                }
            }
            default -> {
                if (!openSettingsCard(mc, this)) {
                    ModuleChat.send(this, ModuleChat.body().text("Right-click Caesar Panel in the menu to pick the panel mode."));
                }
            }
        }
    }

    /** Opens the settings card of a module in the open menu, the same as a right-click on its row. */
    static boolean openSettingsCard(class_310 mc, ClientModule module) {
        Object screen = mc.field_1755;
        if (screen == null) {
            return false;
        }
        try {
            for (Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    if (!f.getType().getSimpleName().equals("ClickGuiRenderer")) {
                        continue;
                    }
                    f.setAccessible(true);
                    Object renderer = f.get(screen);
                    if (renderer == null) {
                        continue;
                    }
                    for (java.lang.reflect.Method m : renderer.getClass().getDeclaredMethods()) {
                        if (m.getName().equals("openSettings") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(module)) {
                            m.setAccessible(true);
                            m.invoke(renderer, module);
                            return true;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
