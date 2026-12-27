package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds the tunnels people dug, in whatever direction they run. Who digs a 3x3 tunnel seldom looks exactly along an axis: many of them cross the blocks at an angle, and
 * bend a little on the way. So nothing here is tied to the axes. From an open block on, the longest free line gives the direction, then the middle of the tunnel is
 * followed step by step, and in the end the whole way is judged: a dug tunnel has upright walls and keeps its width, floor and ceiling, a cave does not.
 *
 * Knows only plain cells and none of the game's classes, so recorded worlds can be searched in a test. Used by {@link TunnelMap}.
 */
final class TunnelTrace {
    /** CHAMBER: walls of trial chambers and strongholds. RAIL: open, with a rail in it. */
    static final byte OTHER = 0, SOLID = 1, OPEN = 2, HIDDEN = 3, MINESHAFT = 4, CHAMBER = 5, LIQUID = 6, RAIL = 7;

    interface Ground {
        byte at(int x, int y, int z);
    }

    /** The middle of a tunnel, one point per block of way. y: height of the lowest open blocks. */
    record Line(double[] x, double[] z, int y, int width, int height) {
        int length() {
            return this.x.length;
        }

        int cellX(int i) {
            return (int) Math.floor(this.x[i]);
        }

        int cellZ(int i) {
            return (int) Math.floor(this.z[i]);
        }

        /** Runs along an axis from end to end. */
        boolean straight() {
            int last = this.x.length - 1;
            return Math.min(Math.abs(this.x[last] - this.x[0]), Math.abs(this.z[last] - this.z[0])) < Math.max(1.0, 0.05 * last);
        }
    }

    /** Longest way followed from the first block on, in each direction. */
    private static final int MAX_WAY = 160;
    static final int MAX_HEIGHT = 5;
    private static final double MAX_WIDTH = 5.6, STEP = 0.5;
    /** Directions tried for the first look, over the full circle. */
    private static final int LOOKS = 32;
    private static final double[] COS = new double[LOOKS], SIN = new double[LOOKS];
    /** How far a bend may turn from one block to the next, in the order in which it is tried (degrees). */
    private static final double[] BENDS = {0, 5, -5, 10, -10, 18, -18, 28, -28, 40, -40};
    /** A dug tunnel is this regular at least (1: every block as it should be). */
    private static final double MIN_QUALITY = 0.6;

    static {
        for (int i = 0; i < LOOKS; i++) {
            COS[i] = Math.cos(Math.PI * 2.0 * i / LOOKS);
            SIN[i] = Math.sin(Math.PI * 2.0 * i / LOOKS);
        }
    }

    private final Ground ground;
    private int y;
    private boolean tall;

    TunnelTrace(Ground ground) {
        this.ground = ground;
    }

    private boolean open(int x, int y, int z) {
        byte k = this.ground.at(x, y, z);
        return k == OPEN || k == RAIL;
    }

    private boolean closed(int x, int y, int z) {
        byte k = this.ground.at(x, y, z);
        return k != OPEN && k != HIDDEN && k != RAIL;
    }

    private boolean footing(int x, int y, int z) {
        byte k = this.ground.at(x, y, z);
        return k != OPEN && k != HIDDEN && k != LIQUID && k != RAIL;
    }

    /** Open from its floor up to its ceiling and closed there, like every column of a clean tunnel. */
    private boolean exact(int x, int z, int floor, int top) {
        if (!this.footing(x, floor - 1, z) || !this.closed(x, top, z)) {
            return false;
        }
        for (int v = floor; v < top; v++) {
            if (!this.open(x, v, z)) {
                return false;
            }
        }
        return true;
    }

    /** A player fits in there (or could, once the ceiling of a 1x1 tunnel is gone). */
    private boolean free(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        return this.open(bx, this.y, bz) && (!this.tall || this.open(bx, this.y + 1, bz));
    }

    /** Free way from a point on, at most this far. */
    private double ray(double x, double z, double dx, double dz, double most) {
        double way = STEP;
        while (way <= most && this.free(x + dx * way, z + dz * way)) {
            way += STEP;
        }
        return way - STEP;
    }

    /** The tunnels that pass through this chunk, between two heights. */
    List<Line> scan(int cx, int cz, int minY, int maxY, int minLength) {
        List<Line> out = new ArrayList<>();
        BitSet done = new BitSet((maxY - minY) * 256);
        int x0 = cx << 4, z0 = cz << 4;
        for (int h = minY; h < maxY; h++) {
            for (int i = 0; i < 256; i++) {
                int x = x0 + (i & 15), z = z0 + (i >> 4);
                if (!this.open(x, h, z) || !this.footing(x, h - 1, z) || done.get(h - minY << 8 | i)) {
                    continue;
                }
                Line line = this.from(x, h, z, minLength);
                if (line == null) {
                    continue;
                }
                out.add(line);
                // everything in it belongs to this one, also what lies a block higher or lower
                for (int n = 0; n < line.length(); n++) {
                    int px = line.cellX(n), pz = line.cellZ(n), r = line.width / 2 + 1;
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (px + dx >> 4 == cx && pz + dz >> 4 == cz) {
                                for (int v = Math.max(minY, line.y - 1); v < Math.min(maxY, line.y + line.height); v++) {
                                    done.set(v - minY << 8 | (pz + dz & 15) << 4 | px + dx & 15);
                                }
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    /** The tunnel whose middle is at this block, or null. */
    Line from(int bx, int by, int bz, int minLength) {
        int up = 1;
        while (up <= MAX_HEIGHT && this.open(bx, by + up, bz)) {
            up++;
        }
        if (up > MAX_HEIGHT) {
            return null;
        }
        // in a cave the next column already ends higher or lower
        for (int i = 0; i < 4; i++) {
            int nx = bx + (i == 0 ? 1 : i == 1 ? -1 : 0), nz = bz + (i == 2 ? 1 : i == 3 ? -1 : 0);
            if (this.open(nx, by, nz) && !this.exact(nx, nz, by, by + up)) {
                return null;
            }
        }
        this.y = by;
        this.tall = up > 1;
        double x = bx + 0.5, z = bz + 0.5;
        // in a room or a wide cave there is nothing to follow
        double e = this.ray(x, z, 1, 0, 7), w = this.ray(x, z, -1, 0, 7), s = this.ray(x, z, 0, 1, 7), n = this.ray(x, z, 0, -1, 7);
        if (e + w > 8.0 && s + n > 8.0) {
            return null;
        }
        double[] rays = new double[LOOKS];
        int best = -1;
        double most = 0.0;
        for (int i = 0; i < LOOKS; i++) {
            rays[i] = this.ray(x, z, COS[i], SIN[i], 12);
            if (i >= LOOKS / 2) {
                double both = rays[i] + rays[i - LOOKS / 2];
                if (both > most) {
                    most = both;
                    best = i;
                }
            }
        }
        if (most < Math.min(8, minLength - 1)) {
            return null;
        }
        double left = this.ray(x, z, SIN[best], -COS[best], 6), right = this.ray(x, z, -SIN[best], COS[best], 6);
        if (left + right > MAX_WIDTH || Math.abs(left - right) > 1.0) {
            return null; // too wide, or not its middle
        }
        // the exact direction: the one with the longest free line
        double angle = Math.PI * 2.0 * best / LOOKS, exact = angle;
        for (int i = -4; i <= 4; i++) {
            double a = angle + Math.toRadians(1.5 * i), c = Math.cos(a), d = Math.sin(a), both = this.ray(x, z, c, d, 24) + this.ray(x, z, -c, -d, 24) - Math.abs(i) * 0.01;
            if (both > most) {
                most = both;
                exact = a;
            }
        }
        Way ahead = new Way(MAX_WAY), back = new Way(MAX_WAY), all = new Way(2 * MAX_WAY + 1);
        this.follow(ahead, x, z, exact);
        this.follow(back, x, z, exact + Math.PI);
        for (int i = back.n - 1; i >= 0; i--) {
            all.copy(back, i);
        }
        all.look(x, z, Double.NaN);
        for (int i = 0; i < ahead.n; i++) {
            all.copy(ahead, i);
        }
        return all.judge(minLength);
    }

    /** The way on from a place in a tunnel, at most this many blocks, without judging it. dx, dz: direction, any length. */
    Line ahead(double x, int y, double z, double dx, double dz, boolean tall, int most) {
        this.y = y;
        this.tall = tall;
        Way way = new Way(most);
        if (this.free(x, z)) {
            this.follow(way, x, z, Math.atan2(dz, dx));
        }
        return new Line(Arrays.copyOf(way.x, way.n), Arrays.copyOf(way.z, way.n), y, 1, tall ? 2 : 1);
    }

    /** Goes along the middle of the tunnel until it ends, opens into a cave or gets lost. */
    private void follow(Way way, double x, double z, double angle) {
        int odd = 0;
        while (way.n < way.x.length) {
            double next = Double.NaN;
            for (double bend : BENDS) {
                double a = angle + Math.toRadians(bend);
                if (this.ray(x, z, Math.cos(a), Math.sin(a), 2.5) >= 2.5) {
                    next = a;
                    break;
                }
            }
            if (Double.isNaN(next)) {
                // its last block
                if (this.ray(x, z, Math.cos(angle), Math.sin(angle), 1.0) < 1.0) {
                    return;
                }
                next = angle;
            }
            double c = Math.cos(next), d = Math.sin(next);
            x += c;
            z += d;
            double left = this.ray(x, z, d, -c, 6), right = this.ray(x, z, -d, c, 6), shift = Math.max(-0.4, Math.min(0.4, (right - left) * 0.5));
            if (left + right <= MAX_WIDTH + 1.0 && this.free(x - d * shift, z + c * shift)) {
                x -= d * shift;
                z += c * shift;
            }
            odd = way.look(x, z, left + right) ? 0 : odd + 1;
            if (odd > 6) {
                return;
            }
            // where it went over the last blocks tells the direction better than one step
            int from = way.n - 9;
            angle = from < 0 ? next : Math.atan2(z - way.z[from], x - way.x[from]);
        }
    }

    /** A way while it is followed: its points and what is around each of them. */
    private final class Way {
        private final double[] x, z, wide;
        private final int[] floor, top;
        private int n;

        Way(int size) {
            this.x = new double[size];
            this.z = new double[size];
            this.wide = new double[size];
            this.floor = new int[size];
            this.top = new int[size];
        }

        /** Adds a point. False where it does not look like a tunnel. */
        boolean look(double px, double pz, double width) {
            int bx = (int) Math.floor(px), bz = (int) Math.floor(pz), y = TunnelTrace.this.y, low = y, high = y + 1;
            while (low > y - 3 && TunnelTrace.this.open(bx, low - 1, bz)) {
                low--;
            }
            while (high <= y + MAX_HEIGHT && TunnelTrace.this.open(bx, high, bz)) {
                high++;
            }
            this.x[this.n] = px;
            this.z[this.n] = pz;
            this.wide[this.n] = width;
            this.floor[this.n] = TunnelTrace.this.closed(bx, low - 1, bz) ? low : Integer.MIN_VALUE;
            this.top[this.n] = TunnelTrace.this.closed(bx, high, bz) ? high : Integer.MIN_VALUE;
            this.n++;
            return low >= y - 1 && high <= y + MAX_HEIGHT && !(width > MAX_WIDTH);
        }

        void copy(Way from, int i) {
            this.x[this.n] = from.x[i];
            this.z[this.n] = from.z[i];
            this.wide[this.n] = from.wide[i];
            this.floor[this.n] = from.floor[i];
            this.top[this.n] = from.top[i];
            this.n++;
        }

        /** The tunnel in it, without what is no tunnel at both ends; null when there is none. */
        Line judge(int minLength) {
            if (this.n < minLength) {
                return null;
            }
            double width = median(this.wide, this.n);
            int top = common(this.top, this.n), floor = common(this.floor, this.n);
            if (top == Integer.MIN_VALUE || floor == Integer.MIN_VALUE || width > MAX_WIDTH || width >= 1.0 && top - floor < 2) {
                return null;
            }
            // the best stretch: a good block counts one, any other takes some of that away again
            int from = 0, start = 0, end = -1;
            double sum = 0.0, best = 0.0;
            for (int i = 0; i < this.n; i++) {
                boolean good = this.top[i] == top && Math.abs(this.floor[i] - floor) <= 1 && !(Math.abs(this.wide[i] - width) > 1.0);
                sum += good ? 1.0 : -2.0;
                if (sum <= 0.0) {
                    sum = 0.0;
                    from = i + 1;
                } else if (sum > best) {
                    best = sum;
                    start = from;
                    end = i;
                }
            }
            int length = end - start + 1;
            if (length < minLength || !this.ownWork(start, end)) {
                return null;
            }
            Line line = new Line(Arrays.copyOfRange(this.x, start, end + 1), Arrays.copyOfRange(this.z, start, end + 1), floor, (int) Math.max(1, Math.round(width + 0.5)), top - floor);
            double quality = this.quality(start, end, floor, top, width, line.straight());
            // the shorter, the cleaner it has to be; slanted caves are more frequent than straight ones
            return quality < MIN_QUALITY || quality * length < minLength * (line.straight() ? 0.9 : 1.25) ? null : line;
        }

        /** A rail at this point of the way, in the middle or a block beside it. */
        private boolean rail(int i) {
            int a = Math.max(0, i - 2), b = Math.min(this.n - 1, i + 2);
            double dx = this.x[b] - this.x[a], dz = this.z[b] - this.z[a], way = Math.max(0.01, Math.hypot(dx, dz));
            for (int side = -1; side <= 1; side++) {
                if (TunnelTrace.this.ground.at((int) Math.floor(this.x[i] - dz / way * side), TunnelTrace.this.y, (int) Math.floor(this.z[i] + dx / way * side)) == RAIL) {
                    return true;
                }
            }
            return false;
        }

        /** How regular it is, 0 to 1: columns with the right floor and ceiling, upright walls, a steady width and a middle that does not swing about. */
        private double quality(int start, int end, int floor, int top, double width, boolean straight) {
            Set<Long> seen = new HashSet<>();
            int exact = 0, walls = 0, upright = 0, length = end - start + 1;
            double uneven = 0.0, swing = 0.0;
            for (int i = start; i <= end; i++) {
                int a = Math.max(start, i - 5), b = Math.min(end, i + 5);
                double dx = this.x[b] - this.x[a], dz = this.z[b] - this.z[a], way = Math.max(0.01, Math.hypot(dx, dz));
                swing += Math.min(1.0, Math.abs((this.x[i] - this.x[a]) * dz - (this.z[i] - this.z[a]) * dx) / way);
                dx /= way;
                dz /= way;
                double left = TunnelTrace.this.ray(this.x[i], this.z[i], dz, -dx, 6), right = TunnelTrace.this.ray(this.x[i], this.z[i], -dz, dx, 6);
                for (double s = -left; s <= right; s += STEP) {
                    int bx = (int) Math.floor(this.x[i] - dz * s), bz = (int) Math.floor(this.z[i] + dx * s);
                    if (seen.add((long) bx << 32 | bz & 0xFFFFFFFFL) && TunnelTrace.this.exact(bx, bz, floor, top)) {
                        exact++;
                    }
                }
                for (int side = -1; side <= 1; side += 2) {
                    double s = side < 0 ? -left - STEP : right + STEP;
                    int bx = (int) Math.floor(this.x[i] - dz * s), bz = (int) Math.floor(this.z[i] + dx * s), v = floor;
                    while (v < top && TunnelTrace.this.closed(bx, v, bz)) {
                        v++;
                    }
                    walls++;
                    upright += v == top ? 1 : 0;
                }
                uneven += Math.min(2.0, Math.abs(left + right - width));
            }
            // the blocks along a slanted tunnel stand out and back by nature
            double steady = Math.max(0.0, 1.0 - 0.6 * Math.max(0.0, uneven / length - (straight ? 0.0 : 0.4)));
            return (double) exact / seen.size() * upright / walls * steady * Math.min(1.0, 0.35 * length / Math.max(0.01, swing));
        }

        /** No corridor of a mineshaft (wood, or rails with gaps) and no hallway of a trial chamber or stronghold. */
        private boolean ownWork(int start, int end) {
            int length = end - start + 1, wood = 0, chamber = 0, rails = 0;
            for (int i = Math.max(0, start - 3); i <= Math.min(this.n - 1, end + 3); i++) {
                int bx = (int) Math.floor(this.x[i]), bz = (int) Math.floor(this.z[i]);
                boolean w = false, c = false;
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        for (int v = -1; v <= 3; v++) {
                            byte k = TunnelTrace.this.ground.at(bx + dx, TunnelTrace.this.y + v, bz + dz);
                            w |= k == MINESHAFT;
                            c |= k == CHAMBER;
                        }
                    }
                }
                wood += w ? 1 : 0;
                chamber += c ? 1 : 0;
                rails += i >= start && i <= end && this.rail(i) ? 1 : 0;
            }
            // tracks people lay have no gaps
            return wood < Math.max(3.0, 0.2 * length) && chamber < 0.4 * length && (rails < 2 || rails > 0.93 * length);
        }
    }

    private static double median(double[] values, int n) {
        double[] v = new double[n];
        int m = 0;
        for (int i = 0; i < n; i++) {
            if (!Double.isNaN(values[i])) {
                v[m++] = values[i];
            }
        }
        Arrays.sort(v, 0, m);
        return m == 0 ? 0.0 : v[m / 2];
    }

    /** The value that comes up most often. */
    private static int common(int[] values, int n) {
        int[] v = Arrays.copyOf(values, n);
        Arrays.sort(v);
        int best = Integer.MIN_VALUE, most = 0;
        for (int i = 0, run = 0; i < n; i++) {
            run = i > 0 && v[i] == v[i - 1] ? run + 1 : 1;
            if (run > most && v[i] != Integer.MIN_VALUE) {
                most = run;
                best = v[i];
            }
        }
        return best;
    }
}
