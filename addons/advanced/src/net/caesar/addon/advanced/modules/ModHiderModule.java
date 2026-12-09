package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;
import net.anubis.client.event.impl.KeyInputEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.KeySetting;
import net.minecraft.class_310;

/**
 * Mod Hider (was Self Destruct): one click, or the module's own key, switches every module off, closes the open menu and
 * clears the chat window, so nothing of the client is on screen. The Restore key turns back on exactly the modules that
 * were running. Nothing is deleted and no file is touched; the client is simply quiet until you restore it.
 */
public final class ModHiderModule extends ClientModule {
    private static final List<ClientModule> SAVED = new ArrayList<>();
    private static boolean installed;
    private static ModHiderModule self;

    private final BooleanSetting clearChat = this.addSetting("clear-chat", new BooleanSetting("Clear Chat Window", true));
    private final BooleanSetting closeMenu = this.addSetting("close-menu", new BooleanSetting("Close Open Menu", true));
    private final KeySetting restoreKey = this.addSetting("restore-key", new KeySetting("Restore Key", -1));

    public ModHiderModule() {
        super("mod-hider", "Mod Hider", "Switches every module off and clears the screen in one click. The Restore key brings back what was running.", ModuleCategory.CLIENT);
        self = this;
        install();
    }

    @Override
    public boolean isAction() {
        return true;
    }

    @Override
    public void onClick() {
        this.hide();
    }

    private static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        KeyInputEvent.TYPE.listen(ModHiderModule.class, e -> {
            ModHiderModule m = self;
            if (m != null && e.action == 1 && e.key >= 0 && e.key == m.restoreKey.value() && class_310.method_1551().field_1755 == null) {
                m.restore();
            }
        });
    }

    private void hide() {
        class_310 mc = class_310.method_1551();
        synchronized (SAVED) {
            SAVED.clear();
            for (ClientModule m : new ArrayList<>(ModuleRegistry.enabled())) {
                if (m != this) {
                    SAVED.add(m);
                    m.setEnabled(false);
                }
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
        synchronized (SAVED) {
            for (ClientModule m : SAVED) {
                m.setEnabled(true);
            }
            SAVED.clear();
        }
    }
}
