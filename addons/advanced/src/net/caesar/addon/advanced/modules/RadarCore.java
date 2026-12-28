package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
    /** From this many chunks on it can be said how a server treats them. */
    private static final int ENOUGH = 12;

    /** Something at an exact place that gives a base away. open: it stands there for everybody to see, the others are hidden or only shine. */
    record Spot(double x, double y, double z, String what, double weight, boolean open) {
        Spot(double x, double y, double z, String what, double weight) {
            this(x, y, z, what, weight, false);
        }
    }

    /** A farm in the air and the base under it are two places, and so are a ruin and the closed room beside it, see {@link HiddenMap}. */
    private static final int ABOVE = 0, BELOW = 1, SHUT = 2;

    /** Machines and storage of one chunk: the kind of each by its place, see {@link ChunkPrint#places}, and how many there are of each kind. What was seen once stays, also when it is covered up again. */
    private static final class Gear {
        final Map<Integer, Byte> at = new HashMap<>();
        final int[] count = new int[RadarStates.GEARS];
        int total;
        /** What nature does not have below ground, by its place, and how much all of it says, see {@link RadarStates#worth}. */
        final Map<Integer, String> deep = new HashMap<>();
        int worth;

        void put(int place, String what, int worth) {
            if (this.deep.put(place, what) == null) {
                this.worth += worth;
            }
        }

        int size() {
            return this.total + this.worth;
        }

        void put(int place, byte kind) {
            Byte was = this.at.put(place, kind);
            if (was == null) {
                this.total++;
            } else {
                this.count[was]--;
            }
            this.count[kind]++;
        }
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
        /** Machines and storage that can be seen, {@link #ABOVE} the ground and {@link #BELOW} it, and which of them are {@link #SHUT} in right now. Null when there are none. */
        final Gear[] gear = new Gear[3];
        /** Log odds of what the chunk has of them together with the chunks beside it; 0 where one of those has more. */
        final double[] built = new double[3];
        /** Things stand there to be seen, but they are what a loot drop or a raid left behind, see {@link #isLeft}. */
        boolean looted;
        boolean structure, village;

        Fact(int cx, int cz, long at) {
            this.cell = new RadarField.Cell(cx, cz);
            this.at = at;
            this.first = at;
        }

        /** There is more than what stands in plain sight: something hidden, or lamps. */
        boolean hides() {
            return this.cell.trace > this.built();
        }

        double built() {
            return this.built[ABOVE] + this.built[BELOW] + this.built[SHUT];
        }
    }

    /**
     * A find: the area plus the height and the exact places in it, best first. built: what stands there openly, by name. shut: some of that is in a room right below the
     * surface that has no way out. open: the server covers up its ground, but this stands above it for everybody to see and nothing else tells of a base, so others were there before.
     * alone: this server shows whether somebody is around, and nobody is.
     */
    record Find(RadarField.Area area, double y, List<Spot> spots, boolean own, Map<String, Integer> built, boolean shut, boolean open, boolean alone) {
        /** Where to go: the clearest exact place, or the middle of the area. */
        double x() {
            return this.spots.isEmpty() ? this.area.x() : this.spots.get(0).x();
        }

        double z() {
            return this.spots.isEmpty() ? this.area.z() : this.spots.get(0).z();
        }

        /** It stands there to be seen, or hides at a place that is known to the block. */
        boolean exact() {
            return !this.spots.isEmpty();
        }

        /** An exact place below the ground, where nobody finds it by looking around. */
        boolean deep() {
            return this.exact() && (this.shut || this.y < ChunkPrint.DEEP_TOP);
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

    /** What the server does so that nobody can tell where players live: it covers up the ground, makes up the numbers of mobs, does not tell the age of plants. */
    record Tricks(boolean covers, boolean numbers, boolean ages) {
        static final Tricks NONE = new Tricks(false, false, false);
    }

    /**
     * Everything the module shows; never changed after it was made. built: chunks with machines or storage in sight. closed: shafts somebody closed again, own: those where you have been for long.
     * open: shafts to look into, passed: those you were close to, both only where the server covers up the ground.
     */
    /** looted: chunks with the remains of loot drops and raided places, these are no finds. */
    record Shot(List<Find> finds, Map<Long, Integer> marks, int chunks, int changed, int mobs, int old, int plants, int grown, int fresh, int spots, int built, double idsPerSecond, Tricks tricks,
        List<ShaftMap.Shaft> closed, List<ShaftMap.Shaft> own, List<ShaftMap.Shaft> open, List<ShaftMap.Shaft> passed, List<Long> looted, long time) {
        static final Shot EMPTY = new Shot(List.of(), Map.of(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0.0, Tricks.NONE, List.of(), List.of(), List.of(), List.of(), List.of(), 0L);
    }

    private record Stand(int cx, int cz, long from) {
    }

    private final RadarStates states;
    private final ChunkPrint print;
    private final GrowthClock clock;
    private final IdClock ids = new IdClock();
    private final GroundMap ground;
    private final ShaftMap shafts;
    private final HiddenMap hidden;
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
    /** All chunks sent since you joined, and those with nothing but one kind of rock below Y 0. */
    private int sent, blank;
    /** Chunks whose plants have ages that can be real, and those where they cannot. */
    private int realAges, madeUpAges;
    /** Places visited before this one, and those of them where players had been everywhere. */
    private int places, busyPlaces;
    private List<RadarField.Area> last = List.of();

    RadarCore(RadarStates states) {
        this.states = states;
        this.print = new ChunkPrint(states);
        this.clock = new GrowthClock(states);
        this.ground = new GroundMap(states);
        this.shafts = new ShaftMap(this.ground);
        this.hidden = new HiddenMap(this.ground, states);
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
        this.sent = 0;
        this.blank = 0;
        this.realAges = 0;
        this.madeUpAges = 0;
        this.places = 0;
        this.busyPlaces = 0;
        this.forget(now, false);
        this.joined = true;
    }

    /** A place you know and do not have to find: your home, the spawn. */
    void own(double x, double z) {
        this.homes.merge(key((int) Math.floor(x / 16.0), (int) Math.floor(z / 16.0)), HOME_MS + 1L, Long::sum);
    }

    /** Teleported far or changed the world. */
    void arrive(double x, double z, long now) {
        this.remember();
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

    /** What the plants of a place say about others passing by helps to judge the next one. Your own places say nothing about that. */
    private void remember() {
        Stand me = this.track.peekLast();
        if (me == null || this.home(me.cx, me.cz) > HOME_MS) {
            return;
        }
        List<RadarField.Cell> cells = new ArrayList<>(this.facts.size());
        for (Fact f : this.facts.values()) {
            cells.add(f.cell);
        }
        int busy = this.field.busy(cells, this.last);
        this.places += busy != 0 ? 1 : 0;
        this.busyPlaces += busy > 0 ? 1 : 0;
    }

    /** How long you were around this chunk. */
    private long home(int cx, int cz) {
        long time = 0L;
        for (Map.Entry<Long, Long> h : this.homes.entrySet()) {
            if (Math.max(Math.abs(keyX(h.getKey()) - cx), Math.abs(keyZ(h.getKey()) - cz)) <= HOME_CHUNKS) {
                time += h.getValue();
            }
        }
        return time;
    }

    private void forget(long now, boolean remember) {
        this.left.values().removeIf(t -> now - t > LEFT_MS);
        if (remember) {
            for (Long key : this.facts.keySet()) {
                this.left.put(key, now);
            }
            this.shafts.leave();
            this.hidden.leave();
        } else {
            this.shafts.clear();
            this.hidden.clear();
        }
        this.ground.clear();
        this.facts.clear();
        this.track.clear();
        this.live.clear();
        this.last = List.of();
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
        this.shafts.stand(x, z);
        this.hidden.stand(x, z);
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

    /** Close enough to you or to where you just were: the last ring around the simulation distance still grows plants. */
    private boolean mine(int cx, int cz, long now) {
        for (Iterator<Stand> it = this.track.descendingIterator(); it.hasNext(); ) {
            Stand s = it.next();
            if (Math.max(Math.abs(s.cx - cx), Math.abs(s.cz - cz)) <= this.ownSim + 1) {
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
        Fact known = this.facts.get(key);
        if (known != null) {
            // sent again: what changed in it since then may be your own doing, but a server that covers up the ground shows more of it the closer you get
            if (this.covers() && this.read(data, lowestSection, sections)) {
                this.see(known);
            }
            return;
        }
        if (!this.read(data, lowestSection, sections)) {
            return;
        }
        this.arrived();
        Fact f = new Fact(cx, cz, now);
        this.facts.put(key, f);
        this.look(f);
        f.rawHigh = this.print.rawHigh;
        f.rawLow = this.print.rawLow;
        f.disorder = this.print.disorder;
        f.laid = this.print.laid;
        if (f.rawLow >= 2) {
            this.rawLow++;
            this.rawOnlyLow += f.rawHigh == 0 && !f.disorder ? 1 : 0;
        }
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
        if (!this.facts.containsKey(key(cx, cz)) && this.read(data, lowestSection, sections)) {
            this.arrived();
            Fact f = new Fact(cx, cz, now);
            this.look(f);
            this.facts.put(key(cx, cz), f);
        }
    }

    private boolean read(byte[] data, int lowestSection, int sections) {
        this.print.covers = this.covers();
        return this.print.read(data, lowestSection, sections);
    }

    /** Counts the chunk that was just read. */
    private void arrived() {
        this.sent++;
        this.blank += this.print.blank ? 1 : 0;
    }

    /** What can be seen in the chunk that was just read, whoever else is there: how its plants grew and what players built. */
    private void look(Fact f) {
        this.clock.noAges = this.noAges();
        f.cell.clock = this.clock.read(this.print);
        this.realAges += this.clock.ages > 0 ? 1 : 0;
        this.madeUpAges += this.clock.ages < 0 ? 1 : 0;
        this.see(f);
    }

    /** What players built there, and the ground. */
    private void see(Fact f) {
        f.structure |= this.print.structure;
        f.village |= this.print.village;
        for (int i = 0; i < this.print.placeCount; i++) {
            int place = this.print.places[i] & 0xFFFFFF;
            this.gear(f, place).put(place, (byte) (this.print.places[i] >> 24));
        }
        for (int i = 0; i < this.print.deepCount; i++) {
            int id = this.print.deepStates[i];
            this.gear(f, this.print.deep[i]).put(this.print.deep[i], this.states.name(id), this.states.worth(id));
        }
        this.ground.chunk(f.cell.cx, f.cell.cz, this.print);
    }

    private int side(int place) {
        return ChunkPrint.isDeep(this.print.lowestSection(), place >> 8) ? BELOW : ABOVE;
    }

    private Gear gear(Fact f, int place) {
        int side = this.side(place);
        if (f.gear[side] == null) {
            f.gear[side] = new Gear();
        }
        return f.gear[side];
    }

    /** The server covers up the ground: below Y 0 there is only rock in what it sends first, and further up blocks change while it shows and hides them. */
    boolean covers() {
        return this.sent >= ENOUGH && this.blank * 2 > this.sent;
    }

    /** The server does not tell how old plants are. */
    private boolean noAges() {
        return this.madeUpAges >= 3 && this.madeUpAges > this.realAges;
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

    /** Something that is no block and that nature does not have below ground, by the name of its kind. */
    void thing(String what, double x, double y, double z) {
        Fact f = this.facts.get(key((int) Math.floor(x / 16.0), (int) Math.floor(z / 16.0)));
        int lowest = this.print.lowestSection(), up = (int) Math.floor(y) - lowest * 16;
        if (f != null && up >= 0 && ChunkPrint.isDeep(lowest, up)) {
            int place = up << 8 | ((int) Math.floor(z) & 15) << 4 | (int) Math.floor(x) & 15;
            this.gear(f, place).put(place, what, RadarStates.worthOf(what));
        }
    }

    /**
     * Blocks of a chunk changed. For each of them there are three numbers: its place, like in {@link ChunkPrint#places}, the state before, -1 where that is not known, and
     * the one after. A server that covers up the ground sends such changes all the time, everywhere around you. So there only what works or grows is a sign of somebody,
     * but what it uncovers may be a machine or a chest.
     */
    void blocks(int cx, int cz, int[] changes, long now) {
        Fact f = this.facts.get(key(cx, cz));
        if (f == null) {
            return;
        }
        boolean work = false, covers = this.covers();
        int ground = -this.print.lowestSection() << 12;
        for (int i = 0; i + 2 < changes.length; i += 3) {
            int place = changes[i], was = changes[i + 1], is = changes[i + 2];
            // further down any server may only be showing what it had hidden
            work |= place >= ground && (!covers || this.states.isWork(was, is));
            if (was == is) {
                continue; // you put it there yourself: the game shows that before the server does
            }
            byte kind = this.states.gear(is);
            if (kind != RadarStates.NONE) {
                this.gear(f, place).put(place, kind);
            }
            if (this.states.worth(is) > 0 && ChunkPrint.isDeep(this.print.lowestSection(), place >> 8)) {
                this.gear(f, place).put(place, this.states.name(is), this.states.worth(is));
            }
            f.structure |= this.states.isStructure(is) && place >> 12 <= ChunkPrint.STRUCTURE_TOP - this.print.lowestSection();
            f.village |= this.states.isVillageMark(is);
        }
        this.ground.blocks(cx, cz, changes);
        if (work) {
            this.change(cx, cz, now);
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
            if (Math.max(Math.abs(dx), Math.abs(dz)) == this.ownSim + 2) {
                sides[Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 0 : 1 : dz > 0 ? 2 : 3]++;
            }
        }
        if (sides[0] > 0 && sides[1] > 0 && sides[2] > 0 && sides[3] > 0) {
            this.ownSim++;
            for (long key : this.live.keySet().toArray(new Long[0])) {
                Fact f = this.facts.get(key);
                if (f != null && Math.max(Math.abs(keyX(key) - me.cx), Math.abs(keyZ(key) - me.cz)) <= this.ownSim + 1) {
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
        int changed = 0, mobs = 0, old = 0, plants = 0, grown = 0, fresh = 0, spots = 0, built = 0;
        this.ground.keep(this.facts.keySet());
        this.judgeGear();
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
            built += (f.built[ABOVE] > 0.0 ? 1 : 0) + (f.built[BELOW] > 0.0 ? 1 : 0) + (f.built[SHUT] > 0.0 ? 1 : 0);
            marks.put(e.getKey(), mark);
        }
        List<Find> finds = new ArrayList<>();
        this.last = this.field.find(cells, least, most, (RadarField.BUSY + this.busyPlaces) / (1.0 + this.places));
        List<Build> builds = this.builds(), told = new ArrayList<>();
        for (RadarField.Area a : this.last) {
            if (this.isOnlyBuilt(a, builds)) {
                continue;
            }
            Build b = builds.stream().filter(o -> away(o.f, a) <= NEAR).findFirst().orElse(null);
            if (b != null) {
                told.add(b);
            }
            finds.add(this.describe(b == null || a.chance() >= b.chance() ? a : a.likely(b.chance()), b));
        }
        // the field joins what is close together and shows only the best places, but what stands there to be seen is a place of its own
        for (Build b : builds) {
            if (b.chance() >= least && told.stream().noneMatch(b::isPartOf)) {
                told.add(b);
                finds.add(this.describe(RadarField.Area.of(b.f.cell, b.chance(), b.weight()), b));
            }
        }
        Map<Boolean, List<ShaftMap.Shaft>> closed = this.hidden.shafts().stream().collect(Collectors.partitioningBy(s -> this.home(s.x() >> 4, s.z() >> 4) > HOME_MS));
        return new Shot(List.copyOf(finds), Map.copyOf(marks), this.facts.size(), changed, mobs, old, plants, grown, fresh, spots, built, this.ids.rate(),
            new Tricks(this.covers(), this.ids.madeUp(), this.noAges()), closed.get(false), closed.get(true), this.covers() ? List.copyOf(this.shafts.find()) : List.of(),
            List.copyOf(this.shafts.visited()), this.facts.entrySet().stream().filter(e -> e.getValue().looted).map(Map.Entry::getKey).toList(), now);
    }

    /**
     * Machines and storage in plain sight: from how many blocks of a kind on they count, how much they say then (log odds), and what they are called. In 31,760 chunks without players
     * three by three of them, away from structures and villages, had at most 5 chests (once 8), 2 furnaces, 1 hopper and nothing of the others.
     */
    private static final double[] LEAST = {0.0, 4.0, 6.0, 4.0, 1.0, 5.0, 4.0, 5.0, 5.0, 4.0, 1.0, 1.0, 1.0}, SAYS = {0.0, 4.5, 3.5, 5.0, 6.0, 4.5, 5.0, 4.5, 4.5, 4.5, 5.0, 9.0, 5.0};
    private static final String[] GEAR = {"", "hopper", "chest", "ender chest", "shulker box", "furnace", "observer", "piston", "dispenser", "repeater", "crafter", "beacon", "enchanting table"};
    /** Each time there are twice as many it says this much more. */
    private static final double DOUBLE = 3.0;
    /** In a village it takes this many times as many chests and furnaces. */
    private static final double VILLAGE = 3.0;
    /** Structures reach this many chunks further than the blocks that show them, villages more. */
    private static final int STRUCTURE_REACH = 2, VILLAGE_REACH = 4;
    /** The same for what nature does not have below ground: from this worth on it counts. The chunks without players had none of it, eleven minutes on a server with many players only a stray ender chest and one base. */
    private static final double DEEP_LEAST = 3.0, DEEP_SAYS = 6.0, DEEP_DOUBLE = 2.0;
    /** What the first thing in a closed room says, and how much more it is each time there are twice as many. Nature has no such rooms, but a lone ender chest may be all there is. */
    private static final double SHUT_SAYS = 8.0, SHUT_DOUBLE = 2.0;
    /** A base has both, so the weaker one adds only this much of what it says. */
    private static final double SECOND = 0.4;
    /** A base that is still in use has at least this many chests, hoppers and shulker boxes. */
    private static final int STORAGE = 3;
    private static final double MAX_BUILT = 12.0;

    /** Something to be seen that players built, around the chunk that has the most of it. */
    private record Build(Fact f, int side) {
        double weight() {
            return this.f.built[this.side];
        }

        double chance() {
            return RadarField.alone(this.weight());
        }

        /** Large farms have the most in several of their chunks. */
        boolean isPartOf(Build o) {
            return this.side == o.side && Math.max(Math.abs(this.f.cell.cx - o.f.cell.cx), Math.abs(this.f.cell.cz - o.f.cell.cz)) <= NEAR;
        }
    }

    /** All of them, the ones that say the most first. */
    private List<Build> builds() {
        List<Build> out = new ArrayList<>();
        for (Fact f : this.facts.values()) {
            for (int side = ABOVE; side <= SHUT; side++) {
                if (f.built[side] > 0.0) {
                    out.add(new Build(f, side));
                }
            }
        }
        out.sort(Comparator.comparingDouble(Build::weight).reversed());
        return out;
    }

    /** Adds up what stands in each chunk and the eight around it, and gives it to the one with the most. */
    private void judgeGear() {
        for (Fact f : this.facts.values()) {
            f.gear[SHUT] = null;
            f.looted = false;
        }
        for (HiddenMap.Room r : this.hidden.rooms()) {
            Fact f = this.facts.get(key(r.cx(), r.cz()));
            f.gear[SHUT] = f.gear[SHUT] == null ? new Gear() : f.gear[SHUT];
            r.things().forEach(f.gear[SHUT]::put);
        }
        for (Fact f : this.facts.values()) {
            for (int side = ABOVE; side <= SHUT; side++) {
                f.built[side] = f.gear[side] == null ? 0.0 : this.judgeGear(f, side);
            }
        }
    }

    private double judgeGear(Fact f, int side) {
        int[] sum = new int[RadarStates.GEARS];
        int worth = 0, total = 0, size = f.gear[side].size();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Fact o = this.facts.get(key(f.cell.cx + dx, f.cell.cz + dz));
                Gear g = o == null ? null : o.gear[side];
                if (g == null) {
                    continue;
                }
                if (g.size() > size || g.size() == size && (dx > 0 || dx == 0 && dz > 0)) {
                    return 0.0;
                }
                worth += g.worth;
                total += g.total;
                for (int k = 0; k < sum.length; k++) {
                    sum[k] += g.count[k];
                }
                if (side != SHUT && o.gear[SHUT] != null) {
                    o.gear[SHUT].at.forEach((place, kind) -> sum[kind] -= this.side(place) == side ? 1 : 0);
                }
            }
        }
        if (side == SHUT) {
            return Math.min(MAX_BUILT, more(total, 1.0, SHUT_SAYS, SHUT_DOUBLE));
        }
        if (this.isLeft(f, side, sum)) {
            f.looted = true;
            return 0.0;
        }
        double weight = 0.0, deep = more(worth, DEEP_LEAST, DEEP_SAYS, DEEP_DOUBLE);
        if (!this.around(f, STRUCTURE_REACH, false)) {
            boolean village = this.around(f, VILLAGE_REACH, true);
            for (int k = 1; k < sum.length; k++) {
                weight += more(sum[k], LEAST[k] * (village && (k == RadarStates.STORE || k == RadarStates.FURNACE) ? VILLAGE : 1.0), SAYS[k], DOUBLE);
            }
        }
        return Math.min(MAX_BUILT, Math.max(weight, deep) + SECOND * Math.min(weight, deep));
    }

    /**
     * What is left of a loot drop or of a base that was raided. Loot drops are held under water, so that nothing blows up: chests, barrels and ender chests stand right in it, and that is
     * where nobody keeps his things. And where a server covers up its ground, machines, furnaces or ender chests above it without storage beside them are flying machines somebody
     * let go, or a base whose chests are gone.
     */
    private boolean isLeft(Fact f, int side, int[] sum) {
        int stores = 0, sunk = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Fact o = this.facts.get(key(f.cell.cx + dx, f.cell.cz + dz));
                if (o == null || o.gear[side] == null) {
                    continue;
                }
                for (Map.Entry<Integer, Byte> e : o.gear[side].at.entrySet()) {
                    if (e.getValue() == RadarStates.STORE || e.getValue() == RadarStates.ENDER) {
                        stores++;
                        sunk += this.isSunk(o, e.getKey()) ? 1 : 0;
                    }
                }
            }
        }
        // the inner ones of a large heap touch no water
        if (stores > 0 && sunk * 2 >= stores) {
            sum[RadarStates.STORE] = 0;
            sum[RadarStates.ENDER] = 0;
        }
        int all = 0;
        for (int n : sum) {
            all += n;
        }
        return all == 0 && sunk > 0 || side == ABOVE && this.covers() && sum[RadarStates.STORE] + sum[RadarStates.HOPPER] + sum[RadarStates.SHULKER] < STORAGE;
    }

    /** There is water in it, on top of it or on two sides of it. */
    private boolean isSunk(Fact f, int place) {
        int x = f.cell.cx * 16 + (place & 15), y = place >> 8, z = f.cell.cz * 16 + (place >> 4 & 15);
        int sides = (this.ground.isWet(x + 1, y, z) ? 1 : 0) + (this.ground.isWet(x - 1, y, z) ? 1 : 0) + (this.ground.isWet(x, y, z + 1) ? 1 : 0) + (this.ground.isWet(x, y, z - 1) ? 1 : 0);
        return sides > 1 || this.ground.isWet(x, y, z) || this.ground.isWet(x, y + 1, z);
    }

    private static double more(int count, double least, double says, double twice) {
        return count < least ? 0.0 : says + twice * Math.log(count / least) / Math.log(2.0);
    }

    /** A structure or a village within this many chunks. */
    private boolean around(Fact f, int reach, boolean village) {
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                Fact o = this.facts.get(key(f.cell.cx + dx, f.cell.cz + dz));
                if (o != null && (village ? o.village : o.structure)) {
                    return true;
                }
            }
        }
        return false;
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
        f.cell.trace = f.built() + (best == 0.0 ? 0.0 : Math.min(9.5, best + Math.min(2.6, more - best * 0.12)));
        f.cell.hint = Math.min(2.0, hint);
    }

    private static int away(Fact f, RadarField.Area a) {
        return Math.max(Math.abs(f.cell.cx - (int) Math.floor(a.x() / 16.0)), Math.abs(f.cell.cz - (int) Math.floor(a.z() / 16.0)));
    }

    /** Only things in plain sight speak for this area. Between two such places it is in the middle, where there is nothing. */
    private boolean isOnlyBuilt(RadarField.Area a, List<Build> builds) {
        return a.changed() + a.old() == 0 && a.grown() == 0.0 && builds.stream().anyMatch(b -> away(b.f, a) <= NEAR + a.off() / 16.0)
            && this.facts.values().stream().noneMatch(f -> away(f, a) <= NEAR && f.hides());
    }

    /** build: what stands there to be seen, null for nothing. */
    private Find describe(RadarField.Area a, Build build) {
        List<Spot> spots = new ArrayList<>(), open = new ArrayList<>();
        Map<Integer, Integer> heights = new HashMap<>();
        for (Fact f : this.facts.values()) {
            int d = away(f, a);
            if (d > NEAR) {
                continue;
            }
            if (f.hides()) { // single torches and chests are everywhere under the ground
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
        Map<String, Integer> built = build == null ? Map.of() : this.collect(build, open);
        spots.sort(Comparator.comparingDouble(s -> dist(s, a) / 16.0 - s.weight));
        open.sort(Comparator.comparingDouble(s -> dist(s, a)));
        List<Spot> all = new ArrayList<>(spots.subList(0, Math.min(MAX_SPOTS, spots.size())));
        // something hidden is the base itself, what stands in sight is often only a part of it
        all.addAll(open.subList(0, Math.min(MAX_SPOTS, open.size())));
        double y = Double.NaN;
        if (!all.isEmpty()) {
            y = all.get(0).y;
        } else {
            int most = 0;
            for (Map.Entry<Integer, Integer> h : heights.entrySet()) {
                if (h.getValue() > most) {
                    most = h.getValue();
                    y = h.getKey() * 16 + 8.0;
                }
            }
        }
        double x = all.isEmpty() ? a.x() : all.get(0).x, z = all.isEmpty() ? a.z() : all.get(0).z;
        boolean own = this.home((int) Math.floor(x / 16.0), (int) Math.floor(z / 16.0)) > HOME_MS, tells = !this.covers() && !this.ids.madeUp();
        boolean seen = this.covers() && build != null && build.side == ABOVE && spots.isEmpty() && a.changed() + a.old() == 0 && a.grown() == 0.0;
        return new Find(a, y, List.copyOf(all), own, built, build != null && build.side == SHUT, seen, tells && !a.online() && a.seen() + a.mobs() >= 3);
    }

    private static final int MAX_SPOTS = 24;
    /** What is this many chunks around the middle of an area belongs to it. */
    private static final int NEAR = 3;

    /** Everything that belongs to it with its place, and how many there are of each kind: machines and storage first, then the most common. */
    private Map<String, Integer> collect(Build b, List<Spot> open) {
        Map<String, Integer> machines = new HashMap<>(), rest = new HashMap<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Fact f = this.facts.get(key(b.f.cell.cx + dx, b.f.cell.cz + dz));
                Gear g = f == null ? null : f.gear[b.side];
                if (g == null) {
                    continue;
                }
                g.at.forEach((at, kind) -> {
                    if (b.side == SHUT || f.gear[SHUT] == null || !f.gear[SHUT].at.containsKey(at)) {
                        machines.merge(GEAR[kind], 1, Integer::sum);
                        open.add(this.spot(f, at, GEAR[kind], b.weight()));
                    }
                });
                g.deep.forEach((at, what) -> {
                    if (!g.at.containsKey(at)) {
                        rest.merge(what.replace('_', ' '), 1, Integer::sum);
                        open.add(this.spot(f, at, what, b.weight()));
                    }
                });
            }
        }
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Map<String, Integer> part : List.of(machines, rest)) {
            part.entrySet().stream().sorted((p, q) -> q.getValue() - p.getValue()).forEach(e -> out.put(e.getKey(), e.getValue()));
        }
        return out;
    }

    private Spot spot(Fact f, int at, String what, double weight) {
        return new Spot(f.cell.cx * 16 + (at & 15) + 0.5, (at >> 8) + this.print.lowestSection() * 16 + 0.5, f.cell.cz * 16 + (at >> 4 & 15) + 0.5, what, weight, true);
    }

    private static double dist(Spot s, RadarField.Area a) {
        return Math.hypot(s.x - a.x(), s.z - a.z());
    }

    int ownSim() {
        return this.ownSim;
    }
}
