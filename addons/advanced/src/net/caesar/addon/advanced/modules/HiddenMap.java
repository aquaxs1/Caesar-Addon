package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What players dug close below the surface and closed again, for {@link RadarCore}: from above it looks like any other ground, so hardly anybody has been in there yet.
 *
 * A server that covers up the ground does so by sections. From the one with the lowest spot of a chunk's surface on upward everything is sent as it is, as far away as chunks are
 * sent at all, and only what lies further down is replaced with plain rock. So the upper end of a closed shaft is there to be seen, a narrow straight hollow right under the surface
 * that is cut off where the cover begins, and so are rooms up there with machines or storage in them, such as the ones behind hidden piston doors.
 *
 * Nature has next to none: in 31,760 chunks of untouched land, covered up the same way, no hollow of {@link #HIGH} blocks and more passes for a shaft, one of a single block does, and no
 * closed room has such things in it. In the 11,623 chunks of a recording from such a server there were 73 shafts and 6 rooms.
 */
final class HiddenMap {
    /** The ground above has at most this many blocks, the hollow takes up at most this many columns, and from this height on it needs nothing else to be a shaft. */
    private static final int THICK = 8, WIDE = 9, HIGH = 4;
    /** A lower one has to go on below the cover, with no more than this above it. A single block of air needs a lid of one block. */
    private static final int LOW_THICK = 3;
    /** Somebody dug down here already when the ground is this much lower within as many blocks. */
    private static final int BESIDE = 3;
    /** Hollows with more blocks than this are caves, and a room reaches no further down than that. */
    private static final int MOST = 2000, DEEPEST = 24;
    /** You were at a shaft this close, and left it when you are this far off. */
    private static final double BEEN = 6.0, GONE = 32.0;

    /** The machines and the storage of one chunk that stand in a room without a way out: place and kind, see {@link RadarStates#gear}. */
    record Room(int cx, int cz, Map<Integer, Byte> things) {
    }

    private final GroundMap ground;
    private final RadarStates states;
    /** Shafts you have been to, and the one you are at right now. */
    private final List<ShaftMap.Shaft> visited = new ArrayList<>();
    private ShaftMap.Shaft at;
    private final int[] foot = new int[WIDE * 2], other = new int[WIDE * 2];

    HiddenMap(GroundMap ground, RadarStates states) {
        this.ground = ground;
        this.states = states;
    }

    /** Structures close to the surface have chests, furnaces, hoppers and dispensers as well, but none of these. */
    private static boolean isTelling(byte gear) {
        return switch (gear) {
            case RadarStates.ENDER, RadarStates.SHULKER, RadarStates.OBSERVER, RadarStates.PISTON, RadarStates.WIRE, RadarStates.CRAFTER, RadarStates.BEACON, RadarStates.ENCHANTING -> true;
            default -> false;
        };
    }

    /** You are somewhere else in the same world. */
    void leave() {
        this.at = null;
    }

    void clear() {
        this.leave();
        this.visited.clear();
    }

    /** You are here. A shaft is done when you were at it and went away again. */
    void stand(double x, double z) {
        if (this.at != null && this.at.away(x, z) > GONE) {
            this.visited.add(this.at);
            this.at = null;
        }
        for (ShaftMap.Shaft s : this.shafts()) {
            if (s.away(x, z) <= BEEN) {
                this.at = s;
            }
        }
    }

    /** All closed shafts you have not been to yet. */
    List<ShaftMap.Shaft> shafts() {
        List<ShaftMap.Shaft> out = new ArrayList<>();
        for (GroundMap.Ground g : this.ground.all()) {
            this.search(g);
            for (ShaftMap.Shaft s : g.closed) {
                if (this.visited.stream().noneMatch(s::same)) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    List<Room> rooms() {
        List<Room> out = new ArrayList<>();
        for (GroundMap.Ground g : this.ground.all()) {
            this.search(g);
            out.addAll(g.rooms);
        }
        return out;
    }

    private void search(GroundMap.Ground g) {
        if (!g.hiddenOld) {
            return;
        }
        g.hiddenOld = false;
        List<ShaftMap.Shaft> found = new ArrayList<>();
        for (int column = 0; column < 256; column++) {
            int floor = g.floor[column], x = g.cx * 16 + (column & 15), z = g.cz * 16 + (column >> 4);
            for (int y = floor - 1; y >= Math.max(1, floor - THICK); y--) {
                ShaftMap.Shaft s = GroundMap.Ground.has(g.open, y << 8 | column) ? this.shaft(x, y, z) : null;
                if (s != null) {
                    found.add(s);
                    break;
                }
            }
        }
        g.closed = found.isEmpty() ? List.of() : found;
        g.rooms = g.things.isEmpty() ? List.of() : this.rooms(g);
    }

    /** The closed shaft with its upper end in this block, null when there is something else. */
    private ShaftMap.Shaft shaft(int x, int top, int z) {
        int size = this.foot(x, top, z, this.foot), surface = Integer.MAX_VALUE;
        for (int i = 0; i < size; i++) {
            int bx = this.foot[i * 2], bz = this.foot[i * 2 + 1];
            if (bz < z || bz == z && bx < x) {
                return null; // found from its first column only
            }
            surface = Math.min(surface, this.ground.floor(bx, bz));
        }
        int thick = surface - top;
        if (size == 0 || thick < 1 || thick > THICK || this.goesOn(x, top + 1, z, size)) {
            return null;
        }
        int bottom = top;
        while (this.goesOn(x, bottom - 1, z, size)) {
            bottom--;
        }
        int high = top - bottom + 1;
        boolean cut = this.isCovered(bottom - 1, size);
        if (high < HIGH && !(cut && (bottom & 15) == 0 && (high > 1 ? thick <= LOW_THICK : size == 1 && thick == 1))) {
            return null;
        }
        if (this.isWet(bottom, top, size) || this.isDug(x, z, surface)) {
            return null;
        }
        Set<Long> hollow = new HashSet<>();
        // a short one is nothing but the shaft, and a long one that ends there without anything beside it is only a hole somebody closed
        if (!this.isShut(List.of(new int[]{x, top, z}), hollow) || (high < HIGH ? hollow.size() > high * size : !cut && hollow.size() <= high * size + size)) {
            return null;
        }
        int lid = this.ground.roof(x, z);
        return new ShaftMap.Shaft(x, z, surface + this.ground.bottom, bottom + this.ground.bottom, lid < 0 ? "" : this.states.name(lid).replace('_', ' '), thick);
    }

    /** The same blocks are open in this layer as in {@link #foot}. */
    private boolean goesOn(int x, int y, int z, int size) {
        return this.ground.isOpen(x, y, z) && this.foot(x, y, z, this.other) == size && Arrays.equals(this.foot, 0, size * 2, this.other, 0, size * 2);
    }

    /** The open blocks of this layer that hang together with this one, always in the same order, and how many there are; 0 for more than {@link #WIDE} or where the land is not known. */
    private int foot(int x, int y, int z, int[] out) {
        int size = 1;
        out[0] = x;
        out[1] = z;
        for (int i = 0; i < size; i++) {
            for (int side = 0; side < 4; side++) {
                int bx = out[i * 2] + (side == 0 ? 1 : side == 1 ? -1 : 0), bz = out[i * 2 + 1] + (side == 2 ? 1 : side == 3 ? -1 : 0);
                if (this.ground.floor(bx, bz) == GroundMap.UNKNOWN) {
                    return 0;
                }
                boolean known = !this.ground.isOpen(bx, y, bz);
                for (int k = 0; k < size && !known; k++) {
                    known = out[k * 2] == bx && out[k * 2 + 1] == bz;
                }
                if (known) {
                    continue;
                }
                if (size == WIDE) {
                    return 0;
                }
                out[size * 2] = bx;
                out[size * 2 + 1] = bz;
                size++;
            }
        }
        return size;
    }

    /** Nothing but the rock hidden ground is sent as in this layer under the shaft and around it. */
    private boolean isCovered(int y, int size) {
        for (int i = 0; i < size; i++) {
            for (int side = 0; side < 5; side++) {
                if (!this.ground.isRock(this.foot[i * 2] + (side == 0 ? 1 : side == 1 ? -1 : 0), y, this.foot[i * 2 + 1] + (side == 2 ? 1 : side == 3 ? -1 : 0))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** More water than air: kelp and springs make such columns. */
    private boolean isWet(int bottom, int top, int size) {
        int wet = 0;
        for (int i = 0; i < size; i++) {
            for (int y = bottom; y <= top; y++) {
                wet += this.ground.isWet(this.foot[i * 2], y, this.foot[i * 2 + 1]) ? 1 : 0;
            }
        }
        return wet * 2 > (top - bottom + 1) * size;
    }

    /** The ground beside it is much lower: a hole somebody dug, or a cliff. */
    private boolean isDug(int x, int z, int surface) {
        for (int dx = -BESIDE; dx <= BESIDE; dx++) {
            for (int dz = -BESIDE; dz <= BESIDE; dz++) {
                int floor = this.ground.floor(x + dx, z + dz);
                if (floor != GroundMap.UNKNOWN && surface - floor >= BESIDE) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long key(int x, int y, int z) {
        return (long) y << 52 | (x & 0x3FFFFFFL) << 26 | z & 0x3FFFFFFL;
    }

    /** Collects all open blocks that hang together with these, up to {@link #MOST}. False when there is a way out into the open, or where the land beside is not known. */
    private boolean isShut(List<int[]> from, Set<Long> in) {
        ArrayDeque<int[]> next = new ArrayDeque<>();
        for (int[] p : from) {
            if (in.add(key(p[0], p[1], p[2]))) {
                next.add(p);
            }
        }
        while (!next.isEmpty()) {
            int[] p = next.poll();
            int floor = this.ground.floor(p[0], p[2]);
            if (floor == GroundMap.UNKNOWN || p[1] > floor) {
                return false;
            }
            for (int side = 0; side < 6 && in.size() < MOST; side++) {
                int x = p[0] + (side == 0 ? 1 : side == 1 ? -1 : 0), z = p[2] + (side == 2 ? 1 : side == 3 ? -1 : 0), y = p[1] + (side == 4 ? 1 : side == 5 ? -1 : 0);
                if ((this.ground.isOpen(x, y, z) || this.ground.floor(x, z) == GroundMap.UNKNOWN) && in.add(key(x, y, z))) {
                    next.add(new int[]{x, y, z});
                }
            }
        }
        return true;
    }

    /** The closed rooms with something telling in them. */
    private List<Room> rooms(GroundMap.Ground g) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                GroundMap.Ground o = this.ground.ground(g.cx + dx, g.cz + dz);
                if (o != null && o.temple) {
                    return List.of();
                }
            }
        }
        List<Room> out = new ArrayList<>();
        Set<Long> known = new HashSet<>();
        for (Map.Entry<Integer, Byte> e : g.things.entrySet()) {
            int place = e.getKey();
            if (!isTelling(e.getValue()) || g.floor[place & 255] - (place >> 8) > DEEPEST) {
                continue;
            }
            List<int[]> beside = this.beside(g, place);
            if (beside.isEmpty() || beside.stream().anyMatch(p -> known.contains(key(p[0], p[1], p[2])))) {
                continue;
            }
            Set<Long> room = new HashSet<>();
            boolean shut = this.isShut(beside, room);
            known.addAll(room);
            // there has to be space for somebody, and it lies close to the surface
            if (shut && room.size() >= 2 && room.size() < MOST && this.isNear(room)) {
                Map<Integer, Byte> things = new HashMap<>(g.things);
                things.keySet().removeIf(t -> this.beside(g, t).stream().noneMatch(p -> room.contains(key(p[0], p[1], p[2]))));
                out.add(new Room(g.cx, g.cz, things));
            }
        }
        return out;
    }

    /** The open blocks around this thing, or its own where one can look through it. */
    private List<int[]> beside(GroundMap.Ground g, int place) {
        int x = g.cx * 16 + (place & 15), y = place >> 8, z = g.cz * 16 + (place >> 4 & 15);
        if (this.ground.isOpen(x, y, z)) {
            return List.of(new int[]{x, y, z});
        }
        List<int[]> out = new ArrayList<>();
        for (int side = 0; side < 6; side++) {
            int bx = x + (side == 0 ? 1 : side == 1 ? -1 : 0), bz = z + (side == 2 ? 1 : side == 3 ? -1 : 0), by = y + (side == 4 ? 1 : side == 5 ? -1 : 0);
            if (this.ground.isOpen(bx, by, bz)) {
                out.add(new int[]{bx, by, bz});
            }
        }
        return out;
    }

    private boolean isNear(Set<Long> room) {
        for (long p : room) {
            int x = (int) (p << 12 >> 38), z = (int) (p << 38 >> 38), y = (int) (p >> 52);
            if (this.ground.floor(x, z) - y <= THICK) {
                return true;
            }
        }
        return false;
    }
}
