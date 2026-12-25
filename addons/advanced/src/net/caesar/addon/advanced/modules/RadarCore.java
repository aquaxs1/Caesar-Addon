package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Collects what the server sent about each chunk for {@link BaseRadarModule} and asks {@link RadarField} what it means. Knows nothing about
 * the game's classes, so recorded packets can be played back to it in a test. All calls come from one thread, in the order of the packets.
 */
final class RadarCore {
    /** Chunks further away than this are forgotten. */
    private static final int KEEP = 44;
    /** Chunks you had around you less than this before you teleported may still carry your own changes. */
    private static final long LEFT_MS = 180_000L;
    /** Own presence near a chunk before it was sent: from this on its changes may be yours. */
    private static final long OWN_MS = 10_000L;
    /** Chunks go on working for a moment after you left. */
    private static final long BEHIND_MS = 20_000L;
    /** A mob counts as loaded before you when it is at least this much older than your visit, and as loaded with you up to the second value. */
    private static final double OLD_SECONDS = 60.0, NEW_SECONDS = 6.0;
    /** More changed chunks per second than this: the server shows ground it had hidden, nobody works there. */
    private static final int BURST = 40;
    private static final float[] UNTOUCHED = {0.0f, -1.0f, -2.5f, -4.0f, -5.0f, -6.0f};
    /** Being somewhere this long makes it a place of your own. */
    private static final long HOME_MS = 600_000L;

    /** Something at an exact place that gives a base away. */
    record Spot(double x, double y, double z, String what, double weight) {
    }

    /** What is known about one chunk, with everything needed to judge it again later. */
    private static final class Fact {
        final RadarField.Cell cell;
        final long at;
        int[] mobs = new int[8];
        int mobCount;
        /** Bit per section, from the lowest one: something changed there. */
        long sections;
        boolean fresh;
        List<Spot> found = List.of(), lamps = List.of();

        Fact(int cx, int cz, long at) {
            this.cell = new RadarField.Cell(cx, cz);
            this.at = at;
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

        int percent() {
            return (int) Math.max(1, Math.min(99, Math.round(this.area.chance() * 100.0)));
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
    private final Deque<Stand> track = new ArrayDeque<>();
    private long until;
    /** Time spent per chunk, to know places of your own. */
    private final Map<Long, Long> homes = new HashMap<>();
    private long burstAt;
    private int burst;
    private final Map<Long, Integer> live = new HashMap<>();

    RadarCore(RadarStates states) {
        this.states = states;
        this.print = new ChunkPrint(states);
        this.clock = new GrowthClock(states);
        this.field = new RadarField(this.sim, this.view);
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
        this.homes.clear();
        this.forget(now, false);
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
        long end = now;
        for (Iterator<Stand> it = this.track.descendingIterator(); it.hasNext(); ) {
            Stand s = it.next();
            if (Math.max(Math.abs(s.cx - cx), Math.abs(s.cz - cz)) <= this.ownSim) {
                return true;
            }
            if (now - s.from > BEHIND_MS) {
                return false;
            }
            end = s.from;
        }
        return this.track.isEmpty() || now - end < 0L;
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
        f.fresh = this.print.raw >= 2;
        if (f.fresh) {
            // made just now by the world generator, so nobody ever was here
            f.cell.old = 0;
            f.cell.clock = UNTOUCHED;
            return;
        }
        f.cell.clock = this.clock.read(this.print);
        if (this.left.containsKey(key) || this.presence(cx, cz, now) > OWN_MS) {
            return;
        }
        f.sections = this.print.changed | darkSections;
        f.cell.changed = f.sections != 0L ? 1 : 0;
        List<Spot> found = new ArrayList<>();
        for (Spot e : entities) {
            double weight = weight(e.what);
            if (weight > 0.0 && !this.states.hasBlockEntity(this.print.state((int) Math.floor(e.x) & 15, (int) Math.floor(e.y) - lowestSection * 16, (int) Math.floor(e.z) & 15))) {
                found.add(new Spot(e.x, e.y, e.z, e.what, weight));
            }
        }
        for (ChunkPrint.Trace t : this.print.traces) {
            found.add(new Spot(cx * 16 + 8.0, t.sectionY() * 16 + 8.0, cz * 16 + 8.0, t.name(), 6.0));
        }
        f.found = found;
    }

    /** Log odds for a base from one hidden block of this kind; those of dungeons, mineshafts and trial chambers count little or nothing. */
    private static double weight(String kind) {
        return switch (kind) {
            case "shulker_box", "beacon", "ender_chest", "enchanting_table", "comparator", "daylight_detector", "piston", "conduit", "crafter" -> 8.0;
            case "hopper", "blast_furnace", "smoker", "jukebox", "sign", "hanging_sign", "bed", "trapped_chest" -> 6.0;
            case "furnace", "brewing_stand", "dropper", "banner", "skull", "campfire", "lectern" -> 4.0;
            case "chest", "barrel", "dispenser" -> 2.5;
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
        if (f == null || f.fresh || now - f.at < 500L) {
            return;
        }
        if (this.live.merge(key(cx, cz), 1, Integer::sum) == 1 && ++this.burst > BURST) {
            return;
        }
        this.learnOwnDistance();
        f.cell.changed = 1;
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
                    f.cell.changed = -1;
                    this.live.remove(key);
                }
            }
        }
    }

    /** Lamps and the like, found in the light after the chunk had settled. */
    void lamps(int cx, int cz, List<Spot> lamps) {
        Fact f = this.facts.get(key(cx, cz));
        if (f != null) {
            f.lamps = lamps;
        }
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
        for (Map.Entry<Long, Fact> e : this.facts.entrySet()) {
            Fact f = e.getValue();
            RadarField.Cell c = f.cell;
            if (!f.fresh) {
                this.judgeMobs(f);
                c.trace = trace(f);
            }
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
            if (c.clock != null && !f.fresh) {
                plants++;
                if (Math.max(c.clock[0], Math.max(c.clock[1], c.clock[2])) < -1.5f) {
                    mark |= GROWN;
                    grown++;
                }
            }
            if (f.fresh) {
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

    /** One stray torch in a cave is no base, several lamps or a hidden hopper nearly are. */
    private static double trace(Fact f) {
        double best = 0.0, more = 0.0;
        for (List<Spot> list : List.of(f.found, f.lamps)) {
            for (Spot s : list) {
                more += s.weight * 0.12;
                best = Math.max(best, s.weight);
            }
        }
        return best == 0.0 ? 0.0 : Math.min(9.5, best + Math.min(2.6, more - best * 0.12));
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
            spots.addAll(f.found);
            spots.addAll(f.lamps);
            for (long s = f.sections; s != 0L; s &= s - 1L) {
                int y = Long.numberOfTrailingZeros(s) + this.print.lowestSection();
                if (y < 3) { // the ground above has changes of its own
                    heights.merge(y, d <= 1 ? 2 : 1, Integer::sum);
                }
            }
        }
        for (Map.Entry<Long, Long> h : this.homes.entrySet()) {
            if (Math.max(Math.abs(keyX(h.getKey()) - cx), Math.abs(keyZ(h.getKey()) - cz)) <= 3) {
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
