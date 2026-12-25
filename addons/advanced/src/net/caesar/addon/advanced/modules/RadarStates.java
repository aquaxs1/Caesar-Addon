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
    /** Blocks nature never puts anywhere. */
    private final boolean[] made;
    private final boolean[] entity;
    /** Blocks the world generator fills whole sections with; hidden ground is sent as one of them as well. */
    private final boolean[] filler;
    private final String[] names;

    RadarStates(int size, IntFunction<String> text, IntPredicate hasBlockEntity) {
        this.kind = new byte[size];
        this.age = new byte[size];
        this.made = new boolean[size];
        this.entity = new boolean[size];
        this.filler = new boolean[size];
        this.names = new String[size];
        for (int i = 0; i < size; i++) {
            String s = text.apply(i);
            int bracket = s.indexOf('[');
            String name = bracket < 0 ? s : s.substring(0, bracket);
            this.names[i] = name.intern();
            this.kind[i] = kind(name, s);
            this.age[i] = (byte) number(s, "age=");
            this.made[i] = isMade(name);
            this.entity[i] = hasBlockEntity.test(i);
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

    /** Only things that do not belong to any structure under the ground either: chests, rails, cobwebs or torches of mineshafts prove nothing. */
    private static boolean isMade(String name) {
        return switch (name) {
            case "crafting_table", "ender_chest", "trapped_chest", "beacon", "conduit", "enchanting_table", "anvil", "chipped_anvil", "damaged_anvil", "obsidian", "crying_obsidian", "respawn_anchor", "lodestone",
                "observer", "repeater", "comparator", "piston", "sticky_piston", "piston_head", "moving_piston", "redstone_wire", "redstone_torch", "redstone_wall_torch", "redstone_block", "daylight_detector",
                "note_block", "jukebox", "hopper", "dropper", "crafter", "slime_block", "honey_block", "tnt", "scaffolding", "item_frame", "blast_furnace", "smoker", "stonecutter", "loom", "smithing_table",
                "cartography_table", "grindstone", "fletching_table", "bookshelf", "glass", "tinted_glass", "farmland", "nether_wart", "netherite_block", "diamond_block", "emerald_block", "iron_block", "sea_lantern", "end_rod",
                "powered_rail", "detector_rail", "activator_rail" -> true;
            default -> name.endsWith("shulker_box") || name.endsWith("stained_glass") || name.endsWith("glass_pane") || name.endsWith("_bed") || name.endsWith("_concrete") || name.endsWith("concrete_powder");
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

    boolean isMade(int id) {
        return id >= 0 && id < this.made.length && this.made[id];
    }

    boolean hasBlockEntity(int id) {
        return id >= 0 && id < this.entity.length && this.entity[id];
    }

    boolean isFiller(int id) {
        return id >= 0 && id < this.filler.length && this.filler[id];
    }

    String name(int id) {
        return id >= 0 && id < this.names.length ? this.names[id] : "?";
    }
}
