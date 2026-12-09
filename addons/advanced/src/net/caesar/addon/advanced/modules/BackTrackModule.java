package net.caesar.addon.advanced.modules;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_2596;
import net.minecraft.class_2684;
import net.minecraft.class_2777;
import net.minecraft.class_310;
import net.minecraft.class_634;
import net.minecraft.class_638;
import net.minecraft.class_746;

/**
 * BackTrack: delays the position updates of other players by a few milliseconds while they are inside the window
 * you pick, so your screen shows them where they were a moment ago. Updates of one player always stay in order, and a
 * player who already has delayed updates keeps being delayed until his queue is empty (no jumping back and forth).
 * Nothing is dropped: everything is replayed on the game thread after the delay, or at once when the module stops.
 *
 * Assumption: this only changes what your client shows. How the server weighs the older position is up to the server;
 * latency compensation differs per server and is not modelled here.
 */
public final class BackTrackModule extends ClientModule {
    private final NumberSetting delay = this.addSetting("delay", new NumberSetting("Delay (ms)", 120.0f, 20.0f, 500.0f).step(10.0f));
    private final NumberSetting minRange = this.addSetting("min-range", new NumberSetting("Start Delaying From", 2.0f, 0.0f, 8.0f).step(0.5f));
    private final NumberSetting maxRange = this.addSetting("max-range", new NumberSetting("Stop Delaying After", 7.0f, 3.0f, 16.0f).step(0.5f));
    private final BooleanSetting onlyHoldingAttack = this.addSetting("attack-only", new BooleanSetting("Only While Aiming At A Player", false));

    private record Held(class_2596<?> packet, int entityId, long due) {
    }

    private final ConcurrentLinkedQueue<Held> queue = new ConcurrentLinkedQueue<>();
    private final Map<Integer, Integer> pending = new HashMap<>();
    private final Object lock = new Object();

    public BackTrackModule() {
        super("backtrack", "BackTrack", "Delays other players' position updates by a few milliseconds so you hit where they were a moment ago.", ModuleCategory.COMBAT);
    }

    @Override
    protected void onDisable() {
        this.releaseAll();
    }

    @EventHandler
    public void onPacket(PacketReceiveNettyEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 world = mc.field_1687;
        class_746 me = mc.field_1724;
        if (world == null || me == null) {
            return;
        }
        int id;
        if (event.packet instanceof class_2684 rel) {
            class_1297 e = rel.method_11645(world);
            id = e == null ? Integer.MIN_VALUE : e.method_5628();
        } else if (event.packet instanceof class_2777 abs) {
            id = abs.comp_3237();
        } else {
            return;
        }
        if (id == Integer.MIN_VALUE || id == me.method_5628()) {
            return;
        }
        class_1297 target = world.method_8469(id);
        if (!(target instanceof class_1657)) {
            return;
        }
        boolean alreadyHeld;
        synchronized (this.lock) {
            alreadyHeld = this.pending.getOrDefault(id, 0) > 0;
        }
        if (!alreadyHeld && !this.inWindow(me, target)) {
            return;
        }
        event.setCancelled(true);
        synchronized (this.lock) {
            this.pending.merge(id, 1, Integer::sum);
        }
        this.queue.add(new Held(event.packet, id, System.currentTimeMillis() + (long) this.delay.get()));
    }

    private boolean inWindow(class_746 me, class_1297 target) {
        double d = Math.sqrt(me.method_5858(target));
        if (d < this.minRange.get() || d > this.maxRange.get()) {
            return false;
        }
        if (!this.onlyHoldingAttack.get()) {
            return true;
        }
        class_1297 aimed = class_310.method_1551().field_1692;
        return aimed != null && aimed.method_5628() == target.method_5628();
    }

    @EventHandler(stage = Stage.PRE)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || mc.field_1687 == null) {
            this.queue.clear();
            synchronized (this.lock) {
                this.pending.clear();
            }
            return;
        }
        long now = System.currentTimeMillis();
        Held h;
        while ((h = this.queue.peek()) != null && h.due() <= now) {
            this.queue.poll();
            this.replay(h);
        }
    }

    private void releaseAll() {
        Held h;
        while ((h = this.queue.poll()) != null) {
            this.replay(h);
        }
        synchronized (this.lock) {
            this.pending.clear();
        }
    }

    @SuppressWarnings("unchecked")
    private void replay(Held h) {
        synchronized (this.lock) {
            this.pending.computeIfPresent(h.entityId(), (k, v) -> v <= 1 ? null : v - 1);
        }
        class_634 handler = class_310.method_1551().method_1562();
        if (handler != null) {
            ((class_2596<class_634>) h.packet()).method_65081(handler);
        }
    }
}
