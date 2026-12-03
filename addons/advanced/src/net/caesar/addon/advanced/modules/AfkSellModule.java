package net.caesar.addon.advanced.modules;

import java.util.Locale;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringListSetting;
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
 * Sells on its own while you are away: whenever sellable items are in your inventory it runs /sell, moves them into the
 * sell menu and closes it (or clicks the confirm slot, or only runs a command such as /sell all). With "Sell Zone" it only
 * sells while you stand in the spot you saved, e.g. under the hopper or drop chute of an AFK farm.
 */
public final class AfkSellModule extends ClientModule {
    private final ModeSetting method = this.addSetting("method", new ModeSetting("Sell By", "Close Menu", "Close Menu", "Confirm Slot", "Command Only"));
    private final StringSetting command = this.addSetting("command", new StringSetting("Command", "sell"));
    private final NumberSetting minStacks = this.addSetting("min-stacks", new NumberSetting("Min Stacks", 1.0f, 1.0f, 36.0f).step(1.0f));
    private final NumberSetting interval = this.addSetting("interval", new NumberSetting("Every (s)", 10.0f, 3.0f, 300.0f).step(1.0f));
    private final StringListSetting neverSell = this.addSetting("never-sell", new StringListSetting("Never Sell", "minecraft:netherite_sword", "minecraft:golden_apple", "minecraft:enchanted_golden_apple", "minecraft:totem_of_undying", "minecraft:elytra", "minecraft:shulker_box").itemPicker());
    private final BooleanSetting keepTools = this.addSetting("keep-gear", new BooleanSetting("Keep Gear", true));
    private final BooleanSetting zone = this.addSetting("zone", new BooleanSetting("Sell Zone", false));
    private final NumberSetting radius = this.addSetting("zone-radius", new NumberSetting("Zone Radius", 3.0f, 1.0f, 16.0f).step(1.0f));
    private final StringSetting zonePos = this.addSetting("zone-pos", new StringSetting("Zone Position", ""));

    private enum State { IDLE, OPENING, MOVING, CONFIRMING }

    private State state = State.IDLE;
    private long stateAt, nextRoundAt, nextStepAt;
    private int menuId = -1, movedThisRound, sold, failures;

    public AfkSellModule() {
        super("afk-sell", "AFK Sell", "Sells your loot on its own while you are away: opens /sell, puts everything in and closes it. Optional sell zone.", ModuleCategory.DONUT_MACROS);
        this.addSetting("set-zone", new ActionSetting("Set Zone Here", this::setZone));
        this.radius.visibleWhen(this.zone::get);
        this.zonePos.visibleWhen(this.zone::get);
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    protected void onEnable() {
        this.state = State.IDLE;
        this.nextRoundAt = 0;
        this.failures = 0;
        this.sold = 0;
    }

    @Override
    protected void onDisable() {
        class_310 mc = class_310.method_1551();
        if (this.state != State.IDLE && mc.field_1724 != null && mc.field_1724.field_7512.field_7763 == this.menuId) {
            mc.field_1724.method_7346();
        }
        this.state = State.IDLE;
    }

    private void setZone() {
        class_746 me = class_310.method_1551().field_1724;
        if (me == null) {
            return;
        }
        this.zonePos.set(String.format(Locale.ROOT, "%.1f %.1f %.1f", me.method_23317(), me.method_23318(), me.method_23321()));
        this.zone.set(true);
        ModuleChat.send(this, ModuleChat.body().text("Sell zone saved at ").value(this.zonePos.get()).text("."));
    }

    private boolean inZone(class_746 me) {
        if (!this.zone.get()) {
            return true;
        }
        String[] p = this.zonePos.get().trim().split("[ ,]+");
        if (p.length != 3) {
            return false;
        }
        try {
            double dx = me.method_23317() - Double.parseDouble(p[0]), dy = me.method_23318() - Double.parseDouble(p[1]), dz = me.method_23321() - Double.parseDouble(p[2]);
            double r = this.radius.get();
            return dx * dx + dz * dz <= r * r && Math.abs(dy) <= Math.max(2.0, r);
        } catch (NumberFormatException e) {
            return false;
        }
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
        switch (this.state) {
            case IDLE -> {
                if (now < this.nextRoundAt || mc.field_1755 != null || !this.inZone(me) || this.sellableStacks(me) < this.minStacks.getInt()) {
                    return;
                }
                String cmd = this.command.get().trim();
                if (cmd.startsWith("/")) {
                    cmd = cmd.substring(1);
                }
                if (cmd.isEmpty()) {
                    return;
                }
                me.field_3944.method_45730(cmd);
                this.nextRoundAt = now + (long) (this.interval.get() * 1000.0f) + (this.failures > 0 ? 30000L : 0L);
                if (this.method.is("Command Only")) {
                    return;
                }
                this.state = State.OPENING;
                this.stateAt = now;
            }
            case OPENING -> {
                class_1703 h = me.field_7512;
                if (h != me.field_7498 && mc.field_1755 != null && containerSlots(h) >= 9) {
                    this.menuId = h.field_7763;
                    this.movedThisRound = 0;
                    this.state = State.MOVING;
                    this.nextStepAt = now + 250L;
                } else if (now - this.stateAt > 8000L) {
                    this.state = State.IDLE;
                    if (this.failures++ == 0) {
                        ModuleChat.send(this, ModuleChat.body().warn("The sell menu did not open").text(", trying again in 30s."));
                    }
                }
            }
            case MOVING -> {
                class_1703 h = me.field_7512;
                if (h.field_7763 != this.menuId || mc.field_1755 == null) {
                    this.finish(me, false);
                    return;
                }
                if (now < this.nextStepAt) {
                    return;
                }
                int moved = 0;
                for (class_1735 slot : h.field_7761) {
                    if (!(slot.field_7871 instanceof class_1661) || slot.method_34266() >= 36 || !slot.method_7681()) {
                        continue;
                    }
                    class_1799 stack = slot.method_7677();
                    if (!this.sellable(stack)) {
                        continue;
                    }
                    int before = stack.method_7947();
                    mc.field_1761.method_2906(h.field_7763, slot.field_7874, 0, class_1713.field_7794, me);
                    int after = slot.method_7681() ? slot.method_7677().method_7947() : 0;
                    if (after < before) {
                        this.movedThisRound += before - after;
                    }
                    if (++moved >= 6) {
                        break;
                    }
                }
                this.nextStepAt = now + 120L;
                if (moved == 0 || this.sellableStacks(me) == 0 || now - this.stateAt > 15000L || !containerHasRoom(h)) {
                    if (this.method.is("Confirm Slot")) {
                        int last = containerSlots(h) - 1;
                        mc.field_1761.method_2906(h.field_7763, last, 0, class_1713.field_7790, me);
                        this.state = State.CONFIRMING;
                        this.nextStepAt = now + 600L;
                    } else {
                        this.finish(me, true);
                    }
                }
            }
            case CONFIRMING -> {
                if (now >= this.nextStepAt) {
                    this.finish(me, true);
                }
            }
        }
    }

    private void finish(class_746 me, boolean close) {
        if (close && me.field_7512.field_7763 == this.menuId) {
            me.method_7346();
        }
        if (this.movedThisRound > 0) {
            this.failures = 0;
            this.sold += this.movedThisRound;
            ModuleChat.actionBar(this, ModuleChat.body().text("Sold ").value(this.sold).text(" items this session"));
        }
        this.movedThisRound = 0;
        this.menuId = -1;
        this.state = State.IDLE;
    }

    private int sellableStacks(class_746 me) {
        class_1661 inv = me.method_31548();
        int n = 0;
        for (int i = 0; i < 36; i++) {
            if (this.sellable(inv.method_5438(i))) {
                n++;
            }
        }
        return n;
    }

    private boolean sellable(class_1799 stack) {
        if (stack == null || stack.method_7960()) {
            return false;
        }
        if (this.keepTools.get() && stack.method_7963()) {
            return false; // tools, weapons and armour: anything that can break
        }
        String id = class_7923.field_41178.method_10221(stack.method_7909()).toString();
        for (String raw : this.neverSell.get()) {
            String e = raw.trim().toLowerCase(Locale.ROOT);
            if (e.isEmpty()) {
                continue;
            }
            if (!e.contains(":")) {
                e = "minecraft:" + e;
            }
            if (id.equals(e) || e.endsWith("*") && id.startsWith(e.substring(0, e.length() - 1))) {
                return false;
            }
        }
        return true;
    }

    private static int containerSlots(class_1703 h) {
        int n = 0;
        for (class_1735 s : h.field_7761) {
            if (!(s.field_7871 instanceof class_1661)) {
                n++;
            }
        }
        return n;
    }

    private static boolean containerHasRoom(class_1703 h) {
        for (class_1735 s : h.field_7761) {
            if (!(s.field_7871 instanceof class_1661) && !s.method_7681()) {
                return true;
            }
        }
        return false;
    }
}
