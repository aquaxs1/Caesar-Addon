package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_638;

/**
 * Tells what a server keeps to itself (anti-xray) from what is really there. Hidden ground arrives as plain rock or as nothing at all, and turns into
 * the real blocks bit by bit while you walk. Such updates look like somebody digging and building: {@link #isShownOnly} sorts them out. One of
 * these per module, fed with every block update and every broken block, and asked at the end of the tick.
 */
final class HiddenGround {
    /** A lamp or a chest has a floor, a wall or a ceiling this close; so many blocks around it are enough to tell that the ground here is shown. */
    private static final int AROUND = 3, SOME_BLOCKS = 3;
    /** Looks for the floor in five by five columns this far apart. Even the largest cave has one, ground sent as air has none. */
    private static final int COLUMNS = 3, FLOORS = 13;
    /** The bottom layers of bedrock may be sent as they are. */
    private static final int BEDROCK = 5;
    /** The block itself changes up to this long after the server tells that it was broken. */
    private static final long BROKEN_MS = 3000L;
    /** This much rock coming or going in one section within one or two seconds, without anybody breaking it: the server is showing or hiding ground there. */
    private static final int SHOWING = 3, SHOWING_TICKS = 20;

    private static final Map<class_2248, Boolean> ROCK = new IdentityHashMap<>();

    /** Blocks somebody really broke, with the time. Filled on the network thread. */
    private final Map<Long, Long> broken = new ConcurrentHashMap<>();
    /** Per section: how much rock came or went lately, and in the SHOWING_TICKS before. */
    private Long2IntOpenHashMap rock = new Long2IntOpenHashMap(), rockBefore = new Long2IntOpenHashMap();
    private int ticks;

    /** The server tells everybody within 64 blocks when a block is broken by hand (level event 2001). Ground it only shows comes without. */
    void broke(class_2338 pos) {
        if (this.broken.size() < 20_000) {
            this.broken.put(pos.method_10063(), System.currentTimeMillis());
        }
    }

    boolean wasBroken(class_2338 pos) {
        return this.broken.containsKey(pos.method_10063());
    }

    void update(class_2338 pos, class_2680 was, class_2680 now) {
        if (was.method_26204() != now.method_26204() && (isRock(was) || isRock(now)) && !this.wasBroken(pos)) {
            this.rock.addTo(section(pos), 1);
        }
    }

    void endTick() {
        if (++this.ticks % SHOWING_TICKS == 0) {
            Long2IntOpenHashMap old = this.rockBefore;
            this.rockBefore = this.rock;
            this.rock = old;
            old.clear();
        }
        long now = System.currentTimeMillis();
        this.broken.values().removeIf(at -> now - at > BROKEN_MS);
    }

    void clear() {
        this.rock.clear();
        this.rockBefore.clear();
        this.broken.clear();
    }

    /**
     * True when this update only shows or hides what was there before: rock does not turn into a chest or a room by itself. Blocks that merely
     * switch, open or move (the same block before and after) are always real.
     */
    boolean isShownOnly(class_638 level, class_2338 pos, class_2680 was, class_2680 now) {
        if (was.method_26204() == now.method_26204() || this.wasBroken(pos)) {
            return false;
        }
        long section = section(pos);
        return isRock(was) || isRock(now) || this.rock.get(section) + this.rockBefore.get(section) >= SHOWING || isEmpty(level, pos.method_10263(), pos.method_10264(), pos.method_10260());
    }

    private static long section(class_2338 pos) {
        return class_2338.method_10064(pos.method_10263() >> 4, pos.method_10264() >> 4, pos.method_10260() >> 4);
    }

    /** What the ground is made of, and what servers fill hidden places with. Game thread only. */
    static boolean isRock(class_2680 state) {
        return state.method_26216() && ROCK.computeIfAbsent(state.method_26204(), b -> isRock(LampScan.id(state)));
    }

    private static boolean isRock(String id) {
        return switch (id) {
            case "stone", "deepslate", "tuff", "granite", "diorite", "andesite", "calcite", "smooth_basalt", "dripstone_block", "dirt", "coarse_dirt", "rooted_dirt", "gravel", "clay", "bedrock", "sandstone", "sand",
                "red_sand", "red_sandstone", "infested_stone", "infested_deepslate", "moss_block", "mud", "netherrack", "basalt", "blackstone", "end_stone", "obsidian", "sculk", "raw_iron_block",
                "raw_copper_block", "grass_block", "podzol", "mycelium", "snow_block", "terracotta" -> true;
            default -> id.endsWith("_ore");
        };
    }

    /** True when the server can keep a block to itself here: the client sees rock, or ground that was sent as empty. */
    static boolean hides(class_638 level, class_2338 pos, class_2680 state) {
        return state.method_26215() ? isEmpty(level, pos.method_10263(), pos.method_10264(), pos.method_10260()) : state.method_26216();
    }

    /** True where the ground around was sent as air: nothing at all close by, and no floor however far down. */
    static boolean isEmpty(class_638 level, int x, int y, int z) {
        class_2338.class_2339 at = new class_2338.class_2339();
        int blocks = 0;
        for (int dy = -AROUND; dy <= AROUND; dy++) {
            for (int dx = -AROUND; dx <= AROUND; dx++) {
                for (int dz = -AROUND; dz <= AROUND; dz++) {
                    if ((dx | dy | dz) != 0 && !level.method_8320(at.method_10103(x + dx, y + dy, z + dz)).method_26215() && ++blocks >= SOME_BLOCKS) {
                        return false;
                    }
                }
            }
        }
        int bottom = level.method_31607() + BEDROCK, floors = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int below = y - 1; below >= bottom; below--) {
                    if (!level.method_8320(at.method_10103(x + dx * COLUMNS, below, z + dz * COLUMNS)).method_26215()) {
                        floors++;
                        break;
                    }
                }
            }
        }
        return floors < FLOORS;
    }
}
