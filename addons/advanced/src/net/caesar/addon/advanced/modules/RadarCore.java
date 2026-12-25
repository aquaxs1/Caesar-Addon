package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Collects what the server sent about each chunk for {@link BaseRadarModule} and asks {@link RadarField} what it means. Knows nothing about
 * the game's classes, so recorded packets can be played back to it in a test. All calls come from one thread, in the order of the packets.
 */
final class RadarCore {
    /** Chunks further away than this are forgotten. */
    private static final int KEEP = 44;
    /** Chunks you had around you less than this before you teleported may still carry your own changes. */
    private static final long LEFT_MS = 180_000L;
    /** A long hunt passes many chunks: beyond this many the oldest are forgotten. */
    private static final int MAX_VISITED = 100_000;
    /** Own presence near a chunk before it was sent: from this on its changes may be yours. */
    private static final long OWN_MS = 10_000L;
    /** Chunks go on working for a moment after you left. */
    private static final long BEHIND_MS = 20_000L;
    /** A mob counts as loaded before you when it is at least this much older than your visit, and as loaded with you up to the second value. */
    private static final double OLD_SECONDS = 60.0, NEW_SECONDS = 6.0;
    /** More changed chunks per second than this: the server shows ground it had hidden, nobody works there. */
    private static final int BURST = 40;
    /** From this many neighbours on that were made or finished just now a chunk belongs to them. */
    private static final int MADE_AROUND = 2;
    /** Being somewhere this long makes it a place of your own, together with this many chunks around. */
    private static final long HOME_MS = 600_000L;
    private static final int HOME_CHUNKS = 5;

    /** Something at an exact place that gives a base away. */
    record Spot(double x, double y, double z, String what, double weight) {
    }

    /** What is known about one chunk, with everything needed to judge it again later. */
    private static final class Fact {
        final RadarField.Cell cell;
        final long at;
        int[] mobs = new int[8];
        int mobCount;
        /** Bit per section, from the lowest one: something changed there. Worked out from the signs below, as far as they can be trusted. */
        long sections;
        /** Blocks that tell of a change with their sections, see {@link ChunkPrint#odd}, and sections whose light does. */
        int[] odd = {};
        long[] oddSections = {};
        long dark;
        /** Sections still raw from the world generator, see {@link ChunkPrint#rawHigh}. */
        int rawHigh, rawLow;
        boolean disorder;
        /** Sections the world generator finished only now, see {@link ChunkPrint#laid}. */
        long laid;
        /** Blocks that are listed but not there, see {@link ChunkPrint#traces}. */
        List<ChunkPrint.Trace> gone = List.of();
        /** judged: the changes are not your own. live: something changed or moved there while you were too far away to be the reason. */
        boolean judged, live;
        /** When you were first sent this chunk; mobs from after that may have been loaded by you. */
        long first;
        List<Spot> found = List.of(), lamps = List.of();

        Fact(int cx, int cz, long at) {
            this.cell = new RadarField.Cell(cx, cz);
            this.at = at;
            this.first = at;
        }
    }

    /** A find: the area plus the height and the exact places in it, best first. */
    record Find(RadarField.Area area, double y, List<Spot> spots, boolean own) {
        /** Where to go: the clearest exact place, or the middle of the area. */
        double x() {
            return this.spots.isEmpty() ? this.area.x() : this.spots.get(0).x();
        }

        double z() {
            return this.spots.isEmpty() ? this.area.z() : this.spots.get(0).z();
        }

        /** Chance for a base there. That somebody is there is one thing, but players also just pass by: the longer somebody stayed, the more it is a base. */
        int percent() {
            return (int) Math.max(1, Math.min(99, Math.round(this.area.chance() * this.settled() * 100.0)));
        }

        private double settled() {
            double stay = this.area.online() ? 0.4 + 0.55 * (1.0 - Math.exp(-Math.max(3.0, this.area.minutes()) / 15.0)) : 0.0;
            double lived = this.area.grown() >= 120.0 ? 0.97 : this.area.grown() >= 60.0 ? 0.92 : this.area.grown() >= 30.0 ? 0.8 : 0.5;
            return this.spots.isEmpty() ? Math.max(stay, lived) : 1.0;
        }
    }

    /** Marks of a chunk on the map, see {@link Shot#marks}. */
    static final int SEEN = 1, CHANGED = 2, OLD = 4, GROWN = 8, LAMP = 16, FRESH = 32;

    /** Everything the module shows; never changed after it was made. */
    record Shot(List<Find> finds, Map<Long, Integer> marks, int chunks, int changed, int mobs, int old, int plants, int grown, int fresh, int spots, double idsPerSecond, long time) {
        static final Shot EMPTY = new Shot(List.of(), Map.of(), 0, 0, 0, 0, 0, 0, 0, 0, 0.0, 0L);
    }

    private record Stand(int cx, int cz, long from) {
    }

    private final RadarStates states;
    private final ChunkPrint print;
    private final GrowthClock clock;
    private final IdClock ids = new IdClock();
    private RadarField field;
    private int sim = 5, view = 8, ownSim = 5;

    private final Map<Long, Fact> facts = new HashMap<>();
    /** Chunks you had around you before the last teleport, and when that was. */
    private final Map<Long, Long> left = new HashMap<>();
    /** Every chunk you have been sent since you joined, and when for the first time: later on its mobs may have been loaded by yourself. */
    private final Map<Long, Long> visited = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Long> eldest) {
            return this.size() > MAX_VISITED;
        }
    };
    private final Deque<Stand> track = new ArrayDeque<>();
    private long until;
    /** Time spent per chunk, to know places of your own. */
    private final Map<Long, Long> homes = new HashMap<>();
    private boolean joined;
    private long burstAt;
    private int burst;
    private final Map<Long, Integer> live = new HashMap<>();
    /** Per sign: in how many chunks it could show up and in how many it did, since you joined. One that is everywhere is made by the server. */
    private final int[] could, did;
    private final int lightHigh, lightLow, anyLow;
    /** Chunks that look freshly made below Y 0, and those of them that do so only there. */
    private int rawLow, rawOnlyLow;

    RadarCore(RadarStates states) {
        this.states = states;
        this.print = new ChunkPrint(states);
        this.clock = new GrowthClock(states);
        this.field = new RadarField(this.sim, this.view);
        this.lightHigh = states.blocks() * 2;
        this.lightLow = this.lightHigh + 1;
        this.anyLow = this.lightHigh + 2;
        this.could = new int[this.lightHigh + 3];
        this.did = new int[this.could.length];
    }

    static long key(int cx, int cz) {
        return (long) cx & 0xFFFFFFFFL | ((long) cz & 0xFFFFFFFFL) << 32;
    }

    static int keyX(long key) {
        return (int) key;
    }

    static int keyZ(long key) {
        return (int) (key >> 32);
    }

    /** Simulation and view distance as the server names them. */
    void distances(int sim, int view) {
        if (sim == this.sim && view == this.view || sim < 1 || view < 1) {
            return;
        }
        this.sim = sim;
        this.view = view;
        this.ownSim = sim;
        this.field = new RadarField(sim, view);
    }

    /** Joined a server: its numbering of entities has nothing to do with the last one's. */
    void login(int ownId, long now) {
        this.ids.reset();
        this.ids.seen(ownId, now, true);
        this.left.clear();
        this.visited.clear();
        this.homes.clear();
        Arrays.fill(this.could, 0);
        Arrays.fill(this.did, 0);
        this.rawLow = 0;
        this.rawOnlyLow = 0;
        this.forget(now, false);
        this.joined = true;
    }

    /** A place you know and do not have to find: your home, the spawn. */
    void own(double x, double z) {
        this.homes.merge(key((int) Math.floor(x / 16.0), (int) Math.floor(z / 16.0)), HOME_MS + 1L, Long::sum);
    }

    /** Teleported far or changed the world. */
    void arrive(double x, double z, long now) {
        this.forget(now, true);
        this.stand(x, z, now);
    }

    void clear(long now) {
        this.left.clear();
        this.forget(now, false);
    }

    /** Another world: the same numbers stand for other chunks. */
    void world(long now) {
        this.visited.clear();
        this.clear(now);
    }

    private void forget(long now, boolean remember) {
        this.left.values().removeIf(t -> now - t > LEFT_MS);
        if (remember) {
            for (Long key : this.facts.keySet()) {
                this.left.put(key, now);
            }
        }
        this.facts.clear();
        this.track.clear();
        this.live.clear();
    }

    void stand(double x, double z, long now) {
        int cx = (int) Math.floor(x / 16.0), cz = (int) Math.floor(z / 16.0);
        if (this.joined) {
            // where you logged in is where you logged out: mostly a place of your own
            this.joined = false;
            this.own(x, z);
        }
        Stand last = this.track.peekLast();
        if (last == null || last.cx != cx || last.cz != cz) {
            this.track.addLast(new Stand(cx, cz, now));
            // each one lasts until the next: drop those that ended long ago
            while (this.track.size() > 1) {
                Iterator<Stand> it = this.track.iterator();
                it.next();
                if (now - it.next().from < LEFT_MS) {
                    break;
                }
                this.track.removeFirst();
            }
        }
        if (this.until > 0L && now > this.until && now - this.until < 5000L) {
            this.homes.merge(key(cx, cz), now - this.until, Long::sum);
        }
        this.until = now;
    }

    /** How long you have been close enough to this chunk to make it work. */
    private long presence(int cx, int cz, long now) {
        long sum = 0L, end = now;
        for (Iterator<Stand> it = this.track.descendingIterator(); it.hasNext(); ) {
            Stand s = it.next();
            if (Math.max(Math.abs(s.cx - cx), Math.abs(s.cz - cz)) <= this.ownSim + 1) {
                sum += end - s.from;
            }
            end = s.from;
        }
        return sum;
    }

    private boolean mine(int cx, int cz, long now) {
        for (Iterator<Stand> it = this.track.descendingIterator(); it.hasNext(); ) {
            Stand s = it.next();
            if (Math.max(Math.abs(s.cx - cx), Math.abs(s.cz - cz)) <= this.ownSim) {
                return true;
            }
            if (now - s.from > BEHIND_MS) {
                return false;
            }
        }
        return this.track.isEmpty();
    }

    /**
     * One chunk packet. darkSections: sections whose light was sent although it is all zero, as bits from the lowest section on. entities: the chests,
     * hoppers and so on the packet names; those without a matching block are hidden by the server.
     */
    void chunk(int cx, int cz, byte[] data, int lowestSection, int sections, long darkSections, List<Spot> entities, long now) {
        long key = key(cx, cz);
        if (this.facts.containsKey(key) || !this.print.read(data, lowestSection, sections)) {
            return; // sent again: what is new in it since then may be your own doing
        }
        Fact f = new Fact(cx, cz, now);
        this.facts.put(key, f);
        f.rawHigh = this.print.rawHigh;
        f.rawLow = this.print.rawLow;
        f.disorder = this.print.disorder;
        f.laid = this.print.laid;
        if (f.rawLow >= 2) {
            this.rawLow++;
            this.rawOnlyLow += f.rawHigh == 0 && !f.disorder ? 1 : 0;
        }
        f.cell.clock = this.clock.read(this.print);
        Long before = this.visited.putIfAbsent(key, now);
        f.first = before == null ? now : before;
        if (before != null || this.left.containsKey(key) || this.presence(cx, cz, now) > OWN_MS) {
            return;
        }
        f.judged = true;
        f.odd = Arrays.copyOf(this.print.odd, this.print.oddCount);
        f.oddSections = Arrays.copyOf(this.print.oddSections, this.print.oddCount);
        f.dark = darkSections;
        if (!this.isFresh(f) && (f.laid & ~low(lowestSection)) == 0L) {
            this.count(f, lowestSection);
        }
        List<Spot> found = new ArrayList<>();
        Map<String, Integer> crowds = new HashMap<>();
        for (Spot e : entities) {
            if (!this.states.hasBlockEntity(this.print.state((int) Math.floor(e.x) & 15, (int) Math.floor(e.y) - lowestSection * 16, (int) Math.floor(e.z) & 15))) {
                crowds.merge(e.what, 1, Integer::sum);
                found.add(e);
            }
        }
        found.replaceAll(e -> new Spot(e.x, e.y, e.z, e.what, weight(e.what, crowds.get(e.what))));
        found.removeIf(e -> e.weight <= 0.0);
        f.found = found;
        f.gone = List.copyOf(this.print.traces);
    }

    /** A chunk that was there before anybody listened: what changed in it, and when, cannot be told any more, how long its plants grew can. */
    void late(int cx, int cz, byte[] data, int lowestSection, int sections, long now) {
        if (!this.facts.containsKey(key(cx, cz)) && this.print.read(data, lowestSection, sections)) {
            Fact f = new Fact(cx, cz, now);
            f.cell.clock = this.clock.read(this.print);
            this.facts.put(key(cx, cz), f);
        }
    }

    /** Made by the world generator just now. Its changes are the generator's own work. */
    private boolean isFresh(Fact f) {
        return f.disorder || f.rawHigh > 0 || f.rawLow >= 2 && !this.hidesGround();
    }

    /** Saved half made, or complete and never at work, and finished only now that you came: so it is all along the edge of what others explored. */
    private boolean isEdge(Fact f) {
        return (f.laid & (this.trusted(this.anyLow) && !this.hidesGround() ? -1L : ~low(this.print.lowestSection()))) != 0L;
    }

    /** Changes in the middle of land that was made or finished just now are the generator's as well. */
    private boolean isNew(Fact f, Set<Long> made) {
        if (made.contains(key(f.cell.cx, f.cell.cz))) {
            return true;
        }
        int around = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                around += made.contains(key(f.cell.cx + dx, f.cell.cz + dz)) ? 1 : 0;
            }
        }
        return around >= MADE_AROUND;
    }

    /** Looking raw below Y 0 and nowhere else: the server replaced the ground there and kept the list of what was in it. */
    private boolean hidesGround() {
        return this.rawLow >= 12 && this.rawOnlyLow > 0.55 * this.rawLow;
    }

    /** Keeps count of how common each sign is. */
    private void count(Fact f, int lowestSection) {
        for (int b = this.print.has.nextSetBit(0); b >= 0; b = this.print.has.nextSetBit(b + 1)) {
            this.could[b]++;
        }
        long low = low(lowestSection), all = 0L;
        for (int i = 0; i < f.odd.length; i++) {
            this.did[f.odd[i]]++;
            all |= f.oddSections[i];
        }
        this.could[this.anyLow]++;
        this.could[this.lightLow]++;
        this.could[this.lightHigh]++;
        this.did[this.anyLow] += (all & low) != 0L ? 1 : 0;
        this.did[this.lightLow] += (f.dark & low) != 0L ? 1 : 0;
        this.did[this.lightHigh] += (f.dark & ~low) != 0L ? 1 : 0;
    }

    /** Bits of the sections below Y 0. */
    private static long low(int lowestSection) {
        return lowestSection >= 0 ? 0L : (1L << -lowestSection) - 1L;
    }

    private boolean trusted(int sign) {
        return this.did[sign] < 5 || this.did[sign] < 0.65 * this.could[sign];
    }

    /** Sections of a chunk with changes that were not made up by the server. */
    private long changes(Fact f) {
        long low = low(this.print.lowestSection()), ok = this.trusted(this.anyLow) && !this.hidesGround() ? -1L : ~low, out = 0L;
        for (int i = 0; i < f.odd.length; i++) {
            if (this.trusted(f.odd[i])) {
                out |= f.oddSections[i] & ok;
            }
        }
        return out | f.dark & (this.trusted(this.lightLow) ? low : 0L) | f.dark & (this.trusted(this.lightHigh) ? ~low : 0L);
    }

    /** From this weight on something is left behind only by people; below it is a hint that trial chambers and mineshafts give as well. */
    private static final double SURE = 5.0;

    /** Log odds for a base from hidden blocks of this kind, by how many of them are in the chunk. */
    private static double weight(String kind, int count) {
        return switch (kind) {
            case "shulker_box", "beacon", "ender_chest", "enchanting_table", "daylight_detector", "piston", "conduit", "crafter", "jukebox", "trapped_chest" -> 8.0;
            case "sign", "hanging_sign", "dropper", "smoker", "banner", "shelf" -> 6.0;
            case "blast_furnace", "brewing_stand" -> SURE;
            // the most any structure has in one chunk stays below these numbers
            case "hopper", "comparator" -> count >= 8 ? 6.5 : 1.2;
            case "chest", "barrel" -> count >= 14 ? 6.5 : 0.6;
            case "furnace" -> count >= 5 ? 6.5 : 1.2;
            case "bed", "dispenser", "campfire", "lectern", "skull" -> 0.5;
            default -> 0.0;
        };
    }

    /** natural: mobs that come with the chunk and stay, unlike monsters. counted: its number was given by the game and not made up by a plugin. */
    void mob(int id, boolean natural, boolean counted, double x, double z, long now) {
        this.ids.seen(id, now, counted);
        if (!counted) {
            return;
        }
        int cx = (int) Math.floor(x / 16.0), cz = (int) Math.floor(z / 16.0);
        Fact f = this.facts.get(key(cx, cz));
        if (f != null && f.mobCount < 32) {
            if (f.mobCount == f.mobs.length) {
                f.mobs = Arrays.copyOf(f.mobs, f.mobs.length * 2);
            }
            f.mobs[f.mobCount++] = natural ? id : -id;
        }
    }

    /** Something moved or changed in a chunk. Counts when you are too far away to make that chunk work yourself. */
    void change(int cx, int cz, long now) {
        if (this.mine(cx, cz, now)) {
            return;
        }
        if (now - this.burstAt > 1000L) {
            this.burstAt = now;
            this.burst = 0;
        }
        Fact f = this.facts.get(key(cx, cz));
        if (f == null || this.isFresh(f) || this.isEdge(f) || now - f.at < 500L) {
            return;
        }
        if (this.live.merge(key(cx, cz), 1, Integer::sum) == 1 && ++this.burst > BURST) {
            return;
        }
        this.learnOwnDistance();
        f.live = this.live.containsKey(key(cx, cz));
    }

    /** Chunks at work on all four sides just outside your own distance: then it is larger than the server says. */
    private void learnOwnDistance() {
        Stand me = this.track.peekLast();
        if (me == null || this.ownSim >= this.view) {
            return;
        }
        int[] sides = new int[4];
        for (long key : this.live.keySet()) {
            int dx = keyX(key) - me.cx, dz = keyZ(key) - me.cz;
            if (Math.max(Math.abs(dx), Math.abs(dz)) == this.ownSim + 1) {
                sides[Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 0 : 1 : dz > 0 ? 2 : 3]++;
            }
        }
        if (sides[0] > 0 && sides[1] > 0 && sides[2] > 0 && sides[3] > 0) {
            this.ownSim++;
            for (long key : this.live.keySet().toArray(new Long[0])) {
                Fact f = this.facts.get(key);
                if (f != null && Math.max(Math.abs(keyX(key) - me.cx), Math.abs(keyZ(key) - me.cz)) <= this.ownSim) {
                    f.live = false;
                    this.live.remove(key);
                }
            }
        }
    }

    /** Light only a torch (or a burning furnace) gives; mineshafts have single ones. */
    static final String TORCH = "torch light";
    /** No structure has this many torches in one chunk; in 6000 wild chunks three were the most. */
    private static final int MANY_TORCHES = 4;
    /** A place lit up in more chunks than this is a cave full of glow berries and no base. */
    private static final int LIT_CAVE = 12;

    /** Lamps, found in the light below Y 0 after the chunk had settled: {@link #TORCH} or the name of a lamp nature does not have. */
    void lamps(int cx, int cz, List<Spot> lamps) {
        Fact f = this.facts.get(key(cx, cz));
        if (f == null) {
            return;
        }
        int torches = 0;
        for (Spot s : lamps) {
            torches += s.what.equals(TORCH) ? 1 : 0;
        }
        List<Spot> out = new ArrayList<>(lamps.size());
        for (Spot s : lamps) {
            out.add(new Spot(s.x, s.y, s.z, s.what, !s.what.equals(TORCH) ? 6.5 : torches >= MANY_TORCHES ? 6.0 : 0.7));
        }
        f.lamps = out;
    }

    private boolean isLitCave(Fact f) {
        int lit = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                Fact o = this.facts.get(key(f.cell.cx + dx, f.cell.cz + dz));
                lit += o != null && !o.lamps.isEmpty() ? 1 : 0;
            }
        }
        return lit > LIT_CAVE;
    }

    boolean knows(int cx, int cz) {
        return this.facts.containsKey(key(cx, cz));
    }

    /** Works out where somebody lives. online, offline: which kinds to report. */
    Shot look(long now, double least, int most) {
        Stand me = this.track.peekLast();
        if (me != null) {
            this.facts.values().removeIf(f -> Math.max(Math.abs(f.cell.cx - me.cx), Math.abs(f.cell.cz - me.cz)) > KEEP);
        }
        if (this.facts.isEmpty()) {
            return Shot.EMPTY;
        }
        List<RadarField.Cell> cells = new ArrayList<>(this.facts.size());
        Map<Long, Integer> marks = new HashMap<>(this.facts.size() * 2);
        int changed = 0, mobs = 0, old = 0, plants = 0, grown = 0, fresh = 0, spots = 0;
        Set<Long> newLand = new HashSet<>();
        for (Map.Entry<Long, Fact> e : this.facts.entrySet()) {
            if (this.isFresh(e.getValue()) || this.isEdge(e.getValue())) {
                newLand.add(e.getKey());
            }
        }
        for (Map.Entry<Long, Fact> e : this.facts.entrySet()) {
            Fact f = e.getValue();
            RadarField.Cell c = f.cell;
            boolean made = this.isNew(f, newLand);
            this.judgeMobs(f);
            f.sections = made || !f.judged ? 0L : this.changes(f);
            c.changed = made ? -1 : f.live || f.sections != 0L ? 1 : f.judged ? 0 : -1;
            this.judgeTraces(f);
            cells.add(c);
            int mark = SEEN;
            if (c.changed == 1) {
                mark |= CHANGED;
                changed++;
            }
            if (f.mobCount > 0) {
                mobs++;
            }
            if (c.old == 1) {
                mark |= OLD;
                old++;
            }
            if (c.clock != null) {
                plants++;
                if (Math.max(c.clock[0], Math.max(c.clock[1], c.clock[2])) < -1.5f) {
                    mark |= GROWN;
                    grown++;
                }
            }
            if (this.isFresh(f)) {
                mark |= FRESH;
                fresh++;
            }
            if (c.trace > 0.0) {
                mark |= LAMP;
                spots++;
            }
            marks.put(e.getKey(), mark);
        }
        List<Find> finds = new ArrayList<>();
        for (RadarField.Area a : this.field.find(cells, least, most)) {
            finds.add(this.describe(a));
        }
        return new Shot(List.copyOf(finds), Map.copyOf(marks), this.facts.size(), changed, mobs, old, plants, grown, fresh, spots, this.ids.rate(), now);
    }

    private void judgeMobs(Fact f) {
        int old = -1;
        double minutes = 0.0;
        for (int i = 0; i < f.mobCount; i++) {
            boolean natural = f.mobs[i] > 0;
            double age = this.ids.ageAt(Math.abs(f.mobs[i]), f.at);
            if (Double.isNaN(age)) {
                continue;
            }
            if (f.first < f.at && age <= (f.at - f.first) / 1000.0 + NEW_SECONDS) {
                continue;
            }
            if (age >= OLD_SECONDS) {
                old = 1;
                minutes = Math.max(minutes, age / 60.0);
            } else if (natural && age <= NEW_SECONDS && old < 0) {
                old = 0;
            }
        }
        f.cell.old = old;
        f.cell.minutes = minutes;
    }

    /** The blocks that are listed but not there. A server that hides ores names chests and more in every chunk, those are left out. */
    private List<Spot> gone(Fact f) {
        if (f.gone.isEmpty()) {
            return List.of();
        }
        List<Spot> out = new ArrayList<>(f.gone.size());
        for (ChunkPrint.Trace t : f.gone) {
            if (this.trusted(t.id())) {
                out.add(new Spot(f.cell.cx * 16 + 8.0, t.sectionY() * 16 + 8.0, f.cell.cz * 16 + 8.0, t.name(), 6.0));
            }
        }
        return out;
    }

    /** One stray torch in a cave is no base, several lamps or a hidden shulker box nearly are. */
    private void judgeTraces(Fact f) {
        double best = 0.0, more = 0.0, hint = 0.0;
        for (List<Spot> list : List.of(f.found, this.gone(f), f.lamps.isEmpty() || this.isLitCave(f) ? List.<Spot>of() : f.lamps)) {
            for (Spot s : list) {
                if (s.weight < SURE) {
                    hint += s.weight;
                    continue;
                }
                more += s.weight * 0.12;
                best = Math.max(best, s.weight);
            }
        }
        f.cell.trace = best == 0.0 ? 0.0 : Math.min(9.5, best + Math.min(2.6, more - best * 0.12));
        f.cell.hint = Math.min(2.0, hint);
    }

    private Find describe(RadarField.Area a) {
        int cx = (int) Math.floor(a.x() / 16.0), cz = (int) Math.floor(a.z() / 16.0);
        List<Spot> spots = new ArrayList<>();
        Map<Integer, Integer> heights = new HashMap<>();
        long home = 0L;
        for (Fact f : this.facts.values()) {
            int d = Math.max(Math.abs(f.cell.cx - cx), Math.abs(f.cell.cz - cz));
            if (d > 3) {
                continue;
            }
            if (f.cell.trace > 0.0) { // single torches and chests are everywhere under the ground
                spots.addAll(f.found);
                spots.addAll(this.gone(f));
                spots.addAll(f.lamps);
                spots.removeIf(s -> s.weight < SURE);
            }
            for (long s = f.sections; s != 0L; s &= s - 1L) {
                int y = Long.numberOfTrailingZeros(s) + this.print.lowestSection();
                if (y < 3) { // the ground above has changes of its own
                    heights.merge(y, d <= 1 ? 2 : 1, Integer::sum);
                }
            }
        }
        for (Map.Entry<Long, Long> h : this.homes.entrySet()) {
            if (Math.max(Math.abs(keyX(h.getKey()) - cx), Math.abs(keyZ(h.getKey()) - cz)) <= HOME_CHUNKS) {
                home += h.getValue();
            }
        }
        spots.sort((p, q) -> Double.compare(q.weight - dist(q, a) / 16.0, p.weight - dist(p, a) / 16.0));
        double y = Double.NaN;
        if (!spots.isEmpty()) {
            y = spots.get(0).y;
        } else {
            int most = 0;
            for (Map.Entry<Integer, Integer> h : heights.entrySet()) {
                if (h.getValue() > most) {
                    most = h.getValue();
                    y = h.getKey() * 16 + 8.0;
                }
            }
        }
        return new Find(a, y, List.copyOf(spots.subList(0, Math.min(24, spots.size()))), home > HOME_MS);
    }

    private static double dist(Spot s, RadarField.Area a) {
        return Math.hypot(s.x - a.x(), s.z - a.z());
    }

    int ownSim() {
        return this.ownSim;
    }
}
