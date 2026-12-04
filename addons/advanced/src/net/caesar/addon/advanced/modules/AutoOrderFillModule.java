package net.caesar.addon.advanced.modules;

import java.util.Locale;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_746;
import net.minecraft.class_7923;

/**
 * Delivers your items to other players' orders on its own: runs /order, picks the best-paying order for your item that
 * pays at least your minimum, puts the items in and closes (or confirms) the delivery menu. Repeats while you have the item.
 */
public final class AutoOrderFillModule extends ClientModule {
    private final StringSetting item = this.addSetting("item", new StringSetting("Item", "minecraft:diamond").hint("e.g. minecraft:diamond"));
    private final StringSetting command = this.addSetting("command", new StringSetting("Command", "order"));
    private final StringSetting minPrice = this.addSetting("min-price", new StringSetting("Min Price Each", "0").hint("e.g. 1.5k"));
    private final ModeSetting deliverBy = this.addSetting("deliver-by", new ModeSetting("Deliver By", "Close Menu", "Close Menu", "Confirm Slot"));
    private final NumberSetting minItems = this.addSetting("min-items", new NumberSetting("Min Items", 64.0f, 1.0f, 2304.0f).step(1.0f));
    private final NumberSetting interval = this.addSetting("interval", new NumberSetting("Every (s)", 15.0f, 5.0f, 600.0f).step(1.0f));

    private enum State { IDLE, LIST, DELIVER, CONFIRM }

    private State state = State.IDLE;
    private long stateAt, nextAt, stepAt;
    private int listMenu = -1, deliverMenu = -1, delivered, failures;
    private int moved;

    public AutoOrderFillModule() {
        super("auto-order-fill", "Auto Order Fill", "Fills other players' /order requests with your items on its own, from your minimum price up.", ModuleCategory.DONUT_MACROS);
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    protected void onEnable() {
        this.state = State.IDLE;
        this.nextAt = 0;
        this.failures = 0;
        this.delivered = 0;
    }

    @Override
    protected void onDisable() {
        class_310 mc = class_310.method_1551();
        if (this.state != State.IDLE && mc.field_1724 != null && mc.field_1755 != null) {
            mc.field_1724.method_7346();
        }
        this.state = State.IDLE;
    }

    private String target() {
        String t = this.item.get().trim().toLowerCase(Locale.ROOT);
        return t.isEmpty() || t.contains(":") ? t : "minecraft:" + t;
    }

    private boolean matches(class_1799 s) {
        return !s.method_7960() && class_7923.field_41178.method_10221(s.method_7909()).toString().equals(this.target());
    }

    private int have(class_746 me) {
        class_1661 inv = me.method_31548();
        int n = 0;
        for (int i = 0; i < 36; i++) {
            if (this.matches(inv.method_5438(i))) {
                n += inv.method_5438(i).method_7947();
            }
        }
        return n;
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (me == null || mc.method_1562() == null || mc.field_1761 == null || me.method_29504()) {
            this.state = State.IDLE;
            return;
        }
        long now = System.currentTimeMillis();
        class_1703 h = me.field_7512;
        switch (this.state) {
            case IDLE -> {
                if (now < this.nextAt || mc.field_1755 != null || this.target().isEmpty() || this.have(me) < this.minItems.getInt()) {
                    return;
                }
                String cmd = this.command.get().trim();
                me.field_3944.method_45730(cmd.startsWith("/") ? cmd.substring(1) : cmd);
                this.nextAt = now + (long) (this.interval.get() * 1000.0f) + (this.failures > 0 ? 30000L : 0L);
                this.state = State.LIST;
                this.stateAt = now;
                this.listMenu = -1;
            }
            case LIST -> {
                if (h == me.field_7498 || mc.field_1755 == null) {
                    if (now - this.stateAt > 8000L) {
                        this.fail(me, "The order menu did not open");
                    }
                    return;
                }
                if (this.listMenu == -1) {
                    this.listMenu = h.field_7763;
                    this.stepAt = now + 400L; // let the menu fill in
                    return;
                }
                if (now < this.stepAt) {
                    return;
                }
                double min = FakeStatsCommands.parse(this.minPrice.get());
                min = Double.isNaN(min) ? 0.0 : min;
                class_1735 best = null;
                double bestPrice = -1;
                for (class_1735 s : h.field_7761) {
                    if (s.field_7871 instanceof class_1661 || !this.matches(s.method_7677())) {
                        continue;
                    }
                    double p = AhText.listingPrice(s.method_7677());
                    if (p >= min && p > bestPrice) {
                        best = s;
                        bestPrice = p;
                    }
                }
                if (best == null) {
                    this.done(me, true, false);
                    this.failures = 0;
                    return;
                }
                mc.field_1761.method_2906(h.field_7763, best.field_7874, 0, class_1713.field_7790, me);
                this.state = State.DELIVER;
                this.stateAt = now;
                this.deliverMenu = -1;
            }
            case DELIVER -> {
                if (h == me.field_7498 || mc.field_1755 == null || h.field_7763 == this.listMenu) {
                    if (now - this.stateAt > 5000L) {
                        this.fail(me, "The delivery menu did not open");
                    }
                    return;
                }
                if (this.deliverMenu == -1) {
                    this.deliverMenu = h.field_7763;
                    this.moved = 0;
                    this.stepAt = now + 250L;
                    return;
                }
                if (now < this.stepAt) {
                    return;
                }
                int clicks = 0;
                for (class_1735 s : h.field_7761) {
                    if (!(s.field_7871 instanceof class_1661) || s.method_34266() >= 36 || !this.matches(s.method_7677())) {
                        continue;
                    }
                    int before = s.method_7677().method_7947();
                    mc.field_1761.method_2906(h.field_7763, s.field_7874, 0, class_1713.field_7794, me);
                    int after = s.method_7681() ? s.method_7677().method_7947() : 0;
                    this.moved += Math.max(0, before - after);
                    if (++clicks >= 6) {
                        break;
                    }
                }
                this.stepAt = now + 120L;
                if (clicks == 0 || now - this.stateAt > 15000L) {
                    if (this.deliverBy.is("Confirm Slot")) {
                        int last = 0;
                        for (class_1735 s : h.field_7761) {
                            if (!(s.field_7871 instanceof class_1661)) {
                                last = Math.max(last, s.field_7874);
                            }
                        }
                        mc.field_1761.method_2906(h.field_7763, last, 0, class_1713.field_7790, me);
                        this.state = State.CONFIRM;
                        this.stepAt = now + 700L;
                    } else {
                        this.done(me, true, true);
                    }
                }
            }
            case CONFIRM -> {
                if (now >= this.stepAt) {
                    this.done(me, true, true);
                }
            }
        }
    }

    private void done(class_746 me, boolean close, boolean deliveredSome) {
        if (close && class_310.method_1551().field_1755 != null) {
            me.method_7346();
        }
        if (deliveredSome && this.moved > 0) {
            this.delivered += this.moved;
            this.failures = 0;
            ModuleChat.actionBar(this, ModuleChat.body().text("Delivered ").value(this.delivered).text(" items to orders this session"));
        }
        this.moved = 0;
        this.state = State.IDLE;
    }

    private void fail(class_746 me, String why) {
        if (this.failures++ == 0) {
            ModuleChat.send(this, ModuleChat.body().warn(why).text(", trying again in 30s."));
        }
        this.done(me, class_310.method_1551().field_1755 != null, false);
    }
}
