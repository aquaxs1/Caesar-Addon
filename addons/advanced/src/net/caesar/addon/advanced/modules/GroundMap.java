package net.caesar.addon.advanced.modules;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The ground around you the way the server shows it, for {@link ShaftMap} and {@link HiddenMap}: which blocks one can look through, where the surface is, and where there is
 * nothing but the rock that hidden ground is sent as. Heights count from the bottom of the world here, see {@link #bottom}.
 */
final class GroundMap {
    /** Nothing is known about the ground there. */
    static final int UNKNOWN = Integer.MIN_VALUE;
    private static final int OPEN = 1, WET = 2, ROCK = 4;
    /** A section where all blocks are like that. */
    private static final long[] ALL = new long[64];

    static {
        Arrays.fill(ALL, -1L);
    }

    /** One chunk. Its sets have a bit per block for each section, null for none of them and {@link #ALL} for all. */
    static final class Ground {
        final int cx, cz;
        /** Blocks one can look through; those of them that are water or lava or grow in it; the rock hidden ground is sent as. */
        final long[][] open, wet, rock;
        /** Highest block of each column that blocks the view down from the sky, -1 without one, and its state, -1 where that is not known any more. */
        final short[] floor = new short[256];
        final int[] roof = new int[256];
        /** Machines and storage below the surface: place and kind, see {@link RadarStates#gear}. */
        Map<Integer, Byte> things = Map.of();
        /** A temple in the jungle, which has pistons of its own. */
        boolean temple;
        /** What {@link ShaftMap} and {@link HiddenMap} found there, and whether they have to look again. */
        List<ShaftMap.Shaft> shafts = List.of(), closed = List.of();
        List<HiddenMap.Room> rooms = List.of();
        boolean shaftsOld, hiddenOld;

        Ground(int cx, int cz, int sections) {
            this.cx = cx;
            this.cz = cz;
            this.open = new long[sections][];
            this.wet = new long[sections][];
            this.rock = new long[sections][];
        }

        /** place: y << 8 | z << 4 | x. */
        static boolean has(long[][] set, int place) {
            long[] section = set[place >> 12];
            return section != null && (section[(place & 4095) >> 6] >>> (place & 63) & 1L) != 0L;
        }

        private static void put(long[][] set, int place, boolean in) {
            long[] section = set[place >> 12];
            if (section == (in ? ALL : null)) {
                return;
            }
            if (section == null || section == ALL) {
                set[place >> 12] = section = section == null ? new long[64] : ALL.clone();
            }
            int word = (place & 4095) >> 6;
            section[word] = in ? section[word] | 1L << (place & 63) : section[word] & ~(1L << (place & 63));
        }

        /** The first block at or below this height that blocks the view. */
        private short fall(int column, int y) {
            while (y >= 0) {
                if (this.open[y >> 4] == ALL) {
                    y = (y & ~15) - 1;
                } else if (has(this.open, y << 8 | column)) {
                    y--;
                } else {
                    return (short) y;
                }
            }
            return -1;
        }
    }

    private final RadarStates states;
    private final Map<Long, Ground> grounds = new HashMap<>();
    /** The chunk that was asked for last. */
    private Ground last;
    /** Lowest height of the world. */
    int bottom;

    GroundMap(RadarStates states) {
        this.states = states;
    }

    void clear() {
        this.grounds.clear();
        this.last = null;
    }

    void keep(Set<Long> chunks) {
        this.grounds.keySet().retainAll(chunks);
        this.last = null;
    }

    Collection<Ground> all() {
        return this.grounds.values();
    }

    /** Takes over the chunk that was just read, also when it is sent once more. */
    void chunk(int cx, int cz, ChunkPrint print) {
        this.bottom = print.lowestSection() * 16;
        Ground g = new Ground(cx, cz, print.sections());
        boolean moss = false, wire = false;
        for (int s = 0; s < g.open.length; s++) {
            int[] palette = print.palette(s);
            this.read(g, s, palette, print.cells(s));
            for (int i = 0; palette != null && i < palette.length; i++) {
                moss |= this.states.name(palette[i]).equals("mossy_cobblestone");
                wire |= this.states.name(palette[i]).equals("tripwire_hook");
            }
        }
        g.temple = moss && wire;
        for (int column = 0; column < 256; column++) {
            int floor = g.floor[column] = g.fall(column, g.open.length * 16 - 1);
            g.roof[column] = floor < 0 ? -1 : print.state(column & 15, floor, column >> 4);
        }
        for (int i = 0; i < print.placeCount; i++) {
            this.thing(g, print.places[i] & 0xFFFFFF, (byte) (print.places[i] >> 24));
        }
        this.grounds.put(RadarCore.key(cx, cz), g);
        this.last = null;
        this.touch(cx, cz);
    }

    private void read(Ground g, int s, int[] palette, short[] cells) {
        boolean deep = s * 16 + this.bottom < 0;
        long[][][] sets = {g.open, g.wet, g.rock};
        byte[] kinds = null;
        int any = OPEN | WET | ROCK;
        if (palette != null) {
            kinds = new byte[palette.length];
            int all = any;
            any = 0;
            for (int i = 0; i < palette.length; i++) {
                kinds[i] = this.kinds(palette[i], deep);
                any |= kinds[i];
                all &= kinds[i];
            }
            for (int k = 0; k < sets.length; k++) {
                sets[k][s] = (all >> k & 1) != 0 ? ALL : null;
            }
            any &= ~all;
        }
        for (int k = 0; k < sets.length; k++) {
            if ((any >> k & 1) != 0) {
                sets[k][s] = new long[64];
            }
        }
        for (int n = 0; any != 0 && n < cells.length; n++) {
            int v = cells[n] & 0xFFFF, kind = any & (kinds == null ? this.kinds(v, deep) : v < kinds.length ? kinds[v] : 0);
            for (int k = 0; kind >> k != 0; k++) {
                if ((kind >> k & 1) != 0) {
                    sets[k][s][n >> 6] |= 1L << (n & 63);
                }
            }
        }
    }

    private byte kinds(int id, boolean deep) {
        return (byte) ((this.states.isClear(id) ? OPEN : 0) | (this.states.isWet(id) ? WET : 0) | (this.states.isRock(id, deep) ? ROCK : 0));
    }

    private void thing(Ground g, int place, byte kind) {
        if (kind != RadarStates.NONE && place >> 8 < g.floor[place & 255]) {
            if (g.things.isEmpty()) {
                g.things = new HashMap<>();
            }
            g.things.put(place, kind);
        } else if (!g.things.isEmpty()) {
            g.things.remove(place);
        }
    }

    /** Changed blocks as for {@link RadarCore#blocks}: the server uncovers the ground, or somebody digs. */
    void blocks(int cx, int cz, int[] changes) {
        Ground g = this.grounds.get(RadarCore.key(cx, cz));
        if (g == null) {
            return;
        }
        boolean moved = false;
        for (int i = 0; i + 2 < changes.length; i += 3) {
            int place = changes[i], id = changes[i + 2], column = place & 255, y = place >> 8;
            if (y < 0 || y >= g.open.length * 16) {
                continue;
            }
            boolean clear = this.states.isClear(id);
            moved |= clear != Ground.has(g.open, place);
            Ground.put(g.open, place, clear);
            Ground.put(g.wet, place, this.states.isWet(id));
            Ground.put(g.rock, place, this.states.isRock(id, y + this.bottom < 0));
            if (clear && y == g.floor[column]) {
                g.floor[column] = g.fall(column, y - 1);
                g.roof[column] = -1;
            } else if (!clear && y >= g.floor[column]) {
                g.floor[column] = (short) y;
                g.roof[column] = id;
            }
            this.thing(g, place, this.states.gear(id));
        }
        if (moved) {
            this.touch(cx, cz);
        }
    }

    /** What lies at the edge of a chunk also depends on the ground beside it. */
    private void touch(int cx, int cz) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Ground g = this.ground(cx + dx, cz + dz);
                if (g != null) {
                    g.shaftsOld = true;
                    g.hiddenOld = true;
                }
            }
        }
    }

    Ground ground(int cx, int cz) {
        Ground g = this.last;
        if (g == null || g.cx != cx || g.cz != cz) {
            g = this.grounds.get(RadarCore.key(cx, cz));
            this.last = g == null ? this.last : g;
        }
        return g;
    }

    /** Height of the surface, -1 without any ground, {@link #UNKNOWN}. */
    int floor(int x, int z) {
        Ground g = this.ground(x >> 4, z >> 4);
        return g == null ? UNKNOWN : g.floor[(z & 15) << 4 | x & 15];
    }

    /** The state of the block that makes the surface there, -1 where it is not known. */
    int roof(int x, int z) {
        Ground g = this.ground(x >> 4, z >> 4);
        return g == null ? -1 : g.roof[(z & 15) << 4 | x & 15];
    }

    /** Whether one can look through this block; only for chunks that are there. */
    boolean isOpen(int x, int y, int z) {
        return this.has(x, y, z, OPEN);
    }

    boolean isWet(int x, int y, int z) {
        return this.has(x, y, z, WET);
    }

    /** Rock of the kind that hidden ground is sent as. */
    boolean isRock(int x, int y, int z) {
        return this.has(x, y, z, ROCK);
    }

    private boolean has(int x, int y, int z, int kind) {
        Ground g = this.ground(x >> 4, z >> 4);
        return g != null && y >= 0 && y < g.open.length * 16 && Ground.has(kind == OPEN ? g.open : kind == WET ? g.wet : g.rock, y << 8 | (z & 15) << 4 | x & 15);
    }
}
