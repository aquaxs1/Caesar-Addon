package net.caesar.addon.advanced.modules;

import java.util.HashSet;
import java.util.Set;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1297;
import net.minecraft.class_1665;
import net.minecraft.class_1685;
import net.minecraft.class_1701;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_2241;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_638;
import net.minecraft.class_746;

/**
 * Auto Cart: a bow / crossbow PvP helper. Every arrow you shoot is followed through the air with the arrow physics
 * (drag 0.99, gravity 0.05 per tick, 0.6 drag in water); where it will land, a rail and a TNT minecart are placed, so
 * a flaming arrow (Flame bow, or a crossbow shot through lava / fire) sets the cart off right under the target.
 * Needs a rail and a TNT minecart in the hotbar. The previously selected slot is always put back.
 *
 * Units: blocks and ticks. The prediction ignores entities (a target that moves after the shot is not tracked), and
 * placement only happens within "Max Place Distance" of you because that is how far block placing reaches.
 */
public final class AutoCartModule extends ClientModule {
    private final NumberSetting reach = this.addSetting("reach", new NumberSetting("Max Place Distance", 5.0f, 2.0f, 6.0f).step(0.5f));
    private final NumberSetting delay = this.addSetting("delay", new NumberSetting("Place Delay (ms)", 100.0f, 0.0f, 500.0f).step(25.0f));

    private final Set<Integer> handled = new HashSet<>();
    private long nextPlace;

    public AutoCartModule() {
        super("auto-cart", "Auto Cart", "Shoot an arrow and a rail with a TNT minecart is placed where it lands. Needs both in the hotbar.", ModuleCategory.COMBAT);
    }

    @Override
    protected void onEnable() {
        this.handled.clear();
        this.nextPlace = 0L;
    }

    @Override
    protected void onDisable() {
        this.handled.clear();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        class_638 world = mc.field_1687;
        if (me == null || world == null || mc.field_1761 == null) {
            return;
        }
        Set<Integer> seen = new HashSet<>();
        boolean stocked = hotbar(me, class_1802.field_8129) != -1 && hotbar(me, class_1802.field_8069) != -1;
        for (class_1297 e : world.method_18112()) {
            if (!(e instanceof class_1665 arrow) || e instanceof class_1685 || arrow.method_24921() != me) {
                continue;
            }
            int id = arrow.method_5628();
            seen.add(id);
            if (this.handled.contains(id) || !stocked || arrow.method_24828() || arrow.method_18798().method_1027() < 1.0E-4) {
                continue;
            }
            class_2338 spot = this.landing(world, arrow);
            if (spot == null) {
                continue;
            }
            double max = this.reach.get();
            if (me.method_5707(class_243.method_24953(spot)) > max * max) {
                this.handled.add(id);
            } else if (this.place(mc, me, world, spot) || arrow.method_24828()) {
                this.handled.add(id);
            }
        }
        this.handled.retainAll(seen);
    }

    private class_2338 landing(class_638 world, class_1665 arrow) {
        class_243 pos = arrow.method_73189();
        class_243 vel = arrow.method_18798();
        for (int i = 0; i < 80; i++) {
            class_243 from = pos;
            pos = pos.method_1019(vel);
            double drag = world.method_8316(class_2338.method_49637(from.field_1352, from.field_1351, from.field_1350)).method_15769() ? 0.99 : 0.6;
            vel = vel.method_1021(drag).method_1031(0.0, -0.05, 0.0);
            class_3965 hit = world.method_17742(new class_3959(from, pos, class_3959.class_3960.field_17558, class_3959.class_242.field_1348, arrow));
            if (hit.method_17783() != net.minecraft.class_239.class_240.field_1333) {
                return this.spotFor(world, hit);
            }
            if (pos.field_1351 < world.method_31607() - 2) {
                break;
            }
        }
        return null;
    }

    private class_2338 spotFor(class_638 world, class_3965 hit) {
        class_2338 b = hit.method_17777();
        if (isRail(world, b)) {
            return b;
        }
        class_2338 first = hit.method_17780() == class_2350.field_11036 ? b.method_10084() : b;
        if (railSpot(world, first)) {
            return first;
        }
        if (railSpot(world, b.method_10084())) {
            return b.method_10084();
        }
        return railSpot(world, b.method_10074()) ? b.method_10074() : null;
    }

    private static boolean isRail(class_638 world, class_2338 pos) {
        return world.method_8320(pos).method_26204() instanceof class_2241;
    }

    private static boolean railSpot(class_638 world, class_2338 pos) {
        if (isRail(world, pos)) {
            return true;
        }
        class_2680 s = world.method_8320(pos);
        if (!s.method_45474() && !s.method_26215()) {
            return false;
        }
        class_2338 below = pos.method_10074();
        return world.method_8320(below).method_26206(world, below, class_2350.field_11036);
    }

    private static int hotbar(class_746 me, class_1792 item) {
        for (int i = 0; i < 9; i++) {
            if (me.method_31548().method_5438(i).method_31574(item)) {
                return i;
            }
        }
        return -1;
    }

    private boolean cartAt(class_638 world, class_2338 pos) {
        class_238 box = new class_238(pos).method_1009(0.2, 1.0, 0.2);
        for (class_1297 e : world.method_8333(null, box, x -> true)) {
            if (e instanceof class_1701) {
                return true;
            }
        }
        return false;
    }

    private boolean place(class_310 mc, class_746 me, class_638 world, class_2338 spot) {
        int rail = hotbar(me, class_1802.field_8129), cart = hotbar(me, class_1802.field_8069);
        if (rail == -1 || cart == -1) {
            return false;
        }
        int before = me.method_31548().method_67532();
        try {
            if (!isRail(world, spot)) {
                me.method_31548().method_61496(rail);
                class_3965 onFloor = new class_3965(new class_243(spot.method_10263() + 0.5, spot.method_10264(), spot.method_10260() + 0.5), class_2350.field_11036, spot.method_10074(), false);
                class_1269 r = mc.field_1761.method_2896(me, class_1268.field_5808, onFloor);
                if (r.method_23665()) {
                    me.method_6104(class_1268.field_5808);
                } else if (!isRail(world, spot)) {
                    return false;
                }
            }
            if (this.cartAt(world, spot)) {
                return true;
            }
            if (System.currentTimeMillis() < this.nextPlace) {
                return false;
            }
            me.method_31548().method_61496(cart);
            class_3965 onRail = new class_3965(new class_243(spot.method_10263() + 0.5, spot.method_10264() + 0.15, spot.method_10260() + 0.5), class_2350.field_11036, spot, false);
            if (mc.field_1761.method_2896(me, class_1268.field_5808, onRail).method_23665()) {
                me.method_6104(class_1268.field_5808);
                this.nextPlace = System.currentTimeMillis() + (long) this.delay.get();
            }
            return this.cartAt(world, spot);
        } finally {
            me.method_31548().method_61496(before);
        }
    }
}
