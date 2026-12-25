package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.BlockUpdateEvent;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.event.impl.Render2DEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.ChallengeToast;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_12179;
import net.minecraft.class_12180;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1923;
import net.minecraft.class_1935;
import net.minecraft.class_1944;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_2596;
import net.minecraft.class_2672;
import net.minecraft.class_2673;
import net.minecraft.class_2676;
import net.minecraft.class_2680;
import net.minecraft.class_2804;
import net.minecraft.class_310;
import net.minecraft.class_3562;
import net.minecraft.class_4076;
import net.minecraft.class_4184;
import net.minecraft.class_638;
import net.minecraft.class_6606;
import net.minecraft.class_746;

/**
 * Finds bases by light under the ground, in two ways.
 *
 * Changes: when light below Y 0 goes on or off, or redstone changes there, somebody or something is at work. The chunk gets
 * marked at sea level. Compared is the light the server sent before with the light it sends now, so the light the client
 * works out itself does not count. Chunks in which you have been below Y 0 yourself are left out.
 * Every change is traced to its source: lava, glow lichen, glow berries, light from the chunk next door, your own torches and
 * ground the server only now shows do not count. With "Ignore Lava & Nature" off every change counts, however small.
 * Torches do not count either unless "Ignore Torches" is off: busy servers are full of them.
 *
 * Lamps: light that simply burns. The server sends the block light of every chunk, so a torch in a closed base shows up
 * in it. Light falls by one per block: the block no neighbour outshines is the lamp itself. A panel shows where to go
 * and a percentage that climbs to 100 at the light. Reads only what the client already holds, and sends nothing.
 *
 * Left out there: lava, glow lichen, amethyst and other blocks that shine by themselves, torches, and lamps next to blocks of mineshafts,
 * trial chambers and ancient cities. Where the server hides blocks, full light in larger pools or in one single spot is taken for lava.
 *
 * One light is a hint, many lights or many changes are a base: from "Ping & Tracer From %" on a place pings and gets a tracer, below it is only marked.
 */
public final class LightFinderModule extends ClientModule implements HudOverlayProvider {
    private static final String NEAREST = "Nearest", STRONGEST = "Most Lights";
    private static final String CHANGES = "Changes", LAMPS = "Lamps", BOTH = "Both";
    private static final int MAX_CHANGED = 256, MAX_KNOWN = 4500, MAX_QUEUE = 4000, MAX_UPDATES = 4000;
    /** Light still settles right after a chunk arrives, above all next to lava. */
    private static final long SETTLE_MS = 1500L;
    /** A change waits this long: by then the light next door and blocks the server shows late have arrived as well. */
    private static final long CHECK_MS = 1000L;
    private static final long ALERT_PAUSE_MS = 5000L;
    private static final long SAME_CHANGE_MS = 250L;
    /** A machine that runs all the time does not ping again before this. */
    private static final long SAME_CHUNK_MS = 120_000L;
    /** What a change counts the first time; each further one of its kind a little less. No structure under the ground has redstone at work by itself. */
    private static final float REDSTONE_CHANGE = 5.0f, LIGHT_CHANGE = 3.0f;
    /** Flowing lava brightens a block next to it by one step at a time, a lamp that is placed or switched jumps. */
    private static final int LAMP_JUMP = 3;
    /** More changed lights than this at once: the server shows a stretch of ground it kept to itself, nobody switched anything. */
    private static final int REVEALED = 12;
    /** A chunk that was dark until now and gets this many lights at once was only hidden. */
    private static final int REVEALED_DARK = 3;
    /** Light this close to you comes from your own torches while you are below Y 0. */
    private static final double OWN_LIGHT = 16.0;
    private static final int LICHEN = 7;
    private static final byte[] DARK = new byte[2048];
    private static final long SCAN_NANOS = 1_500_000L;
    private static final int PAUSE_TICKS = 60;
    private static final int MAX_LIGHTS = 6000;
    /** Lights closer together than this belong to one place. */
    private static final double GROUP = 20.0;
    /** This close to a light the percentage is 100; FULL_RANGE blocks further away it is 0. */
    private static final double ARRIVED = 4.0, FULL_RANGE = 124.0;
    private static final double TELEPORT = 64.0, KEEP_RANGE = 384.0;
    private static final float FIND_SCORE = 6.0f;

    private final ModeSetting mode = this.addSetting("mode", new ModeSetting("Find", CHANGES, CHANGES, LAMPS, BOTH));
    private final BooleanSetting lightChanges = this.addSetting("light-changes", new BooleanSetting("Light Changes", true));
    private final BooleanSetting redstoneChanges = this.addSetting("redstone-changes", new BooleanSetting("Redstone Changes", true));
    private final NumberSetting markerY = this.addSetting("marker-y", new NumberSetting("Chunk Marker Y", 63.0f, -64.0f, 200.0f).step(1.0f));
    private final ModeSetting target = this.addSetting("target", new ModeSetting("Go To", NEAREST, NEAREST, STRONGEST));
    private final BooleanSetting onlyDeep = this.addSetting("only-deep", new BooleanSetting("Only Under Y 0", true));
    private final NumberSetting maxY = this.addSetting("limit-y", new NumberSetting("Max Y", 40.0f, -64.0f, 320.0f).step(1.0f));
    private final NumberSetting radius = this.addSetting("radius", new NumberSetting("Radius (chunks)", 12.0f, 2.0f, 32.0f).step(1.0f));
    private final NumberSetting minLight = this.addSetting("min-light", new NumberSetting("Min Light", 10.0f, 1.0f, 15.0f).step(1.0f));
    private final NumberSetting minLights = this.addSetting("min-lights", new NumberSetting("Min Lights", 1.0f, 1.0f, 20.0f).step(1.0f));
    private final BooleanSetting ignoreNatural = this.addSetting("ignore-natural", new BooleanSetting("Ignore Lava & Nature", true));
    private final BooleanSetting ignoreStructures = this.addSetting("ignore-structures", new BooleanSetting("Ignore Structures", true));
    private final BooleanSetting ignoreTorches = this.addSetting("ignore-torches", new BooleanSetting("Ignore Torches", true));
    private final NumberSetting ping = this.addSetting(PingLevel.ID, PingLevel.setting());
    private final BooleanSetting panel = this.addSetting("panel", new BooleanSetting("Guide Panel", true));
    private final NumberSetting panelY = this.addSetting("panel-y", new NumberSetting("Panel Height %", 12.0f, 0.0f, 85.0f).step(1.0f));
    private final NumberSetting panelScale = this.addSetting("panel-scale", new NumberSetting("Panel Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFFFC857));
    private final BooleanSetting tracer = this.addSetting("tracer", new BooleanSetting("Tracer", true));
    private final BooleanSetting labels = this.addSetting("labels", new BooleanSetting("Labels", true));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Alerts", true));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));
    private final BooleanSetting reasons = this.addSetting(FlagReasons.OPTION_ID, new BooleanSetting("Show Reasons", true));

    /** Lights per scanned chunk. Chunks out of view keep theirs until they are far away. */
    private final Long2ObjectOpenHashMap<List<LampScan.Light>> lights = new Long2ObjectOpenHashMap<>();
    /** Lights per chunk that are typical for trial chambers and ancient cities. */
    private final Long2ObjectOpenHashMap<List<LampScan.Light>> typical = new Long2ObjectOpenHashMap<>();
    /** Hidden lights the last scan of a chunk saw. They count once a second scan sees them too, light in chunks that still load comes and goes. */
    private final Long2ObjectOpenHashMap<LongOpenHashSet> unsure = new Long2ObjectOpenHashMap<>();
    private final LongArrayFIFOQueue scan = new LongArrayFIFOQueue();
    private final List<class_243> visited = new ArrayList<>();
    /** Places that have pinged already. */
    private final List<class_243> told = new ArrayList<>();
    private List<Place> places = List.of();
    private volatile Long2ObjectOpenHashMap<Place> flagged = new Long2ObjectOpenHashMap<>();
    private Place goal;
    private class_638 trackedLevel;
    private double lastX, lastZ;
    private int ticks, pause;
    /** "Check Server": the scanned chunks, and those of them with any light below Y 0. Lava alone lights most chunks down there. */
    private final LongOpenHashSet scanned = new LongOpenHashSet(), lit = new LongOpenHashSet();

    /** Light the server sent for one chunk: section Y to its 2048 bytes. whole: a new chunk, everything not named is dark. */
    private record Sent(int cx, int cz, boolean whole, Map<Integer, byte[]> sections) {
    }

    /** Filled on the network thread, emptied once a tick. */
    private final ConcurrentLinkedQueue<Sent> queue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger queued = new AtomicInteger();
    /** Last light the server sent, per chunk; the oldest go first. */
    private final LinkedHashMap<Long, Known> known = new LinkedHashMap<>();
    private final LinkedHashMap<Long, Change> changes = new LinkedHashMap<>();
    /** Chunks in which you have been below Y 0. */
    private final LongOpenHashSet own = new LongOpenHashSet();
    /** Light changes that still have to prove that no lava, lichen or berry made them. */
    private final List<Suspect> suspects = new ArrayList<>();
    /** Lava, lichen and berries that just went away, lava that met water for one; their light is no lamp. */
    private final List<Suspect> gone = new ArrayList<>();
    /** Hidden lights as weak as glow lichen or as bright as lava. Only a second change at the same spot tells a redstone torch or lamp from them. */
    private final LongOpenHashSet weak = new LongOpenHashSet();
    private long lastAlert;
    /** Block updates of this tick. They are judged at its end, when it is clear whether the server only shows ground it had hidden. */
    private final List<Update> updates = new ArrayList<>();
    private final HiddenGround ground = new HiddenGround();

    private record Update(class_2338 pos, class_2680 was, class_2680 now) {
    }

    private static final class Known {
        final Map<Integer, byte[]> sections = new HashMap<>();
        final long since = System.currentTimeMillis();
    }

    /** The last change in a marked chunk. */
    private static final class Change {
        class_2338 pos;
        String what;
        /** Set while the last change was light alone, to look for its source again later. */
        Suspect lamp;
        int level, count, redstone;
        float score;
        long last, told;
    }

    /** A changed block no changed neighbour outshines; on: the light went on, not off. */
    private record Suspect(int x, int y, int z, int level, boolean on, long at) {
        /** True when the light of o, falling by one per block, is enough for the light here. */
        boolean from(Suspect o) {
            return o != this && o.level >= this.level + Math.abs(o.x - this.x) + Math.abs(o.y - this.y) + Math.abs(o.z - this.z)
                && (o.level > this.level || class_2338.method_10064(o.x, o.y, o.z) < class_2338.method_10064(this.x, this.y, this.z));
        }
    }

    public LightFinderModule() {
        super("light-finder", "Light Finder", "Marks chunks where light or redstone changes under the ground and leads you there: direction and a percentage up to 100.", ModuleCategory.BASE_RAID);
        BooleanSetting notifications = this.usesNotifications();
        this.sound.visibleWhen(notifications::get);
        this.lightChanges.visibleWhen(this::showsChanges);
        this.redstoneChanges.visibleWhen(this::showsChanges);
        this.markerY.visibleWhen(this::showsChanges);
        this.onlyDeep.visibleWhen(this::showsLamps);
        this.maxY.visibleWhen(() -> this.showsLamps() && !this.onlyDeep.get());
        this.radius.visibleWhen(this::showsLamps);
        this.minLight.visibleWhen(this::showsLamps);
        this.minLights.visibleWhen(this::showsLamps);
        this.mode.onChange(this::reset);
        this.panelY.visibleWhen(this.panel::get);
        this.panelScale.visibleWhen(this.panel::get);
        for (NumberSetting s : new NumberSetting[]{this.maxY, this.radius, this.minLight}) {
            s.onChange(this::rescan);
        }
        for (BooleanSetting s : new BooleanSetting[]{this.onlyDeep, this.ignoreNatural, this.ignoreStructures, this.ignoreTorches}) {
            s.onChange(this::rescan);
        }
        this.target.onChange(() -> this.goal = null);
        this.addSetting("next", new ActionSetting("Next Place", this::skip));
        this.addSetting("check", new ActionSetting("Check Server", this::check));
        this.addSetting("clear", new ActionSetting("Clear", this::reset));
    }

    @Override
    protected void onEnable() {
        this.reset();
        this.on(PacketReceiveNettyEvent.TYPE, this::onPacket);
    }

    private boolean showsChanges() {
        return !this.mode.is(LAMPS);
    }

    private boolean showsLamps() {
        return !this.mode.is(CHANGES);
    }

    @Override
    protected void onDisable() {
        this.reset();
    }

    private void reset() {
        this.visited.clear();
        this.told.clear();
        this.updates.clear();
        this.ground.clear();
        this.scanned.clear();
        this.lit.clear();
        this.changes.clear();
        this.suspects.clear();
        this.gone.clear();
        this.weak.clear();
        this.rescan();
    }

    private void rescan() {
        this.lights.clear();
        this.typical.clear();
        this.unsure.clear();
        this.scan.clear();
        this.pause = 0;
        this.places = List.of();
        this.flagged = new Long2ObjectOpenHashMap<>();
        this.goal = null;
    }

    /** Leaves out the current place, for lights that turn out to be nothing. */
    private void skip() {
        if (this.goal == null) {
            ModuleChat.send(this, "Nothing found yet.");
            return;
        }
        this.visited.add(this.goal.center());
        this.goal = null;
        this.group();
    }

    // ---- changes ------------------------------------------------------------------------------------------------

    private void onPacket(PacketReceiveNettyEvent event) {
        class_2596<?> packet = event.packet;
        Sent sent = null;
        if (packet instanceof class_2672 chunk) {
            sent = this.read(chunk.method_11523(), chunk.method_11524(), chunk.method_38599(), true);
        } else if (packet instanceof class_2676 light) {
            sent = this.read(light.method_11558(), light.method_11554(), light.method_38600(), false);
        } else if (packet instanceof class_2673 w && w.method_11532() == 2001) {
            this.ground.broke(w.method_11531());
        }
        if (sent == null) {
            return;
        }
        if (this.queued.incrementAndGet() > MAX_QUEUE) {
            this.queued.decrementAndGet();
            return;
        }
        this.queue.add(sent);
    }

    /** Copies the block light below Y 0; the client goes on writing into the packet's own arrays. */
    private Sent read(int cx, int cz, class_6606 light, boolean whole) {
        class_638 level = class_310.method_1551().field_1687;
        // light data starts one section below the world
        int lowest = (level == null ? -64 : level.method_31607()) / 16 - 1;
        Map<Integer, byte[]> sections = new HashMap<>();
        int n = 0;
        BitSet mask = light.method_38608();
        List<byte[]> data = light.method_38610();
        for (int i = mask.nextSetBit(0); i >= 0 && n < data.size() && lowest + i < 0; i = mask.nextSetBit(i + 1)) {
            byte[] bytes = data.get(n++);
            if (bytes.length == DARK.length) {
                sections.put(lowest + i, bytes.clone());
            }
        }
        BitSet dark = light.method_38609();
        for (int i = dark.nextSetBit(0); i >= 0 && lowest + i < 0; i = dark.nextSetBit(i + 1)) {
            sections.put(lowest + i, DARK);
        }
        return whole || !sections.isEmpty() ? new Sent(cx, cz, whole, sections) : null;
    }

    private void compare(class_638 level, Sent sent, long now) {
        long key = class_1923.method_8331(sent.cx, sent.cz);
        Known before = sent.whole ? null : this.known.get(key);
        if (before == null) {
            Known fresh = sent.whole ? new Known() : snapshot(level, sent.cx, sent.cz);
            fresh.sections.putAll(sent.sections);
            this.known.remove(key);
            this.known.put(key, fresh);
            if (this.known.size() > MAX_KNOWN) {
                this.known.remove(this.known.keySet().iterator().next());
            }
            return;
        }
        boolean strict = this.ignoreNatural.get();
        boolean watch = this.showsChanges() && this.lightChanges.get() && (!strict || now - before.since > SETTLE_MS) && !this.own.contains(key);
        int jump = strict ? LAMP_JUMP : 1;
        boolean dark = true;
        for (byte[] section : before.sections.values()) {
            dark &= section == DARK || Arrays.equals(section, DARK);
        }
        Map<Integer, byte[]> lit = new HashMap<>();
        LongOpenHashSet on = new LongOpenHashSet();
        for (Map.Entry<Integer, byte[]> e : sent.sections.entrySet()) {
            byte[] was = before.sections.put(e.getKey(), e.getValue()), is = e.getValue();
            if (!watch) {
                continue;
            }
            was = was == null ? DARK : was;
            byte[] brighter = null;
            for (int i = 0; i < is.length; i++) {
                if (was[i] == is[i]) {
                    continue;
                }
                for (int half = 0; half < 2; half++) {
                    int a = was[i] >> half * 4 & 15, b = is[i] >> half * 4 & 15;
                    if (Math.abs(a - b) >= jump) {
                        brighter = brighter == null ? new byte[4096] : brighter;
                        brighter[i * 2 + half] = (byte) Math.max(a, b);
                        if (b > a) {
                            on.add(cell(e.getKey(), i * 2 + half));
                        }
                    }
                }
            }
            if (brighter != null) {
                lit.put(e.getKey(), brighter);
            }
        }
        List<Suspect> found = new ArrayList<>();
        lit.forEach((sy, cells) -> {
            for (int at = 0; at < cells.length; at++) {
                if (cells[at] > 0 && outshines(lit, sy, at, cells[at])) {
                    found.add(new Suspect((sent.cx << 4) + (at & 15), (sy << 4) + (at >> 8), (sent.cz << 4) + (at >> 4 & 15), cells[at], on.contains(cell(sy, at)), now));
                }
            }
        });
        if (strict && found.size() >= (dark ? REVEALED_DARK : REVEALED)) {
            return;
        }
        this.suspects.addAll(found);
    }

    private static long cell(int sy, int at) {
        return (long) sy << 12 | at;
    }

    /** True when no changed neighbour in the chunk was brighter. */
    private static boolean outshines(Map<Integer, byte[]> lit, int sy, int at, int light) {
        int x = at & 15, y = at >> 8, z = at >> 4 & 15;
        for (class_2350 d : class_2350.values()) {
            int nx = x + d.method_10148(), ny = y + d.method_10164(), nz = z + d.method_10165();
            if (((nx | nz) & ~15) != 0) {
                continue;
            }
            byte[] cells = lit.get(sy + (ny >> 4));
            if (cells != null && cells[(ny & 15) << 8 | nz << 4 | nx] > light) {
                return false;
            }
        }
        return true;
    }

    private static Known snapshot(class_638 level, int cx, int cz) {
        Known out = new Known();
        class_3562 light = level.method_2935().method_12130().method_15562(class_1944.field_9282);
        for (int sy = level.method_31607() >> 4; sy < 0; sy++) {
            class_2804 data = light.method_15544(class_4076.method_18676(cx, sy, cz));
            out.sections.put(sy, data == null || data.method_12146() ? DARK : data.method_12137().clone());
        }
        return out;
    }

    /** Reports the brightest light of every chunk that is left once everything with a natural source is taken out. */
    private void judge(class_638 level, class_746 me, long now) {
        this.gone.removeIf(g -> now - g.at > 4 * CHECK_MS);
        if (this.ticks % 5 == 0) {
            // blocks the server hid when the light changed may be in sight by now
            this.changes.values().removeIf(c -> c.lamp != null && this.ignoreNatural.get() && c.last < now - CHECK_MS && isNaturalLight(level, c.lamp));
        }
        if (this.suspects.isEmpty()) {
            return;
        }
        List<Suspect> due = new ArrayList<>();
        for (Suspect s : this.suspects) {
            if (now - s.at >= CHECK_MS) {
                due.add(s);
            }
        }
        if (due.isEmpty()) {
            return;
        }
        boolean strict = this.ignoreNatural.get(), torches = !this.ignoreTorches.get();
        due.sort(Comparator.comparingInt(s -> -s.level));
        LampScan.Glow glow = new LampScan.Glow(level.method_2935().method_12130().method_15562(class_1944.field_9282));
        LongOpenHashSet lava = new LongOpenHashSet(), done = new LongOpenHashSet();
        int checked = 0;
        for (Suspect s : due) {
            long key = class_1923.method_8331(s.x >> 4, s.z >> 4);
            class_2338 pos = new class_2338(s.x, s.y, s.z);
            if (done.contains(key) || s.level == LampScan.TORCH && !torches || ++checked > 64 || nearGrowingLight(level, pos)) {
                continue;
            }
            if (strict) {
                // where the blocks are in sight their updates tell about a lamp, light alone is what is left of one further away
                if (!HiddenGround.hides(level, pos, level.method_8320(pos)) || s.on && glow.at(s.x, s.y, s.z) == s.level && !LampScan.isSource(glow, pos.method_10063(), s.level)) {
                    continue;
                }
                boolean mine = me.method_23318() < 0.0 && sq(s.x + 0.5 - me.method_23317()) + sq(s.y + 0.5 - me.method_23318()) + sq(s.z + 0.5 - me.method_23321()) < OWN_LIGHT * OWN_LIGHT;
                boolean nextDoor = false;
                for (Suspect o : this.suspects) {
                    nextDoor |= s.from(o);
                }
                for (Suspect o : this.gone) {
                    nextDoor |= o.level >= s.level + Math.abs(o.x - s.x) + Math.abs(o.y - s.y) + Math.abs(o.z - s.z);
                }
                if (mine || nextDoor || outshone(glow, s) || isNaturalLight(level, s) || s.level == 15 && s.on && (LampScan.isLavaPool(glow, pos.method_10063(), lava) || LampScan.isSpring(glow, pos.method_10063()))) {
                    continue;
                }
                if ((s.level <= LICHEN || s.level == 15) && level.method_8320(pos).method_26213() == 0 && this.weak.add(pos.method_10063())) {
                    continue;
                }
            }
            if (this.ignoreStructures.get() && LampScan.nearStructure(level, pos.method_10063())) {
                continue;
            }
            done.add(key);
            this.changed(pos, "Light changed", s.level, now);
            this.changes.get(key).lamp = s;
        }
        this.suspects.removeAll(due);
    }

    /** A brighter block right next to it that did not change: this is only where its light ends. */
    private static boolean outshone(LampScan.Glow glow, Suspect s) {
        for (class_2350 d : class_2350.values()) {
            if (glow.at(s.x + d.method_10148(), s.y + d.method_10164(), s.z + d.method_10165()) > s.level) {
                return true;
            }
        }
        return false;
    }

    /** Looks for lava, glow lichen, glow berries and the like that are close and bright enough to be the source. */
    private static boolean isNaturalLight(class_638 level, Suspect s) {
        int r = 15 - s.level;
        class_2338.class_2339 at = new class_2338.class_2339();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = Math.abs(dx) - r; dy <= r - Math.abs(dx); dy++) {
                int left = r - Math.abs(dx) - Math.abs(dy);
                for (int dz = -left; dz <= left; dz++) {
                    class_2680 state = level.method_8320(at.method_10103(s.x + dx, s.y + dy, s.z + dz));
                    if (state.method_26215()) {
                        continue;
                    }
                    int light = state.method_26213();
                    String id = light > 0 || !s.on ? LampScan.id(state) : "";
                    if (id.startsWith("cave_vines")) {
                        light = 14; // the berries may be picked already
                    }
                    if (light >= s.level + Math.abs(dx) + Math.abs(dy) + Math.abs(dz) && LampScan.isNatural(id)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @EventHandler
    public void onBlock(BlockUpdateEvent event) {
        if (event.pos == null || event.oldState == null || event.newState == null || event.oldState == event.newState || event.pos.method_10264() >= 0 || !this.showsChanges()
                || this.own.contains(class_1923.method_8331(event.pos.method_10263() >> 4, event.pos.method_10260() >> 4))) {
            return;
        }
        long now = System.currentTimeMillis();
        String was = LampScan.id(event.oldState), is = LampScan.id(event.newState);
        int before = event.oldState.method_26213(), after = event.newState.method_26213();
        if (before > after && LampScan.isNatural(was) && this.gone.size() < 512) {
            this.gone.add(new Suspect(event.pos.method_10263(), event.pos.method_10264(), event.pos.method_10260(), before, false, now));
        }
        this.ground.update(event.pos, event.oldState, event.newState);
        boolean redstone = isRedstone(was) || isRedstone(is), light = before != after && !LampScan.isNatural(was) && !LampScan.isNatural(is);
        if ((redstone || light) && this.updates.size() < MAX_UPDATES) {
            this.updates.add(new Update(event.pos.method_10062(), event.oldState, event.newState));
        }
    }

    private void judgeBlocks(class_638 level, long now) {
        boolean strict = this.ignoreNatural.get();
        for (Update u : this.updates) {
            String was = LampScan.id(u.was), is = LampScan.id(u.now);
            int before = u.was.method_26213(), after = u.now.method_26213();
            boolean redstone = this.redstoneChanges.get() && (isRedstone(was) || isRedstone(is));
            boolean light = this.lightChanges.get() && before != after && !LampScan.isNatural(was) && !LampScan.isNatural(is) && !(this.ignoreTorches.get() && (LampScan.isTorch(was) || LampScan.isTorch(is)));
            if (!redstone && !light || strict && this.ground.isShownOnly(level, u.pos, u.was, u.now)) {
                continue;
            }
            if (this.ignoreStructures.get() && LampScan.nearStructure(level, u.pos.method_10063())) {
                continue; // redstone lamps of ancient cities, dispensers and hoppers of trial chambers
            }
            // servers send light only for chunks at the edge of view, a lamp that is switched shows up here
            this.changed(u.pos, redstone ? "Redstone changed" : "Light changed", Math.max(before, after), now);
        }
        this.updates.clear();
        this.ground.endTick();
    }

    private void changed(class_2338 at, String what, int level, long now) {
        long key = class_1923.method_8331(at.method_10263() >> 4, at.method_10260() >> 4);
        Change c = this.changes.remove(key);
        if (c == null) {
            c = new Change();
        }
        this.changes.put(key, c);
        if (this.changes.size() > MAX_CHANGED) {
            this.changes.remove(this.changes.keySet().iterator().next());
        }
        boolean same = what.equals(c.what) && now - c.last < SAME_CHANGE_MS;
        c.pos = at.method_10062();
        c.what = what;
        c.lamp = null;
        c.level = level;
        c.last = now;
        if (same) {
            return; // one push of a piston changes many blocks at once
        }
        c.count++;
        boolean redstone = what.startsWith("Redstone");
        c.redstone += redstone ? 1 : 0;
        // the hundredth blink of the same lamp says less than the first
        c.score += (redstone ? REDSTONE_CHANGE : LIGHT_CHANGE) / (float) Math.sqrt(redstone ? c.redstone : c.count - c.redstone);
        class_746 me = class_310.method_1551().field_1724;
        if (me == null || PingLevel.percent(c.score, FIND_SCORE) < this.ping.getInt() || now - c.told < SAME_CHUNK_MS || now - this.lastAlert < ALERT_PAUSE_MS) {
            return;
        }
        this.lastAlert = now;
        c.told = now;
        String far = Markers.distance(me.method_33571().method_1022(class_243.method_24953(c.pos)));
        if (this.chat.get()) {
            ModuleChat.send(this, ModuleChat.body().warn(what).text(" at ").coords(c.pos.method_10263(), c.pos.method_10264(), c.pos.method_10260()).text(" (" + far + ")"));
        }
        this.toast(what + ": " + c.pos.method_10263() + ", " + c.pos.method_10264() + ", " + c.pos.method_10260());
    }

    private static boolean isRedstone(String id) {
        return switch (id) {
            case "redstone_wire", "repeater", "comparator", "redstone_torch", "redstone_wall_torch", "redstone_lamp", "redstone_block", "observer", "piston", "sticky_piston", "piston_head", "moving_piston",
                "dispenser", "dropper", "hopper", "crafter", "note_block", "daylight_detector", "lever", "tripwire", "tripwire_hook", "target", "lightning_rod" -> true;
            default -> id.endsWith("_button") || id.endsWith("_pressure_plate") || id.endsWith("copper_bulb");
        };
    }

    /** Amethyst grows by itself, redstone ore lights up when something walks over it. */
    private static boolean nearGrowingLight(class_638 level, class_2338 pos) {
        class_2338.class_2339 at = new class_2338.class_2339();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    class_2680 state = level.method_8320(at.method_10103(pos.method_10263() + dx, pos.method_10264() + dy, pos.method_10260() + dz));
                    if (!state.method_26215()) {
                        String id = LampScan.id(state);
                        if (id.contains("amethyst") || id.endsWith("redstone_ore")) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** Tells whether this server sends the light below Y 0 at all; without it there is nothing to find. */
    private void check() {
        if (!this.isEnabled() || this.scanned.isEmpty()) {
            ModuleChat.send(this, "Turn the module on, join a server and wait until the chunks around you are loaded.");
            return;
        }
        int all = this.scanned.size(), some = this.lit.size();
        ModuleChat.send(this, some + " of " + all + " chunks here have light below Y 0. " + (some == 0
            ? all < 80 ? "Too few chunks to tell, move on a bit and check again." : "This server hides the light down there, Light Finder only works close to a base."
            : some * 4 < all ? "The server sends only part of it, so some bases may be missed." : "The server sends it, Light Finder works here."));
    }

    // ---- scan ---------------------------------------------------------------------------------------------------

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        class_746 me = mc.field_1724;
        if (level == null || me == null) {
            if (this.trackedLevel != null) {
                this.trackedLevel = null;
                this.known.clear();
                this.own.clear();
                this.reset();
            }
            return;
        }
        double mx = me.method_23317(), mz = me.method_23321();
        if (level != this.trackedLevel) {
            // another world: the same chunk numbers mean other chunks. Its first chunks may already wait in the queue.
            this.known.clear();
            this.own.clear();
        }
        if (level != this.trackedLevel || sq(mx - this.lastX) + sq(mz - this.lastZ) > TELEPORT * TELEPORT) {
            this.trackedLevel = level;
            this.reset();
        }
        if (me.method_23318() < 0.0) {
            this.own.add(class_1923.method_8331((int) Math.floor(mx) >> 4, (int) Math.floor(mz) >> 4));
        }
        long now = System.currentTimeMillis();
        for (Sent sent; (sent = this.queue.poll()) != null; ) {
            this.queued.decrementAndGet();
            this.compare(level, sent, now);
        }
        this.judge(level, me, now);
        this.judgeBlocks(level, now);
        this.lastX = mx;
        this.lastZ = mz;
        if (this.scan.isEmpty() && --this.pause <= 0) {
            this.queueChunks((int) Math.floor(mx) >> 4, (int) Math.floor(mz) >> 4);
        }
        long until = System.nanoTime() + SCAN_NANOS;
        while (!this.scan.isEmpty()) {
            long key = this.scan.dequeueLong();
            this.scanChunk(level, class_1923.method_8325(key), class_1923.method_8332(key));
            if (System.nanoTime() > until) {
                break;
            }
        }
        if (++this.ticks % 10 == 0) {
            this.group();
        }
        this.arrive(me.method_33571());
    }

    private void queueChunks(int cx, int cz) {
        int r = this.radius.getInt();
        List<int[]> order = new ArrayList<>();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                order.add(new int[]{x, z});
            }
        }
        order.sort(Comparator.comparingInt(c -> c[0] * c[0] + c[1] * c[1]));
        for (int[] c : order) {
            this.scan.enqueue(class_1923.method_8331(cx + c[0], cz + c[1]));
        }
        this.pause = PAUSE_TICKS;
        this.unsure.keySet().removeIf((long k) -> this.isFar(k));
        this.lights.keySet().removeIf((long k) -> this.isFar(k));
        this.typical.keySet().removeIf((long k) -> this.isFar(k));
    }

    private boolean isFar(long chunk) {
        return sq((class_1923.method_8325(chunk) << 4) + 8 - this.lastX) + sq((class_1923.method_8332(chunk) << 4) + 8 - this.lastZ) > KEEP_RANGE * KEEP_RANGE;
    }

    private void scanChunk(class_638 level, int cx, int cz) {
        long key = class_1923.method_8331(cx, cz);
        if (this.known.size() < MAX_KNOWN && !this.known.containsKey(key) && level.method_2935().method_12123(cx, cz)) {
            this.known.put(key, snapshot(level, cx, cz)); // here before the module was on: its first change would be missed
        }
        LampScan.Result scan = LampScan.scan(level, cx, cz, this.onlyDeep.get() ? 0 : this.maxY.getInt(), this.minLight.getInt());
        if (scan == null) {
            return;
        }
        this.scanned.add(key);
        if (scan.deepLight()) {
            this.lit.add(key);
        }
        List<LampScan.Light> found = this.showsLamps() ? scan.lamps(level, this.ignoreNatural.get(), this.ignoreStructures.get(), this.ignoreTorches.get()) : List.of();
        List<LampScan.Light> marks = this.showsLamps() && this.ignoreStructures.get() ? scan.structureLights(level) : List.of();
        if (marks.isEmpty()) {
            this.typical.remove(key);
        } else {
            this.typical.put(key, marks);
        }
        LongOpenHashSet hidden = new LongOpenHashSet();
        for (LampScan.Light l : found) {
            if (l.hidden()) {
                hidden.add(class_2338.method_10064(l.x(), l.y(), l.z()));
            }
        }
        LongOpenHashSet before = hidden.isEmpty() ? this.unsure.remove(key) : this.unsure.put(key, hidden);
        if (!hidden.isEmpty()) {
            found = found.stream().filter(l -> !l.hidden() || before != null && before.contains(class_2338.method_10064(l.x(), l.y(), l.z()))).toList();
        }
        if (found.isEmpty()) {
            this.lights.remove(key);
        } else {
            this.lights.put(key, found);
        }
    }

    private static double sq(double v) {
        return v * v;
    }

    // ---- places and the way there -------------------------------------------------------------------------------

    private void group() {
        List<Place> out = new ArrayList<>();
        LampScan.Structures structures = new LampScan.Structures(this.scanned);
        this.typical.values().forEach(marks -> marks.forEach(structures::add));
        int n = 0;
        for (List<LampScan.Light> chunk : this.lights.values()) {
            for (LampScan.Light l : chunk) {
                if (!this.typical.isEmpty() && structures.contains(l)) {
                    continue;
                }
                if (++n > MAX_LIGHTS) {
                    break;
                }
                Place home = null;
                for (Place p : out) {
                    if (p.isNear(l)) {
                        home = p;
                        break;
                    }
                }
                if (home == null) {
                    out.add(home = new Place(null, 0, 0.0f));
                }
                home.add(l);
            }
        }
        boolean strict = this.ignoreNatural.get();
        out.removeIf(p -> p.lights.size() < this.minLights.getInt() || strict && p.isMaybeLava());
        this.changes.values().removeIf(c -> sq(c.pos.method_10263() - this.lastX) + sq(c.pos.method_10260() - this.lastZ) > KEEP_RANGE * KEEP_RANGE);
        for (Change c : this.changes.values()) {
            Place p = new Place(c.what, c.count, c.score);
            p.add(new LampScan.Light(c.pos.method_10263(), c.pos.method_10264(), c.pos.method_10260(), c.level, false));
            out.add(p);
        }
        Long2ObjectOpenHashMap<Place> found = new Long2ObjectOpenHashMap<>();
        for (Place p : out) {
            class_243 c = p.center();
            p.visited = this.visited.stream().anyMatch(v -> v.method_1022(c) < GROUP);
            if (p.score() >= FIND_SCORE) {
                long key = class_1923.method_8331((int) Math.floor(c.field_1352) >> 4, (int) Math.floor(c.field_1350) >> 4);
                Place there = found.get(key);
                if (there == null || there.score() < p.score()) {
                    found.put(key, p);
                }
            }
        }
        this.places = out;
        this.flagged = found;
        this.choose();
    }

    private void choose() {
        class_746 me = class_310.method_1551().field_1724;
        if (me == null) {
            return;
        }
        class_243 eye = me.method_33571();
        Place before = this.goal, next = null;
        // weak places only lead the way while there is nothing better
        boolean sure = this.places.stream().anyMatch(p -> !p.visited && this.pings(p));
        List<Place> open = this.places.stream().filter(p -> !p.visited && (!sure || this.pings(p))).toList();
        if (before != null) {
            // keep going to the same place, its lights may have changed a little
            class_243 c = before.center();
            next = this.places.stream().filter(p -> p.center().method_1022(c) < GROUP).min(Comparator.comparingDouble(p -> p.center().method_1022(c))).orElse(null);
            if (next != null && (next.visited ? next.distance(eye) > ARRIVED * 2.5 : !open.contains(next))) {
                next = null;
            }
            // chunks load bit by bit: a light that turns up much closer takes over
            if (next != null && !next.visited && this.target.is(NEAREST)) {
                double half = next.distance(eye) * 0.5;
                if (open.stream().anyMatch(p -> p.distance(eye) < half)) {
                    next = null;
                }
            }
        }
        if (next == null) {
            Comparator<Place> nearest = Comparator.comparingDouble(p -> p.distance(eye));
            next = open.stream().min(this.target.is(STRONGEST) ? Comparator.<Place>comparingDouble(p -> -p.score()).thenComparing(nearest) : nearest).orElse(null);
        }
        this.goal = next;
        if (next != null && next.what == null && !next.visited && this.pings(next)) { // a change has had its alert
            class_243 c = next.center();
            if (this.told.stream().noneMatch(t -> t.method_1022(c) < GROUP)) {
                this.told.add(c);
                this.alert(next, next.distance(eye));
            }
        }
    }

    /** Likely enough to ping and to get a tracer. */
    private boolean pings(Place p) {
        return p.percent() >= this.ping.getInt();
    }

    private void arrive(class_243 eye) {
        Place p = this.goal;
        if (p != null && !p.visited && p.distance(eye) <= ARRIVED) {
            p.visited = true;
            this.visited.add(p.center());
            LampScan.Light l = p.nearest(eye);
            if (this.chat.get()) {
                ModuleChat.send(this, ModuleChat.body().text(p.what == null ? "100%: you are at the light " : "100%: here it changed, ").coords(l.x(), l.y(), l.z()));
            }
        }
    }

    static int percent(double distance) {
        return distance <= ARRIVED ? 100 : (int) Math.max(1, Math.min(99, Math.round(100.0 * (1.0 - (distance - ARRIVED) / FULL_RANGE))));
    }

    private void alert(Place p, double distance) {
        LampScan.Light l = p.nearest(class_310.method_1551().field_1724.method_33571());
        if (this.chat.get()) {
            ModuleChat.send(this, ModuleChat.body().warn("Light found (" + p.percent() + "%)").text(" at ").coords(l.x(), l.y(), l.z()).text(" (" + p.summary() + ", " + Markers.distance(distance) + ")"));
        }
        this.toast(p.summary() + ": " + l.x() + ", " + l.y() + ", " + l.z());
    }

    private void toast(String text) {
        if (this.notificationsOn()) {
            ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8810), this.name(), class_2561.method_43470(text), this.sound.get());
        }
    }

    // ---- for the reasons card and the find list -----------------------------------------------------------------

    boolean showReasons() {
        return this.reasons.get();
    }

    LongSet chunks() {
        return new LongOpenHashSet(this.flagged.keySet());
    }

    Place placeIn(long chunkKey) {
        return this.flagged.get(chunkKey);
    }

    static float findScore() {
        return FIND_SCORE;
    }

    // ---- drawing ------------------------------------------------------------------------------------------------

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (this.places.isEmpty() || eye == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        int rgb = this.color.argb() | 0xFF000000;
        this.drawChunks(lines, eye, rgb, mc.field_1773.method_19418());
        int left = 600;
        for (Place p : this.places) {
            boolean here = p == this.goal;
            for (LampScan.Light l : p.lights) {
                if (--left < 0) {
                    break;
                }
                lines.box(new class_238(l.x(), l.y(), l.z(), l.x() + 1, l.y() + 1, l.z() + 1), Shapes.withAlpha(rgb, here ? 1.0f : p.visited ? 0.25f : 0.55f), here ? 3.0f : 1.5f);
            }
        }
        if (this.tracer.get() && this.goal != null && this.goal.what == null && this.pings(this.goal)) {
            class_4184 camera = mc.field_1773.method_19418();
            class_243 from = eye.method_1019(class_243.method_1030(camera.method_19329(), camera.method_19330()));
            lines.line(from, this.goal.nearest(eye).center(), Shapes.withAlpha(rgb, 0.8f), 2.0f);
        }
    }

    /** Changed chunks at sea level: a tinted square, neighbours joined into one area, and a line to its middle. */
    private void drawChunks(FoglessLines lines, class_243 eye, int rgb, class_4184 camera) {
        class_638 level = class_310.method_1551().field_1687;
        double y = this.markerY.get() + 0.02;
        class_243 from = eye.method_1019(class_243.method_1030(camera.method_19329(), camera.method_19330()));
        class_12179 fill = class_12179.method_75537(0, 0.0f, Shapes.withAlpha(rgb, 0.25f));
        for (Map.Entry<Long, Change> e : this.changes.entrySet()) {
            int cx = class_1923.method_8325(e.getKey()), cz = class_1923.method_8332(e.getKey());
            if (!level.method_2935().method_12123(cx, cz)) {
                continue;
            }
            double x = cx * 16.0, z = cz * 16.0;
            class_12180.method_75541(new class_238(x, y, z, x + 16.0, y + 0.02, z + 16.0), fill).method_75533();
            this.edge(lines, cx - 1, cz, x, z, x, z + 16.0, y, rgb);
            this.edge(lines, cx + 1, cz, x + 16.0, z, x + 16.0, z + 16.0, y, rgb);
            this.edge(lines, cx, cz - 1, x, z, x + 16.0, z, y, rgb);
            this.edge(lines, cx, cz + 1, x, z + 16.0, x + 16.0, z + 16.0, y, rgb);
            if (this.tracer.get() && PingLevel.percent(e.getValue().score, FIND_SCORE) >= this.ping.getInt()) {
                lines.line(from, new class_243(x + 8.0, y, z + 8.0), Shapes.withAlpha(rgb, 0.7f), 1.5f);
            }
        }
    }

    private void edge(FoglessLines lines, int cx, int cz, double x1, double z1, double x2, double z2, double y, int rgb) {
        boolean inner = this.changes.containsKey(class_1923.method_8331(cx, cz));
        lines.line(x1, y, z1, x2, y, z2, Shapes.withAlpha(rgb, inner ? 0.3f : 1.0f), inner ? 1.0f : 2.0f);
    }

    @EventHandler
    public void onRender2D(Render2DEvent event) {
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (!this.labels.get() || eye == null) {
            return;
        }
        int n = 0;
        for (Place p : this.places) {
            if (p != this.goal && (p.what != null || ++n > 12)) { // changed chunks have their marker
                continue;
            }
            LampScan.Light l = p.nearest(eye);
            double distance = l.center().method_1022(eye);
            Markers.draw(event.graphics, mc, eye, l.center().method_1031(0.0, 1.1, 0.0), p.title(), percent(distance) + "%", "Y " + l.y() + "  " + Markers.distance(distance) + "  " + p.summary(), this.color.argb() | 0xFF000000,
                p == this.goal ? 1.0f : 0.8f);
        }
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && this.panel.get() && mc.field_1687 != null && mc.field_1724 != null && mc.field_1755 == null && !mc.field_1690.field_1842;
    }

    /** Left, top, width and height of the panel, and the size of one of its units. It gives way to the one of Base Radar. */
    private float[] place(float screenW, float screenH) {
        float u = screenH / 540.0f * this.panelScale.get(), w = 190.0f * u, h = 48.0f * u, x = (screenW - w) / 2.0f, y = Math.min(screenH - h, screenH * this.panelY.get() / 100.0f);
        return new float[]{x, BaseRadarModule.below(x, x + w, y, h, screenW, screenH), w, h, u};
    }

    /** Other cards in the middle of the screen move below the panel: the height at which a card of this size does not touch it. */
    static float below(float left, float right, float top, float height, float screenW, float screenH) {
        if (!(ModuleRegistry.get(LightFinderModule.class) instanceof LightFinderModule m) || !m.isHudOverlayEnabled()) {
            return top;
        }
        float[] p = m.place(screenW, screenH);
        return p[0] < right && p[0] + p[2] > left && p[1] < top + height && p[1] + p[3] > top ? p[1] + p[3] + 4.0f * p[4] : top;
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        class_310 mc = class_310.method_1551();
        class_4184 camera = mc.field_1773.method_19418();
        if (camera == null) {
            return;
        }
        float[] place = this.place(screenW, screenH);
        float x = place[0], y = place[1], w = place[2], h = place[3], u = place[4];
        int accent = this.color.argb() & 0xFFFFFF;
        dl.addRectFilled(x, y, x + w, y + h, abgr(0x101014, 0.72f), 6.0f * u);
        Place p = this.goal;
        if (p == null) {
            text(dl, x + 10.0f * u, y + 9.0f * u, 12.0f * u, 0xF4F0E9, "Light Finder");
            text(dl, x + 10.0f * u, y + 26.0f * u, 10.0f * u, 0xB4B4BE, !this.places.isEmpty() ? "All places here visited" : this.showsLamps() ? "Searching, no light found here yet" : "Waiting for a change below Y 0");
            return;
        }
        class_243 eye = mc.field_1724.method_33571();
        class_243 to = p.nearest(eye).center().method_1020(eye);
        double flat = Math.sqrt(sq(to.field_1352) + sq(to.field_1350)), distance = to.method_1033();
        int percent = percent(distance);
        float turn = wrap((float) Math.toDegrees(Math.atan2(-to.field_1352, to.field_1350)) - camera.method_19330());
        // right above or below: the arrow points down or up instead of to the side
        boolean vertical = flat < 5.0 && Math.abs(to.field_1351) > 3.0;
        String way = percent == 100 ? "You are there" : vertical ? (to.field_1351 < 0 ? "Dig down" : "Go up")
            : Math.abs(turn) < 15.0f ? "Straight ahead" : Math.abs(turn) > 150.0f ? "Behind you" : turn < 0.0f ? "Turn left" : "Turn right";
        float ax = x + 24.0f * u, ay = y + 20.0f * u;
        if (percent == 100) {
            dl.addCircleFilled(ax, ay, 8.0f * u, abgr(0x55D27A, 1.0f), 24);
        } else {
            arrow(dl, ax, ay, 12.0f * u, vertical ? (to.field_1351 < 0 ? Math.PI : 0.0) : Math.toRadians(turn), abgr(accent, 1.0f));
        }
        text(dl, x + 48.0f * u, y + 6.0f * u, 13.0f * u, 0xF4F0E9, way);
        String height = Math.abs(to.field_1351) < 2.0 ? "same height" : Math.round(Math.abs(to.field_1351)) + (to.field_1351 < 0 ? "m down" : "m up");
        text(dl, x + 48.0f * u, y + 22.0f * u, 9.5f * u, 0xB4B4BE, Math.round(flat) + "m, " + height + ", " + (p.what != null ? p.what.toLowerCase(Locale.ROOT) : p.lights.size() + (p.lights.size() == 1 ? " light" : " lights")));
        String big = percent + "%";
        float size = 17.0f * u, bw = ImGui.calcTextSizeX(big) * size / ImGui.getFontSize();
        text(dl, x + w - 10.0f * u - bw, y + 8.0f * u, size, percent == 100 ? 0x55D27A : accent, big);
        float bx = x + 10.0f * u, by = y + h - 9.0f * u, full = w - 20.0f * u;
        dl.addRectFilled(bx, by, bx + full, by + 3.5f * u, abgr(0xFFFFFF, 0.15f), 2.0f * u);
        dl.addRectFilled(bx, by, bx + full * percent / 100.0f, by + 3.5f * u, abgr(percent == 100 ? 0x55D27A : accent, 1.0f), 2.0f * u);
    }

    private static void arrow(ImDrawList dl, float cx, float cy, float r, double angle, int color) {
        float sin = (float) Math.sin(angle), cos = (float) Math.cos(angle);
        float tipX = cx + sin * r, tipY = cy - cos * r, backX = cx - sin * r * 0.35f, backY = cy + cos * r * 0.35f;
        for (int side = -1; side <= 1; side += 2) {
            float wingX = cx - sin * r * 0.8f + cos * r * 0.7f * side, wingY = cy + cos * r * 0.8f + sin * r * 0.7f * side;
            dl.addTriangleFilled(tipX, tipY, wingX, wingY, backX, backY, color);
        }
    }

    private static void text(ImDrawList dl, float x, float y, float size, int rgb, String s) {
        dl.addText(ImGui.getFont(), Math.round(size), x, y, abgr(rgb, 1.0f), s);
    }

    private static int abgr(int rgb, float alpha) {
        return Math.round(255 * alpha) << 24 | (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF;
    }

    private static float wrap(float deg) {
        deg %= 360.0f;
        return deg >= 180.0f ? deg - 360.0f : deg < -180.0f ? deg + 360.0f : deg;
    }

    /** Lights that belong together. */
    static final class Place {
        private final List<LampScan.Light> lights = new ArrayList<>();
        private double sx, sy, sz;
        private boolean visited;
        /** What changed here, or null for lamps. */
        private final String what;
        private final int count;
        private final float changes;

        Place(String what, int count, float changes) {
            this.what = what;
            this.count = count;
            this.changes = changes;
        }

        String title() {
            return this.what == null ? "LIGHT" : this.what.toUpperCase(Locale.ROOT);
        }

        private void add(LampScan.Light l) {
            this.lights.add(l);
            this.sx += l.x() + 0.5;
            this.sy += l.y() + 0.5;
            this.sz += l.z() + 0.5;
        }

        private boolean isNear(LampScan.Light l) {
            int n = this.lights.size();
            return sq(this.sx / n - l.x()) + sq(this.sy / n - l.y()) + sq(this.sz / n - l.z()) < GROUP * GROUP;
        }

        /** Only one spot of full light and no block to see: a small lava spring looks the same as a lantern. */
        boolean isMaybeLava() {
            LampScan.Light first = this.lights.get(0);
            for (LampScan.Light l : this.lights) {
                if (!l.hidden() || l.level() < 15 || Math.abs(l.x() - first.x()) + Math.abs(l.y() - first.y()) + Math.abs(l.z() - first.z()) >= LampScan.LAVA_POOL) {
                    return false;
                }
            }
            return true;
        }

        class_243 center() {
            int n = this.lights.size();
            return new class_243(this.sx / n, this.sy / n, this.sz / n);
        }

        private LampScan.Light nearest(class_243 eye) {
            LampScan.Light best = this.lights.get(0);
            double least = Double.MAX_VALUE;
            for (LampScan.Light l : this.lights) {
                double d = l.center().method_1025(eye);
                if (d < least) {
                    least = d;
                    best = l;
                }
            }
            return best;
        }

        double distance(class_243 eye) {
            return this.nearest(eye).center().method_1022(eye);
        }

        float score() {
            if (this.what != null) {
                return this.changes;
            }
            float sum = 0.0f;
            for (LampScan.Light l : this.lights) {
                sum += l.weight();
            }
            return sum;
        }

        /** How likely this is a base, not to be mistaken for the percentage of the way there. */
        int percent() {
            return PingLevel.percent(this.score(), FIND_SCORE);
        }

        String summary() {
            if (this.what != null) {
                return this.count + "x " + this.what.toLowerCase(Locale.ROOT);
            }
            int most = 0;
            for (LampScan.Light l : this.lights) {
                most = Math.max(most, l.level());
            }
            return String.format(Locale.ROOT, "%dx light %d", this.lights.size(), most);
        }
    }
}
