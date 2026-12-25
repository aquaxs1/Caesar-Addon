package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The arithmetic behind {@link BaseRadarModule}: where, in all the chunks seen so far, does somebody live?
 *
 * Around every player the server keeps two squares: chunks up to the simulation distance are at work (plants grow, mobs move), chunks up to two more than
 * the view distance are loaded. Every place in reach is tried as the middle of such squares. For each one it is worked out how much better the
 * chunks fit somebody being there than nobody being there: many changed chunks inside and none outside, mobs older than your visit inside and new ones outside,
 * plants that had time to grow inside and wild ones outside. How often each sign shows up without any reason is not assumed but taken from the chunks
 * around, so a server where a sign means nothing takes away its weight by itself. The result is an honest chance: all places compete with each other and with "nobody here".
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
    }

    /**
     * A place where somebody probably lives. x, z: the middle in blocks, off: how far the real middle may be away, chance: 0 to 1,
     * online: somebody is there now, minutes: how long at least, grown: how long the plants around had company, 0 when they do not say.
     */
    record Area(double x, double z, double off, double chance, boolean online, double minutes, int changed, int seen, int old, int mobs, double grown, int plants, double trace) {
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

    private static final int MAX = 8192;
    private static final Beta CHANGED_IN = new Beta(0.7, 1.2), CHANGED_OUT = new Beta(0.4, 60.0), OLD_IN = new Beta(12.0, 1.0), OLD_OUT = new Beta(0.5, 12.0);

    private final int sim, load;
    private int x0, z0, w, h;
    private int[] changedSum, seenSum, oldSum, mobSum, plantSum;
    private double[][] clockSum;
    private double[] traceMap, hintMap;
    private int allChanged, allSeen, allOld, allMobs;

    /** sim, view: simulation and view distance of the server, in chunks. */
    RadarField(int sim, int view) {
        this.sim = Math.max(2, sim);
        this.load = Math.max(this.sim + 1, view + 2);
    }

    /** Chance of k out of n when the rate itself is unknown and follows a beta distribution, as a logarithm. */
    private static final class Beta {
        private final double[] a = new double[MAX], b = new double[MAX], ab = new double[MAX];

        Beta(double alpha, double beta) {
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

    /** The best places, the likeliest first. Each one is taken out before the next is looked for, so one base shows up once. */
    List<Area> find(Collection<Cell> cells, double least, int most) {
        List<Area> out = new ArrayList<>();
        List<Cell> left = new ArrayList<>(cells);
        while (out.size() < most && !left.isEmpty()) {
            double[] wild = wild(left, null, 0);
            Area best = this.best(left, wild);
            if (best != null) {
                // the first round took the plants of the base itself for wild ones; now that it is known, leave them out
                best = this.best(left, wild(left, best, this.sim));
            }
            if (best == null || best.chance < least) {
                break;
            }
            out.add(best);
            int cx = (int) Math.floor(best.x / 16.0), cz = (int) Math.floor(best.z / 16.0);
            left.removeIf(c -> Math.max(Math.abs(c.cx - cx), Math.abs(c.cz - cz)) <= this.load + 1);
        }
        return out;
    }

    /** How long the chunks out there were in use, learned from their own plants (expectation maximisation). */
    private static double[] wild(List<Cell> cells, Area without, int radius) {
        double[] share = new double[T], next = new double[T];
        double total = 0.0;
        for (double v : WILD) {
            total += v;
        }
        for (int t = 0; t < T; t++) {
            share[t] = WILD[t] / total;
        }
        int cx = without == null ? 0 : (int) Math.floor(without.x / 16.0), cz = without == null ? 0 : (int) Math.floor(without.z / 16.0);
        double[] p = new double[T];
        for (int round = 0; round < 8; round++) {
            System.arraycopy(WILD, 0, next, 0, T);
            double sum = total;
            for (Cell c : cells) {
                if (c.clock == null || without != null && Math.max(Math.abs(c.cx - cx), Math.abs(c.cz - cz)) <= radius) {
                    continue;
                }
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
        this.traceMap = new double[size];
        this.hintMap = new double[size];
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
            this.traceMap[i] += c.trace;
            this.hintMap[i] += c.hint;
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

    private double traces(int cx, int cz) {
        double sum = 0.0, hints = 0.0;
        for (int dx = 1 - REACH.length; dx < REACH.length; dx++) {
            for (int dz = 1 - REACH.length; dz < REACH.length; dz++) {
                int x = cx + dx, z = cz + dz;
                if (x >= 0 && z >= 0 && x < this.w && z < this.h) {
                    double reach = REACH[Math.max(Math.abs(dx), Math.abs(dz))];
                    sum += this.traceMap[this.index(x + 1, z + 1)] * reach;
                    hints += this.hintMap[this.index(x + 1, z + 1)] * reach;
                }
            }
        }
        return Math.min(MAX_TRACE, sum) + Math.min(MAX_HINT, hints);
    }

    private Area best(List<Cell> cells, double[] wild) {
        this.lay(cells, wild);
        int r = this.load, wide = this.w + 2 * r, high = this.h + 2 * r;
        double[] online = new double[wide * high], lived = new double[wide * high];
        double total = 1.0, top = 0.0;
        int at = -1;
        for (int z = 0; z < high; z++) {
            for (int x = 0; x < wide; x++) {
                int cx = x - r, cz = z - r, i = z * wide + x;
                double trace = this.traces(cx, cz);
                int[] near = this.square(cx, cz, this.sim), far = this.square(cx, cz, this.load);
                double now = 0.0, before = 0.0;
                for (int t = 0; t < T; t++) {
                    // a few minutes of growth only mean that somebody passed by some day: that may speak against a longer stay, but not for anybody being here now
                    double sum = in(this.clockSum[t], near), fit = Math.exp(TRUST * (t < LIVED ? Math.min(0.0, sum) : sum));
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
        double grown = 0.0, most = 0.5;
        for (int t = LIVED; t < T; t++) {
            most = Math.max(most, in(this.clockSum[t], near));
        }
        for (int t = LIVED; t < T && grown == 0.0 && most > 0.5; t++) {
            if (in(this.clockSum[t], near) >= most - Math.max(2.0, 0.1 * most)) {
                grown = GrowthClock.MINUTES[t];
            }
        }
        return new Area((this.x0 + sx - r) * 16.0 + 8.0, (this.z0 + sz - r) * 16.0 + 8.0, Math.max(8.0, Math.sqrt(sq / mass) * 16.0), mass / total, here * 2.0 > mass, minutes,
            in(this.changedSum, near), in(this.seenSum, near), in(this.oldSum, far), in(this.mobSum, far), grown, in(this.plantSum, near), this.traces(cx, cz));
    }
}
