package net.caesar.addon.advanced.seed;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.RandomSeed;
import net.minecraft.util.math.random.Xoroshiro128PlusPlusRandom;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.util.PlacedFeatureIndexer;

/**
 * Re-runs the few vanilla features that open or fill space (lava lakes, amethyst geodes, dungeons,
 * desert wells) with the same per-chunk random as a vanilla server, on top of seed terrain.
 */
public final class SeedFeatures {
    static final String[] IDS = {"lake_lava_underground", "lake_lava_surface", "amethyst_geode", "monster_room", "monster_room_deep", "desert_well"};
    /** Nether: the two ancient debris veins. Their blocks are collected in {@link Result#debris}. */
    static final String[] NETHER_IDS = {"ore_ancient_debris_large", "ore_debris_small"};

    record Sim(int step, int index, PlacedFeature feature, String id) {
    }

    /** One generated geode: shell blocks (basalt, calcite, amethyst) and its hollow inside. */
    public record Geode(BlockPos origin, LongOpenHashSet shell, LongOpenHashSet hollow) {
    }

    /** Everything the simulated features of one chunk placed (may reach into neighbour chunks). */
    public record Result(Long2ObjectOpenHashMap<BlockState> changes, List<Geode> geodes, List<BlockPos> spawners, LongOpenHashSet lakes, LongOpenHashSet debris) {
    }

    private final SeedWorld world;
    private final List<Sim> sims = new ArrayList<>();

    SeedFeatures(SeedWorld world) {
        this.world = world;
        List<PlacedFeatureIndexer.IndexedFeatures> indexed = PlacedFeatureIndexer.collectIndexedFeatures(List.copyOf(world.biomeSource.getBiomes()),
                biome -> world.generator.getGenerationSettings(biome).getFeatures(), true);
        Registry<PlacedFeature> registry = world.registries.getOrThrow(RegistryKeys.PLACED_FEATURE);
        for (String id : world.nether ? NETHER_IDS : IDS) {
            PlacedFeature feature = registry.get(Identifier.of("minecraft", id));
            if (feature == null) continue;
            for (int step = 0; step < indexed.size(); step++) {
                PlacedFeatureIndexer.IndexedFeatures list = indexed.get(step);
                if (!list.comp_303().contains(feature)) continue;
                sims.add(new Sim(step, list.comp_304().applyAsInt(feature), feature, id));
                break;
            }
        }
        sims.sort(Comparator.comparingInt((Sim s) -> s.step).thenComparingInt(s -> s.index));
    }

    int count() {
        return sims.size();
    }

    Result run(int cx, int cz) {
        FeatureWorld fw = new FeatureWorld(world);
        ChunkRandom random = new ChunkRandom(new Xoroshiro128PlusPlusRandom(RandomSeed.getSeed()));
        long population = random.setPopulationSeed(world.seed, cx << 4, cz << 4);
        BlockPos origin = new BlockPos(cx << 4, world.minY, cz << 4);
        List<Geode> geodes = new ArrayList<>();
        List<BlockPos> spawners = new ArrayList<>();
        LongOpenHashSet lakes = new LongOpenHashSet();
        LongOpenHashSet debris = new LongOpenHashSet();
        for (Sim sim : sims) {
            random.setDecoratorSeed(population, sim.index, sim.step);
            fw.recording = new LongArrayList();
            try {
                sim.feature.generate(fw, world.generator, random, origin);
            } catch (Throwable ignored) {
                // a feature that needs a real server (rare) is skipped
            }
            LongArrayList placed = fw.recording;
            fw.recording = null;
            if (placed.isEmpty()) continue;
            switch (sim.id) {
                case "amethyst_geode" -> {
                    LongOpenHashSet shell = new LongOpenHashSet();
                    LongOpenHashSet hollow = new LongOpenHashSet();
                    for (long key : placed) {
                        BlockState state = fw.changes.get(key);
                        if (state == null) continue;
                        if (state.isAir() || !state.getFluidState().isEmpty() || !state.isOpaque()) hollow.add(key);
                        else shell.add(key);
                    }
                    hollow.removeAll(shell);
                    if (shell.isEmpty()) continue;
                    long sx = 0, sy = 0, sz = 0;
                    for (long key : shell) {
                        sx += BlockPos.unpackLongX(key);
                        sy += BlockPos.unpackLongY(key);
                        sz += BlockPos.unpackLongZ(key);
                    }
                    int n = shell.size();
                    geodes.add(new Geode(new BlockPos((int) (sx / n), (int) (sy / n), (int) (sz / n)), shell, hollow));
                }
                case "monster_room", "monster_room_deep" -> {
                    for (long key : placed) {
                        BlockState state = fw.changes.get(key);
                        if (state != null && state.isOf(net.minecraft.block.Blocks.field_10260)) {
                            BlockPos p = BlockPos.fromLong(key);
                            if (!spawners.contains(p)) spawners.add(p);
                        }
                    }
                }
                case "ore_ancient_debris_large", "ore_debris_small" -> {
                    for (long key : placed) {
                        BlockState state = fw.changes.get(key);
                        if (state != null && state.isOf(net.minecraft.block.Blocks.ANCIENT_DEBRIS)) debris.add(key);
                    }
                }
                default -> {
                    for (long key : placed) lakes.add(key);
                }
            }
        }
        return new Result(fw.changes, geodes, spawners, lakes, debris);
    }
}
