package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.anubis.client.util.LevelUtil;
import net.minecraft.class_1923;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_638;
import net.minecraft.class_7923;

/**
 * Knows the dug tunnels in the chunks around the player, whatever direction they run in. Reads a few chunks per tick, lets {@link TunnelTrace} follow what is open in
 * them, and looks again wherever the ground has changed: servers with anti-xray show it bit by bit. Used by Auto Tunnel Runner.
 */
final class TunnelMap {
    /** Tunnels are searched up to this height. */
    private static final int TOP = 62;
    private static final int REFRESH_TICKS = 100, CELL_BUDGET = 3;
    /** Time for following tunnels in one tick. */
    private static final long TRACE_NANOS = 2_500_000L;

    enum Type {
        ONE("1x1"), TWO("2x1"), WIDE("3x3");

        final String label;

        Type(String label) {
            this.label = label;
        }
    }

    /** The middle of a tunnel, block by block, at the height of its lowest open blocks. */
    record Tunnel(TunnelTrace.Line line) {
        Type type() {
            return this.line.height() == 1 ? Type.ONE : this.line.width() == 1 ? Type.TWO : Type.WIDE;
        }

        int length() {
            return this.line.length();
        }

        int y() {
            return this.line.y();
        }

        int width() {
            return this.line.width();
        }

        int height() {
            return this.line.height();
        }

        double x(int i) {
            return this.line.x()[i];
        }

        double z(int i) {
            return this.line.z()[i];
        }

        long cell(int i) {
            return class_2338.method_10064(this.line.cellX(i), this.line.y(), this.line.cellZ(i));
        }

        boolean slanted() {
            return !this.line.straight();
        }

        /** Distance from point i of its middle. */
        double away(int i, double px, double pz) {
            return Math.hypot(this.x(i) - px, this.z(i) - pz);
        }

        /** The point of its middle closest to a position. */
        int nearest(double px, double pz) {
            int best = 0;
            for (int i = 1; i < this.length(); i++) {
                if (this.away(i, px, pz) < this.away(best, px, pz)) {
                    best = i;
                }
            }
            return best;
        }

        String size() {
            int w = this.width(), h = this.height();
            return w == 1 && h == 1 ? "1x1" : w == 1 ? h + "x1" : w + "x" + h;
        }
    }

    private static final class Cells {
        final int cx, cz;
        byte[] data;
        boolean any;
        /** Tick of the last reading, and of the last time tunnels were followed from here. */
        int tick, traced = Integer.MIN_VALUE;
        /** Counts how often something was different when the chunk was read. */
        int version, hash;
        /** Versions of this chunk and those around it when tunnels were last followed. */
        int seen = -1;
        List<Tunnel> tunnels = List.of();

        Cells(int cx, int cz) {
            this.cx = cx;
            this.cz = cz;
        }
    }

    private static final Map<class_2248, Byte> KINDS = new IdentityHashMap<>();

    private final Long2ObjectOpenHashMap<Cells> chunks = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet dirty = new LongOpenHashSet();
    private final TunnelTrace trace = new TunnelTrace(this::at);
    private List<Tunnel> all = List.of();
    private class_638 level;
    private int minY, height, ticks, minLength = 10;
    private boolean overworld, renew;
    // one-entry cache for lookups while tracing
    private long lastKey = Long.MIN_VALUE;
    private Cells last;

    void reset() {
        this.chunks.clear();
        this.dirty.clear();
        this.all = List.of();
        this.renew = false;
        this.level = null;
        this.last = null;
        this.lastKey = Long.MIN_VALUE;
    }

    void changed(int x, int z) {
        this.dirty.add(class_1923.method_8331(x >> 4, z >> 4));
    }

    /** Reads and searches some chunks per tick, nearest first. Returns true when everything in range was searched at least once. */
    boolean tick(class_638 level, int px, int pz, int radius, int minLength) {
        if (level != this.level) {
            this.reset();
            this.level = level;
            this.overworld = LevelUtil.isOverworld(level);
        }
        this.ticks++;
        this.minLength = minLength;
        int cx = px >> 4, cz = pz >> 4, cells = CELL_BUDGET;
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
            complete = this.search(cx, cz, radius);
        }
        if (this.ticks % 100 == 0) {
            this.renew |= this.chunks.long2ObjectEntrySet().removeIf(e -> Math.max(Math.abs(e.getValue().cx - cx), Math.abs(e.getValue().cz - cz)) > radius + 2);
            this.last = null;
            this.lastKey = Long.MIN_VALUE;
        }
        return complete;
    }

    /** Follows tunnels where the ground is new, as long as there is time in this tick. True when every chunk had its turn. */
    private boolean search(int cx, int cz, int radius) {
        long until = System.nanoTime() + TRACE_NANOS;
        boolean first = true;
        List<Cells> stale = new ArrayList<>();
        for (Cells c : this.chunks.values()) {
            if (Math.max(Math.abs(c.cx - cx), Math.abs(c.cz - cz)) <= radius && c.seen != this.versions(c)) {
                stale.add(c);
            }
        }
        // by turns the nearest and the one that has waited longest: some ground never stops changing
        while (!stale.isEmpty()) {
            Cells best = null;
            for (Cells c : stale) {
                if (best == null || (first && this.ticks % 2 == 0 ? near(c, cx, cz) < near(best, cx, cz) : c.traced < best.traced || c.traced == best.traced && near(c, cx, cz) < near(best, cx, cz))) {
                    best = c;
                }
            }
            if (!first && System.nanoTime() > until) {
                break;
            }
            first = false;
            stale.remove(best);
            this.lastKey = Long.MIN_VALUE;
            List<Tunnel> found = new ArrayList<>();
            if (best.any) {
                for (TunnelTrace.Line line : this.trace.scan(best.cx, best.cz, this.minY + 1, this.minY + this.height - 1, this.minLength)) {
                    found.add(new Tunnel(line));
                }
            }
            this.renew |= !found.isEmpty() || !best.tunnels.isEmpty();
            best.tunnels = found;
            best.seen = this.versions(best);
            best.traced = this.ticks;
        }
        for (Cells c : stale) {
            if (c.traced == Integer.MIN_VALUE) {
                return false;
            }
        }
        return true;
    }

    private static int near(Cells c, int cx, int cz) {
        return (c.cx - cx) * (c.cx - cx) + (c.cz - cz) * (c.cz - cz);
    }

    private int versions(Cells c) {
        int sum = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Cells n = this.chunks.get(class_1923.method_8331(c.cx + dx, c.cz + dz));
                sum += n == null ? 0 : n.version;
            }
        }
        return sum;
    }

    /** All tunnels, each of them once: a long one is found in every chunk it passes. */
    List<Tunnel> tunnels() {
        if (this.renew) {
            this.renew = false;
            List<Tunnel> found = new ArrayList<>(), out = new ArrayList<>();
            for (Cells c : this.chunks.values()) {
                found.addAll(c.tunnels);
            }
            found.sort((a, b) -> Integer.compare(b.length(), a.length()));
            LongOpenHashSet taken = new LongOpenHashSet();
            for (Tunnel t : found) {
                int known = 0;
                for (int i = 0; i < t.length(); i++) {
                    known += taken.contains(t.cell(i)) ? 1 : 0;
                }
                if (known * 2 > t.length()) {
                    continue;
                }
                out.add(t);
                for (int i = 0; i < t.length(); i++) {
                    int x = t.line.cellX(i), z = t.line.cellZ(i);
                    for (int k = 0; k < 27; k++) {
                        taken.add(class_2338.method_10064(x + k % 3 - 1, t.y() + k / 9 - 1, z + k / 3 % 3 - 1));
                    }
                }
            }
            this.all = out;
        }
        return this.all;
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
            return TunnelTrace.OPEN; // air and cave air
        }
        String id = class_7923.field_41175.method_10221(b).method_12832();
        switch (id) {
            case "cobweb", "oak_fence", "dark_oak_fence", "oak_planks", "dark_oak_planks":
                return TunnelTrace.MINESHAFT;
            case "tuff_bricks", "polished_tuff", "chiseled_tuff", "chiseled_tuff_bricks", "cracked_stone_bricks", "mossy_stone_bricks":
                return TunnelTrace.CHAMBER;
            case "water", "lava":
                return TunnelTrace.LIQUID;
            case "redstone_wire", "ladder", "tripwire", "string":
                return TunnelTrace.OPEN;
            default:
        }
        if (id.endsWith("rail")) {
            return TunnelTrace.RAIL;
        }
        // what people leave in a tunnel without blocking it
        if (id.endsWith("torch") || id.endsWith("_carpet") || id.endsWith("_button") || id.endsWith("_sign")) {
            return TunnelTrace.OPEN;
        }
        return id.startsWith("infested_") ? TunnelTrace.CHAMBER : b.method_9564().method_26225() ? TunnelTrace.SOLID : TunnelTrace.OTHER;
    }

    private void read(class_638 level, int cx, int cz, long key) {
        class_2818 chunk = level.method_8497(cx, cz);
        class_2826[] sections = chunk.method_12006();
        this.minY = chunk.method_31607();
        int n = Math.min(sections.length, (TOP - this.minY + 15) >> 4);
        this.height = Math.max(0, n * 16);
        Cells c = this.chunks.computeIfAbsent(key, k -> new Cells(cx, cz));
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
                Arrays.fill(c.data, base, base + 4096, this.overworld && this.minY + i * 16 < 0 ? TunnelTrace.HIDDEN : TunnelTrace.OPEN);
                continue;
            }
            if (!section.method_19523(s -> kind(s) != TunnelTrace.SOLID)) {
                Arrays.fill(c.data, base, base + 4096, TunnelTrace.SOLID);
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
        int hash = Arrays.hashCode(c.data);
        if (c.version == 0 || hash != c.hash) {
            c.hash = hash;
            c.version++;
        }
    }

    private byte at(int x, int y, int z) {
        int h = y - this.minY;
        if (h < 0 || h >= this.height) {
            return TunnelTrace.OTHER;
        }
        long key = class_1923.method_8331(x >> 4, z >> 4);
        if (key != this.lastKey) {
            this.lastKey = key;
            this.last = this.chunks.get(key);
        }
        Cells c = this.last;
        return c == null || c.data == null || c.data.length != this.height * 256 ? TunnelTrace.HIDDEN : c.data[h << 8 | (z & 15) << 4 | x & 15];
    }
}
