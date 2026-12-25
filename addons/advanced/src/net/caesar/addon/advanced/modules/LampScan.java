package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1944;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2804;
import net.minecraft.class_3562;
import net.minecraft.class_4076;
import net.minecraft.class_638;
import net.minecraft.class_7923;

/**
 * Finds lamps by the light around them, also where the server hides the blocks. Light falls by one per block: the block no neighbour
 * outshines is the lamp itself. Used by {@link LightFinderModule} and {@link BaseRadarModule}.
 */
final class LampScan {
    /** Hidden blocks of full light that touch: from this many on it is a lava pool, not a lamp. */
    static final int LAVA_POOL = 4;
    private static final int LAVA_REACH = 4;
    private static final int MAX_PER_CHUNK = 200;

    private LampScan() {
    }

    /** hidden: the client sees no lamp there, so the server keeps the block to itself. */
    record Light(int x, int y, int z, int level, boolean hidden) {
        class_243 center() {
            return new class_243(this.x + 0.5, this.y + 0.5, this.z + 0.5);
        }

        /** Torches (14) say most; full light is lava just as often. */
        float weight() {
            return switch (this.level) {
                case 15 -> this.hidden ? 1.5f : 3.0f;
                case 14, 13 -> 3.0f;
                case 10, 11, 12 -> 2.0f;
                default -> 1.0f;
            };
        }
    }

    /** The brightest spots of a chunk; deepLight: there is any light below Y 0. */
    record Result(Glow glow, Long2IntOpenHashMap peaks, boolean deepLight) {
        List<Light> lamps(class_638 level, boolean ignoreNatural, boolean ignoreStructures) {
            List<Light> out = new ArrayList<>();
            LongOpenHashSet lava = new LongOpenHashSet();
            class_2338.class_2339 at = new class_2338.class_2339();
            for (long pos : this.peaks.keySet()) {
                int light = this.peaks.get(pos);
                at.method_16363(pos);
                class_2680 state = level.method_8320(at);
                boolean hidden = state.method_26213() < light;
                if (!hidden && ignoreNatural && isNatural(id(state))) {
                    continue;
                }
                if (hidden && ignoreNatural && (light == 15 ? lava.contains(pos) || isLavaPool(this.glow, pos, lava) : this.besideLava(level, pos))) {
                    continue;
                }
                if (ignoreStructures && nearStructure(level, pos)) {
                    continue;
                }
                out.add(new Light(class_2338.method_10061(pos), class_2338.method_10071(pos), class_2338.method_10083(pos), light, hidden));
                if (out.size() >= MAX_PER_CHUNK) {
                    break;
                }
            }
            return out;
        }

        /** Where lava flows its light is a little behind: what shines right next to it is no torch. */
        private boolean besideLava(class_638 level, long pos) {
            class_2338.class_2339 at = new class_2338.class_2339();
            int x = class_2338.method_10061(pos), y = class_2338.method_10071(pos), z = class_2338.method_10083(pos);
            for (int dy = -LAVA_REACH; dy <= LAVA_REACH; dy++) {
                for (int dx = -LAVA_REACH; dx <= LAVA_REACH; dx++) {
                    for (int dz = -LAVA_REACH; dz <= LAVA_REACH; dz++) {
                        if (this.glow.at(x + dx, y + dy, z + dz) == 15 || level.method_8320(at.method_10103(x + dx, y + dy, z + dz)).method_27852(class_2246.field_10164)) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }
    }

    /** Looks at the light of at least min below top, or gives null while the chunks around are not all loaded. */
    static Result scan(class_638 level, int cx, int cz, int top, int min) {
        // the light of a lamp reaches into the next chunk: without that chunk its edge would look like a lamp
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx == 0 || dz == 0) && !level.method_2935().method_12123(cx + dx, cz + dz)) {
                    return null;
                }
            }
        }
        Glow block = new Glow(level.method_2935().method_12130().method_15562(class_1944.field_9282));
        Long2IntOpenHashMap peaks = new Long2IntOpenHashMap();
        boolean deep = false;
        for (int sy = level.method_31607() >> 4; sy << 4 < top; sy++) {
            class_2804 data = block.section(cx, sy, cz);
            if (data == null || data.method_12146()) {
                continue;
            }
            deep |= sy < 0;
            for (int y = 0; y < 16 && (sy << 4) + y < top; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        int light = data.method_12139(x, y, z);
                        if (light >= min && isPeak(block, data, (cx << 4) + x, (sy << 4) + y, (cz << 4) + z, light)) {
                            peaks.put(class_2338.method_10064((cx << 4) + x, (sy << 4) + y, (cz << 4) + z), light);
                        }
                    }
                }
            }
        }
        return new Result(block, peaks, deep);
    }

    /** True when no neighbour is brighter. */
    private static boolean isPeak(Glow block, class_2804 data, int x, int y, int z, int light) {
        if (light == 15) {
            return true;
        }
        int lx = x & 15, ly = y & 15, lz = z & 15;
        for (class_2350 d : class_2350.values()) {
            int nx = lx + d.method_10148(), ny = ly + d.method_10164(), nz = lz + d.method_10165();
            int near = ((nx | ny | nz) & ~15) == 0 ? data.method_12139(nx, ny, nz) : block.at(x + d.method_10148(), y + d.method_10164(), z + d.method_10165());
            boolean otherChunk = ((nx | nz) & ~15) != 0;
            if (near > light || near == 0 && otherChunk && light < 13) { // weak light cut off at a chunk edge comes from a lamp over there
                return false;
            }
        }
        return true;
    }

    /** Follows touching blocks of full light; a pool is remembered so that each one is only walked once. */
    static boolean isLavaPool(Glow block, long start, LongOpenHashSet lava) {
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        class_2338.class_2339 at = new class_2338.class_2339();
        seen.add(start);
        queue.enqueue(start);
        while (!queue.isEmpty() && seen.size() < 256) {
            long pos = queue.dequeueLong();
            for (class_2350 d : class_2350.values()) {
                at.method_16363(pos).method_10098(d);
                if (block.at(at.method_10263(), at.method_10264(), at.method_10260()) == 15 && seen.add(at.method_10063())) {
                    queue.enqueue(at.method_10063());
                }
            }
        }
        if (seen.size() < LAVA_POOL) {
            return false;
        }
        lava.addAll(seen);
        return true;
    }

    static String id(class_2680 state) {
        return class_7923.field_41175.method_10221(state.method_26204()).method_12832();
    }

    /** Blocks that shine without anyone placing them. */
    static boolean isNatural(String id) {
        return switch (id) {
            case "lava", "fire", "soul_fire", "magma_block", "glow_lichen", "sea_pickle", "brown_mushroom", "cave_vines", "cave_vines_plant", "sculk_catalyst", "sculk_sensor",
                "calibrated_sculk_sensor", "firefly_bush", "trial_spawner", "vault", "end_portal", "nether_portal", "end_gateway" -> true;
            default -> id.contains("amethyst") || id.endsWith("_ore");
        };
    }

    /** Lamps of mineshafts, trial chambers and ancient cities stand next to blocks players rarely use together with light. */
    static boolean nearStructure(class_638 level, long pos) {
        class_2338.class_2339 at = new class_2338.class_2339();
        int x = class_2338.method_10061(pos), y = class_2338.method_10071(pos), z = class_2338.method_10083(pos);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    class_2680 state = level.method_8320(at.method_10103(x + dx, y + dy, z + dz));
                    if (state.method_26215()) {
                        continue;
                    }
                    switch (id(state)) {
                        case "cobweb", "trial_spawner", "vault", "chiseled_tuff_bricks", "tuff_bricks", "polished_tuff", "waxed_cut_copper", "waxed_oxidized_cut_copper", "reinforced_deepslate", "sculk",
                            "sculk_shrieker", "cracked_deepslate_tiles", "cracked_deepslate_bricks" -> {
                            return true;
                        }
                        default -> {
                        }
                    }
                }
            }
        }
        return false;
    }

    /** Block light of the newest state: the engine's own per-block value runs behind while chunks load, which looked like lamps. */
    static final class Glow {
        private final class_3562 light;
        private final Long2ObjectOpenHashMap<class_2804> sections = new Long2ObjectOpenHashMap<>();

        Glow(class_3562 light) {
            this.light = light;
        }

        class_2804 section(int sx, int sy, int sz) {
            long key = class_4076.method_18685(sx, sy, sz);
            class_2804 data = this.sections.get(key);
            if (data == null && !this.sections.containsKey(key)) {
                this.sections.put(key, data = this.light.method_15544(class_4076.method_18676(sx, sy, sz)));
            }
            return data;
        }

        int at(int x, int y, int z) {
            class_2804 data = this.section(x >> 4, y >> 4, z >> 4);
            return data == null ? 0 : data.method_12139(x & 15, y & 15, z & 15);
        }
    }
}
