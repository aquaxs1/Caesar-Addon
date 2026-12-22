package net.caesar.addon.advanced.modules;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_7923;

/**
 * Finds what digging leaves behind in the terrain the server sent: straight shafts (one block wide, or one by two) and
 * straight tunnels one block wide and two high. Caves are never that regular over a dozen blocks. Also knows which
 * blocks are redstone machinery. Used by Base Finder and Base Outline.
 */
final class DugTerrain {
    static final int MIN_SHAFT = 12;
    static final int MIN_TUNNEL = 12;
    /** Digging is searched below this height; above it the surface makes too many odd shapes. */
    static final int TOP = 60;
    private static final byte SOLID = 1, OPEN = 2;

    private static final Set<String> MACHINES = Set.of("observer", "piston", "sticky_piston", "repeater", "comparator", "redstone_wire",
        "redstone_block", "redstone_lamp", "redstone_torch", "redstone_wall_torch", "target", "hopper", "dropper", "dispenser", "crafter",
        "daylight_detector", "powered_rail", "detector_rail", "activator_rail", "slime_block", "honey_block", "lever", "tripwire_hook");
    private static final Map<class_2248, Boolean> MACHINE_CACHE = new IdentityHashMap<>();

    /** Shafts and tunnels of one chunk; the position is the middle of the longest one. */
    static final class Result {
        int shafts, shaftDepth, tunnels, tunnelLength;
        int x, y, z;
        private int best;

        private void found(int length, int x, int y, int z) {
            if (length > this.best) {
                this.best = length;
                this.x = x;
                this.y = y;
                this.z = z;
            }
        }

        boolean any() {
            return this.shafts + this.tunnels > 0;
        }
    }

    private DugTerrain() {
    }

    static boolean machine(class_2680 state) {
        return MACHINE_CACHE.computeIfAbsent(state.method_26204(), b -> MACHINES.contains(class_7923.field_41175.method_10221(b).method_12832()));
    }

    static Result scan(class_2818 chunk, int limitY) {
        Result out = new Result();
        class_2826[] sections = chunk.method_12006();
        int minY = chunk.method_31607();
        int top = Math.min(TOP, limitY) - minY;
        int n = Math.min(sections.length, (top + 15) >> 4);
        if (n <= 0) {
            return out;
        }
        int height = n * 16;
        byte[] cells = new byte[height * 256];
        boolean open = false;
        for (int i = 0; i < n; i++) {
            class_2826 section = sections[i];
            if (section == null || section.method_38292()) {
                continue; // only air: hidden or empty, nothing to see
            }
            boolean mixed = section.method_19523(DugTerrain::open);
            open |= mixed;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        class_2680 st = mixed ? section.method_12254(x, y, z) : null;
                        cells[at(x, i * 16 + y, z)] = st == null || st.method_26225() ? SOLID : open(st) ? OPEN : 0;
                    }
                }
            }
        }
        if (!open) {
            return out;
        }
        int x0 = chunk.method_12004().field_9181 << 4, z0 = chunk.method_12004().field_9180 << 4;
        for (int x = 1; x < 15; x++) {
            for (int z = 1; z < 15; z++) {
                shaft(cells, height, x, z, 1, 1, out, x0, minY, z0);
                if (x < 14) {
                    shaft(cells, height, x, z, 2, 1, out, x0, minY, z0);
                }
                if (z < 14) {
                    shaft(cells, height, x, z, 1, 2, out, x0, minY, z0);
                }
            }
        }
        for (int y = 1; y < height - 2; y++) {
            for (int line = 1; line < 15; line++) {
                tunnel(cells, y, line, true, out, x0, minY, z0);
                tunnel(cells, y, line, false, out, x0, minY, z0);
            }
        }
        return out;
    }

    private static boolean open(class_2680 st) {
        class_2248 b = st.method_26204();
        // carved caves are "cave_air"; ladders and torches are what people leave in a shaft
        return b == class_2246.field_10124 || b == class_2246.field_9983 || b == class_2246.field_10336 || b == class_2246.field_10099;
    }

    private static int at(int x, int y, int z) {
        return y << 8 | z << 4 | x;
    }

    private static void shaft(byte[] c, int height, int x, int z, int w, int d, Result out, int x0, int minY, int z0) {
        int run = 0;
        for (int y = 0; y <= height; y++) {
            if (y < height && shaftLayer(c, x, y, z, w, d)) {
                run++;
                continue;
            }
            if (run >= MIN_SHAFT) {
                out.shafts++;
                out.shaftDepth = Math.max(out.shaftDepth, run);
                out.found(run, x0 + x, minY + y - run / 2, z0 + z);
            }
            run = 0;
        }
    }

    private static boolean shaftLayer(byte[] c, int x, int y, int z, int w, int d) {
        for (int i = 0; i < w; i++) {
            for (int k = 0; k < d; k++) {
                if (c[at(x + i, y, z + k)] != OPEN) {
                    return false;
                }
            }
        }
        for (int i = 0; i < w; i++) {
            if (c[at(x + i, y, z - 1)] != SOLID || c[at(x + i, y, z + d)] != SOLID) {
                return false;
            }
        }
        for (int k = 0; k < d; k++) {
            if (c[at(x - 1, y, z + k)] != SOLID || c[at(x + w, y, z + k)] != SOLID) {
                return false;
            }
        }
        return true;
    }

    private static void tunnel(byte[] c, int y, int line, boolean alongX, Result out, int x0, int minY, int z0) {
        int run = 0;
        for (int i = 0; i <= 16; i++) {
            if (i < 16 && tunnelSlice(c, alongX ? i : line, y, alongX ? line : i, alongX ? 0 : 1, alongX ? 1 : 0)) {
                run++;
                continue;
            }
            if (run >= MIN_TUNNEL) {
                int mid = i - run / 2 - 1;
                out.tunnels++;
                out.tunnelLength = Math.max(out.tunnelLength, run);
                out.found(run, x0 + (alongX ? mid : line), minY + y, z0 + (alongX ? line : mid));
            }
            run = 0;
        }
    }

    private static boolean tunnelSlice(byte[] c, int x, int y, int z, int sx, int sz) {
        return c[at(x, y, z)] == OPEN && c[at(x, y + 1, z)] == OPEN && c[at(x, y - 1, z)] == SOLID && c[at(x, y + 2, z)] == SOLID
            && c[at(x + sx, y, z + sz)] == SOLID && c[at(x - sx, y, z - sz)] == SOLID
            && c[at(x + sx, y + 1, z + sz)] == SOLID && c[at(x - sx, y + 1, z - sz)] == SOLID;
    }
}
