package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;

/**
 * Narrow, deep holes that are open to the sky, for {@link RadarCore}. A server that covers up the ground sends them from far away all the same, and as soon as you pass close by
 * also what lies open at the bottom. But everybody else sees them as well, so what is down there has mostly been found before: see {@link HiddenMap} for the closed ones.
 *
 * Players dig them to get down to a base or a mine, nature hardly ever makes one: in 31,760 chunks of untouched land there were 22, in as many chunks of a server where such
 * a recording was made about 210.
 */
final class ShaftMap {
    /** A hole counts when it is this deep, its floor has no more blocks than this and lies at or below this height. */
    private static final int DEEP = 25, WIDE = 4, LOW = 20;
    /** This close beside a shaft the server has shown all of it, however high above the ground you are. */
    static final double REACH = 16.0;
    /** The same shaft, though another part of its floor was seen first. */
    private static final int SAME = 3;

    /**
     * x, z: its floor, top: height of the ground around it, bottom: height of its lowest block of air or water. Closed ones have a lid, that is the block on top of them, and it is this thick;
     * bottom is how far down the server shows them, mostly they go on.
     */
    record Shaft(int x, int z, int top, int bottom, String lid, int thick) {
        double away(double px, double pz) {
            return Math.hypot(this.x + 0.5 - px, this.z + 0.5 - pz);
        }

        boolean closed() {
            return this.lid != null;
        }

        boolean same(Shaft o) {
            return o != null && Math.abs(this.x - o.x) <= SAME && Math.abs(this.z - o.z) <= SAME;
        }
    }

    private final GroundMap ground;
    /** Shafts you have been close to, and the one you are at right now. */
    private final List<Shaft> visited = new ArrayList<>();
    private Shaft at;

    ShaftMap(GroundMap ground) {
        this.ground = ground;
    }

    /** You are somewhere else in the same world. */
    void leave() {
        this.at = null;
    }

    void clear() {
        this.leave();
        this.visited.clear();
    }

    /** You are here: called several times a second. A shaft is done when you were close to it twice in a row, by then the server has shown what is in it. */
    void stand(double x, double z) {
        Shaft near = null;
        for (Shaft s : this.find()) {
            if (s.away(x, z) <= REACH) {
                if (s.same(this.at)) {
                    this.visited.add(s);
                }
                near = s;
            }
        }
        this.at = near;
    }

    /** The shafts you have been close to. */
    List<Shaft> visited() {
        return this.visited;
    }

    /** All shafts you have not been to yet. */
    List<Shaft> find() {
        List<Shaft> out = new ArrayList<>();
        for (GroundMap.Ground g : this.ground.all()) {
            if (g.shaftsOld) {
                g.shaftsOld = false;
                g.shafts = this.search(g);
            }
            for (Shaft s : g.shafts) {
                if (out.stream().noneMatch(s::same) && this.visited.stream().noneMatch(s::same)) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    private List<Shaft> search(GroundMap.Ground g) {
        List<Shaft> out = null;
        int[] xs = new int[WIDE], zs = new int[WIDE];
        for (int column = 0; column < 256; column++) {
            int floor = g.floor[column];
            if (floor + this.ground.bottom >= LOW) {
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
                int bx = xs[i] + (side == 0 ? 1 : side == 1 ? -1 : 0), bz = zs[i] + (side == 2 ? 1 : side == 3 ? -1 : 0), beside = this.ground.floor(bx, bz);
                if (beside == GroundMap.UNKNOWN) {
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
        return new Shaft(xs[0], zs[0], top + this.ground.bottom, low + 1 + this.ground.bottom, null, 0);
    }
}
