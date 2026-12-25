package net.caesar.addon.advanced.modules;

import java.util.function.IntFunction;
import java.util.function.IntPredicate;

/**
 * What {@link BaseRadarModule} has to know about each block state, by the number chunk data uses for it. Filled once from
 * the texts of the block states ("kelp[age=3]"), so it knows nothing about the game itself.
 */
final class RadarStates {
    static final byte OTHER = 0, AIR = 1, WATER = 2, KELP = 3, KELP_PLANT = 4, CANE = 5, CACTUS = 6, CACTUS_FLOWER = 7, COCOA = 8, CAVE_VINES = 9, DYING_LEAVES = 10, WEEPING_VINES = 11, TWISTING_VINES = 12;

    private final byte[] kind, age;
    /** Blocks nature never puts anywhere, and those only villages have, so that they mean something below Y 0 alone. */
    private final boolean[] made, village;
    private final boolean[] entity;
    /** Blocks the world generator fills whole sections with; hidden ground is sent as one of them as well. */
    private final boolean[] filler;
    /** Blocks servers take out of the ground or put into it against x-ray. */
    private final boolean[] masked;
    /** Blocks the last steps of the world generator lay down or move. */
    private final boolean[] laid;
    private final String[] names;
    /** Number of the block a state belongs to; states of one block stand together. */
    private final int[] block;
    private int blocks;

    RadarStates(int size, IntFunction<String> text, IntPredicate hasBlockEntity) {
        this.kind = new byte[size];
        this.age = new byte[size];
        this.made = new boolean[size];
        this.village = new boolean[size];
        this.entity = new boolean[size];
        this.filler = new boolean[size];
        this.masked = new boolean[size];
        this.laid = new boolean[size];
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
            default -> name.endsWith("_leaves") && text.contains("distance=7") && text.contains("persistent=false") ? DYING_LEAVES : OTHER;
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
