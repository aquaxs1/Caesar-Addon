package net.caesar.addon.advanced.modules;

import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.KeyInputEvent;
import net.anubis.client.event.impl.MouseInputEvent;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.KeySetting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_2596;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_7439;

/**
 * Keys for /home and /sethome. Set Home needs a double tap so a home is never moved by accident, the teleport confirm
 * menu is answered for you, and the server's home and teleport chat lines are kept out of the chat (errors still show).
 */
public final class QuickHomeModule extends ClientModule {
    private final StringSetting home = this.addSetting("home", new StringSetting("Home Name", "1").hint("e.g. 1 or base"));
    private final KeySetting homeKey = this.addSetting("home-key", new KeySetting("Home Key", -1));
    private final KeySetting setKey = this.addSetting("set-key", new KeySetting("Set Home Key", -1));
    private final StringSetting second = this.addSetting("second", new StringSetting("Second Home Name", "2").hint("e.g. 2 or farm"));
    private final KeySetting secondKey = this.addSetting("second-key", new KeySetting("Second Home Key", -1));
    private final BooleanSetting doubleTap = this.addSetting("double-tap", new BooleanSetting("Set Home Needs Double Tap", true));
    private final BooleanSetting confirm = this.addSetting("confirm", new BooleanSetting("Confirm Teleport Menu", true));
    private final BooleanSetting hide = this.addSetting("hide", new BooleanSetting("Hide Home Chat", true));

    private volatile long hideUntil;
    private long confirmUntil, setTapAt;
    private class_437 confirmed;

    public QuickHomeModule() {
        super("quick-home", "Quick Home", "Keys for /home and /sethome, with the home chat lines hidden.", ModuleCategory.DONUT);
    }

    @EventHandler
    public void onKey(KeyInputEvent event) {
        if (event.action == 1) {
            this.pressed(event.key);
        }
    }

    @EventHandler
    public void onMouse(MouseInputEvent event) {
        if (event.action == 1) {
            this.pressed(1000 + event.button);
        }
    }

    private void pressed(int key) {
        class_310 mc = class_310.method_1551();
        if (key < 0 || mc.field_1724 == null || mc.method_1562() == null || mc.field_1755 != null) {
            return;
        }
        if (key == this.homeKey.value()) {
            this.go(this.home.get());
        } else if (key == this.secondKey.value()) {
            this.go(this.second.get());
        } else if (key == this.setKey.value()) {
            long now = System.currentTimeMillis();
            if (this.doubleTap.get() && now - this.setTapAt > 700L) {
                this.setTapAt = now;
                ModuleChat.actionBar(this, ModuleChat.body().text("Press again to set home ").value(name(this.home.get())));
                return;
            }
            this.setTapAt = 0L;
            String name = name(this.home.get());
            this.hideUntil = now + 5000L;
            Menus.command("sethome " + name);
            ModuleChat.actionBar(this, ModuleChat.body().good("Home " + name + " set").text(" here."));
        }
    }

    private static String name(String raw) {
        String n = raw == null ? "" : raw.trim();
        return n.isEmpty() ? "1" : n.split("\\s+")[0];
    }

    private void go(String raw) {
        String name = name(raw);
        long now = System.currentTimeMillis();
        this.hideUntil = now + 10000L;
        this.confirmUntil = now + 10000L;
        this.confirmed = null;
        Menus.command("home " + name);
        ModuleChat.actionBar(this, ModuleChat.body().text("Teleporting to home ").value(name).text("..."));
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        if (!this.confirm.get() || System.currentTimeMillis() > this.confirmUntil || !Menus.dialogOpen() || mc.field_1755 == this.confirmed) {
            return;
        }
        String title = Menus.title();
        if ((title.contains("teleport") || title.contains("home")) && Menus.pressButton("confirm", "yes", "accept", "teleport")) {
            this.confirmed = mc.field_1755;
        }
    }

    @EventHandler
    public void onPacket(PacketReceiveNettyEvent event) {
        class_2596<?> packet = event.packet;
        if (!this.hide.get() || System.currentTimeMillis() > this.hideUntil || !(packet instanceof class_7439 chat) || chat.comp_763() == null || chat.comp_906()) {
            return;
        }
        String line = AhText.normalize(chat.comp_763().getString());
        boolean countdown = line.contains("don't move") || line.contains("do not move");
        boolean ours = countdown || line.contains("home") || line.contains("teleport");
        boolean problem = !countdown && (line.contains("n't") || line.contains("not ") || line.contains("no home") || line.contains("cannot") || line.contains("invalid")
            || line.contains("wait") || line.contains("cooldown") || line.contains("limit") || line.contains("max") || line.contains("moved") || line.contains("cancel")
            || line.contains("unknown") || line.contains("fail") || line.contains("error") || line.contains("only") || line.contains("need") || line.contains("already"));
        if (ours && !problem) {
            event.setCancelled(true);
        }
    }
}
