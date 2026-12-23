package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.anubis.client.util.LevelUtil;
import net.minecraft.class_1923;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_638;
import net.minecraft.class_7923;

/**
 * Finds dug tunnels in the chunks around the player: the same rectangular cross-section (1x1, 1x2, 1x3 or up to 5x5)
 * with floor, walls and ceiling for a number of blocks in a straight line, also across chunk borders. Caves do not
 * stay that regular; mineshaft corridors are told apart by their wooden supports. Used by Auto Tunnel Runner.
 */
final class TunnelMap {
    /** Tunnels are searched up to this height. */
    private static final int TOP = 62;
    private static final int REFRESH_TICKS = 100, CELL_BUDGET = 3, TRACE_BUDGET = 8, MAX_LENGTH = 160, MAX_SIZE = 5;
    private static final byte OTHER = 0, SOLID = 1, OPEN = 2, HIDDEN = 3, MINESHAFT = 4;

    enum Type {
        ONE("1x1"), TWO("2x1"), WIDE("3x3");

        final String label;

        Type(String label) {
            this.label = label;
        }
    }

    /** Line of floor-level cells in the middle of a tunnel; goes from (x, y, z) in the direction +X or +Z. */
    record Tunnel(int x, int y, int z, boolean alongX, int length, int width, int height) {
        Type type() {
            return this.height == 1 ? Type.ONE : this.width == 1 ? Type.TWO : Type.WIDE;
        }

        int cellX(int i) {
            return this.alongX ? this.x + i : this.x;
        }

        int cellZ(int i) {
            return this.alongX ? this.z : this.z + i;
        }

        /** Index of the cell closest to a position. */
        int nearest(double px, double pz) {
            int i = (int) Math.floor(this.alongX ? px - this.x : pz - this.z);
            return Math.max(0, Math.min(this.length - 1, i));
        }

        String size() {
            return this.width == 1 && this.height == 1 ? "1x1" : this.width == 1 ? this.height + "x1" : this.width + "x" + this.height;
        }
    }

    private static final class Cells {
        byte[] data;
        boolean any;
        int tick, traced = Integer.MIN_VALUE;
        List<Tunnel> tunnels = List.of();
    }

    private static final Map<class_2248, Byte> KINDS = new IdentityHashMap<>();

    private final Long2ObjectOpenHashMap<Cells> chunks = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet dirty = new LongOpenHashSet();
    private class_638 level;
    private int minY, height, ticks, minLength = 10;
    private boolean overworld;
    // one-entry cache for lookups while tracing
    private long lastKey = Long.MIN_VALUE;
    private Cells last;

    void reset() {
        this.chunks.clear();
        this.dirty.clear();
        this.level = null;
        this.last = null;
        this.lastKey = Long.MIN_VALUE;
    }

    void changed(int x, int z) {
        this.dirty.add(class_1923.method_8331(x >> 4, z >> 4));
    }

    /** Reads and traces a few chunks per tick, nearest first. Returns true when everything in range is up to date. */
    boolean tick(class_638 level, int px, int pz, int radius, int minLength) {
        if (level != this.level) {
            this.reset();
            this.level = level;
            this.overworld = LevelUtil.isOverworld(level);
        }
        this.ticks++;
        this.minLength = minLength;
        int cx = px >> 4, cz = pz >> 4, cells = CELL_BUDGET, traces = TRACE_BUDGET;
        boolean complete = true;
        for (int ring = 0; ring <= radius; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring || !LevelUtil.isLoaded(level, cx + dx, cz + dz)) {
                        continue;
                    }
                    long key = class_1923.method_8331(cx + dx, cz + dz);
                    Cells c = this.chunks.get(key);
                    // changes are read again after a moment, so a chunk under construction is not read every tick
                    boolean old = c == null || this.ticks - c.tick > REFRESH_TICKS || this.dirty.contains(key) && this.ticks - c.tick > 10;
                    if (old) {
                        complete &= c != null;
                        if (cells-- > 0) {
                            this.read(level, cx + dx, cz + dz, key);
                        }
                    }
                }
            }
        }
        if (complete) {
            for (int ring = 0; ring <= radius; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dz = -ring; dz <= ring; dz++) {
                        Cells c = Math.max(Math.abs(dx), Math.abs(dz)) != ring ? null : this.chunks.get(class_1923.method_8331(cx + dx, cz + dz));
                        if (c != null && c.traced < c.tick) {
                            if (traces-- <= 0) {
                                return false;
                            }
                            boolean first = c.traced == Integer.MIN_VALUE;
                            this.trace(c, cx + dx, cz + dz);
                            c.traced = this.ticks;
                            complete &= !first;
                        }
                    }
                }
            }
        }
        if (this.ticks % 100 == 0) {
            this.chunks.long2ObjectEntrySet().removeIf(e -> Math.max(Math.abs(class_1923.method_8325(e.getLongKey()) - cx), Math.abs(class_1923.method_8332(e.getLongKey()) - cz)) > radius + 2);
            this.last = null;
            this.lastKey = Long.MIN_VALUE;
        }
        return complete;
    }

    List<Tunnel> tunnels() {
        List<Tunnel> out = new ArrayList<>();
        for (Cells c : this.chunks.values()) {
            out.addAll(c.tunnels);
        }
        return out;
    }

    /** True for a column of the world that anti-xray blanked: a whole section of air under the surface. */
    static boolean hidden(class_638 level, int x, int y, int z) {
        if (y >= 0 || !LevelUtil.isOverworld(level) || !LevelUtil.isLoaded(level, x >> 4, z >> 4)) {
            return false;
        }
        class_2818 chunk = level.method_8497(x >> 4, z >> 4);
        int i = (y - chunk.method_31607()) >> 4;
        class_2826[] sections = chunk.method_12006();
        return i >= 0 && i < sections.length && (sections[i] == null || sections[i].method_38292());
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    private static byte kind(class_2680 st) {
        return KINDS.computeIfAbsent(st.method_26204(), TunnelMap::kindOf);
    }

    private static byte kindOf(class_2248 b) {
        if (b == class_2246.field_10124 || b == class_2246.field_10543) {
            return OPEN; // air and cave air
        }
        String id = class_7923.field_41175.method_10221(b).method_12832();
        if (id.equals("cobweb") || id.equals("oak_fence") || id.equals("dark_oak_fence") || id.equals("oak_planks") || id.equals("dark_oak_planks")) {
            return MINESHAFT;
        }
        // what people leave in a tunnel without blocking it
        if (id.endsWith("torch") || id.endsWith("rail") || id.endsWith("_carpet") || id.endsWith("_button") || id.endsWith("_sign")
                || id.equals("redstone_wire") || id.equals("ladder") || id.equals("tripwire") || id.equals("string")) {
            return OPEN;
        }
        return b.method_9564().method_26225() ? SOLID : OTHER;
    }

    private void read(class_638 level, int cx, int cz, long key) {
        class_2818 chunk = level.method_8497(cx, cz);
        class_2826[] sections = chunk.method_12006();
        this.minY = chunk.method_31607();
        int n = Math.min(sections.length, (TOP - this.minY + 15) >> 4);
        this.height = Math.max(0, n * 16);
        Cells c = this.chunks.computeIfAbsent(key, k -> new Cells());
        if (c.data == null || c.data.length != this.height * 256) {
            c.data = new byte[this.height * 256];
        }
        c.any = false;
        c.tick = this.ticks;
        this.dirty.remove(key);
        for (int i = 0; i < n; i++) {
            class_2826 section = sections[i];
            int base = i * 4096;
            if (section == null || section.method_38292()) {
                java.util.Arrays.fill(c.data, base, base + 4096, this.overworld && this.minY + i * 16 < 0 ? HIDDEN : OPEN);
                continue;
            }
            if (!section.method_19523(s -> kind(s) != SOLID)) {
                java.util.Arrays.fill(c.data, base, base + 4096, SOLID);
                continue;
            }
            c.any = true;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        c.data[base + (y << 8 | z << 4 | x)] = kind(section.method_12254(x, y, z));
                    }
                }
            }
        }
    }

    private byte at(int x, int y, int z) {
        int h = y - this.minY;
        if (h < 0 || h >= this.height) {
            return OTHER;
        }
        long key = class_1923.method_8331(x >> 4, z >> 4);
        if (key != this.lastKey) {
            this.lastKey = key;
            this.last = this.chunks.get(key);
        }
        Cells c = this.last;
        return c == null || c.data == null || c.data.length != this.height * 256 ? HIDDEN : c.data[h << 8 | (z & 15) << 4 | x & 15];
    }

    // ---- tracing ------------------------------------------------------------------------------------------------

    private void trace(Cells c, int cx, int cz) {
        this.lastKey = Long.MIN_VALUE;
        if (!c.any) {
            c.tunnels = List.of();
            return;
        }
        List<Tunnel> out = new ArrayList<>();
        int x0 = cx << 4, z0 = cz << 4;
        for (int h = 1; h < this.height - 1; h++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    if (c.data[h << 8 | z << 4 | x] != OPEN || c.data[h - 1 << 8 | z << 4 | x] == OPEN) {
                        continue;
                    }
                    this.traceFrom(x0 + x, this.minY + h, z0 + z, true, out);
                    this.traceFrom(x0 + x, this.minY + h, z0 + z, false, out);
                }
            }
        }
        c.tunnels = out;
    }

    /** Adds the tunnel that starts at this floor cell, if one does. */
    private void traceFrom(int x, int y, int z, boolean alongX, List<Tunnel> out) {
        int sx = alongX ? 0 : 1, sz = alongX ? 1 : 0, dx = 1 - sx, dz = 1 - sz;
        // the cross-section at this cell, which has to be its middle
        int up = 1;
        while (up <= MAX_SIZE && this.at(x, y + up, z) == OPEN) {
            up++;
        }
        if (up > MAX_SIZE) {
            return;
        }
        int left = 0, right = 0;
        while (left <= MAX_SIZE && this.at(x - sx * (left + 1), y, z - sz * (left + 1)) == OPEN) {
            left++;
        }
        while (right <= MAX_SIZE && this.at(x + sx * (right + 1), y, z + sz * (right + 1)) == OPEN) {
            right++;
        }
        int width = left + 1 + right;
        if (width > MAX_SIZE || left != (width - 1) / 2 || width > 1 && up < 2) {
            return;
        }
        if (!this.slice(x, y, z, sx, sz, left, width, up) || this.slice(x - dx, y, z - dz, sx, sz, left, width, up)) {
            return; // no walls, or the tunnel starts further back
        }
        int length = 1, good = 1, soft = 0, wood = 0;
        for (int i = 1; i < MAX_LENGTH; i++) {
            int px = x + dx * i, pz = z + dz * i;
            if (this.slice(px, y, pz, sx, sz, left, width, up)) {
                good++;
                soft = 0;
                length = i + 1;
            } else if (++soft > width + 3 || !this.inside(px, y, pz, sx, sz, left, width, up)) {
                break; // a crossing tunnel or a missing wall is fine for a few blocks
            }
        }
        if (length < this.minLength || good * 4 < length * 3) {
            return;
        }
        for (int i = -1; i <= length; i++) {
            for (int s = -left - 1; s <= width - left; s++) {
                for (int v = 0; v <= up; v++) {
                    if (this.at(x + dx * i + sx * s, y + v, z + dz * i + sz * s) == MINESHAFT && ++wood >= 2) {
                        return;
                    }
                }
            }
        }
        out.add(new Tunnel(x, y, z, alongX, length, width, up));
    }

    private boolean inside(int x, int y, int z, int sx, int sz, int left, int width, int up) {
        for (int s = -left; s < width - left; s++) {
            for (int v = 0; v < up; v++) {
                if (this.at(x + sx * s, y + v, z + sz * s) != OPEN) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The whole cross-section is open and floor, walls and ceiling close it (ores next to a tunnel are often gone). */
    private boolean slice(int x, int y, int z, int sx, int sz, int left, int width, int up) {
        if (!this.inside(x, y, z, sx, sz, left, width, up)) {
            return false;
        }
        int gaps = 0, allowed = up == 1 ? 0 : width == 1 ? 1 : 2;
        for (int s = -left; s < width - left; s++) {
            if (closed(this.at(x + sx * s, y - 1, z + sz * s))) {
                // floor
            } else if (s == 0) {
                return false;
            } else {
                gaps++;
            }
            if (!closed(this.at(x + sx * s, y + up, z + sz * s))) {
                gaps++;
            }
        }
        for (int v = 0; v < up; v++) {
            if (!closed(this.at(x - sx * (left + 1), y + v, z - sz * (left + 1)))) {
                gaps++;
            }
            if (!closed(this.at(x + sx * (width - left), y + v, z + sz * (width - left)))) {
                gaps++;
            }
        }
        return gaps <= allowed;
    }

    private static boolean closed(byte kind) {
        return kind == SOLID || kind == OTHER;
    }
}
