package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The arithmetic behind {@link BaseRadarModule}: where, in all the chunks seen so far, does somebody live?
 *
 * Around every player the server keeps two squares: chunks up to the simulation distance are at work (plants grow, mobs move), chunks up to two more than
 * the view distance are loaded. Every place in reach is tried as the middle of such squares. For each one it is worked out how much better the
 * chunks fit somebody being there than nobody being there: many changed chunks inside and none outside, mobs older than your visit inside and new ones outside,
 * plants that had time to grow inside and wild ones outside. How often each sign shows up without any reason is not assumed but taken from the chunks
 * around, so a server where a sign means nothing takes away its weight by itself. The result is an honest chance: all places compete with each other and with "nobody here".
 *
 * Plants need more care than that. Chunks next to each other were always used together, so on a server where everybody passed by everywhere a whole square of well grown
 * plants is as common as a single one. So every such square is weighed against other players who left it without a base, as many as the used land around here takes, see {@link #common}.
 */
final class RadarField {
    /** What is known about one chunk. */
    static final class Cell {
        final int cx, cz;
        /** 1: changed after it was loaded and before you came, or while you were too far away to cause it. 0: nothing changed. -1: unknown. */
        int changed = -1;
        /** 1: something in it was loaded long before you came, 0: it was loaded together with you, -1: nothing in it to tell. */
        int old = -1;
        /** How long before you came it was loaded, in minutes; 0 when unknown. */
        double minutes;
        /** What the plants say, see {@link GrowthClock}; null: nothing. */
        float[] clock;
        /** Log odds of things in it that only people leave behind. */
        double trace;
        /** The same for things that mineshafts and trial chambers have as well: together they never say much. */
        double hint;

        Cell(int cx, int cz) {
            this.cx = cx;
            this.cz = cz;
        }

        /** The same chunk without what a place that was found already explains. */
        private Cell without(boolean near, boolean mobs) {
            Cell c = new Cell(this.cx, this.cz);
            c.changed = near ? -1 : this.changed;
            c.clock = near ? null : this.clock;
            c.trace = near ? 0.0 : this.trace;
            c.hint = near ? 0.0 : this.hint;
            c.old = mobs ? -1 : this.old;
            c.minutes = this.minutes;
            return c;
        }

        /** 1: its plants had company for long, -1: they had not, 0: they do not say. */
        int used() {
            if (this.clock == null) {
                return 0;
            }
            double lived = Double.NEGATIVE_INFINITY, passed = Double.NEGATIVE_INFINITY;
            for (int t = 0; t < T; t++) {
                if (t < LIVED) {
                    passed = Math.max(passed, this.clock[t]);
                } else {
                    lived = Math.max(lived, this.clock[t]);
                }
            }
            return lived - passed > CLEAR ? 1 : passed - lived > CLEAR ? -1 : 0;
        }
    }

    /**
     * A place where somebody probably lives. x, z: the middle in blocks, off: how far the real middle may be away, chance: 0 to 1,
     * online: somebody is there now, minutes: how long at least, grown: how long the plants around had company, 0 when they do not say.
     * changed and old are 0 as well when there are no more of them than anywhere else.
     */
    record Area(double x, double z, double off, double chance, boolean online, double minutes, int changed, int seen, int old, int mobs, double grown, int plants, double trace) {
        /** A place known by nothing but what is in this chunk. */
        static Area of(Cell c, double chance, double trace) {
            return new Area(c.cx * 16 + 8.0, c.cz * 16 + 8.0, 8.0, chance, false, 0.0, 0, 0, 0, 0, 0.0, 0, trace);
        }

        Area likely(double chance) {
            return new Area(this.x, this.z, this.off, chance, this.online, this.minutes, this.changed, this.seen, this.old, this.mobs, this.grown, this.plants, this.trace);
        }
    }

    private static final int T = GrowthClock.N;
    /** From this time on plants speak for a base and not for somebody passing by. */
    private static final int LIVED = 3;
    /** Chance for the middle of a base in any single chunk, for people who are there now and for places that are only used now and then. */
    private static final double PRIOR = 3.0E-5;
    /** Plants and changes in chunks next to each other are not independent witnesses. Mob numbers are: a chunk is loaded or it is not. */
    private static final double TRUST = 0.7;
    private static final double[] ONLINE_TIMES = {0.10, 0.15, 0.20, 0.15, 0.15, 0.15, 0.10}, LIVED_TIMES = {0.0, 0.0, 0.0, 0.25, 0.25, 0.25, 0.25};
    private static final double[] WILD = {16.0, 4.0, 1.6, 0.8, 0.4, 0.25, 0.15};
    /** Traces count for the chunk they are in and, less, for its neighbours. */
    private static final double[] REACH = {1.0, 1.0, 0.75, 0.4, 0.15};
    private static final double MAX_TRACE = 12.0, MAX_HINT = 3.0;
    /** Share of chunks whose plants do not follow the time of the place. */
    private static final double STRAY = 0.04;
    /** From this difference on the plants of a chunk say clearly whether it was in use for long. */
    private static final double CLEAR = 1.5;
    /** Where more land than this was used by others, grown plants are no reason of their own for a place. */
    private static final double COMMON = 0.1;
    /** Chance that players were all over the land around, before anything of a server was seen. */
    static final double BUSY = 0.3;
    /** Evidence this many chunks around a find belongs to it, also where the simulation distance is smaller. */
    private static final int TAKEN = 6;
    /** The middle of a place is not known better than this, in chunks: its plants reach that much further than the simulation distance. */
    private static final int BLUR = 2;

    private static final int MAX = 8192;
    private static final Beta CHANGED_IN = new Beta(0.7, 1.2), CHANGED_OUT = new Beta(0.4, 60.0), OLD_IN = new Beta(12.0, 1.0), OLD_OUT = new Beta(0.5, 12.0);
    /** Share of used chunks in land nobody lives in (a few odd plants) and in land where players were all over the place. */
    private static final Beta QUIET_LAND = new Beta(0.5, 60.0), BUSY_LAND = new Beta(2.0, 3.0);

    private final int sim, load;
    private int x0, z0, w, h;
    private int[] changedSum, seenSum, oldSum, mobSum, plantSum;
    private double[][] clockSum;
    /** Traces and hints with their reach, for every place that can be the middle. */
    private double[] traceMap, hintMap;
    private int allChanged, allSeen, allOld, allMobs;

    /** sim, view: simulation and view distance of the server, in chunks. */
    RadarField(int sim, int view) {
        this.sim = Math.max(2, sim);
        this.load = Math.max(Math.max(this.sim + 1, view + 2), REACH.length - 1);
    }

    /** Chance of k out of n when the rate itself is unknown and follows a beta distribution, as a logarithm. */
    private static final class Beta {
        private final double[] a = new double[MAX], b = new double[MAX], ab = new double[MAX];
        private final double alpha, beta;

        Beta(double alpha, double beta) {
            this.alpha = alpha;
            this.beta = beta;
            // log of rising factorials: a(a+1)...(a+k-1)
            for (int i = 1; i < MAX; i++) {
                this.a[i] = this.a[i - 1] + Math.log(alpha + i - 1);
                this.b[i] = this.b[i - 1] + Math.log(beta + i - 1);
                this.ab[i] = this.ab[i - 1] + Math.log(alpha + beta + i - 1);
            }
        }

        double log(int k, int n) {
            return n >= MAX ? 0.0 : this.a[k] + this.b[n - k] - this.ab[n];
        }
    }

    /**
     * The best places, the likeliest first. What speaks for one is taken out before the next is looked for, so one base shows up once. busy: chance that players
     * without a base were all over the land around, from what is known of this server.
     */
    List<Area> find(Collection<Cell> cells, double least, int most, double busy) {
        List<Area> out = new ArrayList<>();
        List<Cell> left = new ArrayList<>(cells);
        while (out.size() < most) {
            // the first round takes the plants of the base itself for wild ones; once it is known where it is, they are left out
            Area best = this.best(left, this.wild(cells, out, null), 0.0);
            for (int round = 0; round < 2 && best != null; round++) {
                Area was = best;
                best = this.best(left, this.wild(cells, out, was), this.common(cells, out, was, busy));
                if (best == null || distance(best, was) <= 32.0) {
                    break;
                }
            }
            if (best == null || best.chance < least) {
                break;
            }
            out.add(best);
            this.take(left, best);
        }
        if (out.size() > 1) {
            // while they were looked for, the ones still to come took chance away from each of them, but one base does not rule out the next
            double[] wild = this.wild(cells, out, null);
            double common = this.common(cells, out, null, busy);
            for (int i = 0; i < out.size() - 1; i++) {
                left = new ArrayList<>(cells);
                for (int k = 0; k < out.size(); k++) {
                    if (k != i) {
                        this.take(left, out.get(k));
                    }
                }
                Area again = this.best(left, wild, common), was = out.get(i);
                if (again != null && again.chance > was.chance && distance(again, was) <= 16.0 * TAKEN) {
                    out.set(i, again);
                }
            }
            out.sort((p, q) -> Double.compare(q.chance, p.chance));
        }
        return out;
    }

    /** Takes out what a place that was found explains. */
    private void take(List<Cell> cells, Area found) {
        int near = Math.max(this.sim + 1, TAKEN), far = this.load + 1;
        for (int i = 0; i < cells.size(); i++) {
            Cell c = cells.get(i);
            int d = away(c, found);
            if (d <= near || found.online && d <= far) {
                cells.set(i, c.without(d <= near, found.online || c.old < 0));
            }
        }
    }

    /** Chunks between this one and the middle of a place. */
    private static int away(Cell c, Area a) {
        return Math.max(Math.abs(c.cx - (int) Math.floor(a.x / 16.0)), Math.abs(c.cz - (int) Math.floor(a.z / 16.0)));
    }

    private static double distance(Area a, Area b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    /** Close enough to one of these places that somebody there made its plants grow. */
    private boolean belongs(Cell c, List<Area> found, Area candidate) {
        if (candidate != null && away(c, candidate) <= this.sim + BLUR) {
            return true;
        }
        for (Area a : found) {
            if (away(c, a) <= this.sim + BLUR) {
                return true;
            }
        }
        return false;
    }

    /**
     * Chance that a place without a base had company for long all the same. Where the plants tell of nobody all around, a used square is a rare thing; where most
     * chunks are used it is nothing special. Between the two stands the chance that this is land where players were all over the place.
     */
    private double common(Collection<Cell> cells, List<Area> found, Area candidate, double busy) {
        int[] n = this.used(cells, found, candidate);
        double odds = Math.log(busy / (1.0 - busy)) + BUSY_LAND.log(n[0], n[1]) - QUIET_LAND.log(n[0], n[1]);
        return 1.0 / (1.0 + Math.exp(-odds)) * (n[0] + BUSY_LAND.alpha) / (n[1] + BUSY_LAND.alpha + BUSY_LAND.beta);
    }

    /** How many chunks away from these places had company for long, and how many tell. A single one among others that had none is only an odd plant: a player leaves a whole square. */
    private int[] used(Collection<Cell> cells, List<Area> found, Area candidate) {
        Map<Long, Integer> tell = new HashMap<>();
        for (Cell c : cells) {
            int u = c.used();
            if (u != 0 && !this.belongs(c, found, candidate)) {
                tell.put(RadarCore.key(c.cx, c.cz), u);
            }
        }
        int used = 0;
        for (Map.Entry<Long, Integer> e : tell.entrySet()) {
            int cx = RadarCore.keyX(e.getKey()), cz = RadarCore.keyZ(e.getKey()), sum = 0;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    sum += tell.getOrDefault(RadarCore.key(cx + dx, cz + dz), 0);
                }
            }
            used += sum > 0 || sum == 0 && e.getValue() > 0 ? 1 : 0;
        }
        return new int[]{used, tell.size()};
    }

    /** 1: players without a base were all over this land, -1: they were not, 0: there are too few plants to tell. */
    int busy(Collection<Cell> cells, List<Area> found) {
        int[] n = this.used(cells, found, null);
        return n[1] < 20 ? 0 : n[0] * 10 >= n[1] ? 1 : -1;
    }

    /** How long the chunks out there were in use, learned from their own plants (expectation maximisation). */
    private double[] wild(Collection<Cell> cells, List<Area> found, Area candidate) {
        double[] share = new double[T], next = new double[T];
        double total = 0.0;
        for (double v : WILD) {
            total += v;
        }
        for (int t = 0; t < T; t++) {
            share[t] = WILD[t] / total;
        }
        List<Cell> telling = new ArrayList<>();
        for (Cell c : cells) {
            if (c.clock != null && !this.belongs(c, found, candidate)) {
                telling.add(c);
            }
        }
        double[] p = new double[T];
        for (int round = 0; round < 8; round++) {
            System.arraycopy(WILD, 0, next, 0, T);
            double sum = total;
            for (Cell c : telling) {
                double all = 0.0;
                for (int t = 0; t < T; t++) {
                    all += p[t] = share[t] * Math.exp(c.clock[t]);
                }
                for (int t = 0; t < T; t++) {
                    next[t] += p[t] / all;
                }
                sum++;
            }
            for (int t = 0; t < T; t++) {
                share[t] = next[t] / sum;
            }
        }
        return share;
    }

    private void lay(List<Cell> cells, double[] wild) {
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Cell c : cells) {
            minX = Math.min(minX, c.cx);
            maxX = Math.max(maxX, c.cx);
            minZ = Math.min(minZ, c.cz);
            maxZ = Math.max(maxZ, c.cz);
        }
        this.x0 = minX;
        this.z0 = minZ;
        this.w = maxX - minX + 1;
        this.h = maxZ - minZ + 1;
        int size = (this.w + 1) * (this.h + 1);
        this.changedSum = new int[size];
        this.seenSum = new int[size];
        this.oldSum = new int[size];
        this.mobSum = new int[size];
        this.plantSum = new int[size];
        this.clockSum = new double[T][size];
        int wide = this.w + 2 * this.load, places = wide * (this.h + 2 * this.load);
        this.traceMap = new double[places];
        this.hintMap = new double[places];
        for (Cell c : cells) {
            int i = this.index(c.cx - minX + 1, c.cz - minZ + 1);
            if (c.changed >= 0) {
                this.seenSum[i]++;
                this.changedSum[i] += c.changed;
            }
            if (c.old >= 0) {
                this.mobSum[i]++;
                this.oldSum[i] += c.old;
            }
            if (c.clock != null) {
                this.plantSum[i]++;
                double all = 0.0;
                for (int t = 0; t < T; t++) {
                    all += wild[t] * Math.exp(c.clock[t]);
                }
                for (int t = 0; t < T; t++) {
                    this.clockSum[t][i] += Math.log((1.0 - STRAY) * Math.exp(c.clock[t]) / all + STRAY);
                }
            }
            if (c.trace > 0.0 || c.hint > 0.0) {
                for (int dz = 1 - REACH.length; dz < REACH.length; dz++) {
                    for (int dx = 1 - REACH.length; dx < REACH.length; dx++) {
                        // never beyond the edge: there is more room around the chunks than a trace reaches
                        int at = (c.cz - minZ + this.load + dz) * wide + c.cx - minX + this.load + dx;
                        double reach = REACH[Math.max(Math.abs(dx), Math.abs(dz))];
                        this.traceMap[at] += c.trace * reach;
                        this.hintMap[at] += c.hint * reach;
                    }
                }
            }
        }
        accumulate(this.changedSum);
        accumulate(this.seenSum);
        accumulate(this.oldSum);
        accumulate(this.mobSum);
        accumulate(this.plantSum);
        for (double[] sum : this.clockSum) {
            this.accumulate(sum);
        }
        int all = this.index(this.w, this.h);
        this.allChanged = this.changedSum[all];
        this.allSeen = this.seenSum[all];
        this.allOld = this.oldSum[all];
        this.allMobs = this.mobSum[all];
    }

    private int index(int x, int z) {
        return z * (this.w + 1) + x;
    }

    private void accumulate(int[] sum) {
        for (int z = 1; z <= this.h; z++) {
            for (int x = 1; x <= this.w; x++) {
                sum[this.index(x, z)] += sum[this.index(x - 1, z)] + sum[this.index(x, z - 1)] - sum[this.index(x - 1, z - 1)];
            }
        }
    }

    private void accumulate(double[] sum) {
        for (int z = 1; z <= this.h; z++) {
            for (int x = 1; x <= this.w; x++) {
                sum[this.index(x, z)] += sum[this.index(x - 1, z)] + sum[this.index(x, z - 1)] - sum[this.index(x - 1, z - 1)];
            }
        }
    }

    /** Corners of the square around a chunk (counted from x0, z0), cut to the area that was seen; null when nothing is left. */
    private int[] square(int cx, int cz, int r) {
        int x1 = Math.max(0, cx - r), x2 = Math.min(this.w - 1, cx + r), z1 = Math.max(0, cz - r), z2 = Math.min(this.h - 1, cz + r);
        return x1 > x2 || z1 > z2 ? null : new int[]{this.index(x1, z1), this.index(x2 + 1, z1), this.index(x1, z2 + 1), this.index(x2 + 1, z2 + 1)};
    }

    private static int in(int[] sum, int[] q) {
        return q == null ? 0 : sum[q[3]] - sum[q[1]] - sum[q[2]] + sum[q[0]];
    }

    private static double in(double[] sum, int[] q) {
        return q == null ? 0.0 : sum[q[3]] - sum[q[1]] - sum[q[2]] + sum[q[0]];
    }

    private static double excess(int k, int n, int all, int allN, Beta inside, Beta outside) {
        return n == 0 ? 0.0 : inside.log(k, n) + outside.log(all - k, allN - n) - outside.log(all, allN);
    }

    /** Traces around a place, by its number in the grid of {@link #best}. */
    private double traces(int place) {
        return Math.min(MAX_TRACE, this.traceMap[place]) + Math.min(MAX_HINT, this.hintMap[place]);
    }

    /** Chance for a base around a chunk where nothing but these traces speaks for one. */
    static double alone(double trace) {
        double odds = 0.0;
        for (int d = 0; d < REACH.length; d++) {
            odds += (d == 0 ? 1 : 8 * d) * 2.0 * PRIOR * Math.exp(REACH[d] * Math.min(MAX_TRACE, trace));
        }
        return odds / (1.0 + odds);
    }

    /** How much better a square of plants fits a stay than wild land does. */
    private static double fit(double sum) {
        return Math.exp(Math.min(300.0, TRUST * sum));
    }

    /** For each place the sum over all places within reach of it, in both directions. */
    private static double[] around(double[] values, int wide, int high, int reach) {
        double[] rows = new double[values.length], out = new double[values.length];
        for (int z = 0; z < high; z++) {
            for (int x = 0; x < wide; x++) {
                for (int i = Math.max(0, x - reach); i <= Math.min(wide - 1, x + reach); i++) {
                    rows[z * wide + x] += values[z * wide + i];
                }
            }
        }
        for (int z = 0; z < high; z++) {
            for (int i = Math.max(0, z - reach); i <= Math.min(high - 1, z + reach); i++) {
                for (int x = 0; x < wide; x++) {
                    out[z * wide + x] += rows[i * wide + x];
                }
            }
        }
        return out;
    }

    private Area best(List<Cell> cells, double[] wild, double common) {
        if (cells.isEmpty()) {
            return null;
        }
        this.lay(cells, wild);
        int r = this.load, wide = this.w + 2 * r, high = this.h + 2 * r;
        double[] online = new double[wide * high], lived = new double[wide * high], used = new double[wide * high];
        for (int i = 0; i < used.length; i++) {
            int[] near = this.square(i % wide - r, i / wide - r, this.sim);
            for (int t = LIVED; t < T; t++) {
                used[i] += LIVED_TIMES[t] * fit(in(this.clockSum[t], near));
            }
        }
        // players without a base leave the same squares of grown plants: so many that together they make up the share of used land
        double[] others = around(used, wide, high, this.sim);
        double each = common / ((2 * this.sim + 1) * (2 * this.sim + 1));
        double total = 1.0, top = 0.0;
        int at = -1;
        for (int z = 0; z < high; z++) {
            for (int x = 0; x < wide; x++) {
                int cx = x - r, cz = z - r, i = z * wide + x;
                double trace = this.traces(i);
                int[] near = this.square(cx, cz, this.sim), far = this.square(cx, cz, this.load);
                double now = 0.0, before = 0.0, wildOrOthers = 1.0 - common + each * others[i];
                for (int t = 0; t < T; t++) {
                    // a few minutes of growth only mean that somebody passed by some day: that may speak against a longer stay, but not for anybody being here now
                    double sum = in(this.clockSum[t], near), fit = t < LIVED ? fit(Math.min(0.0, sum)) : fit(sum) / wildOrOthers;
                    now += ONLINE_TIMES[t] * fit;
                    before += LIVED_TIMES[t] * fit;
                }
                double signs = TRUST * excess(in(this.changedSum, near), in(this.seenSum, near), this.allChanged, this.allSeen, CHANGED_IN, CHANGED_OUT)
                    + excess(in(this.oldSum, far), in(this.mobSum, far), this.allOld, this.allMobs, OLD_IN, OLD_OUT);
                online[i] = PRIOR * now * Math.exp(signs + trace);
                lived[i] = PRIOR * before * Math.exp(trace);
                double both = online[i] + lived[i];
                total += both;
                if (both > top) {
                    top = both;
                    at = i;
                }
            }
        }
        if (at < 0) {
            return null;
        }
        // everything around the best place that fits nearly as well belongs to it
        int mx = at % wide, mz = at / wide, reach = this.sim + 1;
        double mass = 0.0, here = 0.0, sx = 0.0, sz = 0.0, sq = 0.0;
        for (int pass = 0; pass < 2; pass++) {
            for (int z = Math.max(0, mz - reach); z <= Math.min(high - 1, mz + reach); z++) {
                for (int x = Math.max(0, mx - reach); x <= Math.min(wide - 1, mx + reach); x++) {
                    double m = online[z * wide + x] + lived[z * wide + x];
                    if (pass == 0) {
                        mass += m;
                        here += online[z * wide + x];
                        sx += m * x;
                        sz += m * z;
                    } else {
                        sq += m * ((x - sx) * (x - sx) + (z - sz) * (z - sz));
                    }
                }
            }
            if (pass == 0) {
                sx /= mass;
                sz /= mass;
            }
        }
        int cx = (int) Math.round(sx) - r, cz = (int) Math.round(sz) - r;
        int[] near = this.square(cx, cz, this.sim), far = this.square(cx, cz, this.load);
        double minutes = 0.0;
        for (Cell c : cells) {
            if (c.old == 1 && Math.max(Math.abs(c.cx - this.x0 - cx), Math.abs(c.cz - this.z0 - cz)) <= this.load) {
                minutes = Math.max(minutes, c.minutes);
            }
        }
        // the shortest stay that fits the plants about as well as the best one: many of them stop growing after an hour
        double grown = 0.0, most = 0.0;
        for (int t = LIVED; t < T; t++) {
            most = Math.max(most, in(this.clockSum[t], near));
        }
        for (int t = LIVED; t < T && grown == 0.0 && most > 0.5 && common < COMMON; t++) {
            if (in(this.clockSum[t], near) >= most - Math.max(2.0, 0.1 * most)) {
                grown = GrowthClock.MINUTES[t];
            }
        }
        int changed = in(this.changedSum, near), seen = in(this.seenSum, near), old = in(this.oldSum, far), mobs = in(this.mobSum, far);
        changed = excess(changed, seen, this.allChanged, this.allSeen, CHANGED_IN, CHANGED_OUT) > 0.0 ? changed : 0;
        old = excess(old, mobs, this.allOld, this.allMobs, OLD_IN, OLD_OUT) > 0.0 ? old : 0;
        // what stands there says nothing about anybody being there now
        return new Area((this.x0 + sx - r) * 16.0 + 8.0, (this.z0 + sz - r) * 16.0 + 8.0, Math.max(8.0, Math.sqrt(sq / mass) * 16.0), mass / total, here * 2.0 > mass && changed + old > 0, minutes,
            changed, seen, old, mobs, grown, in(this.plantSum, near), this.traces((cz + r) * wide + cx + r));
    }
}
