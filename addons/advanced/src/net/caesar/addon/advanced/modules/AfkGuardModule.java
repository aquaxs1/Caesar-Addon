package net.caesar.addon.advanced.modules;

import java.lang.reflect.Field;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_1661;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_419;
import net.minecraft.class_437;
import net.minecraft.class_746;

/** Watches you while you are AFK and posts to Discord on low health, death, a kick or disconnect, or a full inventory. */
public final class AfkGuardModule extends ClientModule {
    private final StringSetting url = this.addSetting("webhook-url", new StringSetting("Webhook URL", "").hint("https://discord.com/api/webhooks/..."));
    private final BooleanSetting health = this.addSetting("low-health", new BooleanSetting("Low Health", true));
    private final NumberSetting hearts = this.addSetting("hearts", new NumberSetting("Below Hearts", 5.0f, 1.0f, 10.0f).step(0.5f));
    private final BooleanSetting death = this.addSetting("death", new BooleanSetting("Death", true));
    private final BooleanSetting kick = this.addSetting("disconnect", new BooleanSetting("Kick / Disconnect", true));
    private final BooleanSetting full = this.addSetting("inventory-full", new BooleanSetting("Inventory Full", true));
    private final BooleanSetting ping = this.addSetting("ping", new BooleanSetting("Ping @everyone", false));
    private final NumberSetting cooldown = this.addSetting("cooldown", new NumberSetting("Cooldown (s)", 60.0f, 10.0f, 600.0f).step(10.0f));

    private boolean wasLow, wasDead, wasFull, inGame;
    private long lowAt, fullAt;
    private class_437 seenDisconnect;
    private String lastServer = "";

    public AfkGuardModule() {
        super("afk-guard", "AFK Guard", "Sends a Discord message on low health, death, a kick or a full inventory while you are AFK.", ModuleCategory.DONUT);
        this.url.privateValue();
        this.hearts.visibleWhen(this.health::get);
        this.addSetting("test", new ActionSetting("Send Test", () -> this.send("AFK Guard", "AFK Guard is connected. Alerts will appear here.", 0xC8404A, false, true)));
    }

    @Override
    protected void onEnable() {
        this.wasLow = this.wasDead = this.wasFull = false;
        this.seenDisconnect = null;
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        long now = System.currentTimeMillis();
        if (mc.field_1755 instanceof class_419 dc && dc != this.seenDisconnect) {
            this.seenDisconnect = dc;
            if (this.kick.get() && this.inGame) {
                this.send("Disconnected", "You lost the connection to **" + this.lastServer + "**.\n" + reason(dc), 0xE05050, true, false);
            }
            this.inGame = false;
        }
        if (me == null || mc.field_1687 == null) {
            return;
        }
        this.inGame = true;
        this.lastServer = mc.method_1558() != null ? mc.method_1558().field_3761 : "singleplayer";
        String where = String.format("%d %d %d", (int) Math.floor(me.method_23317()), (int) Math.floor(me.method_23318()), (int) Math.floor(me.method_23321()));
        boolean dead = me.method_29504();
        if (dead && !this.wasDead && this.death.get()) {
            this.send("You died", "You died at **" + where + "** on " + this.lastServer + ".", 0xE05050, true, false);
        }
        this.wasDead = dead;
        float hp = me.method_6032() / 2.0f;
        boolean low = !dead && hp < this.hearts.get();
        if (low && !this.wasLow && this.health.get() && now - this.lowAt > this.cooldown.get() * 1000L) {
            this.lowAt = now;
            this.send("Low health", String.format("Only **%.1f hearts** left at **%s**.", hp, where), 0xF0CB78, true, false);
        }
        this.wasLow = low;
        class_1661 inv = me.method_31548();
        boolean isFull = true;
        for (int i = 0; i < 36; i++) {
            if (inv.method_5438(i).method_7960()) {
                isFull = false;
                break;
            }
        }
        if (isFull && !this.wasFull && this.full.get() && now - this.fullAt > this.cooldown.get() * 1000L) {
            this.fullAt = now;
            this.send("Inventory full", "Your inventory is full at **" + where + "**.", 0xF0CB78, false, false);
        }
        this.wasFull = isFull;
    }

    private static String reason(class_437 screen) {
        StringBuilder b = new StringBuilder();
        for (Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (!class_2561.class.isAssignableFrom(f.getType())) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    Object v = f.get(screen);
                    String s = v == null ? "" : ((class_2561) v).getString().trim();
                    if (!s.isEmpty() && b.indexOf(s) < 0) {
                        b.append(b.length() == 0 ? "" : "\n").append(s);
                    }
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                }
            }
        }
        return b.length() == 0 ? "" : "Reason: " + b;
    }

    private void send(String title, String text, int color, boolean urgent, boolean confirm) {
        Webhook.post(this.url.get(), title, text, color, urgent && this.ping.get(), confirm ? msg -> ModuleChat.send(this, msg) : null);
    }
}
