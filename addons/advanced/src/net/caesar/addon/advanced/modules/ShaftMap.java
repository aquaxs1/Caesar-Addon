package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Narrow, deep holes that are open to the sky, for {@link RadarCore}. A server that covers up the ground sends them from far away all the same, and as soon as you pass close by
 * also what lies open at the bottom. So each of them is a window into the ground.
 *
 * Players dig them to get down to a base or a mine, nature hardly ever makes one: in 41,506 chunks of untouched land there were 26, in as many chunks of a server where such
 * a recording was made about 270.
 */
final class ShaftMap {
    /** A hole counts when it is this deep, its floor has no more blocks than this and lies at or below this height. */
    private static final int DEEP = 25, WIDE = 4, LOW = 20;
    /** This close beside a shaft the server has shown all of it, however high above the ground you are. */
    static final double REACH = 16.0;
    /** The same shaft, though another part of its floor was seen first. */
    private static final int SAME = 3;
    /** Nothing is known about the ground there. */
    private static final int UNKNOWN = Integer.MIN_VALUE;
    /** A section one can look all the way through. */
    private static final long[] OPEN = new long[64];

    static {
        Arrays.fill(OPEN, -1L);
    }

    /** x, z: its floor, top: height of the ground around it, bottom: height of its lowest block of air or water. */
    record Shaft(int x, int z, int top, int bottom) {
        double away(double px, double pz) {
            return Math.hypot(this.x + 0.5 - px, this.z + 0.5 - pz);
        }
    }

    /** One chunk. Heights count from the bottom of the world here. */
    private static final class Ground {
        final int cx, cz;
        /** For each section a bit per block one can look through. null: there is none, {@link #OPEN}: all are. */
        final long[][] open;
        /** Highest block of each column that blocks the view down from the sky, -1 without one. */
        final short[] floor = new short[256];
        /** Its shafts have to be looked for again. */
        boolean stale;
        List<Shaft> shafts = List.of();

        Ground(int cx, int cz, int sections) {
            this.cx = cx;
            this.cz = cz;
            this.open = new long[sections][];
        }

        /** The first block at or below this height that blocks the view. */
        short fall(int column, int y) {
            while (y >= 0) {
                long[] section = this.open[y >> 4];
                if (section == OPEN) {
                    y = (y & ~15) - 1;
                } else if (section == null || (section[(y & 15) << 2 | column >> 6] >>> (column & 63) & 1L) == 0L) {
                    return (short) y;
                } else {
                    y--;
                }
            }
            return -1;
        }

        void set(int place, boolean clear) {
            int s = place >> 12, bit = place & 4095;
            long[] section = this.open[s];
            if (section == (clear ? OPEN : null)) {
                return;
            }
            if (section == null || section == OPEN) {
                this.open[s] = section = section == null ? new long[64] : OPEN.clone();
            }
            section[bit >> 6] = clear ? section[bit >> 6] | 1L << (bit & 63) : section[bit >> 6] & ~(1L << (bit & 63));
        }
    }

    private final RadarStates states;
    private final Map<Long, Ground> grounds = new HashMap<>();
    private int bottom;
    /** Shafts you have been close to, and the one you are at right now. */
    private final List<Shaft> visited = new ArrayList<>();
    private Shaft at;

    ShaftMap(RadarStates states) {
        this.states = states;
    }

    /** You are somewhere else in the same world. */
    void leave() {
        this.grounds.clear();
        this.at = null;
    }

    void clear() {
        this.leave();
        this.visited.clear();
    }

    void keep(Set<Long> chunks) {
        this.grounds.keySet().retainAll(chunks);
    }

    /** Takes over the chunk that was just read, also when it is sent once more. */
    void chunk(int cx, int cz, ChunkPrint print) {
        this.bottom = print.lowestSection() * 16;
        Ground g = new Ground(cx, cz, print.sections());
        for (int s = 0; s < g.open.length; s++) {
            g.open[s] = this.open(print.palette(s), print.cells(s));
        }
        for (int column = 0; column < 256; column++) {
            g.floor[column] = g.fall(column, g.open.length * 16 - 1);
        }
        this.grounds.put(RadarCore.key(cx, cz), g);
        this.touch(cx, cz);
    }

    private long[] open(int[] palette, short[] cells) {
        int clear = 0;
        if (palette != null) {
            for (int id : palette) {
                clear += this.states.isClear(id) ? 1 : 0;
            }
            if (clear == 0 || clear == palette.length) {
                return clear == 0 ? null : OPEN;
            }
        }
        long[] out = new long[64];
        for (int n = 0; n < cells.length; n++) {
            int v = cells[n] & 0xFFFF;
            if (this.states.isClear(palette == null ? v : v < palette.length ? palette[v] : -1)) {
                out[n >> 6] |= 1L << (n & 63);
            }
        }
        return out;
    }

    /** Changed blocks as for {@link RadarCore#blocks}: the server uncovers the ground, or somebody digs. */
    void blocks(int cx, int cz, int[] changes) {
        Ground g = this.grounds.get(RadarCore.key(cx, cz));
        if (g == null) {
            return;
        }
        boolean moved = false;
        for (int i = 0; i + 2 < changes.length; i += 3) {
            int place = changes[i], column = place & 255, y = place >> 8;
            if (y < 0 || y >= g.open.length * 16) {
                continue;
            }
            boolean clear = this.states.isClear(changes[i + 2]);
            g.set(place, clear);
            if (clear ? y == g.floor[column] : y > g.floor[column]) {
                g.floor[column] = clear ? g.fall(column, y - 1) : (short) y;
                moved = true;
            }
        }
        if (moved) {
            this.touch(cx, cz);
        }
    }

    /** A shaft at the edge of a chunk also depends on the ground beside it. */
    private void touch(int cx, int cz) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Ground g = this.grounds.get(RadarCore.key(cx + dx, cz + dz));
                if (g != null) {
                    g.stale = true;
                }
            }
        }
    }

    /** You are here: called several times a second. A shaft is done when you were close to it twice in a row, by then the server has shown what is in it. */
    void stand(double x, double z) {
        Shaft near = null;
        for (Shaft s : this.find()) {
            if (s.away(x, z) <= REACH) {
                if (same(this.at, s)) {
                    this.visited.add(s);
                }
                near = s;
            }
        }
        this.at = near;
    }

    private static boolean same(Shaft a, Shaft b) {
        return a != null && Math.abs(a.x - b.x) <= SAME && Math.abs(a.z - b.z) <= SAME;
    }

    /** The shafts you have been close to. */
    List<Shaft> visited() {
        return this.visited;
    }

    /** All shafts you have not been to yet. */
    List<Shaft> find() {
        List<Shaft> out = new ArrayList<>();
        for (Ground g : this.grounds.values()) {
            if (g.stale) {
                g.stale = false;
                g.shafts = this.search(g);
            }
            for (Shaft s : g.shafts) {
                if (out.stream().noneMatch(o -> same(o, s)) && this.visited.stream().noneMatch(o -> same(o, s))) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    private List<Shaft> search(Ground g) {
        List<Shaft> out = null;
        int[] xs = new int[WIDE], zs = new int[WIDE];
        for (int column = 0; column < 256; column++) {
            int floor = g.floor[column];
            if (floor + this.bottom >= LOW) {
                continue;
            }
            Shaft s = this.shaft(g.cx * 16 + (column & 15), g.cz * 16 + (column >> 4), floor, xs, zs);
            if (s != null) {
                out = out == null ? new ArrayList<>() : out;
                out.add(s);
            }
        }
        return out == null ? List.of() : out;
    }

    /** The shaft with its floor here: all blocks around that floor reach much higher. */
    private Shaft shaft(int x, int z, int floor, int[] xs, int[] zs) {
        int size = 1, low = floor, top = Integer.MAX_VALUE;
        xs[0] = x;
        zs[0] = z;
        for (int i = 0; i < size; i++) {
            for (int side = 0; side < 4; side++) {
                int bx = xs[i] + (side == 0 ? 1 : side == 1 ? -1 : 0), bz = zs[i] + (side == 2 ? 1 : side == 3 ? -1 : 0), beside = this.floor(bx, bz);
                if (beside == UNKNOWN) {
                    return null;
                }
                if (beside >= floor + DEEP) {
                    top = Math.min(top, beside);
                    continue;
                }
                boolean known = false;
                for (int k = 0; k < size; k++) {
                    known |= xs[k] == bx && zs[k] == bz;
                }
                if (known) {
                    continue;
                }
                if (size == WIDE) {
                    return null;
                }
                xs[size] = bx;
                zs[size++] = bz;
                low = Math.min(low, beside);
            }
        }
        return new Shaft(xs[0], zs[0], top + this.bottom, low + 1 + this.bottom);
    }

    private int floor(int x, int z) {
        Ground g = this.grounds.get(RadarCore.key(x >> 4, z >> 4));
        return g == null ? UNKNOWN : g.floor[(z & 15) << 4 | x & 15];
    }
}
