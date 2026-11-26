/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.misc.automation;

import java.util.Locale;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_412;
import net.minecraft.class_4185;
import net.minecraft.class_419;
import net.minecraft.class_437;
import net.minecraft.class_442;
import net.minecraft.class_500;
import net.minecraft.class_639;
import net.minecraft.class_642;

@Environment(value=EnvType.CLIENT)
public final class AutoReconnectModule
extends ClientModule {
    private final NumberSetting delay = this.addSetting("delay", new NumberSetting("Delay", 5.0f, 3.0f, 60.0f).step(1.0f));
    private class_642 lastServer;
    private class_437 activeScreen;
    private class_4185 reconnectButton;
    private int ticksLeft;

    public AutoReconnectModule() {
        super("auto-reconnect", "Auto Reconnect", "Reconnects to the last server after an unexpected disconnect.", ModuleCategory.MISC);
        TickEvent.TYPE.listen(this, this::trackServer);
        ScreenEvents.AFTER_INIT.register(this::onScreenInit);
    }

    private void trackServer(TickEvent event) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || mc.field_1687 == null) {
            return;
        }
        class_642 server = mc.method_1542() ? null : mc.method_1558();
        this.lastServer = server == null || server.method_2994() || server.method_52811() ? null : server;
    }

    private void onScreenInit(class_310 client, class_437 screen, int scaledWidth, int scaledHeight) {
        class_4185 button;
        if (screen instanceof class_442 || screen instanceof class_500) {
            this.lastServer = null;
            return;
        }
        if (!(screen instanceof class_419) || this.lastServer == null) {
            return;
        }
        class_642 server = this.lastServer;
        boolean auto = this.isEnabled();
        if (screen == this.activeScreen) {
            Screens.getButtons(screen).remove(this.reconnectButton);
        } else {
            this.activeScreen = screen;
            this.ticksLeft = Math.round(this.delay.get() * 20.0f);
        }
        this.reconnectButton = button = class_4185.method_46430(AutoReconnectModule.reconnectLabel(auto, this.ticksLeft), btn -> {
            btn.field_22763 = false;
            this.reconnect(client, server);
        }).method_46434(scaledWidth - 150 - 10, scaledHeight - 20 - 10, 150, 20).method_46431();
        Screens.getButtons(screen).add(button);
        if (auto) {
            ScreenEvents.afterTick(screen).register(s -> {
                --this.ticksLeft;
                if (this.ticksLeft <= 0) {
                    button.field_22763 = false;
                    this.reconnect(client, server);
                    return;
                }
                button.method_25355(AutoReconnectModule.reconnectLabel(true, this.ticksLeft));
            });
        }
    }

    private void reconnect(class_310 client, class_642 server) {
        class_639 address = class_639.method_2950(server.field_3761);
        class_412.method_36877(new class_500(new class_442()), client, address, server, false, null);
    }

    private static class_2561 reconnectLabel(boolean auto, int ticksLeft) {
        return auto ? class_2561.method_43470(String.format(Locale.ROOT, "Reconnect (%.1f)", (double)ticksLeft / 20.0)) : class_2561.method_43470("Reconnect");
    }
}
