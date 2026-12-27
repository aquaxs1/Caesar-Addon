package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1923;
import net.minecraft.class_1935;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_746;
import net.minecraft.class_7923;

/**
 * Auto Tunnel Runner: walks to the nearest dug tunnel (see {@link TunnelMap}), follows it to its end, whatever direction it runs in, goes on to the next one and stops
 * when it comes across a base. On the surface, or when no tunnel is in range, it digs down first and then ahead until one shows up. {@link TunnelWalk} steers the player
 * with the normal keys and notices when the server puts the player back.
 */
public final class AutoTunnelModule extends ClientModule {
    private static final Set<String> LOOT = Set.of("chest", "trapped_chest", "barrel", "ender_chest", "shulker_box", "hopper", "furnace", "blast_furnace",
        "smoker", "dispenser", "dropper", "crafter", "beacon", "enchanting_table", "brewing_stand", "bed", "mob_spawner");
    /** Blocks looked ahead while following a tunnel, planned at once in one that is a block high, and dug at once without a tunnel. */
    private static final int AHEAD = 24, LOW_AHEAD = 10, STRIP_STEP = 12;
    /** Put somewhere else by less than this: the server did not accept a move. By more: a teleport. */
    private static final double TELEPORT = 16.0;
    /** No way to a tunnel from further off than this says little, there may be one from closer. */
    private static final double FAR = 16.0;
    /** So many times put back within a minute, and it is no use trying. */
    private static final int MAX_RESETS = 9;
    /** Where most tunnels of DonutSMP are: from here down to Y -59 the server shows them, and lava lakes start below Y -54. */
    private static final float DIG_Y = -50.0f, OLD_DIG_Y = -20.0f;

    private enum Phase {
        SEARCH, DESCEND, GO, FOLLOW, STRIP
    }

    private final BooleanSetting one = this.addSetting("one", new BooleanSetting("1x1 Tunnels", true));
    private final BooleanSetting two = this.addSetting("two", new BooleanSetting("2x1 Tunnels", true));
    private final BooleanSetting wide = this.addSetting("wide", new BooleanSetting("3x3 & Wide Tunnels", true));
    private final BooleanSetting slanted = this.addSetting("slanted", new BooleanSetting("Slanted Tunnels", true));
    private final NumberSetting minLength = this.addSetting("min-length", new NumberSetting("Min Tunnel Length", 10.0f, 6.0f, 48.0f).step(1.0f));
    private final NumberSetting range = this.addSetting("range", new NumberSetting("Search Range", 64.0f, 16.0f, 112.0f).step(16.0f));
    private final BooleanSetting dig = this.addSetting("dig", new BooleanSetting("Dig", true));
    private final NumberSetting digY = this.addSetting("dig-y", new NumberSetting("Dig Down To Y", DIG_Y, -55.0f, 40.0f).step(1.0f));
    private final BooleanSetting strip = this.addSetting("strip", new BooleanSetting("Dig Ahead When No Tunnel", true));
    private final NumberSetting maxStrip = this.addSetting("max-strip", new NumberSetting("Max Dig Ahead (blocks)", 300.0f, 20.0f, 2000.0f).step(20.0f));
    private final BooleanSetting natural = this.addSetting("natural", new BooleanSetting("Natural Movement", true));
    private final NumberSetting wobble = this.addSetting("wobble", new NumberSetting("Wobble (%)", 100.0f, 20.0f, 200.0f).step(10.0f));
    private final NumberSetting resetWait = this.addSetting("reset-wait", new NumberSetting("Longest Wait When Set Back (s)", 2.0f, 0.5f, 10.0f).step(0.5f));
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
    private final TunnelWalk walk = new TunnelWalk();
    /** Cells already walked, and those of tunnels that cannot be reached. */
    private final LongOpenHashSet visited = new LongOpenHashSet();
    private final LongOpenHashSet blocked = new LongOpenHashSet();
    /** Cells of tunnels no way was found to from far off, and how close the player has to be for another try. */
    private final Long2IntOpenHashMap farOff = new Long2IntOpenHashMap();
    private final LongOpenHashSet known = new LongOpenHashSet();
    private final Set<Long> knownLoot = new HashSet<>();

    private Phase phase = Phase.SEARCH;
    private class_638 level;
    private TunnelMap.Tunnel tunnel;
    /** The way ahead, in the tunnel (any direction) and when digging (along an axis). */
    private double headX, headZ;
    private int dirX, dirZ, stripped, stripTurns, tunnelsDone;
    private TunnelPath search;
    /** changedAt: when the server last changed or uncovered a block close to the player. */
    private int replans, ticks, phaseTicks, waitTicks, settle, changedAt;
    private boolean mapReady;
    private double lastX, lastY, lastZ, movedBy;
    private double followX, followZ;
    /** Where the tunnel goes on behind a hole in the floor or a few blocks, and the places it was tried at. */
    private class_2338 across;
    private final LongOpenHashSet crossed = new LongOpenHashSet();
    private double spotX, spotY, spotZ;
    private int spotTicks, deepest, shallowTicks;
    private String bar = "";

    public AutoTunnelModule() {
        super("auto-tunnel-runner", "Auto Tunnel Runner", "Walks to the nearest dug tunnel and follows it until it finds a base. Digs down first when you are on the surface.", ModuleCategory.BASE_RAID);
        instance = this;
        this.digY.visibleWhen(this.dig::get);
        this.strip.visibleWhen(this.dig::get);
        this.maxStrip.visibleWhen(() -> this.dig.get() && this.strip.get());
        this.wobble.visibleWhen(this.natural::get);
        this.lootRange.visibleWhen(this.loot::get);
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    // 2.2.6: finders ping from 80 % on, not from 60 % any more. 2.2.7: digs down to where the tunnels are. A value somebody chose stays.
    @Override
    public int settingsVersion() {
        return 2;
    }

    @Override
    public void migrateSettings(int from) {
        if (from < 1) {
            PingLevel.lift(this.minPercent);
        }
        if (from < 2 && this.digY.get() == OLD_DIG_Y) {
            this.digY.set(DIG_Y);
        }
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
        this.walk.reset();
        this.visited.clear();
        this.blocked.clear();
        this.farOff.clear();
        this.crossed.clear();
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
        this.changedAt = 0;
        this.spotTicks = 0;
        this.deepest = Integer.MAX_VALUE;
        this.shallowTicks = 0;
        this.movedBy = 0.0;
        this.settle = 0;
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
        this.walk.halt(class_310.method_1551());
        this.walk.reset();
        this.search = null;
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
        if (Math.abs(event.pos.method_10263() - this.lastX) < 24.0 && Math.abs(event.pos.method_10260() - this.lastZ) < 24.0 && Math.abs(event.pos.method_10264() - this.lastY) < 12.0) {
            this.changedAt = this.ticks;
        }
    }

    // ---- main loop ----------------------------------------------------------------------------------------------

    @EventHandler
    public void onTickStart(TickEvent event) {
        class_746 me = class_310.method_1551().field_1724;
        if (me != null) {
            // between two ticks only the server moves the player
            double dx = me.method_23317() - this.lastX, dy = me.method_23318() - this.lastY, dz = me.method_23321() - this.lastZ;
            this.movedBy = Math.sqrt(dx * dx + dy * dy + dz * dz);
            this.walk.settle(me);
        }
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        class_638 level = mc.field_1687;
        if (me == null || level == null || mc.field_1761 == null) {
            this.walk.halt(mc);
            return;
        }
        if (me.method_29504()) {
            this.finish(ModuleChat.body().danger("You died").text(", Auto Tunnel Runner stopped."), null);
            return;
        }
        double jump = Math.abs(me.method_23317() - this.lastX) + Math.abs(me.method_23321() - this.lastZ), moved = this.movedBy;
        this.movedBy = 0.0;
        this.lastX = me.method_23317();
        this.lastY = me.method_23318();
        this.lastZ = me.method_23321();
        this.walk.setup(this.natural.get() ? this.wobble.get() / 100.0 : 0.0, this.sprint.get(), this.resetWait.get());
        if (level != this.level || jump > TELEPORT || moved > TELEPORT) {
            // another place: start over there
            this.level = level;
            this.walk.halt(mc);
            this.walk.reset();
            this.map.reset();
            this.blocked.clear();
            this.farOff.clear();
            this.crossed.clear();
            this.stripped = 0;
            this.stripTurns = 0;
            this.deepest = Integer.MAX_VALUE;
            this.shallowTicks = 0;
            this.settle = 0;
            this.enter(Phase.SEARCH);
            return;
        }
        this.ticks++;
        this.phaseTicks++;
        if (this.danger(mc, me, level) || this.discovery(mc, me)) {
            return;
        }
        if (moved > 0.05 && this.setBack(mc, me)) {
            return;
        }
        this.mapReady = this.map.tick(level, me.method_31477(), me.method_31479(), Math.max(1, this.range.getInt() >> 4), this.minLength.getInt());
        if (mc.field_1755 != null) {
            this.walk.halt(mc);
            this.bar(this.name() + " - paused, a menu is open");
            return;
        }
        this.visit(me);
        if (Math.abs(me.method_23317() - this.spotX) + Math.abs(me.method_23318() - this.spotY) + Math.abs(me.method_23321() - this.spotZ) > 1.5) {
            this.spotX = me.method_23317();
            this.spotY = me.method_23318();
            this.spotZ = me.method_23321();
            this.spotTicks = 0;
        } else if (++this.spotTicks > 900) {
            this.finish(ModuleChat.body().warn("Stuck").text(me.method_5799() ? " in water" : "").text(", Auto Tunnel Runner stopped."), null);
            return;
        }
        if (this.walk.waiting()) {
            // put back a moment ago
            this.walk.tick(mc, me, level);
        } else {
            switch (this.phase) {
                case SEARCH -> this.searchTick(mc, me, level);
                case DESCEND, STRIP -> this.digTick(mc, me, level);
                case GO -> this.goTick(mc, me, level);
                case FOLLOW -> this.followTick(mc, me, level);
            }
        }
        if (this.isEnabled()) {
            this.bar(this.status(me));
        }
    }

    /** The server did not accept the last steps: lets go, waits for a moment and plans the way again. True when it is no use. */
    private boolean setBack(class_310 mc, class_746 me) {
        this.walk.halt(mc);
        this.walk.setBack(me);
        this.search = null;
        if (this.walk.resets() >= MAX_RESETS) {
            this.finish(ModuleChat.body().warn("The server keeps setting you back").text(" (").value(MAX_RESETS).text(" times in a minute). Auto Tunnel Runner stopped."), "The server keeps setting you back");
            return true;
        }
        if (this.phase == Phase.FOLLOW && this.walk.resetsHere() > 3) {
            this.blockAhead(me, this.tunnel);
        }
        return false;
    }

    private void enter(Phase next) {
        this.phase = next;
        this.phaseTicks = 0;
        this.waitTicks = 0;
        this.search = null;
        this.across = null;
        this.walk.drop();
    }

    private String status(class_746 me) {
        String at = this.name() + " - ";
        if (this.walk.waiting() && this.walk.blockBack()) {
            return at + "a mined block came back, waiting a moment";
        }
        if (this.walk.waiting()) {
            int n = this.walk.resets();
            return at + "the server set you back, waiting a moment" + (n > 1 ? " (" + n + " times in a minute)" : "");
        }
        return switch (this.phase) {
            case SEARCH -> at + "looking for tunnels";
            case DESCEND -> at + "digging down to Y " + this.digY.getInt() + " (Y " + TunnelWalk.feetY(me) + ")";
            case STRIP -> at + "no tunnel near, digging ahead (" + this.stripped + "/" + this.maxStrip.getInt() + ")";
            case GO -> at + "going to a " + this.name(this.tunnel) + ", " + Math.round(this.distanceTo(me, this.tunnel)) + " blocks";
            case FOLLOW -> at + "following a " + this.name(this.tunnel);
        };
    }

    private String name(TunnelMap.Tunnel t) {
        return (t.slanted() ? "slanted " : "") + t.size() + " tunnel";
    }

    private void searchTick(class_310 mc, class_746 me, class_638 level) {
        this.walk.stand(mc, me, level);
        if (!TunnelWalk.footing(me)) {
            return;
        }
        // let the chunks around the player be read first; servers that hide the ground need a moment to show it
        if (!this.mapReady && this.phaseTicks < 200 || this.phaseTicks < Math.max(10, this.settle)) {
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
        this.settle = 0;
        if (TunnelWalk.feetY(me) > this.digY.getInt() + 1 && this.stripped == 0) {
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
        this.replans = 0;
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
            if (!on || t.slanted() && !this.slanted.get()) {
                continue;
            }
            double d = this.distanceTo(me, t);
            if (d >= closest || d > this.reach(t) || this.fresh(t, 0, t.length()) < this.minLength.getInt()) {
                continue;
            }
            closest = d;
            best = t;
        }
        return best;
    }

    /** From how close it is worth looking for a way to a tunnel. */
    private int reach(TunnelMap.Tunnel t) {
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < t.length(); i++) {
            least = Math.min(least, this.farOff.getOrDefault(t.cell(i), Integer.MAX_VALUE));
        }
        return least;
    }

    private boolean fresh(TunnelMap.Tunnel t, int i) {
        long cell = t.cell(i);
        return !this.visited.contains(cell) && !this.blocked.contains(cell);
    }

    /** Blocks of the tunnel nobody walked yet, between two points of it. */
    private int fresh(TunnelMap.Tunnel t, int from, int to) {
        int n = 0;
        for (int i = from; i < to; i++) {
            n += this.fresh(t, i) ? 1 : 0;
        }
        return n;
    }

    /** Distance to the closest part of the tunnel that was not walked yet. */
    private double distanceTo(class_746 me, TunnelMap.Tunnel t) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i < t.length(); i++) {
            if (this.fresh(t, i)) {
                best = Math.min(best, Math.hypot(t.away(i, me.method_23317(), me.method_23321()), t.y() - me.method_23318()));
            }
        }
        return best;
    }

    private void goTick(class_310 mc, class_746 me, class_638 level) {
        TunnelMap.Tunnel t = this.tunnel;
        if (this.isIn(t, me) && TunnelWalk.footing(me)) {
            this.follow(me, t);
            return;
        }
        if (this.walk.path().isEmpty()) {
            LongOpenHashSet cells = new LongOpenHashSet();
            List<double[]> marks = new ArrayList<>();
            for (int i = 0; i < t.length(); i++) {
                if (this.fresh(t, i)) {
                    cells.add(t.cell(i));
                    if (marks.isEmpty() || i % 3 == 0) {
                        marks.add(new double[] {Math.floor(t.x(i)), Math.floor(t.z(i))});
                    }
                }
            }
            TunnelPath.Goal goal = new TunnelPath.Goal() {
                @Override
                public boolean reached(int x, int y, int z) {
                    return y == t.y() && cells.contains(class_2338.method_10064(x, y, z));
                }

                @Override
                public double left(int x, int y, int z) {
                    double best = Double.MAX_VALUE;
                    for (double[] m : marks) {
                        double dx = Math.abs(m[0] - x), dz = Math.abs(m[1] - z);
                        best = Math.min(best, Math.max(dx, dz) + 0.414 * Math.min(dx, dz));
                    }
                    return best + Math.abs(y - t.y());
                }
            };
            this.plan(mc, me, level, goal, this.dig.get(), () -> this.block(me, t));
            return;
        }
        this.advance(mc, me, level, 6, () -> this.block(me, t));
    }

    /** Close enough to its middle, on its floor. */
    private boolean isIn(TunnelMap.Tunnel t, class_746 me) {
        return TunnelWalk.feetY(me) == t.y() && t.away(t.nearest(me.method_23317(), me.method_23321()), me.method_23317(), me.method_23321()) <= Math.max(0.6, t.width() * 0.5);
    }

    /** This tunnel is out of reach: its cells do not count any more, or not before the player is closer. */
    private void block(class_746 me, TunnelMap.Tunnel t) {
        double away = this.distanceTo(me, t);
        for (int i = 0; i < t.length(); i++) {
            if (away > FAR) {
                this.farOff.put(t.cell(i), (int) (away * 0.6));
            } else {
                this.blocked.add(t.cell(i));
            }
        }
        this.replans = 0;
        this.enter(Phase.SEARCH);
    }

    /** No way on in this direction. The other half of the tunnel may still be worth it. */
    private void blockAhead(class_746 me, TunnelMap.Tunnel t) {
        int here = t.nearest(me.method_23317(), me.method_23321());
        double[] dir = direction(t, here);
        boolean on = dir[0] * this.headX + dir[1] * this.headZ >= 0.0;
        for (int i = on ? here : 0; i < (on ? t.length() : here + 1); i++) {
            this.blocked.add(t.cell(i));
        }
        this.replans = 0;
        this.enter(Phase.SEARCH);
    }

    /** Where a tunnel leads at one of its blocks, from its first to its last one. */
    private static double[] direction(TunnelMap.Tunnel t, int at) {
        int last = t.length() - 1, a = Math.max(0, Math.min(last - 1, at - 4)), b = Math.min(last, a + 8);
        double dx = t.x(b) - t.x(a), dz = t.z(b) - t.z(a), way = Math.max(0.01, Math.hypot(dx, dz));
        return new double[] {dx / way, dz / way};
    }

    /** At the tunnel: takes the direction with more ground not walked yet. */
    private void follow(class_746 me, TunnelMap.Tunnel t) {
        int here = t.nearest(me.method_23317(), me.method_23321());
        double side = this.fresh(t, 0, here) > this.fresh(t, here, t.length()) ? -1.0 : 1.0;
        double[] dir = direction(t, here);
        this.headX = dir[0] * side;
        this.headZ = dir[1] * side;
        this.replans = 0;
        this.stripped = 0;
        this.stripTurns = 0;
        this.followX = me.method_23317();
        this.followZ = me.method_23321();
        this.enter(Phase.FOLLOW);
        ModuleChat.send(this, ModuleChat.body().good(this.name(t)).text(" at ").coords(me.method_31477(), t.y(), me.method_31479()).text(", following it " + heading(this.headX, this.headZ) + "."));
    }

    private void followTick(class_310 mc, class_746 me, class_638 level) {
        TunnelMap.Tunnel t = this.tunnel;
        for (int i = 0; i < t.length(); i++) {
            // in a wide tunnel the player walks beside its middle
            if (t.away(i, me.method_23317(), me.method_23321()) < 2.6) {
                this.visited.add(t.cell(i));
            }
        }
        if (this.across != null) {
            if (this.walk.path().isEmpty()) {
                this.plan(mc, me, level, near(this.across.method_10263(), this.across.method_10264(), this.across.method_10260()), this.dig.get(), () -> this.blockAhead(me, t));
            } else if (this.advance(mc, me, level, 6, () -> this.blockAhead(me, t))) {
                this.across = null;
            }
            return;
        }
        if (this.walk.left() < 9 && TunnelWalk.footing(me) && !this.extend(mc, me, level, t)) {
            return;
        }
        this.advance(mc, me, level, 6, () -> this.blockAhead(me, t));
    }

    /** Looks at the world itself how the tunnel goes on: more of it shows up while walking. False when it stands and looks. */
    private boolean extend(class_310 mc, class_746 me, class_638 level, TunnelMap.Tunnel t) {
        List<TunnelWalk.Spot> old = this.walk.path();
        int step = this.walk.step(), left = this.walk.left();
        if (TunnelWalk.feetY(me) != t.y()) {
            if (left == 0) {
                this.enter(Phase.SEARCH); // fell into something: from there the way is planned
            }
            return left > 0;
        }
        if (left > 1) {
            TunnelWalk.Spot a = old.get(Math.max(0, step - 3)), b = old.get(old.size() - 1);
            double dx = b.x() - a.x(), dz = b.z() - a.z(), way = Math.hypot(dx, dz);
            if (way > 2.0) {
                this.headX = dx / way;
                this.headZ = dz / way;
            }
        }
        boolean[] unknown = new boolean[1];
        TunnelTrace ahead = new TunnelTrace((x, y, z) -> {
            if (!LevelUtil.isLoaded(level, x >> 4, z >> 4) || TunnelMap.hidden(level, x, y, z)) {
                unknown[0] = true;
                return TunnelTrace.HIDDEN;
            }
            return this.walk.avoid().contains(class_2338.method_10064(x, y, z)) || !TunnelPath.open(level, x, y, z) ? TunnelTrace.SOLID : TunnelTrace.OPEN;
        });
        TunnelTrace.Line line = ahead.ahead(me.method_23317(), t.y(), me.method_23321(), this.headX, this.headZ, t.height() > 1, AHEAD);
        List<TunnelWalk.Spot> way = new ArrayList<>();
        way.add(new TunnelWalk.Spot(me.method_23317(), t.y(), me.method_23321()));
        int ground = 0;
        for (; ground < line.length() && TunnelPath.floor(level, line.cellX(ground), t.y() - 1, line.cellZ(ground)); ground++) {
            way.add(new TunnelWalk.Spot(line.x()[ground], t.y(), line.z()[ground]));
        }
        if (way.size() - 1 > left + 1) {
            this.waitTicks = 0;
            if (t.height() > 1) {
                this.walk.go(way, false);
                return true;
            }
            if (left == 0) {
                // one block high: the ceiling has to go on the way
                TunnelWalk.Spot end = way.get(Math.min(way.size() - 1, LOW_AHEAD));
                this.across = new class_2338(end.bx(), t.y(), end.bz());
            }
            return left > 0;
        }
        if (left > 0) {
            return true;
        }
        class_2338 on = this.behind(me, level, t, line, ground);
        if (on != null && this.crossed.add(on.method_10063())) {
            this.across = on;
            this.walk.drop();
            return false;
        }
        // the end, or a bend: the next nearest tunnel is often the one around the corner
        this.walk.stand(mc, me, level);
        boolean shows = hides(level, me) && this.ticks - this.changedAt < 25;
        if (++this.waitTicks > (unknown[0] ? 60 : shows ? 160 : hides(level, me) ? 30 : 10)) {
            if (Math.hypot(me.method_23317() - this.followX, me.method_23321() - this.followZ) < 2.0) {
                this.blockAhead(me, t); // did not get anywhere in it
            } else {
                this.tunnelsDone++;
                this.enter(Phase.SEARCH);
            }
        }
        return false;
    }

    /** Something is in the way, a hole in the floor or up to five blocks: the first place behind it where the tunnel goes on. */
    private class_2338 behind(class_746 me, class_638 level, TunnelMap.Tunnel t, TunnelTrace.Line line, int ground) {
        int last = line.length() - 1, y = t.y();
        for (int i = ground + 1; i <= last; i++) {
            if (stands(level, line.cellX(i), y, line.cellZ(i), t.height())) {
                return new class_2338(line.cellX(i), y, line.cellZ(i));
            }
        }
        double x = last < 0 ? me.method_23317() : line.x()[last], z = last < 0 ? me.method_23321() : line.z()[last];
        for (int k = 2; k <= 6; k++) {
            int cx = (int) Math.floor(x + this.headX * k), cz = (int) Math.floor(z + this.headZ * k);
            if (stands(level, cx, y, cz, t.height()) && stands(level, (int) Math.floor(x + this.headX * (k + 1)), y, (int) Math.floor(z + this.headZ * (k + 1)), t.height())) {
                return new class_2338(cx, y, cz);
            }
        }
        return null;
    }

    private static boolean stands(class_638 level, int x, int y, int z, int height) {
        return TunnelPath.open(level, x, y, z) && (height < 2 || TunnelPath.open(level, x, y + 1, z)) && TunnelPath.floor(level, x, y - 1, z);
    }

    /** Below Y 0 servers with anti-xray show the ground a moment after the player gets there. */
    private static boolean hides(class_638 level, class_746 me) {
        return LevelUtil.isOverworld(level) && me.method_23318() < 0.0;
    }

    /** Digging down, then ahead. Both give way to a tunnel as soon as one is close enough. */
    private void digTick(class_310 mc, class_746 me, class_638 level) {
        if (this.ticks % 20 == 0 && this.mapReady && me.method_24828() && this.nearest(me) != null) {
            this.walk.halt(mc);
            this.pick(me);
            return;
        }
        boolean down = this.phase == Phase.DESCEND;
        int y = TunnelWalk.feetY(me);
        if (down && y <= this.digY.getInt()) {
            this.settle = hides(level, me) ? 40 : 10;
            this.enter(Phase.SEARCH);
            return;
        }
        if (down && y < this.deepest) {
            this.deepest = y;
            this.shallowTicks = 0;
        } else if (down && ++this.shallowTicks > 1800) {
            this.finish(ModuleChat.body().warn("No way down from here").text(" (water, lava or ice). Go somewhere else and turn Auto Tunnel Runner on again."), null);
            return;
        }
        if (this.walk.path().isEmpty()) {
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
                goal = near(me.method_31477() + this.dirX * STRIP_STEP, y, me.method_31479() + this.dirZ * STRIP_STEP);
            }
            this.plan(mc, me, level, goal, true, () -> {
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
                }
            });
            return;
        }
        if (this.advance(mc, me, level, 20, () -> this.finish(ModuleChat.body().warn("Stuck").text(", Auto Tunnel Runner stopped."), null)) && !down) {
            this.stripped += STRIP_STEP;
            if (TunnelWalk.feetY(me) > this.digY.getInt() + 1) {
                this.stripped = 0;
            }
            this.enter(Phase.SEARCH);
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
                int dx = Math.abs(x - gx), dz = Math.abs(z - gz);
                return Math.max(dx, dz) + 0.414 * Math.min(dx, dz) + Math.max(0, Math.abs(y - gy) - 1);
            }
        };
    }

    private void plan(class_310 mc, class_746 me, class_638 level, TunnelPath.Goal goal, boolean dig, Runnable failed) {
        this.walk.stand(mc, me, level);
        if (!TunnelWalk.footing(me)) {
            return;
        }
        if (this.search == null) {
            this.search = new TunnelPath(level, feet(me), goal, dig, this.walk.avoid());
        }
        switch (this.search.step()) {
            case FOUND -> {
                this.walk.go(TunnelWalk.spots(this.search.path()), dig);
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

    /** One tick along the way. True when its end is reached. When it gets lost, the way is planned again, tries times at most. */
    private boolean advance(class_310 mc, class_746 me, class_638 level, int tries, Runnable giveUp) {
        switch (this.walk.tick(mc, me, level)) {
            case ARRIVED -> {
                this.walk.drop();
                this.replans = 0;
                return true;
            }
            case LOST -> {
                this.walk.drop();
                if (this.walk.toolMissing()) {
                    this.finish(ModuleChat.body().warn("No good pickaxe in the hotbar").text(", Auto Tunnel Runner stopped."), "No good pickaxe left");
                } else if (++this.replans > tries) {
                    giveUp.run();
                }
            }
            default -> {
            }
        }
        return false;
    }

    private void visit(class_746 me) {
        int x = me.method_31477(), y = TunnelWalk.feetY(me), z = me.method_31479();
        // the neighbours too, so the other half of a wide tunnel does not count as a new one
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    this.visited.add(class_2338.method_10064(x + dx, y + dy, z + dz));
                }
            }
        }
    }

    private static class_2338 feet(class_746 me) {
        return new class_2338((int) Math.floor(me.method_23317()), TunnelWalk.feetY(me), (int) Math.floor(me.method_23321()));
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
        this.walk.halt(class_310.method_1551());
        ModuleChat.sendAlways(this, why);
        if (toast != null) {
            ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8106), this.name(), class_2561.method_43470(toast), this.sound.get());
        }
        this.setEnabled(false);
    }

    private static String heading(double dx, double dz) {
        String ns = dz > 0.38 ? "south" : dz < -0.38 ? "north" : "", ew = dx > 0.38 ? "east" : dx < -0.38 ? "west" : "";
        return ns.isEmpty() || ew.isEmpty() ? ns + ew : ns + "-" + ew;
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
        class_310 mc = class_310.method_1551();
        if (mc.field_1687 == null || mc.field_1724 == null) {
            return;
        }
        this.walk.frame(mc.field_1724, event.partialTick);
        if (!this.show.get()) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        int c = this.color.argb() | 0xFF000000;
        TunnelMap.Tunnel t = this.tunnel;
        if (t != null && (this.phase == Phase.GO || this.phase == Phase.FOLLOW)) {
            outline(lines, t, c);
        }
        List<TunnelWalk.Spot> p = this.walk.path();
        for (int i = Math.max(1, this.walk.step() + 1); i < p.size(); i++) {
            TunnelWalk.Spot a = p.get(i - 1), b = p.get(i);
            lines.line(a.x(), a.y() + 0.15, a.z(), b.x(), b.y() + 0.15, b.z(), Shapes.withAlpha(c, 0.8f), 2.0f);
        }
    }

    /** The four long edges of a tunnel, along its bends, and a frame at both ends. */
    private static void outline(FoglessLines lines, TunnelMap.Tunnel t, int color) {
        double half = t.width() * 0.5, y = t.y(), top = y + t.height(), oldL = 0.0, oldR = 0.0, oldLz = 0.0, oldRz = 0.0;
        for (int i = 0, last = t.length() - 1; i <= last; i++) {
            int a = Math.max(0, i - 3), b = Math.min(last, i + 3);
            double dx = t.x(b) - t.x(a), dz = t.z(b) - t.z(a), way = Math.max(0.01, Math.hypot(dx, dz)), sx = -dz / way * half, sz = dx / way * half;
            double lx = t.x(i) - sx, lz = t.z(i) - sz, rx = t.x(i) + sx, rz = t.z(i) + sz;
            if (i > 0) {
                for (double v = y; v <= top; v += t.height()) {
                    lines.line(oldL, v, oldLz, lx, v, lz, color, 2.0f);
                    lines.line(oldR, v, oldRz, rx, v, rz, color, 2.0f);
                }
            }
            if (i == 0 || i == last) {
                lines.line(lx, y, lz, rx, y, rz, color, 2.0f);
                lines.line(lx, top, lz, rx, top, rz, color, 2.0f);
                lines.line(lx, y, lz, lx, top, lz, color, 2.0f);
                lines.line(rx, y, rz, rx, top, rz, color, 2.0f);
            }
            oldL = lx;
            oldLz = lz;
            oldR = rx;
            oldRz = rz;
        }
    }
}
