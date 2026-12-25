package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1923;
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
 * outshines is the lamp itself. Where the client sees real air, water or plants there is no lamp, whatever the light says: such light is
 * only what is left of a source further away. Used by {@link LightFinderModule} and {@link BaseRadarModule}.
 */
final class LampScan {
    /** Hidden blocks of full light that touch: from this many on it is lava. Even what drips down a wall is two blocks, while lamps mostly hang alone. */
    static final int LAVA_POOL = 2;
    private static final int LAVA_REACH = 4;
    private static final int MAX_PER_CHUNK = 200;
    /** Torches of copper and normal ones; end rods and glow berries are the only other things as bright. */
    static final int TORCH = 14;
    /** Two weaker lamps side by side are so rare that equal light next to each other only means that its source is gone. */
    private static final int SIDE_BY_SIDE = 13;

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

    /** The brightest spots of a chunk; marks: those as bright as the old lamps of natural structures; deepLight: there is any light below Y 0. */
    record Result(Glow glow, Long2IntOpenHashMap peaks, Long2IntOpenHashMap marks, boolean deepLight) {
        /** The lights that tell {@link Structures} what is built here, also where their blocks are hidden. */
        List<Light> structureLights(class_638 level) {
            List<Light> out = new ArrayList<>();
            class_2338.class_2339 at = new class_2338.class_2339();
            for (long pos : this.marks.keySet()) {
                int light = this.marks.get(pos);
                class_2680 state = level.method_8320(at.method_16363(pos));
                boolean hidden = state.method_26213() < light;
                if (hidden ? isSource(this.glow, pos, light) : Structures.isTypical(id(state))) {
                    out.add(new Light(at.method_10263(), at.method_10264(), at.method_10260(), light, hidden));
                }
            }
            return out;
        }

        List<Light> lamps(class_638 level, boolean ignoreNatural, boolean ignoreStructures, boolean ignoreTorches) {
            List<Light> out = new ArrayList<>();
            LongOpenHashSet lava = new LongOpenHashSet();
            class_2338.class_2339 at = new class_2338.class_2339();
            if (ignoreNatural) {
                for (long pos : this.peaks.keySet()) {
                    if (this.peaks.get(pos) == 15 && !lava.contains(pos) && level.method_8320(at.method_16363(pos)).method_26213() < 15) {
                        isLavaPool(this.glow, pos, lava);
                    }
                }
            }
            for (long pos : this.peaks.keySet()) {
                int light = this.peaks.get(pos);
                class_2680 state = level.method_8320(at.method_16363(pos));
                boolean hidden = state.method_26213() < light;
                if (ignoreNatural && (!hidden ? isNatural(id(state)) : lava.contains(pos))) {
                    continue;
                }
                if (ignoreTorches && (hidden ? light == TORCH : isTorch(id(state)))) {
                    continue;
                }
                if (hidden && (!isSource(this.glow, pos, light) || !HiddenGround.hides(level, at, state)
                        || ignoreNatural && (light == 15 && isSpring(this.glow, pos) || this.besideLava(level, pos, light == 15 ? lava : null)))) {
                    continue;
                }
                if (ignoreStructures && nearStructure(level, pos)) {
                    continue;
                }
                out.add(new Light(at.method_10263(), at.method_10264(), at.method_10260(), light, hidden));
                if (out.size() >= MAX_PER_CHUNK) {
                    break;
                }
            }
            return out;
        }

        /** Where lava flows its light is a little behind: what shines right next to it is no torch. known: the lava there is; without it all full light counts. */
        private boolean besideLava(class_638 level, long pos, LongOpenHashSet known) {
            class_2338.class_2339 at = new class_2338.class_2339();
            int x = class_2338.method_10061(pos), y = class_2338.method_10071(pos), z = class_2338.method_10083(pos);
            for (int dy = -LAVA_REACH; dy <= LAVA_REACH; dy++) {
                for (int dx = -LAVA_REACH; dx <= LAVA_REACH; dx++) {
                    for (int dz = -LAVA_REACH; dz <= LAVA_REACH; dz++) {
                        if ((known == null ? this.glow.at(x + dx, y + dy, z + dz) == 15 : known.contains(class_2338.method_10064(x + dx, y + dy, z + dz))) || level.method_8320(at.method_10103(x + dx, y + dy, z + dz)).method_27852(class_2246.field_10164)) {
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
        Long2IntOpenHashMap peaks = new Long2IntOpenHashMap(), marks = new Long2IntOpenHashMap();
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
                        boolean mark = Structures.isTypical(light);
                        if ((light >= min || mark) && isPeak(block, data, (cx << 4) + x, (sy << 4) + y, (cz << 4) + z, light)) {
                            long pos = class_2338.method_10064((cx << 4) + x, (sy << 4) + y, (cz << 4) + z);
                            if (light >= min) {
                                peaks.put(pos, light);
                            }
                            if (mark) {
                                marks.put(pos, light);
                            }
                        }
                    }
                }
            }
        }
        return new Result(block, peaks, marks, deep);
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

    /**
     * True when the light around fits a lamp right here: one step darker on every open side, dark where there is rock. Light that falls off faster was cut
     * off from its source, by a chunk the server sent later or without its light.
     */
    static boolean isSource(Glow block, long pos, int light) {
        int x = class_2338.method_10061(pos), y = class_2338.method_10071(pos), z = class_2338.method_10083(pos), lit = 0;
        for (class_2350 d : class_2350.values()) {
            int nx = x + d.method_10148(), ny = y + d.method_10164(), nz = z + d.method_10165(), near = block.at(nx, ny, nz);
            if (near == 0) {
                // rock, or a part of the world without light data, where the real source may be
                if (((nx ^ x | ny ^ y | nz ^ z) & ~15) != 0 && light < 15 && block.isDark(nx >> 4, ny >> 4, nz >> 4)) {
                    return false;
                }
            } else if (near < light - 1 || near > light || near == light && light < SIDE_BY_SIDE) {
                return false;
            } else {
                lit++;
            }
        }
        return lit > 0;
    }

    /**
     * True for full light with rock above, below and around it and a single open side: lava springs are made like that, and their light may be sent
     * as it was before the lava flowed. Lamps stand on something, hang from it or sit in the floor or the ceiling.
     */
    static boolean isSpring(Glow block, long pos) {
        int x = class_2338.method_10061(pos), y = class_2338.method_10071(pos), z = class_2338.method_10083(pos), open = 0;
        for (class_2350 d : class_2350.values()) {
            if (block.at(x + d.method_10148(), y + d.method_10164(), z + d.method_10165()) > 0) {
                open += d.method_10164() == 0 ? 1 : 2;
            }
        }
        return open == 1;
    }

    /** Follows touching blocks of full light. A pool is remembered, so that each one is only walked once. */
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
                "calibrated_sculk_sensor", "firefly_bush", "trial_spawner", "vault", "end_portal", "nether_portal", "end_gateway", "light" -> true;
            default -> id.contains("amethyst") || id.endsWith("_ore");
        };
    }

    /** Torches people leave behind in every cave. Redstone torches are part of a machine and not meant. */
    static boolean isTorch(String id) {
        return switch (id) {
            case "torch", "wall_torch", "soul_torch", "soul_wall_torch", "copper_torch", "copper_wall_torch" -> true;
            default -> false;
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

    /**
     * Tells trial chambers and ancient cities by their light, where the server hides the blocks. A chamber has dozens of old copper bulbs, which shine
     * at 8 and 12; next to nothing else that people build with does. The soul lanterns and soul fires of a city shine at 10 and stand close together.
     */
    static final class Structures {
        private static final int OLD_BULB = 8, WORN_BULB = 12, SOUL = 10;
        /** So many of them within REACH chunks and one section up or down are no accident. */
        private static final int REACH = 2, BULBS = 3, SOULS = 5;
        private final Long2IntOpenHashMap bulbs = new Long2IntOpenHashMap(), souls = new Long2IntOpenHashMap();
        private final Long2BooleanOpenHashMap answers = new Long2BooleanOpenHashMap();
        private final LongSet scanned;

        /** scanned: the chunks whose lights are known. At the edge of them a single old bulb has to do. */
        Structures(LongSet scanned) {
            this.scanned = scanned;
        }

        static boolean isTypical(int light) {
            return light == OLD_BULB || light == WORN_BULB || light == SOUL;
        }

        static boolean isTypical(String id) {
            return id.endsWith("copper_bulb") || id.equals("soul_lantern") || id.equals("soul_fire");
        }

        void add(Light l) {
            (l.level == SOUL ? this.souls : this.bulbs).addTo(section(l), 1);
        }

        boolean contains(Light l) {
            return this.answers.computeIfAbsent(section(l), (long key) -> {
                int x = class_4076.method_18686(key), y = class_4076.method_18689(key), z = class_4076.method_18690(key), old = 0, soul = 0;
                boolean whole = true;
                for (int dx = -REACH; dx <= REACH; dx++) {
                    for (int dz = -REACH; dz <= REACH; dz++) {
                        whole &= this.scanned.contains(class_1923.method_8331(x + dx, z + dz));
                        for (int dy = -1; dy <= 1; dy++) {
                            long near = class_4076.method_18685(x + dx, y + dy, z + dz);
                            old += this.bulbs.get(near);
                            soul += this.souls.get(near);
                        }
                    }
                }
                return old >= (whole ? BULBS : 1) || soul >= SOULS;
            });
        }

        private static long section(Light l) {
            return class_4076.method_18685(l.x >> 4, l.y >> 4, l.z >> 4);
        }
    }

    /** Block light of the newest state: the engine's own per-block value runs behind while chunks load, which looked like lamps. */
    static final class Glow {
        private final class_3562 light;
        private final Long2ObjectOpenHashMap<class_2804> sections = new Long2ObjectOpenHashMap<>();
        private final Long2BooleanOpenHashMap dark = new Long2BooleanOpenHashMap();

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

        /** No light at all in this section, or nothing known about it. */
        boolean isDark(int sx, int sy, int sz) {
            return this.dark.computeIfAbsent(class_4076.method_18685(sx, sy, sz), (long key) -> {
                class_2804 data = this.section(sx, sy, sz);
                if (data == null || data.method_12146()) {
                    return true;
                }
                for (byte b : data.method_12137()) {
                    if (b != 0) {
                        return false;
                    }
                }
                return true;
            });
        }
    }
}
