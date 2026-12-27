package net.caesar.addon.advanced.modules;

import java.util.Arrays;

/**
 * Plants as clocks, for {@link BaseRadarModule}. They only grow while a player is close (simulation distance), so they tell how long
 * a chunk was in use in total, even when nobody is online now.
 *
 * The numbers are those of the game: every block is picked for a random tick with 3/4096 per game tick, once in 68.3 seconds. Sugar cane and cactus
 * age by one each time and grow at 16, kelp grows with 14 %, cave and nether vines with 10 %, cocoa with 20 %, cut off leaves are gone at the first one.
 * The world generator plants with known odds: kelp of age 20 to 23 and 2 to 11 blocks high, cane of age 0 and 2 to 4 high (61, 28, 11 %), cactus of age 0
 * and 1 to 3 high, cocoa of age 0 to 2, cave vines 23 to 25, nether vines 17 to 25.
 * From both follows how likely each plant looks the way it does after each of the {@link #MINUTES}.
 *
 * Some servers do not tell the age of plants: all kelp comes with age 0, all leaves as cut off ones. Taken at their word every wood would be untouched land. There
 * only the height of the plants counts, which nobody can make up without moving blocks.
 */
final class GrowthClock {
    /** The times that are compared; the first one stands for "never used". */
    static final double[] MINUTES = {0.5, 3.0, 10.0, 30.0, 60.0, 120.0, 300.0};
    static final int N = MINUTES.length;
    private static final double TICK_SECONDS = 4096.0 / 3.0 / 20.0;
    /** Share of plants that follow no rule: planted, harvested or altered by the server. */
    private static final double ODD = 0.05;
    /** One plant never says more than this many plants of its kind in a chunk together: they share the same weather. */
    private static final int MAX_PLANTS = 12;
    private static final double[] LOW = {11.0 / 18.0, 5.0 / 18.0, 2.0 / 18.0};
    /** So many leaves or kelp plants show whether the ages of a chunk can be true. Of the leaves of a wood hardly any are cut off, all of them never. */
    private static final int LEAVES_TELL = 8, KELP_TELLS = 3;

    /** Chance for exactly n random events of the given chance per random tick: [time][n], the last n stands for "or more". */
    private static final double[][] CANE = poisson(1.0, 17), KELP = poisson(0.14, 6), VINE = poisson(0.1, 10), COCOA = poisson(0.2, 3);
    private static final double[] LEAVES = new double[N];

    static {
        for (int t = 0; t < N; t++) {
            LEAVES[t] = Math.exp(-MINUTES[t] * 60.0 / TICK_SECONDS);
        }
    }

    private final RadarStates states;
    /** Per kind of plant: log likelihood of all of them together for each time, and how many there are. */
    private final double[][] sums = new double[16][N];
    private final int[] count = new int[16];
    private final double[] now = new double[N];
    /** The plants of the chunk: kind, age + 1 and place. */
    private int[] plants = new int[256];

    /** Set before reading: this server does not tell ages. */
    boolean noAges;
    /** After reading: 1 when the ages in this chunk look real, -1 when they cannot be, 0 when nothing in it tells. */
    int ages;

    GrowthClock(RadarStates states) {
        this.states = states;
    }

    private static double[][] poisson(double chance, int size) {
        double[][] out = new double[N][size];
        for (int t = 0; t < N; t++) {
            double mean = MINUTES[t] * 60.0 / TICK_SECONDS * chance, p = Math.exp(-mean), rest = 1.0;
            for (int n = 0; n < size - 1; n++) {
                out[t][n] = p;
                rest -= p;
                p *= mean / (n + 1);
            }
            out[t][size - 1] = Math.max(0.0, rest);
        }
        return out;
    }

    /** Log likelihood of what grows in this chunk for each time, relative to the best one, or null when nothing in it tells the time. */
    float[] read(ChunkPrint chunk) {
        for (double[] sum : this.sums) {
            Arrays.fill(sum, 0.0);
        }
        Arrays.fill(this.count, 0);
        int leaves = 0, living = 0, heads = 0, oldest = -1, youngest = 99, n = 0;
        for (int s = 0; s < chunk.sections(); s++) {
            int[] palette = chunk.palette(s);
            if (palette != null && !this.grows(palette)) {
                continue;
            }
            short[] cells = chunk.cells(s);
            for (int i = 0; i < cells.length; i++) {
                int v = cells[i] & 0xFFFF, id = palette == null ? v : v < palette.length ? palette[v] : -1;
                byte kind = this.states.kind(id);
                if (kind <= RadarStates.KELP_PLANT && kind != RadarStates.KELP) {
                    continue;
                }
                if (kind == RadarStates.DYING_LEAVES) {
                    leaves++;
                    continue;
                }
                if (kind == RadarStates.LEAVES) {
                    living++;
                    continue;
                }
                int age = this.states.age(id);
                if (kind == RadarStates.KELP) {
                    heads++;
                    oldest = Math.max(oldest, age);
                    youngest = Math.min(youngest, age);
                }
                if (n == this.plants.length) {
                    this.plants = Arrays.copyOf(this.plants, n * 2);
                }
                this.plants[n++] = kind << 24 | age + 1 << 17 | s << 12 | i;
            }
        }
        boolean madeUp = leaves >= LEAVES_TELL && leaves > living || heads >= KELP_TELLS && oldest == youngest && oldest < 20;
        this.ages = madeUp ? -1 : living >= LEAVES_TELL || oldest >= 20 ? 1 : 0;
        boolean blind = this.noAges || madeUp;
        for (int k = 0; k < n; k++) {
            int plant = this.plants[k], kind = plant >> 24;
            if (this.plant(chunk, (byte) kind, blind ? -1 : (plant >> 17 & 127) - 1, plant & 15, plant >> 8 & 0x1FF, plant >> 4 & 15)) {
                this.add(kind);
            }
        }
        if (leaves > 0 && !blind) {
            for (int t = 0; t < N; t++) {
                this.now[t] = Math.pow(LEAVES[t], Math.min(leaves, 4));
            }
            this.add(RadarStates.DYING_LEAVES);
        }
        double[] all = new double[N];
        int kinds = 0;
        for (int k = 0; k < this.count.length; k++) {
            if (this.count[k] > 0) {
                kinds++;
                // all of them are looked at (the first ones found would be the shortest), but many of a kind do not count for more than some
                double part = Math.min(1.0, (double) MAX_PLANTS / this.count[k]);
                for (int t = 0; t < N; t++) {
                    all[t] += this.sums[k][t] * part;
                }
            }
        }
        if (kinds == 0) {
            return null;
        }
        double best = Double.NEGATIVE_INFINITY;
        for (double v : all) {
            best = Math.max(best, v);
        }
        float[] out = new float[N];
        for (int t = 0; t < N; t++) {
            out[t] = (float) (all[t] - best);
        }
        return out;
    }

    private boolean grows(int[] palette) {
        for (int id : palette) {
            byte kind = this.states.kind(id);
            if (kind == RadarStates.KELP || kind > RadarStates.KELP_PLANT && kind != RadarStates.LEAVES) {
                return true;
            }
        }
        return false;
    }

    private void add(int kind) {
        this.count[kind]++;
        double mean = 0.0;
        for (double p : this.now) {
            mean += p / N;
        }
        for (int t = 0; t < N; t++) {
            this.sums[kind][t] += Math.log((1.0 - ODD) * this.now[t] + ODD * mean + 1.0E-12);
        }
    }

    /** Puts the likelihood of one plant into {@link #now}; false when it tells nothing. age: -1 when nobody knows it. */
    private boolean plant(ChunkPrint chunk, byte kind, int age, int x, int y, int z) {
        return switch (kind) {
            case RadarStates.KELP -> this.kelp(chunk, age, x, y, z);
            case RadarStates.CANE -> this.kind(chunk, x, y + 1, z) == RadarStates.AIR && this.cane(height(chunk, kind, x, y, z), age);
            case RadarStates.CACTUS -> this.cactus(this.kind(chunk, x, y + 1, z), height(chunk, kind, x, y, z), age);
            case RadarStates.COCOA -> this.head(COCOA, 0, 2, 2, age);
            case RadarStates.CAVE_VINES -> this.kind(chunk, x, y - 1, z) == RadarStates.AIR && this.head(VINE, 23, 25, 25, age);
            case RadarStates.WEEPING_VINES -> this.kind(chunk, x, y - 1, z) == RadarStates.AIR && this.head(VINE, 17, 25, 25, age);
            case RadarStates.TWISTING_VINES -> this.kind(chunk, x, y + 1, z) == RadarStates.AIR && this.head(VINE, 17, 25, 25, age);
            default -> false;
        };
    }

    private byte kind(ChunkPrint chunk, int x, int y, int z) {
        int id = chunk.state(x, y, z);
        return id < 0 ? RadarStates.OTHER : this.states.kind(id);
    }

    private int height(ChunkPrint chunk, byte kind, int x, int y, int z) {
        int h = 1;
        while (h < 40 && this.kind(chunk, x, y - h, z) == kind) {
            h++;
        }
        return h;
    }

    /** A top with water above goes on growing; at the surface it stops, then only an age no natural kelp has says something. Below 20 it was planted, only its height counts. */
    private boolean kelp(ChunkPrint chunk, int age, int x, int y, int z) {
        boolean free = this.kind(chunk, x, y + 1, z) == RadarStates.WATER;
        if (!free) {
            if (age < 24) {
                return false;
            }
            for (int t = 0; t < N; t++) {
                this.now[t] = 0.34 * (1.0 - KELP[t][0]);
            }
            return true;
        }
        int high = 1;
        while (high < 60 && this.kind(chunk, x, y - high, z) == RadarStates.KELP_PLANT) {
            high++;
        }
        boolean known = age >= 20;
        for (int t = 0; t < N; t++) {
            double p = 0.0;
            for (int from = 20; from <= 23; from++) {
                for (int grown = 0; grown <= 25 - from; grown++) {
                    int natural = high - grown;
                    if (known && from + grown != age || natural < 2 || natural > 11) {
                        continue;
                    }
                    p += 0.25 * 0.1 * (from + grown == 25 ? more(KELP[t], grown) : KELP[t][grown]);
                }
            }
            this.now[t] = p;
        }
        return true;
    }

    private static double more(double[] chances, int n) {
        double p = 0.0;
        for (int i = n; i < chances.length; i++) {
            p += chances[i];
        }
        return p;
    }

    private boolean cane(int high, int age) {
        if (high < 2 || high > 4 || high > 2 && age > 0) {
            return false; // cut or planted
        }
        for (int t = 0; t < N; t++) {
            this.now[t] = high == 2 ? LOW[0] * (age < 0 ? 1.0 - CANE[t][16] : CANE[t][Math.min(15, age)]) : high == 3 ? LOW[1] + LOW[0] * CANE[t][16] : LOW[2];
        }
        return high < 4;
    }

    /** The lowest of 1 to 3 blocks is the most common one here as well; a flower on top ends all growth. */
    private boolean cactus(byte above, int high, int age) {
        if (above == RadarStates.CACTUS_FLOWER) {
            if (age != 9) {
                return false;
            }
            for (int t = 0; t < N; t++) {
                this.now[t] = 0.1 * more(CANE[t], 9);
            }
            return true;
        }
        if (above != RadarStates.AIR || high > 3) {
            return false;
        }
        for (int t = 0; t < N; t++) {
            double mean = MINUTES[t] * 60.0 / TICK_SECONDS, p = 0.0;
            for (int from = 1; from <= high; from++) {
                // 16 random ticks per block; at full height it stops at age 15
                int ticks = (high - from) * 16 + Math.max(0, Math.min(15, age));
                p += LOW[from - 1] * (age < 0 ? tail(mean, ticks) - (high == 3 ? 0.0 : tail(mean, ticks + 16)) : high == 3 && age >= 15 ? tail(mean, ticks) : exactly(mean, ticks));
            }
            this.now[t] = p;
        }
        return true;
    }

    private static double exactly(double mean, int n) {
        double log = -mean + n * Math.log(mean);
        for (int i = 2; i <= n; i++) {
            log -= Math.log(i);
        }
        return Math.exp(log);
    }

    private static double tail(double mean, int n) {
        double p = 1.0;
        for (int i = 0; i < n; i++) {
            p -= exactly(mean, i);
        }
        return Math.max(0.0, p);
    }

    /** Plants that start with an age between low and high and stop growing at last. */
    private boolean head(double[][] chances, int low, int high, int last, int age) {
        if (age < low) {
            return false;
        }
        for (int t = 0; t < N; t++) {
            double p = 0.0;
            for (int from = low; from <= Math.min(high, age); from++) {
                int grown = age - from;
                p += age == last ? more(chances[t], grown) : grown < chances[t].length - 1 ? chances[t][grown] : 0.0;
            }
            this.now[t] = p / (high - low + 1);
        }
        return true;
    }
}
