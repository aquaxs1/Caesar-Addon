package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;
import net.anubis.client.event.EventPriority;
import net.anubis.client.event.impl.KeyInputEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.input.ModuleKeybinds;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.KeySetting;
import net.anubis.client.module.setting.StringListSetting;
import net.minecraft.class_310;
import net.minecraft.class_433;
import net.minecraft.class_437;
import net.minecraft.class_442;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

/**
 * Mod Hider (was Self Destruct): one click, or the module's own key, switches every module off, closes the open menu and
 * clears the chat window, so nothing of the client is on screen. The Restore key turns back on exactly the modules that
 * were running. Nothing is deleted and no file is touched; the client is simply quiet until you restore it.
 * The list of hidden modules is kept in the config, so Restore also works after a restart. Hiding again adds to the
 * list: modules that keep themselves on (Hand Pose) used to replace it, and Restore had nothing left to bring back.
 */
public final class ModHiderModule extends ClientModule {
    private static boolean installed;
    private static ModHiderModule self;
    /** Switched back on by the client itself, so there is no point in hiding them. */
    private static final java.util.Set<String> ALWAYS_ON = java.util.Set.of("hand-pose");
    private static boolean mouseDown;

    private final BooleanSetting clearChat = this.addSetting("clear-chat", new BooleanSetting("Clear Chat Window", true));
    private final BooleanSetting closeMenu = this.addSetting("close-menu", new BooleanSetting("Close Open Menu", true));
    private final KeySetting restoreKey = this.addSetting("restore-key", new KeySetting("Restore Key", 269));
    private final StringListSetting hidden = this.addSetting("hidden-modules", new StringListSetting("Hidden Modules"));

    public ModHiderModule() {
        super("mod-hider", "Mod Hider", "Switches every module off and clears the screen in one click. The Restore key brings back what was running.", ModuleCategory.CLIENT);
        self = this;
        this.addSetting("restore", new ActionSetting("Restore Modules", this::restore));
        this.hidden.visibleWhen(() -> false);
        install();
    }

    @Override
    public boolean isAction() {
        return true;
    }

    @Override
    public void onClick() {
        // one key for both: it hides when something runs and restores when everything is hidden
        if (this.keybind() >= 0 && this.keybind() == this.restoreKey.value() && hiding() && this.running().isEmpty()) {
            this.restore();
        } else {
            this.hide();
        }
    }

    /** True while modules are hidden and wait for Restore. */
    static boolean hiding() {
        return self != null && self.hidden.size() > 0;
    }

    private List<ClientModule> running() {
        List<ClientModule> running = new ArrayList<>();
        for (ClientModule m : new ArrayList<>(ModuleRegistry.enabled())) {
            if (m != this && !ALWAYS_ON.contains(m.id())) {
                running.add(m);
            }
        }
        return running;
    }

    private static void restoreKeyPressed() {
        ModHiderModule m = self;
        class_437 screen = class_310.method_1551().field_1755;
        // not while typing or picking a key in a menu; the title screen and the pause menu are fine
        if (m != null && m.keybind() != m.restoreKey.value() && (screen == null || screen instanceof class_442 || screen instanceof class_433)) {
            m.restore();
        }
    }

    private static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        // first in line: another module that swallows the key must not keep Restore from seeing it
        KeyInputEvent.TYPE.listen(ModHiderModule.class, EventPriority.HIGHEST, e -> {
            if (self != null && e.action == 1 && e.key >= 0 && e.key == self.restoreKey.value()) {
                restoreKeyPressed();
            }
        });
        // mouse buttons (stored as 1000 + button) send no key event
        TickEvent.TYPE.listen(ModHiderModule.class, e -> {
            int button = self == null ? -1 : self.restoreKey.value() - ModuleKeybinds.MOUSE_OFFSET;
            boolean down = button >= 0 && button < 8 && GLFW.glfwGetMouseButton(class_310.method_1551().method_22683().method_4490(), button) == GLFW.GLFW_PRESS;
            if (down && !mouseDown) {
                restoreKeyPressed();
            }
            mouseDown = down;
        });
    }

    private void hide() {
        class_310 mc = class_310.method_1551();
        List<String> known = this.hidden.get();
        for (ClientModule m : this.running()) {
            if (!known.contains(m.id())) {
                this.hidden.addValue(m.id());
            }
            try {
                m.setEnabled(false);
            } catch (Throwable t) {
                LoggerFactory.getLogger("Caesar").warn("[Caesar] Mod Hider could not switch off {}", m.id(), t);
            }
        }
        mc.execute(() -> {
            if (this.closeMenu.get() && mc.field_1755 != null) {
                mc.method_1507(null);
            }
            if (this.clearChat.get() && mc.field_1705 != null) {
                mc.field_1705.method_1743().method_1808(true);
            }
        });
    }

    private void restore() {
        List<String> ids = new ArrayList<>(this.hidden.get());
        if (ids.isEmpty()) {
            return;
        }
        for (ClientModule m : new ArrayList<>(ModuleRegistry.all())) {
            if (m != this && ids.contains(m.id()) && !m.isEnabled()) {
                try {
                    m.setEnabled(true);
                } catch (Throwable t) { // one broken module must not keep the others off
                    LoggerFactory.getLogger("Caesar").warn("[Caesar] Mod Hider could not restore {}", m.id(), t);
                }
            }
        }
        this.hidden.clear();
    }
}
