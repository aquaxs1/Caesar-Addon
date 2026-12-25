package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.config.FriendStore;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.BlockUpdateEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.ChallengeToast;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.anubis.client.util.LevelUtil;
import net.minecraft.class_1268;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1923;
import net.minecraft.class_1935;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_315;
import net.minecraft.class_638;
import net.minecraft.class_746;
import net.minecraft.class_7923;

/**
 * Auto Tunnel Runner: walks to the nearest dug tunnel (see {@link TunnelMap}), follows it to its end, goes on to the
 * next one and stops when it comes across a base. On the surface, or when no tunnel is in range, it digs down first and
 * then ahead until one shows up. It steers the player with the normal movement keys and digs like a player would.
 */
public final class AutoTunnelModule extends ClientModule {
    private static final Set<String> LOOT = Set.of("chest", "trapped_chest", "barrel", "ender_chest", "shulker_box", "hopper", "furnace", "blast_furnace",
        "smoker", "dispenser", "dropper", "crafter", "beacon", "enchanting_table", "brewing_stand", "bed", "mob_spawner");
    /** Tunnel cells looked ahead while following one. */
    private static final int AHEAD = 16;
    private static final int STRIP_STEP = 12;

    private enum Phase {
        SEARCH, DESCEND, GO, FOLLOW, STRIP
    }

    private final BooleanSetting one = this.addSetting("one", new BooleanSetting("1x1 Tunnels", true));
    private final BooleanSetting two = this.addSetting("two", new BooleanSetting("2x1 Tunnels", true));
    private final BooleanSetting wide = this.addSetting("wide", new BooleanSetting("3x3 & Wide Tunnels", true));
    private final NumberSetting minLength = this.addSetting("min-length", new NumberSetting("Min Tunnel Length", 10.0f, 6.0f, 48.0f).step(1.0f));
    private final NumberSetting range = this.addSetting("range", new NumberSetting("Search Range", 64.0f, 16.0f, 112.0f).step(16.0f));
    private final BooleanSetting dig = this.addSetting("dig", new BooleanSetting("Dig", true));
    private final NumberSetting digY = this.addSetting("dig-y", new NumberSetting("Dig Down To Y", -20.0f, -55.0f, 40.0f).step(1.0f));
    private final BooleanSetting strip = this.addSetting("strip", new BooleanSetting("Dig Ahead When No Tunnel", true));
    private final NumberSetting maxStrip = this.addSetting("max-strip", new NumberSetting("Max Dig Ahead (blocks)", 300.0f, 20.0f, 2000.0f).step(20.0f));
    private final BooleanSetting sprint = this.addSetting("sprint", new BooleanSetting("Sprint", true));
    private final NumberSetting minPercent = this.addSetting("min-percent", new NumberSetting("Stop At Base Percent", PingLevel.DEFAULT, 20.0f, 99.0f).step(1.0f));
    private final BooleanSetting loot = this.addSetting("stop-storage", new BooleanSetting("Stop At Storage & Spawners", true));
    private final NumberSetting lootRange = this.addSetting("storage-range", new NumberSetting("Storage Range", 16.0f, 4.0f, 48.0f).step(1.0f));
    private final BooleanSetting players = this.addSetting("stop-players", new BooleanSetting("Stop At Players", true));
    private final NumberSetting hearts = this.addSetting("stop-hearts", new NumberSetting("Stop Below Hearts (0 = off)", 5.0f, 0.0f, 10.0f).step(0.5f));
    private final BooleanSetting show = this.addSetting("show", new BooleanSetting("Show Way", true));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFF6FE08A));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));

    private static volatile AutoTunnelModule instance;
    private final ArrayDeque<FindLog.Entry> offers = new ArrayDeque<>();
    private final TunnelMap map = new TunnelMap();
    /** Cells already walked, and tunnels that cannot be reached. */
    private final LongOpenHashSet visited = new LongOpenHashSet();
    private final LongOpenHashSet blocked = new LongOpenHashSet();
    private final LongOpenHashSet known = new LongOpenHashSet();
    private final Set<Long> knownLoot = new HashSet<>();

    private Phase phase = Phase.SEARCH;
    private class_638 level;
    private TunnelMap.Tunnel tunnel;
    private int dirX, dirZ, stripped, stripTurns, tunnelsDone;
    private TunnelPath search;
    private List<class_2338> path = List.of();
    private int step, stuck, replans;
    private double bestLeft;
    private class_2338 mining;
    private int miningTicks, ticks, phaseTicks, waitTicks, lootTicks;
    private boolean keys, mapReady, pathDig;
    private double lastX, lastY, lastZ;
    private double spotX, spotY, spotZ;
    private int spotTicks, deepest, shallowTicks;
    private String bar = "";

    public AutoTunnelModule() {
        super("auto-tunnel-runner", "Auto Tunnel Runner", "Walks to the nearest dug tunnel and follows it until it finds a base. Digs down first when you are on the surface.", ModuleCategory.BASE_RAID);
        instance = this;
        this.digY.visibleWhen(this.dig::get);
        this.strip.visibleWhen(this.dig::get);
        this.maxStrip.visibleWhen(() -> this.dig.get() && this.strip.get());
        this.lootRange.visibleWhen(this.loot::get);
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    // 2.2.6: finders ping from 80 % on, not from 60 % any more. A percentage somebody chose stays.
    @Override
    public int settingsVersion() {
        return 1;
    }

    @Override
    public void migrateSettings(int from) {
        PingLevel.lift(this.minPercent);
    }

    @Override
    protected void onEnable() {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (me == null || mc.field_1687 == null) {
            this.requestDisable();
            return;
        }
        BaseFinderModule finder = BaseFinderModule.instance;
        if (finder != null && !finder.isEnabled()) {
            finder.setEnabled(true);
            ModuleChat.send(this, ModuleChat.body().text("Turned ").value("Base Finder").text(" on, it judges what the runner passes."));
        }
        this.map.reset();
        this.visited.clear();
        this.blocked.clear();
        this.known.clear();
        this.knownLoot.clear();
        this.offers.clear();
        this.level = mc.field_1687;
        this.stripped = 0;
        this.stripTurns = 0;
        this.tunnelsDone = 0;
        this.replans = 0;
        this.bar = "";
        this.ticks = 0;
        this.spotTicks = 0;
        this.deepest = Integer.MAX_VALUE;
        this.shallowTicks = 0;
        this.lastX = me.method_23317();
        this.lastY = me.method_23318();
        this.lastZ = me.method_23321();
        class_2350 facing = class_2350.method_10150(me.method_36454());
        this.dirX = facing.method_10148();
        this.dirZ = facing.method_10165();
        if (finder != null) {
            for (BaseFinderModule.Hit hit : finder.hits(1)) {
                this.known.add(hit.key());
            }
        }
        this.lootNear(mc, me, true);
        this.enter(Phase.SEARCH);
    }

    @Override
    protected void onDisable() {
        this.halt(class_310.method_1551());
        this.search = null;
        this.path = List.of();
        this.tunnel = null;
        this.map.reset();
        this.offers.clear();
    }

    /** Called by the find list when an entry is new or got stronger (game thread). */
    static void offer(FindLog.Entry e) {
        AutoTunnelModule m = instance;
        if (m != null && m.isEnabled() && m.offers.size() < 200) {
            m.offers.add(e);
        }
    }

    @EventHandler
    public void onBlockUpdate(BlockUpdateEvent event) {
        this.map.changed(event.pos.method_10263(), event.pos.method_10260());
    }

    // ---- main loop ----------------------------------------------------------------------------------------------

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        class_638 level = mc.field_1687;
        if (me == null || level == null || mc.field_1761 == null) {
            this.halt(mc);
            return;
        }
        if (me.method_29504()) {
            this.finish(ModuleChat.body().danger("You died").text(", Auto Tunnel Runner stopped."), null);
            return;
        }
        double jump = Math.abs(me.method_23317() - this.lastX) + Math.abs(me.method_23321() - this.lastZ);
        this.lastX = me.method_23317();
        this.lastY = me.method_23318();
        this.lastZ = me.method_23321();
        if (level != this.level || jump > 16.0) {
            // another place: start over there
            this.level = level;
            this.halt(mc);
            this.map.reset();
            this.blocked.clear();
            this.stripped = 0;
            this.stripTurns = 0;
            this.deepest = Integer.MAX_VALUE;
            this.shallowTicks = 0;
            this.enter(Phase.SEARCH);
            return;
        }
        this.ticks++;
        this.phaseTicks++;
        if (this.danger(mc, me, level) || this.discovery(mc, me)) {
            return;
        }
        this.mapReady = this.map.tick(level, me.method_31477(), me.method_31479(), Math.max(1, this.range.getInt() >> 4), this.minLength.getInt());
        if (mc.field_1755 != null) {
            this.halt(mc);
            this.bar(this.name() + " - paused, a menu is open");
            return;
        }
        this.visit(me.method_31477(), feetY(me), me.method_31479());
        if (Math.abs(me.method_23317() - this.spotX) + Math.abs(me.method_23318() - this.spotY) + Math.abs(me.method_23321() - this.spotZ) > 1.5) {
            this.spotX = me.method_23317();
            this.spotY = me.method_23318();
            this.spotZ = me.method_23321();
            this.spotTicks = 0;
        } else if (++this.spotTicks > 900) {
            this.finish(ModuleChat.body().warn("Stuck").text(me.method_5799() ? " in water" : "").text(", Auto Tunnel Runner stopped."), null);
            return;
        }
        switch (this.phase) {
            case SEARCH -> this.searchTick(mc, me, level);
            case DESCEND, STRIP -> this.digTick(mc, me, level);
            case GO -> this.goTick(mc, me, level);
            case FOLLOW -> this.followTick(mc, me, level);
        }
        if (this.isEnabled()) {
            this.bar(this.status(me));
        }
    }

    private void enter(Phase next) {
        this.phase = next;
        this.phaseTicks = 0;
        this.waitTicks = 0;
        this.search = null;
        this.path = List.of();
        this.step = 0;
        this.stuck = 0;
    }

    private String status(class_746 me) {
        String at = this.name() + " - ";
        return switch (this.phase) {
            case SEARCH -> at + "looking for tunnels";
            case DESCEND -> at + "digging down to Y " + this.digY.getInt() + " (Y " + feetY(me) + ")";
            case STRIP -> at + "no tunnel near, digging ahead (" + this.stripped + "/" + this.maxStrip.getInt() + ")";
            case GO -> at + "going to a " + this.tunnel.size() + " tunnel, " + Math.round(this.distanceTo(me, this.tunnel)) + " blocks";
            case FOLLOW -> at + "following a " + this.tunnel.size() + " tunnel";
        };
    }

    private void searchTick(class_310 mc, class_746 me, class_638 level) {
        this.halt(mc);
        if (!footing(me)) {
            return;
        }
        // let the chunks around the player be read first; after a dig the server also needs a moment to show them
        if (!this.mapReady && this.phaseTicks < 200 || this.phaseTicks < 10) {
            return;
        }
        if (this.pick(me)) {
            return;
        }
        if (!this.dig.get()) {
            if (this.phaseTicks > 100) {
                this.finish(ModuleChat.body().warn("No tunnel within " + this.range.getInt() + " blocks").text(". Turn ").value("Dig").text(" on to search underground."), null);
            }
            return;
        }
        if (feetY(me) > this.digY.getInt() + 1 && this.stripped == 0) {
            this.enter(Phase.DESCEND);
        } else if (this.strip.get() && this.stripped < this.maxStrip.getInt()) {
            this.enter(Phase.STRIP);
        } else {
            this.finish(ModuleChat.body().warn("No tunnel found").text(" after digging ").value(this.stripped).text(" blocks ahead. Auto Tunnel Runner stopped."), null);
        }
    }

    /** Heads for the nearest tunnel that is not walked yet. */
    private boolean pick(class_746 me) {
        TunnelMap.Tunnel best = this.nearest(me);
        if (best == null) {
            return false;
        }
        this.tunnel = best;
        this.enter(Phase.GO);
        return true;
    }

    private TunnelMap.Tunnel nearest(class_746 me) {
        TunnelMap.Tunnel best = null;
        double closest = this.range.get();
        for (TunnelMap.Tunnel t : this.map.tunnels()) {
            boolean on = switch (t.type()) {
                case ONE -> this.one.get() && this.dig.get(); // only fits a player once the ceiling is dug out
                case TWO -> this.two.get();
                case WIDE -> this.wide.get();
            };
            if (!on || this.blocked.contains(class_2338.method_10064(t.x(), t.y(), t.z()) * 2 + (t.alongX() ? 1 : 0))) {
                continue;
            }
            double d = this.distanceTo(me, t);
            if (d >= closest || this.fresh(t) < this.minLength.getInt()) {
                continue;
            }
            closest = d;
            best = t;
        }
        return best;
    }

    private int fresh(TunnelMap.Tunnel t) {
        int n = 0;
        for (int i = 0; i < t.length(); i++) {
            if (!this.visited.contains(class_2338.method_10064(t.cellX(i), t.y(), t.cellZ(i)))) {
                n++;
            }
        }
        return n;
    }

    /** Distance to the closest cell of the tunnel that was not walked yet. */
    private double distanceTo(class_746 me, TunnelMap.Tunnel t) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i < t.length(); i++) {
            if (!this.visited.contains(class_2338.method_10064(t.cellX(i), t.y(), t.cellZ(i)))) {
                double dx = t.cellX(i) + 0.5 - me.method_23317(), dy = t.y() - me.method_23318(), dz = t.cellZ(i) + 0.5 - me.method_23321();
                best = Math.min(best, dx * dx + dy * dy + dz * dz);
            }
        }
        return Math.sqrt(best);
    }

    private void goTick(class_310 mc, class_746 me, class_638 level) {
        TunnelMap.Tunnel t = this.tunnel;
        int y = feetY(me);
        if (Math.abs(y - t.y()) <= 0 && onLine(t, me.method_31477(), me.method_31479())) {
            this.follow(me, t);
            return;
        }
        if (this.path.isEmpty()) {
            TunnelPath.Goal goal = new TunnelPath.Goal() {
                @Override
                public boolean reached(int x, int cy, int z) {
                    return cy == t.y() && onLine(t, x, z) && !AutoTunnelModule.this.visited.contains(class_2338.method_10064(x, cy, z));
                }

                @Override
                public double left(int x, int cy, int z) {
                    int along = t.alongX() ? x - t.x() : z - t.z(), across = t.alongX() ? z - t.z() : x - t.x();
                    return Math.abs(across) + Math.max(0, Math.max(-along, along - t.length() + 1)) + Math.abs(cy - t.y());
                }
            };
            this.plan(mc, me, level, goal, () -> this.block(t));
            return;
        }
        if (!this.walk(mc, me, level)) {
            this.path = List.of();
            if (++this.replans > 6) {
                this.block(t);
            }
        }
    }

    private static boolean onLine(TunnelMap.Tunnel t, int x, int z) {
        int along = t.alongX() ? x - t.x() : z - t.z();
        return (t.alongX() ? z == t.z() : x == t.x()) && along >= 0 && along < t.length();
    }

    private void block(TunnelMap.Tunnel t) {
        this.blocked.add(class_2338.method_10064(t.x(), t.y(), t.z()) * 2 + (t.alongX() ? 1 : 0));
        this.replans = 0;
        this.enter(Phase.SEARCH);
    }

    /** At the tunnel: takes the direction with more ground not walked yet. */
    private void follow(class_746 me, TunnelMap.Tunnel t) {
        int here = t.nearest(me.method_23317(), me.method_23321()), back = 0, ahead = 0;
        for (int i = 0; i < t.length(); i++) {
            if (!this.visited.contains(class_2338.method_10064(t.cellX(i), t.y(), t.cellZ(i)))) {
                if (i < here) {
                    back++;
                } else {
                    ahead++;
                }
            }
        }
        int sign = ahead >= back ? 1 : -1;
        this.dirX = t.alongX() ? sign : 0;
        this.dirZ = t.alongX() ? 0 : sign;
        this.replans = 0;
        this.stripped = 0;
        this.stripTurns = 0;
        this.enter(Phase.FOLLOW);
        ModuleChat.send(this, ModuleChat.body().good(t.size() + " tunnel").text(" at ").coords(me.method_31477(), t.y(), me.method_31479()).text(", following it " + heading(this.dirX, this.dirZ) + "."));
    }

    private void followTick(class_310 mc, class_746 me, class_638 level) {
        TunnelMap.Tunnel t = this.tunnel;
        int left = this.path.isEmpty() ? 0 : this.path.size() - 1 - this.step;
        if (left < 5 && this.search == null && me.method_24828()) {
            // look at the world itself: more of the tunnel shows up while walking
            int x = t.alongX() ? me.method_31477() : t.x(), z = t.alongX() ? t.z() : me.method_31479();
            int far = 0;
            boolean unknown = false;
            for (int i = 1; i <= AHEAD; i++) {
                int px = x + this.dirX * i, pz = z + this.dirZ * i;
                if (!LevelUtil.isLoaded(level, px >> 4, pz >> 4) || TunnelMap.hidden(level, px, t.y(), pz)) {
                    unknown = true;
                    break;
                }
                if (!TunnelPath.open(level, px, t.y(), pz) || t.height() > 1 && !TunnelPath.open(level, px, t.y() + 1, pz)) {
                    break;
                }
                far = i;
            }
            if (far <= left) {
                if (left == 0) {
                    this.halt(mc);
                    if (++this.waitTicks > (unknown ? 60 : 10)) {
                        this.tunnelsDone++;
                        this.enter(Phase.SEARCH); // the end, or a bend: the next nearest tunnel is often the one around the corner
                    }
                    return;
                }
            } else {
                int gx = x + this.dirX * far, gz = z + this.dirZ * far;
                boolean first = this.path.isEmpty();
                TunnelPath p = new TunnelPath(level, feet(me), near(gx, t.y(), gz), t.height() == 1 && this.dig.get());
                TunnelPath.State s = p.step();
                for (int i = 0; s == TunnelPath.State.SEARCHING && i < 3; i++) {
                    s = p.step();
                }
                if (s == TunnelPath.State.FOUND) {
                    this.take(p);
                    this.waitTicks = 0;
                } else if (first) {
                    // something is in the way (a hole, lava, water)
                    this.block(t);
                    return;
                }
            }
        }
        if (!this.path.isEmpty() && !this.walk(mc, me, level)) {
            this.path = List.of();
            if (++this.replans > 6) {
                this.block(t);
            }
        }
    }

    /** Digging down, then ahead. Both give way to a tunnel as soon as one is close enough. */
    private void digTick(class_310 mc, class_746 me, class_638 level) {
        if (this.ticks % 20 == 0 && this.mapReady && me.method_24828() && this.nearest(me) != null) {
            this.halt(mc);
            this.pick(me);
            return;
        }
        boolean down = this.phase == Phase.DESCEND;
        if (down && feetY(me) <= this.digY.getInt()) {
            this.enter(Phase.SEARCH);
            return;
        }
        if (down && feetY(me) < this.deepest) {
            this.deepest = feetY(me);
            this.shallowTicks = 0;
        } else if (down && ++this.shallowTicks > 1800) {
            this.finish(ModuleChat.body().warn("No way down from here").text(" (water, lava or ice). Go somewhere else and turn Auto Tunnel Runner on again."), null);
            return;
        }
        if (this.path.isEmpty()) {
            int y = feetY(me), x = me.method_31477(), z = me.method_31479();
            TunnelPath.Goal goal;
            if (down) {
                // in stages, so what the server shows on the way is taken into account
                int to = Math.max(this.digY.getInt(), y - 8);
                goal = new TunnelPath.Goal() {
                    @Override
                    public boolean reached(int cx, int cy, int cz) {
                        return cy <= to;
                    }

                    @Override
                    public double left(int cx, int cy, int cz) {
                        return Math.max(0, cy - to) * 1.5;
                    }
                };
            } else {
                goal = near(x + this.dirX * STRIP_STEP, y, z + this.dirZ * STRIP_STEP);
            }
            this.plan(mc, me, level, goal, () -> {
                if (++this.stripTurns > 8) {
                    this.finish(ModuleChat.body().warn(down ? "No safe way down from here" : "No safe way ahead").text(" (lava, water or a cave). Auto Tunnel Runner stopped."), null);
                    return;
                }
                if (down) {
                    // try again a few blocks further
                    this.enter(Phase.STRIP);
                } else {
                    int turn = this.dirX;
                    this.dirX = -this.dirZ;
                    this.dirZ = turn;
                    this.search = null;
                }
            });
            return;
        }
        if (this.step >= this.path.size() - 1) {
            this.path = List.of();
            this.replans = 0;
            if (!down) {
                this.stripped += STRIP_STEP;
                if (feetY(me) > this.digY.getInt() + 1) {
                    this.stripped = 0;
                }
                this.enter(Phase.SEARCH);
            }
            return;
        }
        if (!this.walk(mc, me, level)) {
            this.path = List.of();
            if (++this.replans > 20) {
                this.finish(ModuleChat.body().warn("Stuck").text(", Auto Tunnel Runner stopped."), null);
            }
        }
    }

    private static TunnelPath.Goal near(int gx, int gy, int gz) {
        return new TunnelPath.Goal() {
            @Override
            public boolean reached(int x, int y, int z) {
                return x == gx && z == gz && Math.abs(y - gy) <= 1;
            }

            @Override
            public double left(int x, int y, int z) {
                return Math.abs(x - gx) + Math.abs(z - gz) + Math.max(0, Math.abs(y - gy) - 1);
            }
        };
    }

    private void plan(class_310 mc, class_746 me, class_638 level, TunnelPath.Goal goal, Runnable failed) {
        this.halt(mc);
        if (!footing(me)) {
            return;
        }
        if (this.search == null) {
            this.search = new TunnelPath(level, feet(me), goal, this.dig.get());
        }
        switch (this.search.step()) {
            case FOUND -> {
                this.take(this.search);
                this.search = null;
            }
            case FAILED -> {
                this.search = null;
                failed.run();
            }
            default -> {
            }
        }
    }

    private void take(TunnelPath p) {
        this.path = p.path();
        this.step = 0;
        this.stuck = 0;
        this.bestLeft = Double.MAX_VALUE;
    }

    // ---- moving -------------------------------------------------------------------------------------------------

    /** One tick along the path: clears what is in the way, then walks. False when it does not get anywhere. */
    private boolean walk(class_310 mc, class_746 me, class_638 level) {
        class_2338 at = feet(me);
        // further along already?
        for (int i = Math.min(this.path.size() - 1, this.step + 3); i > this.step; i--) {
            if (this.path.get(i).equals(at) && this.centred(me, i)) {
                for (int k = this.step; k <= i; k++) {
                    class_2338 p = this.path.get(k);
                    this.visit(p.method_10263(), p.method_10264(), p.method_10260());
                }
                this.step = i;
                this.stuck = 0;
                this.bestLeft = Double.MAX_VALUE;
                break;
            }
        }
        if (this.step >= this.path.size() - 1) {
            this.release(mc);
            return true;
        }
        class_2338 from = this.path.get(this.step), to = this.path.get(this.step + 1);
        class_2338 block = footing(me) ? this.inTheWay(level, from, to) : null;
        if (block != null) {
            return this.mine(mc, me, level, block);
        }
        this.stopMining(mc);
        boolean straightDown = from.method_10263() == to.method_10263() && from.method_10260() == to.method_10260();
        // aim at the end of the straight, level part for a calm view; the next cell decides what the feet do
        class_2338 aim = to;
        if (!straightDown) {
            int dx = to.method_10263() - from.method_10263(), dz = to.method_10260() - from.method_10260();
            for (int i = this.step + 2; i < Math.min(this.path.size(), this.step + 7); i++) {
                class_2338 a = this.path.get(i - 1), b = this.path.get(i);
                if (b.method_10263() - a.method_10263() != dx || b.method_10260() - a.method_10260() != dz || b.method_10264() != a.method_10264()) {
                    break;
                }
                aim = b;
            }
        }
        double gx = to.method_10263() + 0.5 - me.method_23317(), gz = to.method_10260() + 0.5 - me.method_23321();
        double flat = Math.sqrt(gx * gx + gz * gz);
        double left = flat + Math.abs(to.method_10264() - me.method_23318());
        if (left < this.bestLeft - 0.05) {
            this.bestLeft = left;
            this.stuck = 0;
        } else if (++this.stuck > 50) {
            this.release(mc);
            return false;
        }
        double ax = aim.method_10263() + 0.5 - me.method_23317(), az = aim.method_10260() + 0.5 - me.method_23321();
        float want = flat < 0.12 && straightDown ? me.method_36454() : (float) Math.toDegrees(Math.atan2(-ax, az));
        float off = turn(me, want, 8.0f);
        class_315 o = mc.field_1690;
        // sharp corners first turn, then go; in a drop only stay centred
        boolean go = flat > 0.12 && Math.abs(off) < 30.0f && (me.method_24828() || to.method_10264() >= from.method_10264() || flat > 0.3);
        boolean up = to.method_10264() > Math.floor(me.method_23318() + 0.01) && me.method_24828() && flat < 1.3 && Math.abs(off) < 30.0f;
        boolean calm = aim != to && Math.abs(off) < 10.0f;
        o.field_1894.method_23481(go);
        // out of water a step up has to be swum
        o.field_1903.method_23481(up || me.method_5799() && to.method_10264() >= from.method_10264());
        o.field_1867.method_23481(go && calm && this.sprint.get());
        if (!calm && me.method_5624()) {
            me.method_5728(false);
        }
        this.keys = true;
        return true;
    }

    /** Standing well enough inside cell i to do what comes next: exact before a corner, a step or digging. */
    private boolean centred(class_746 me, int i) {
        class_2338 p = this.path.get(i);
        double dx = Math.abs(p.method_10263() + 0.5 - me.method_23317()), dz = Math.abs(p.method_10260() + 0.5 - me.method_23321());
        if (i == this.path.size() - 1) {
            return dx < 0.3 && dz < 0.3;
        }
        class_2338 a = this.path.get(i - 1), b = this.path.get(i + 1);
        boolean straight = b.method_10263() - p.method_10263() == p.method_10263() - a.method_10263() && b.method_10260() - p.method_10260() == p.method_10260() - a.method_10260()
            && b.method_10264() == p.method_10264();
        return straight || dx < 0.25 && dz < 0.25;
    }

    /** The next block between two cells of the path that has to go, from the top down. */
    private class_2338 inTheWay(class_638 level, class_2338 from, class_2338 to) {
        int x = to.method_10263(), z = to.method_10260(), low = to.method_10264(), high = Math.max(from.method_10264(), low) + 1;
        if (from.method_10263() == x && from.method_10260() == z) {
            high = from.method_10264() - 1;
        } else if (low > from.method_10264()) {
            class_2338 over = from.method_10086(2);
            if (!TunnelPath.open(level, over.method_10263(), over.method_10264(), over.method_10260())) {
                return over;
            }
        }
        for (int y = high; y >= low; y--) {
            class_2338 pos = new class_2338(x, y, z);
            // blanked space is air to the client: nothing to hit until the server shows it
            if (!level.method_8320(pos).method_26215() && !TunnelPath.open(level, x, y, z)) {
                return pos;
            }
        }
        return null;
    }

    /** Standing, or in water, where the feet bob and never rest for long. */
    private static boolean footing(class_746 me) {
        return me.method_24828() || me.method_5799();
    }

    private boolean mine(class_310 mc, class_746 me, class_638 level, class_2338 block) {
        this.release(mc);
        if (!TunnelPath.diggable(level, block.method_10263(), block.method_10264(), block.method_10260())) {
            this.stopMining(mc);
            return false; // changed since the way was planned, or lava showed up behind it
        }
        class_2680 state = level.method_8320(block);
        if (!DigDown.tool(me, state)) {
            this.finish(ModuleChat.body().warn("No good pickaxe in the hotbar").text(", Auto Tunnel Runner stopped."), "No good pickaxe left");
            return true;
        }
        if (!block.equals(this.mining)) {
            this.stopMining(mc);
            this.mining = block;
            this.miningTicks = 0;
        }
        if (++this.miningTicks > 400) {
            this.stopMining(mc);
            return false;
        }
        class_243 eye = me.method_33571();
        double dx = block.method_10263() + 0.5 - eye.field_1352, dy = block.method_10264() + 0.5 - eye.field_1351, dz = block.method_10260() + 0.5 - eye.field_1350;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float off = flat > 0.1 ? turn(me, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, flat))) : turn(me, me.method_36454(), dy < 0 ? 90.0f : -90.0f);
        if (Math.abs(off) > 20.0f) {
            return true;
        }
        class_2350 face = Math.abs(dy) > flat ? dy < 0 ? class_2350.field_11036 : class_2350.field_11033
            : Math.abs(dx) > Math.abs(dz) ? dx > 0 ? class_2350.field_11039 : class_2350.field_11034 : dz > 0 ? class_2350.field_11043 : class_2350.field_11035;
        if (mc.field_1761.method_2902(block, face)) {
            me.method_6104(class_1268.field_5808);
        }
        return true;
    }

    /** Turns smoothly; returns how far the view is still off (degrees). */
    private static float turn(class_746 me, float yaw, float pitch) {
        float off = wrap(yaw - me.method_36454());
        float by = Math.max(-28.0f, Math.min(28.0f, off * 0.6f));
        if (Math.abs(off) < 1.5f) {
            by = off;
        }
        me.method_36456(me.method_36454() + by);
        float dp = pitch - me.method_36455();
        me.method_36457(Math.max(-90.0f, Math.min(90.0f, me.method_36455() + Math.max(-28.0f, Math.min(28.0f, dp * 0.6f)))));
        return off - by;
    }

    private static float wrap(float deg) {
        deg %= 360.0f;
        return deg >= 180.0f ? deg - 360.0f : deg < -180.0f ? deg + 360.0f : deg;
    }

    private void halt(class_310 mc) {
        this.release(mc);
        this.stopMining(mc);
    }

    private void release(class_310 mc) {
        if (this.keys) {
            this.keys = false;
            mc.field_1690.field_1894.method_23481(false);
            mc.field_1690.field_1903.method_23481(false);
            mc.field_1690.field_1867.method_23481(false);
        }
    }

    private void stopMining(class_310 mc) {
        if (this.mining != null) {
            this.mining = null;
            if (mc.field_1761 != null) {
                mc.field_1761.method_2925();
            }
        }
    }

    private void visit(int x, int y, int z) {
        // the neighbours too, so the other half of a wide tunnel does not count as a new one
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    this.visited.add(class_2338.method_10064(x + dx, y + dy, z + dz));
                }
            }
        }
    }

    private static int feetY(class_746 me) {
        return (int) Math.floor(me.method_23318() + 0.2);
    }

    private static class_2338 feet(class_746 me) {
        return new class_2338((int) Math.floor(me.method_23317()), feetY(me), (int) Math.floor(me.method_23321()));
    }

    // ---- when to stop -------------------------------------------------------------------------------------------

    private boolean danger(class_310 mc, class_746 me, class_638 level) {
        float limit = this.hearts.get();
        if (limit > 0.0f && me.method_6032() / 2.0f < limit) {
            this.finish(ModuleChat.body().danger("Low health").text(", Auto Tunnel Runner stopped."), "Low health");
            return true;
        }
        if (me.method_5771()) {
            this.finish(ModuleChat.body().danger("Lava").text(", Auto Tunnel Runner stopped."), "You are in lava");
            return true;
        }
        if (this.players.get() && this.ticks % 5 == 0) {
            FriendStore friends = FriendStore.getInstance();
            for (class_1657 p : level.method_18456()) {
                if (p == me || p.method_7334() == null || p.method_5858(me) > 48.0 * 48.0 || Math.abs(p.method_23318() - me.method_23318()) > 24.0) {
                    continue;
                }
                String name = p.method_7334().name();
                if (name != null && (friends == null || !friends.isFriend(name))) {
                    this.finish(ModuleChat.body().danger("Player nearby").text(": ").name(name).text(". Auto Tunnel Runner stopped."), "Player nearby: " + name);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean discovery(class_310 mc, class_746 me) {
        if (this.ticks % 10 != 0) {
            return false;
        }
        int cx = me.method_31477() >> 4, cz = me.method_31479() >> 4;
        BaseFinderModule finder = BaseFinderModule.instance;
        String dim = Markers.dimension(mc.field_1687.method_27983());
        while (!this.offers.isEmpty()) {
            FindLog.Entry e = this.offers.poll();
            if (e.pct >= this.minPercent.getInt() && e.dimension.equals(dim) && Math.abs(e.cx - cx) <= 3 && Math.abs(e.cz - cz) <= 3 && this.known.add(class_1923.method_8331(e.cx, e.cz))) {
                this.found(me, "Base " + e.pct + "%", e.x(), me.method_31478(), e.z(), e.modules);
                return true;
            }
        }
        if (finder != null && finder.isEnabled()) {
            for (BaseFinderModule.Hit hit : finder.hits(this.minPercent.getInt())) {
                // bases on the surface above are not what the runner looks for
                if (Math.abs((hit.x() >> 4) - cx) <= 4 && Math.abs((hit.z() >> 4) - cz) <= 4 && Math.abs(hit.y() - me.method_23318()) <= 40.0 && this.known.add(hit.key())) {
                    this.found(me, "Base " + hit.percent() + "%", hit.x(), hit.y(), hit.z(), hit.reasons());
                    return true;
                }
            }
        }
        return this.loot.get() && this.lootNear(mc, me, false);
    }

    /** Storage or a spawner close to the player that was not there at the start. */
    private boolean lootNear(class_310 mc, class_746 me, boolean remember) {
        double max = this.lootRange.get();
        int cx = me.method_31477() >> 4, cz = me.method_31479() >> 4, r = ((int) max >> 4) + 1;
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                if (!LevelUtil.isLoaded(mc.field_1687, x, z)) {
                    continue;
                }
                for (class_2586 be : new ArrayList<>(mc.field_1687.method_8497(x, z).method_12214().values())) {
                    class_2338 p = be.method_11016();
                    double dx = p.method_10263() + 0.5 - me.method_23317(), dy = p.method_10264() + 0.5 - me.method_23318(), dz = p.method_10260() + 0.5 - me.method_23321();
                    if (dx * dx + dy * dy + dz * dz > max * max) {
                        continue;
                    }
                    String id = class_7923.field_41181.method_10221(be.method_11017()).method_12832();
                    if (!LOOT.contains(id) || !this.knownLoot.add(p.method_10063()) || remember) {
                        continue;
                    }
                    this.found(me, id.equals("mob_spawner") ? "Spawner" : Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' '), p.method_10263(), p.method_10264(), p.method_10260(), "");
                    return true;
                }
            }
        }
        return false;
    }

    private void found(class_746 me, String what, int x, int y, int z, String why) {
        this.finish(ModuleChat.body().good(what).text(" at ").coords(x, y, z).text(why == null || why.isEmpty() ? "" : " (" + why + ")").text(". Auto Tunnel Runner stopped."), what + " at " + x + " " + y + " " + z);
    }

    private void finish(ModuleChat.Body why, String toast) {
        this.halt(class_310.method_1551());
        ModuleChat.sendAlways(this, why);
        if (toast != null) {
            ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8106), this.name(), class_2561.method_43470(toast), this.sound.get());
        }
        this.setEnabled(false);
    }

    private static String heading(int dx, int dz) {
        return dx > 0 ? "east" : dx < 0 ? "west" : dz > 0 ? "south" : "north";
    }

    private void bar(String text) {
        if (!text.equals(this.bar) || this.ticks % 40 == 0) {
            this.bar = text;
            ModuleChat.actionBarAlways(this, ModuleChat.body().text(text));
        }
    }

    // ---- drawing ------------------------------------------------------------------------------------------------

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        if (!this.show.get() || class_310.method_1551().field_1687 == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        int c = this.color.argb() | 0xFF000000;
        TunnelMap.Tunnel t = this.tunnel;
        if (t != null && (this.phase == Phase.GO || this.phase == Phase.FOLLOW)) {
            int l = (t.width() - 1) / 2, r = t.width() - l;
            lines.box(t.alongX() ? new class_238(t.x(), t.y(), t.z() - l, t.x() + t.length(), t.y() + t.height(), t.z() + r)
                : new class_238(t.x() - l, t.y(), t.z(), t.x() + r, t.y() + t.height(), t.z() + t.length()), c, 2.0f);
        }
        List<class_2338> p = this.path;
        for (int i = Math.max(1, this.step + 1); i < p.size(); i++) {
            class_2338 a = p.get(i - 1), b = p.get(i);
            lines.line(a.method_10263() + 0.5, a.method_10264() + 0.15, a.method_10260() + 0.5, b.method_10263() + 0.5, b.method_10264() + 0.15, b.method_10260() + 0.5, Shapes.withAlpha(c, 0.8f), 2.0f);
        }
    }
}
