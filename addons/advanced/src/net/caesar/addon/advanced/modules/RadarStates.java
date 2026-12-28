package net.caesar.addon.advanced.modules;

import java.util.function.IntFunction;
import java.util.function.IntPredicate;

/**
 * What {@link BaseRadarModule} has to know about each block state, by the number chunk data uses for it. Filled once from
 * the texts of the block states ("kelp[age=3]"), so it knows nothing about the game itself.
 */
final class RadarStates {
    static final byte OTHER = 0, AIR = 1, WATER = 2, KELP = 3, KELP_PLANT = 4, CANE = 5, CACTUS = 6, CACTUS_FLOWER = 7, COCOA = 8, CAVE_VINES = 9, DYING_LEAVES = 10, WEEPING_VINES = 11, TWISTING_VINES = 12,
        LEAVES = 13;
    /** Kinds of machines and storage, see {@link #gear}. */
    static final byte NONE = 0, HOPPER = 1, STORE = 2, ENDER = 3, SHULKER = 4, FURNACE = 5, OBSERVER = 6, PISTON = 7, DISPENSER = 8, WIRE = 9, CRAFTER = 10, BEACON = 11, ENCHANTING = 12, GEARS = 13;

    private final byte[] kind, age, gear;
    /** See {@link #worth}. */
    private final byte[] worth;
    /** Blocks that do not hide what is behind them, and those of them that are water or lava or stand in it. */
    private final boolean[] clear, wet;
    /** Blocks nature never puts anywhere, and those only villages have, so that they mean something below Y 0 alone. */
    private final boolean[] made, village;
    private final boolean[] entity;
    /** Blocks the world generator fills whole sections with; hidden ground is sent as one of them as well. */
    private final boolean[] filler;
    /** Blocks servers take out of the ground or put into it against x-ray. */
    private final boolean[] masked;
    /** Blocks the last steps of the world generator lay down or move. */
    private final boolean[] laid;
    /** Ground that servers put over blocks they do not want to show. */
    private final boolean[] cover;
    /** Blocks of trial chambers, ancient cities and strongholds, which have machines and chests of their own. */
    private final boolean[] structure;
    /** Blocks that show that there is a village, with chests, barrels and furnaces of its own. */
    private final boolean[] homes;
    /** Blocks that change their state on their own or with the ones beside them, so that a change of state tells nothing. */
    private final boolean[] idle;
    private final String[] names;
    /** Number of the block a state belongs to; states of one block stand together. */
    private final int[] block;
    private int blocks;

    RadarStates(int size, IntFunction<String> text, IntPredicate hasBlockEntity, IntPredicate hidesOthers) {
        this.kind = new byte[size];
        this.age = new byte[size];
        this.made = new boolean[size];
        this.village = new boolean[size];
        this.entity = new boolean[size];
        this.filler = new boolean[size];
        this.masked = new boolean[size];
        this.laid = new boolean[size];
        this.gear = new byte[size];
        this.worth = new byte[size];
        this.clear = new boolean[size];
        this.wet = new boolean[size];
        this.cover = new boolean[size];
        this.structure = new boolean[size];
        this.homes = new boolean[size];
        this.idle = new boolean[size];
        this.names = new String[size];
        this.block = new int[size];
        for (int i = 0; i < size; i++) {
            String s = text.apply(i);
            int bracket = s.indexOf('[');
            String name = bracket < 0 ? s : s.substring(0, bracket);
            this.names[i] = name.intern();
            if (i > 0 && !name.equals(this.names[i - 1])) {
                this.blocks++;
            }
            this.block[i] = this.blocks;
            this.kind[i] = kind(name, s);
            this.age[i] = (byte) number(s, "age=");
            this.made[i] = isMade(name);
            this.village[i] = isVillage(name);
            this.entity[i] = hasBlockEntity.test(i);
            this.masked[i] = isMasked(name);
            this.laid[i] = isLaid(name);
            this.gear[i] = gear(name);
            this.worth[i] = worth(name);
            this.clear[i] = !hidesOthers.test(i);
            this.wet[i] = isWet(name) || s.contains("waterlogged=true");
            this.cover[i] = isCover(name);
            this.structure[i] = isStructure(name);
            this.homes[i] = name.equals("bell") || name.equals("dirt_path");
            this.idle[i] = isIdle(name);
            this.filler[i] = switch (name) {
                case "air", "cave_air", "void_air", "stone", "deepslate", "water", "lava", "bedrock", "netherrack", "end_stone" -> true;
                default -> false;
            };
        }
    }

    private static byte kind(String name, String text) {
        return switch (name) {
            case "air", "cave_air", "void_air" -> AIR;
            case "water" -> WATER;
            case "kelp" -> KELP;
            case "kelp_plant" -> KELP_PLANT;
            case "sugar_cane" -> CANE;
            case "cactus" -> CACTUS;
            case "cactus_flower" -> CACTUS_FLOWER;
            case "cocoa" -> COCOA;
            case "cave_vines" -> CAVE_VINES;
            case "weeping_vines" -> WEEPING_VINES;
            case "twisting_vines" -> TWISTING_VINES;
            default -> !name.endsWith("_leaves") || !text.contains("persistent=false") ? OTHER : text.contains("distance=7") ? DYING_LEAVES : LEAVES;
        };
    }

    private static int number(String text, String key) {
        int at = text.indexOf(key), n = 0;
        if (at < 0) {
            return -1;
        }
        for (at += key.length(); at < text.length() && Character.isDigit(text.charAt(at)); at++) {
            n = n * 10 + text.charAt(at) - '0';
        }
        return n;
    }

    /**
     * Only blocks no structure under the ground has either (checked against all structure files of the game): chests, hoppers, beds, glass, crafting tables and
     * redstone also belong to trial chambers, ancient cities, trail ruins and strongholds and prove nothing.
     */
    static boolean isMade(String name) {
        return switch (name) {
            case "ender_chest", "trapped_chest", "beacon", "conduit", "enchanting_table", "anvil", "chipped_anvil", "respawn_anchor", "lodestone", "observer", "piston", "moving_piston", "daylight_detector",
                "jukebox", "dropper", "crafter", "slime_block", "honey_block", "scaffolding", "netherite_block", "diamond_block", "emerald_block", "iron_block", "end_rod", "powered_rail", "detector_rail",
                "activator_rail", "tinted_glass", "beehive" -> true;
            default -> name.endsWith("shulker_box") || name.endsWith("concrete_powder");
        };
    }

    /** What the anti-xray of Paper hides and mixes in, plus the ground it takes for that. These say nothing about what happened in a chunk. */
    private static boolean isMasked(String name) {
        return switch (name) {
            case "stone", "deepslate", "netherrack", "end_stone", "oak_planks", "clay", "obsidian", "mossy_cobblestone", "raw_iron_block", "raw_copper_block", "raw_gold_block", "ancient_debris",
                "chest", "ender_chest", "spawner" -> true;
            default -> name.endsWith("_ore");
        };
    }

    /**
     * Trees, patches of stone and earth, plants that only the generator plants, and flowing water: a chunk where they are new was only finished now. That is so at the
     * edge of what others explored, where chunks were saved half made or never worked before. It says nothing about somebody being there. Snow and ice are left out: they
     * also come with the weather, and only where a player is near.
     */
    private static boolean isLaid(String name) {
        return switch (name) {
            case "granite", "diorite", "andesite", "tuff", "gravel", "dirt", "coarse_dirt", "rooted_dirt", "podzol", "mud", "sand", "red_sand", "sandstone", "calcite", "smooth_basalt", "magma_block",
                "dripstone_block", "moss_block", "moss_carpet", "pale_moss_block", "pale_moss_carpet", "pale_hanging_moss", "water", "lava", "bubble_column", "packed_ice", "blue_ice",
                "powder_snow", "short_grass", "tall_grass", "fern", "large_fern", "bush", "firefly_bush", "leaf_litter", "dead_bush", "short_dry_grass", "tall_dry_grass", "wildflowers", "pink_petals",
                "dandelion", "poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower", "lily_of_the_valley", "sunflower",
                "lilac", "rose_bush", "peony", "closed_eyeblossom", "open_eyeblossom", "lily_pad", "pumpkin", "melon", "brown_mushroom", "red_mushroom", "mushroom_stem", "bee_nest", "creaking_heart",
                "mangrove_roots", "muddy_mangrove_roots", "mangrove_propagule", "azalea", "flowering_azalea", "big_dripleaf", "big_dripleaf_stem", "small_dripleaf", "hanging_roots", "spore_blossom",
                "sculk", "sculk_vein", "sculk_sensor", "sculk_shrieker", "sculk_catalyst", "sea_pickle", "cobweb", "rail", "oak_fence", "dark_oak_fence" -> true;
            default -> name.endsWith("_leaves") || name.endsWith("_log") || name.endsWith("_mushroom_block") || name.startsWith("infested_") || name.contains("coral");
        };
    }

    /** What farms, sorting systems and storage rooms are built of. */
    private static byte gear(String name) {
        return switch (name) {
            case "hopper" -> HOPPER;
            case "chest", "trapped_chest", "barrel" -> STORE;
            case "ender_chest" -> ENDER;
            case "furnace", "blast_furnace", "smoker" -> FURNACE;
            case "observer" -> OBSERVER;
            case "piston", "sticky_piston" -> PISTON;
            case "dispenser", "dropper" -> DISPENSER;
            case "repeater", "comparator" -> WIRE;
            case "crafter" -> CRAFTER;
            case "beacon" -> BEACON;
            case "enchanting_table" -> ENCHANTING;
            default -> name.endsWith("shulker_box") ? SHULKER : NONE;
        };
    }

    /**
     * How much a block says that stands below ground: 3 for machines, 1 for what rooms are built and furnished with, 0 for everything nature or a structure of this world has down there
     * as well, checked against 31,760 chunks of untouched land and all structure files of the game. What people only carry to bridge a gap, to see or to fight stays out too: planks,
     * end stone, obsidian, crafting tables, glowstone, respawn anchors.
     */
    private static byte worth(String name) {
        return switch (name) {
            case "observer", "piston", "moving_piston", "dropper", "crafter", "slime_block", "honey_block", "daylight_detector", "detector_rail", "activator_rail", "enchanting_table", "beacon", "conduit", "jukebox",
                "lodestone" -> 3;
            case "powered_rail", "ender_chest", "trapped_chest", "anvil", "chipped_anvil", "smoker", "stonecutter", "fletching_table", "iron_block", "diamond_block", "emerald_block", "netherite_block", "lapis_block",
                "end_rod", "shroomlight", "tinted_glass", "smooth_stone" -> 1;
            // trial chambers have these
            case "red_concrete", "white_concrete", "white_stained_glass", "black_stained_glass", "light_gray_stained_glass" -> 0;
            // trail ruins, ancient cities and igloos have these
            case "brown_stained_glass", "brown_stained_glass_pane", "gray_wool", "light_blue_wool", "cyan_wool", "blue_wool", "gray_carpet", "light_blue_carpet", "cyan_carpet", "blue_carpet", "light_gray_carpet",
                "white_carpet", "red_carpet", "moss_carpet", "pale_moss_carpet" -> 0;
            default -> (byte) (name.endsWith("shulker_box") ? 3 : name.endsWith("_concrete") || name.endsWith("_concrete_powder") || name.endsWith("_stained_glass") || name.endsWith("_stained_glass_pane")
                || name.endsWith("_wool") || name.endsWith("_carpet") || name.endsWith("_froglight") || name.contains("quartz") && !name.endsWith("_ore") || name.contains("purpur") || name.contains("nether_brick") ? 1 : 0);
        };
    }

    /** The same for things that are no blocks. Mineshafts only have carts with chests. */
    static int worthOf(String entity) {
        return switch (entity) {
            case "villager", "hopper_minecart", "copper_golem" -> 3;
            case "item_frame", "glow_item_frame", "painting" -> 1;
            default -> 0;
        };
    }

    private static boolean isCover(String name) {
        return switch (name) {
            case "stone", "deepslate", "granite", "diorite", "andesite", "tuff", "gravel", "dirt", "sand", "red_sand", "sandstone", "red_sandstone", "netherrack", "end_stone" -> true;
            default -> name.endsWith("terracotta") && !name.endsWith("glazed_terracotta");
        };
    }

    private static boolean isWet(String name) {
        return switch (name) {
            case "water", "lava", "bubble_column", "kelp", "kelp_plant", "seagrass", "tall_seagrass" -> true;
            default -> false;
        };
    }

    private static boolean isStructure(String name) {
        return switch (name) {
            case "trial_spawner", "vault", "tuff_bricks", "chiseled_tuff_bricks", "reinforced_deepslate", "end_portal_frame" -> true;
            default -> false;
        };
    }

    private static boolean isIdle(String name) {
        return switch (name) {
            case "water", "lava", "bubble_column", "grass_block", "podzol", "mycelium", "snow", "farmland", "fire", "deepslate", "vine", "glow_lichen", "sculk_vein", "redstone_ore", "deepslate_redstone_ore" -> true;
            default -> name.endsWith("_leaves") || name.endsWith("_fence") || name.endsWith("_wall") || name.endsWith("_pane") || name.endsWith("_stairs") || name.endsWith("_log");
        };
    }

    /** Blocks of villages and nether fortresses. Their fields change on their own while somebody walks past. */
    private static boolean isVillage(String name) {
        return switch (name) {
            case "farmland", "nether_wart", "smoker", "stonecutter", "fletching_table" -> true;
            default -> false;
        };
    }

    int size() {
        return this.kind.length;
    }

    /** Which kind of machine or storage block this is, {@link #NONE} for everything else. */
    byte gear(int id) {
        return id >= 0 && id < this.gear.length ? this.gear[id] : NONE;
    }

    int worth(int id) {
        return id >= 0 && id < this.worth.length ? this.worth[id] : 0;
    }

    boolean isClear(int id) {
        return id >= 0 && id < this.clear.length && this.clear[id];
    }

    boolean isWet(int id) {
        return id >= 0 && id < this.wet.length && this.wet[id];
    }

    boolean isCover(int id) {
        return id >= 0 && id < this.cover.length && this.cover[id];
    }

    /** The one rock a server sends in place of all the ground it hides. */
    boolean isRock(int id, boolean deep) {
        return this.name(id).equals(deep ? "deepslate" : "stone");
    }

    boolean isStructure(int id) {
        return id >= 0 && id < this.structure.length && this.structure[id];
    }

    boolean isVillageMark(int id) {
        return id >= 0 && id < this.homes.length && this.homes[id];
    }

    /**
     * Something works there: the same block switched, opened, filled up or grew. Ground that a server uncovers turns into another block, so this
     * also tells the two apart where that goes on all the time. Water plants grow into water, the others into air.
     */
    boolean isWork(int was, int now) {
        if (was < 0 || now < 0 || was == now) {
            return false;
        }
        if (this.block(was) == this.block(now)) {
            return !this.idle[now];
        }
        return switch (this.kind(now)) {
            case KELP -> this.kind(was) == WATER;
            case KELP_PLANT -> this.kind(was) == KELP;
            case CANE, CACTUS, CACTUS_FLOWER, WEEPING_VINES, TWISTING_VINES, CAVE_VINES -> this.kind(was) == AIR;
            default -> false;
        };
    }

    byte kind(int id) {
        return id >= 0 && id < this.kind.length ? this.kind[id] : OTHER;
    }

    int age(int id) {
        return id >= 0 && id < this.age.length ? this.age[id] : -1;
    }

    /** How many blocks there are, and which one a state belongs to. */
    int blocks() {
        return this.blocks + 1;
    }

    int block(int id) {
        return id >= 0 && id < this.block.length ? this.block[id] : 0;
    }

    /** Only people put this block there; deep: below Y 0. */
    boolean isMade(int id, boolean deep) {
        return id >= 0 && id < this.made.length && (this.made[id] || deep && this.village[id]);
    }

    boolean hasBlockEntity(int id) {
        return id >= 0 && id < this.entity.length && this.entity[id];
    }

    boolean isFiller(int id) {
        return id >= 0 && id < this.filler.length && this.filler[id];
    }

    boolean isMasked(int id) {
        return id >= 0 && id < this.masked.length && this.masked[id];
    }

    boolean isLaid(int id) {
        return id >= 0 && id < this.laid.length && this.laid[id];
    }

    String name(int id) {
        return id >= 0 && id < this.names.length ? this.names[id] : "?";
    }
}
