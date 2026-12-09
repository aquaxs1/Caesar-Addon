package net.caesar.addon.advanced.seed;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.datafixer.Schemas;
import net.minecraft.registry.CombinedDynamicRegistries;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryLoader;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.ServerDynamicRegistryType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagGroupLoader;
import net.minecraft.resource.LifecycledResourceManager;
import net.minecraft.resource.LifecycledResourceManagerImpl;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.VanillaDataPackProvider;
import net.minecraft.structure.StructureSet;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.CheckedRandom;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.PalettesFactory;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.UpgradeData;
import net.minecraft.world.gen.HeightContext;
import net.minecraft.world.gen.StructureTerrainAdaptation;
import net.minecraft.world.gen.StructureWeightSampler;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.gen.carver.CarverContext;
import net.minecraft.world.gen.carver.CarvingMask;
import net.minecraft.world.gen.carver.ConfiguredCarver;
import net.minecraft.world.gen.chunk.AquiferSampler;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGeneratorSettings;
import net.minecraft.world.gen.chunk.ChunkNoiseSampler;
import net.minecraft.world.gen.chunk.NoiseChunkGenerator;
import net.minecraft.world.gen.chunk.placement.StructurePlacement;
import net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.level.storage.LevelStorage;

/**
 * Rebuilds what vanilla overworld generation produced for a world seed: terrain noise, surface,
 * carvers and structure layouts. It calls the game's own worldgen code, loaded from the vanilla
 * data pack inside the game jar, so the result matches a vanilla server with the same seed.
 * Features (trees, ores, geodes...) are not part of {@link #terrain}; see {@link SeedFeatures}.
 */
public final class SeedWorld {
    public static final int MIN_Y = -64;
    public static final int HEIGHT = 384;
    /** Debug timings in ns: structures, noise, surface, carvers. */
    public static final long[] TIMES = new long[4];

    public final long seed;
    /** True for the Nether (height 0..128, nether biomes and features), false for the Overworld. */
    public final boolean nether;
    public final int minY;
    public final int height;
    public final DynamicRegistryManager.Immutable registries;
    public final NoiseChunkGenerator generator;
    public final ChunkGeneratorSettings settings;
    public final NoiseConfig noise;
    public final BiomeSource biomeSource;
    final LifecycledResourceManager resources;
    final Registry<Biome> biomeRegistry;
    final HeightLimitView heightView;
    final PalettesFactory palettes;
    final AquiferSampler.FluidLevelSampler fluidLevels;
    final BiomeAccess surfaceBiomes;
    final BiomeAccess carverBiomes;
    final long hashedSeed;
    final int minQuart;
    final int maxQuart;
    final HeightContext heightContext;
    final StructurePlacementCalculator placements;
    StructureTemplateManager templates;
    private LevelStorage.Session templateSession;
    private final Map<Long, List<RegistryEntry<ConfiguredCarver<?>>>> carverCache = new ConcurrentHashMap<>();
    private final Map<Long, List<StructureStart>> startCache = new ConcurrentHashMap<>();
    private final Map<Long, java.util.concurrent.CompletableFuture<ProtoChunk>> terrainCache = new ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentLinkedQueue<Long> terrainOrder = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final Map<Long, java.util.concurrent.CompletableFuture<SeedFeatures.Result>> featureCache = new ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentLinkedQueue<Long> featureOrder = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private volatile SeedFeatures features;
    private static java.lang.reflect.Method biomesDirect, noiseDirect;
    private static boolean directLooked;
    /** How many generated chunks / feature runs are kept. */
    public static int terrainCacheSize = 450;

    private SeedWorld(long seed, Path workDir, boolean nether) {
        this.seed = seed;
        this.nether = nether;
        this.minY = nether ? 0 : MIN_Y;
        this.height = nether ? 128 : HEIGHT;
        this.heightView = HeightLimitView.create(minY, height);
        this.resources = new LifecycledResourceManagerImpl(ResourceType.field_14190, List.of(VanillaDataPackProvider.createDefaultPack()));
        this.registries = loadRegistries(resources);
        net.minecraft.world.gen.WorldPreset preset = registries.getOrThrow(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.DEFAULT).comp_349();
        this.generator = (NoiseChunkGenerator) (nether ? preset.createDimensionsRegistryHolder().getOrEmpty(net.minecraft.world.dimension.DimensionOptions.NETHER).orElseThrow()
                : preset.getOverworld().orElseThrow()).chunkGenerator();
        this.settings = generator.getSettings().comp_349();
        this.noise = NoiseConfig.create(settings, registries.getOrThrow(RegistryKeys.NOISE_PARAMETERS), seed);
        this.biomeSource = generator.getBiomeSource();
        this.biomeRegistry = registries.getOrThrow(RegistryKeys.BIOME);
        this.palettes = PalettesFactory.fromRegistryManager(registries);
        int sea = settings.seaLevel();
        AquiferSampler.FluidLevel lava = new AquiferSampler.FluidLevel(-54, net.minecraft.block.Blocks.field_10164.getDefaultState());
        AquiferSampler.FluidLevel fluid = new AquiferSampler.FluidLevel(sea, settings.defaultFluid());
        this.fluidLevels = (x, y, z) -> y < Math.min(-54, sea) ? lava : fluid;
        long hashed = BiomeAccess.hashSeed(seed);
        this.hashedSeed = hashed;
        this.minQuart = BiomeCoords.fromBlock(minY);
        this.maxQuart = minQuart + BiomeCoords.fromBlock(height) - 1;
        // Surface rules read biomes from generated chunks, whose biome storage clamps the height.
        this.surfaceBiomes = new BiomeAccess((x, y, z) -> biomeSource.getBiome(x, MathHelper.clamp(y, minQuart, maxQuart), z, noise.getMultiNoiseSampler()), hashed);
        this.carverBiomes = new BiomeAccess((x, y, z) -> biomeSource.getBiome(x, y, z, noise.getMultiNoiseSampler()), hashed);
        this.heightContext = new HeightContext(generator, heightView);
        this.placements = generator.createStructurePlacementCalculator(registries.getOrThrow(RegistryKeys.STRUCTURE_SET), noise, seed);
        try {
            Files.createDirectories(workDir);
            LevelStorage storage = LevelStorage.create(workDir);
            this.templateSession = storage.createSessionWithoutSymlinkCheck("templates-" + ProcessHandle.current().pid());
            this.templates = new StructureTemplateManager(resources, templateSession, Schemas.getFixer(), Registries.BLOCK);
        } catch (Throwable t) {
            this.templates = null; // jigsaw/template structures then fall back to rough boxes
        }
    }

    /** Loads the vanilla worldgen registries. Heavy (seconds): call from a background thread. */
    public static SeedWorld create(long seed, Path workDir) {
        return create(seed, workDir, false);
    }

    /** Same, for the Nether when {@code nether} is true. */
    public static SeedWorld create(long seed, Path workDir, boolean nether) {
        SeedWorld world = new SeedWorld(seed, workDir, nether);
        world.placements.tryCalculate();
        return world;
    }

    public void close() {
        try {
            if (templateSession != null) {
                Path dir = templateSession.getDirectory().comp_732();
                templateSession.close();
                deleteTree(dir);
            }
        } catch (Throwable ignored) {
        }
        try {
            resources.close();
        } catch (Throwable ignored) {
        }
    }

    /** Removes the empty template session folder (it only ever holds its lock file). */
    private static void deleteTree(Path dir) {
        try (java.util.stream.Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static DynamicRegistryManager.Immutable loadRegistries(LifecycledResourceManager rm) {
        CombinedDynamicRegistries<ServerDynamicRegistryType> combined = ServerDynamicRegistryType.createCombinedDynamicRegistries();
        DynamicRegistryManager.Immutable statics = combined.getPrecedingRegistryManagers(ServerDynamicRegistryType.field_39972);
        // Inside a running game the static tags (blocks, fluids...) are already bound by the server;
        // only a bare JVM (tests) has to bind the vanilla ones.
        boolean bound = Registries.BLOCK.getOptional(BlockTags.field_25806).isPresent();
        List<Registry.PendingTagLoad<?>> pending = TagGroupLoader.startReload(rm, combined.get(ServerDynamicRegistryType.field_39971));
        List<RegistryWrapper.Impl<?>> lookups = TagGroupLoader.collectRegistries(statics, pending);
        DynamicRegistryManager.Immutable worldgen = RegistryLoader.loadFromResource(rm, lookups, RegistryLoader.DYNAMIC_REGISTRIES);
        if (!bound) pending.forEach(Registry.PendingTagLoad::apply);
        return worldgen;
    }

    /** Terrain of one chunk as vanilla built it before features: noise, aquifers, surface, carvers. */
    public ProtoChunk terrain(int cx, int cz) {
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.NO_UPGRADE_DATA, heightView, palettes, null);
        long t0 = System.nanoTime();
        StructureWeightSampler beard = beardifier(cx, cz);
        long t1 = System.nanoTime();
        ChunkNoiseSampler sampler = chunk.getOrCreateChunkNoiseSampler(c -> ChunkNoiseSampler.create(c, noise, beard, settings, fluidLevels, Blender.getNoBlending()));
        populateBiomes(chunk);
        chunk.setStatus(ChunkStatus.field_12794); // BIOMES
        populateNoise(chunk);
        chunk.setStatus(ChunkStatus.field_12804); // NOISE
        long t2 = System.nanoTime();
        generator.buildSurface(chunk, heightContext, noise, null, chunkBiomes(chunk), biomeRegistry, Blender.getNoBlending());
        long t3 = System.nanoTime();
        chunk.setStatus(ChunkStatus.field_12796); // SURFACE
        carve(chunk, sampler);
        chunk.setStatus(ChunkStatus.field_12801); // CARVERS
        long t4 = System.nanoTime();
        TIMES[0] += t1 - t0;
        TIMES[1] += t2 - t1;
        TIMES[2] += t3 - t2;
        TIMES[3] += t4 - t3;
        return chunk;
    }

    /**
     * The generator's public methods hop onto the game's shared worker pool (which also builds chunk meshes);
     * the private bodies do the same work on the calling thread.
     */
    private static void lookupDirect() {
        if (directLooked) return;
        directLooked = true;
        for (java.lang.reflect.Method m : NoiseChunkGenerator.class.getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (!java.lang.reflect.Modifier.isPrivate(m.getModifiers())) continue;
            if (p.length == 4 && p[0] == Blender.class && p[1] == NoiseConfig.class && p[2] == net.minecraft.world.gen.StructureAccessor.class
                    && p[3] == net.minecraft.world.chunk.Chunk.class && m.getReturnType() == void.class) {
                m.setAccessible(true);
                biomesDirect = m;
            }
            if (p.length == 6 && p[0] == Blender.class && p[1] == net.minecraft.world.gen.StructureAccessor.class && p[2] == NoiseConfig.class
                    && p[3] == net.minecraft.world.chunk.Chunk.class && p[4] == int.class && p[5] == int.class) {
                m.setAccessible(true);
                noiseDirect = m;
            }
        }
    }

    private void populateBiomes(ProtoChunk chunk) {
        lookupDirect();
        if (biomesDirect != null) {
            try {
                biomesDirect.invoke(generator, Blender.getNoBlending(), noise, null, chunk);
                return;
            } catch (ReflectiveOperationException e) {
                biomesDirect = null;
            }
        }
        generator.populateBiomes(noise, Blender.getNoBlending(), null, chunk).join();
    }

    private void populateNoise(ProtoChunk chunk) {
        lookupDirect();
        if (noiseDirect != null) {
            net.minecraft.world.gen.chunk.GenerationShapeConfig shape = settings.generationShapeConfig().trimHeight(chunk.getHeightLimitView());
            int minCell = MathHelper.floorDiv(shape.minimumY(), shape.verticalCellBlockCount());
            int cells = MathHelper.floorDiv(shape.height(), shape.verticalCellBlockCount());
            try {
                noiseDirect.invoke(generator, Blender.getNoBlending(), null, noise, chunk, minCell, cells);
                return;
            } catch (ReflectiveOperationException e) {
                noiseDirect = null;
            }
        }
        generator.populateNoise(Blender.getNoBlending(), noise, null, chunk).join();
    }

    /** Biome lookups like vanilla's chunk region: this chunk's own biomes, neighbours sampled once each. */
    private BiomeAccess chunkBiomes(ProtoChunk chunk) {
        int cx = chunk.getPos().x;
        int cz = chunk.getPos().z;
        it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<RegistryEntry<Biome>> cache = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
        return new BiomeAccess((x, y, z) -> {
            int qy = MathHelper.clamp(y, minQuart, maxQuart);
            if ((x >> 2) == cx && (z >> 2) == cz) return chunk.getBiomeForNoiseGen(x, qy, z);
            long key = net.minecraft.util.math.BlockPos.asLong(x, qy, z);
            RegistryEntry<Biome> biome = cache.get(key);
            if (biome == null) {
                biome = biomeSource.getBiome(x, qy, z, noise.getMultiNoiseSampler());
                cache.put(key, biome);
            }
            return biome;
        }, hashedSeed);
    }

    /** {@link #terrain} with a shared cache; concurrent callers for the same chunk wait for one result. */
    public ProtoChunk terrainCached(int cx, int cz) {
        return cached(terrainCache, terrainOrder, terrainCacheSize, ChunkPos.toLong(cx, cz), () -> terrain(cx, cz));
    }

    /** Space-making features (geodes, dungeons, lava lakes, wells) that this chunk generated. */
    public SeedFeatures.Result featuresOf(int cx, int cz) {
        SeedFeatures f = features;
        if (f == null) {
            synchronized (this) {
                if (features == null) features = new SeedFeatures(this);
                f = features;
            }
        }
        SeedFeatures run = f;
        return cached(featureCache, featureOrder, terrainCacheSize, ChunkPos.toLong(cx, cz), () -> run.run(cx, cz));
    }

    /** Feature results of this chunk and its 8 neighbours (features reach at most one chunk out). */
    public List<SeedFeatures.Result> featuresAround(int cx, int cz) {
        List<SeedFeatures.Result> out = new ArrayList<>(9);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                SeedFeatures.Result r = featuresOf(cx + dx, cz + dz);
                if (r != null) out.add(r);
            }
        }
        return out;
    }

    private static <T> T cached(Map<Long, java.util.concurrent.CompletableFuture<T>> cache, java.util.concurrent.ConcurrentLinkedQueue<Long> order,
                                int limit, long key, java.util.function.Supplier<T> compute) {
        java.util.concurrent.CompletableFuture<T> f = cache.get(key);
        if (f == null) {
            java.util.concurrent.CompletableFuture<T> mine = new java.util.concurrent.CompletableFuture<>();
            f = cache.putIfAbsent(key, mine);
            if (f == null) {
                f = mine;
                order.add(key);
                try {
                    mine.complete(compute.get());
                } catch (Throwable t) {
                    cache.remove(key);
                    mine.completeExceptionally(t);
                }
                while (cache.size() > limit) {
                    Long old = order.poll();
                    if (old == null) break;
                    cache.remove(old);
                }
            }
        }
        return f.join();
    }

    private void carve(ProtoChunk chunk, ChunkNoiseSampler sampler) {
        ChunkPos pos = chunk.getPos();
        AquiferSampler aquifer = sampler.getAquiferSampler();
        CarverContext context = new CarverContext(generator, registries, chunk.getHeightLimitView(), sampler, noise, settings.surfaceRule());
        CarvingMask mask = chunk.getOrCreateCarvingMask();
        ChunkRandom random = new ChunkRandom(new CheckedRandom(0L));
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                int x = pos.x + dx;
                int z = pos.z + dz;
                ChunkPos source = new ChunkPos(x, z);
                int index = 0;
                for (RegistryEntry<ConfiguredCarver<?>> entry : carvers(x, z)) {
                    ConfiguredCarver<?> carver = entry.comp_349();
                    random.setCarverSeed(seed + index, x, z);
                    if (carver.shouldCarve(random)) {
                        carver.carve(context, chunk, carverBiomes::getBiome, random, aquifer, source, mask);
                    }
                    index++;
                }
            }
        }
    }

    private List<RegistryEntry<ConfiguredCarver<?>>> carvers(int cx, int cz) {
        long key = ChunkPos.toLong(cx, cz);
        List<RegistryEntry<ConfiguredCarver<?>>> list = carverCache.get(key);
        if (list != null) return list;
        RegistryEntry<Biome> biome = biomeSource.getBiome(BiomeCoords.fromBlock(cx << 4), 0, BiomeCoords.fromBlock(cz << 4), noise.getMultiNoiseSampler());
        list = new ArrayList<>();
        for (RegistryEntry<ConfiguredCarver<?>> e : generator.getGenerationSettings(biome).getCarversForStep()) list.add(e);
        if (carverCache.size() > 20000) carverCache.clear();
        carverCache.put(key, list);
        return list;
    }

    public RegistryEntry<Biome> biomeAt(int x, int y, int z) {
        return surfaceBiomes.getBiome(new net.minecraft.util.math.BlockPos(x, y, z));
    }

    // ---- structures -------------------------------------------------------------------------

    /** Structure starts that begin in this chunk (vanilla STRUCTURE_STARTS step). Cached. */
    public List<StructureStart> startsIn(int cx, int cz) {
        long key = ChunkPos.toLong(cx, cz);
        List<StructureStart> list = startCache.get(key);
        if (list != null) return list;
        list = computeStarts(cx, cz);
        if (startCache.size() > 60000) startCache.clear();
        startCache.put(key, list);
        return list;
    }

    private List<StructureStart> computeStarts(int cx, int cz) {
        List<StructureStart> out = new ArrayList<>(1);
        ChunkPos pos = new ChunkPos(cx, cz);
        for (RegistryEntry<StructureSet> setEntry : placements.getStructureSets()) {
            StructureSet set = setEntry.comp_349();
            StructurePlacement placement = set.comp_511();
            if (!placement.shouldGenerate(placements, cx, cz)) continue;
            List<StructureSet.WeightedEntry> list = set.comp_510();
            if (list.size() == 1) {
                StructureStart start = tryStart(list.get(0), pos);
                if (start != null) out.add(start);
                continue;
            }
            ArrayList<StructureSet.WeightedEntry> left = new ArrayList<>(list);
            ChunkRandom random = new ChunkRandom(new CheckedRandom(0L));
            random.setCarverSeed(placements.getStructureSeed(), cx, cz);
            int total = 0;
            for (StructureSet.WeightedEntry e : left) total += e.comp_513();
            while (!left.isEmpty()) {
                int roll = random.nextInt(total);
                int index = 0;
                for (StructureSet.WeightedEntry e : left) {
                    roll -= e.comp_513();
                    if (roll < 0) break;
                    index++;
                }
                StructureSet.WeightedEntry pick = left.get(index);
                StructureStart start = tryStart(pick, pos);
                if (start != null) {
                    out.add(start);
                    break;
                }
                left.remove(index);
                total -= pick.comp_513();
            }
        }
        return out;
    }

    private StructureStart tryStart(StructureSet.WeightedEntry entry, ChunkPos pos) {
        Structure structure = entry.comp_512().comp_349();
        try {
            StructureStart start = structure.createStructureStart(entry.comp_512(), World.OVERWORLD, registries, generator, biomeSource, noise,
                    templates, placements.getStructureSeed(), pos, 0, heightView, structure.getValidBiomes()::contains);
            return start.hasChildren() ? start : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Starts whose (adaptation-expanded) box touches this chunk, like vanilla structure references. */
    public List<StructureStart> startsTouching(int cx, int cz) {
        List<StructureStart> out = new ArrayList<>();
        int minX = cx << 4;
        int minZ = cz << 4;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                for (StructureStart start : startsIn(cx + dx, cz + dz)) {
                    if (start.getBoundingBox().intersectsXZ(minX, minZ, minX + 15, minZ + 15)) out.add(start);
                }
            }
        }
        return out;
    }

    /** Vanilla's structure terrain adaptation ("beard") for this chunk. */
    public StructureWeightSampler beardifier(int cx, int cz) {
        List<StructureStart> starts = startsTouching(cx, cz);
        if (starts.isEmpty()) return StructureWeightSampler.field_61464;
        ChunkPos pos = new ChunkPos(cx, cz);
        int startX = pos.getStartX();
        int startZ = pos.getStartZ();
        List<StructureWeightSampler.Piece> pieces = new ArrayList<>();
        List<net.minecraft.structure.JigsawJunction> junctions = new ArrayList<>();
        BlockBox box = null;
        for (StructureStart start : starts) {
            StructureTerrainAdaptation adaptation = start.getStructure().getTerrainAdaptation();
            if (adaptation == StructureTerrainAdaptation.field_28922) continue;
            for (net.minecraft.structure.StructurePiece piece : start.getChildren()) {
                if (!piece.intersectsChunk(pos, 12)) continue;
                if (piece instanceof net.minecraft.structure.PoolStructurePiece pool) {
                    if (pool.getPoolElement().getProjection() == net.minecraft.structure.pool.StructurePool.Projection.field_16687) {
                        pieces.add(new StructureWeightSampler.Piece(pool.getBoundingBox(), adaptation, pool.getGroundLevelDelta()));
                        box = encompass(box, piece.getBoundingBox());
                    }
                    for (net.minecraft.structure.JigsawJunction junction : pool.getJunctions()) {
                        int x = junction.getSourceX();
                        int z = junction.getSourceZ();
                        if (x <= startX - 12 || z <= startZ - 12 || x >= startX + 15 + 12 || z >= startZ + 15 + 12) continue;
                        junctions.add(junction);
                        box = encompass(box, new BlockBox(new net.minecraft.util.math.BlockPos(x, junction.getSourceGroundY(), z)));
                    }
                    continue;
                }
                pieces.add(new StructureWeightSampler.Piece(piece.getBoundingBox(), adaptation, 0));
                box = encompass(box, piece.getBoundingBox());
            }
        }
        if (box == null) return StructureWeightSampler.field_61464;
        return new StructureWeightSampler(List.copyOf(pieces), List.copyOf(junctions), box.expand(24));
    }

    private static BlockBox encompass(BlockBox a, BlockBox b) {
        return a == null ? b : BlockBox.createEncompassing(a, b);
    }

    // ---- misc --------------------------------------------------------------------------------

    /**
     * True when world generation put a spawner here: a dungeon of this seed, or inside a structure that brings
     * spawners (mineshafts, strongholds, fortresses...). False means a player placed it.
     */
    public boolean isNaturalSpawner(int x, int y, int z) {
        int cx = x >> 4, cz = z >> 4;
        for (SeedFeatures.Result r : featuresAround(cx, cz)) {
            for (net.minecraft.util.math.BlockPos p : r.spawners()) {
                if (p.getX() == x && p.getY() == y && p.getZ() == z) return true;
            }
        }
        for (StructureStart start : startsTouching(cx, cz)) {
            for (net.minecraft.structure.StructurePiece piece : start.getChildren()) {
                BlockBox b = piece.getBoundingBox();
                // a structure piece next to a dungeon can open its walls: spawners near structures count as natural
                if (x >= b.getMinX() - 8 && x <= b.getMaxX() + 8 && y >= b.getMinY() - 8 && y <= b.getMaxY() + 8 && z >= b.getMinZ() - 8 && z <= b.getMaxZ() + 8) return true;
            }
        }
        return false;
    }

    public boolean isSlimeChunk(int cx, int cz) {
        return ChunkRandom.getSlimeRandom(cx, cz, seed, 987234911L).nextInt(10) == 0;
    }

    public String structureName(StructureStart start) {
        var id = registries.getOrThrow(RegistryKeys.STRUCTURE).getId(start.getStructure());
        return id == null ? "structure" : id.getPath();
    }

    static Block block(String id) {
        return Registries.BLOCK.get(net.minecraft.util.Identifier.of(id));
    }
}
