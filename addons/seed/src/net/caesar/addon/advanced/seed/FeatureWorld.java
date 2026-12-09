package net.caesar.addon.advanced.seed;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.TypeFilter;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkManager;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.light.LightingProvider;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.tick.EmptyTickSchedulers;
import net.minecraft.world.tick.QueryableTickScheduler;
import net.minecraft.world.tick.TickPriority;

/**
 * A minimal world for running single vanilla features (geodes, dungeons, lava lakes...) on top of
 * seed terrain. Reads come from {@link SeedWorld#terrainCached}, writes go into an overlay map.
 */
final class FeatureWorld implements StructureWorldAccess {
    final SeedWorld seed;
    final Long2ObjectOpenHashMap<BlockState> changes = new Long2ObjectOpenHashMap<>();
    /** Positions written by the feature that is running right now (in order). */
    LongArrayList recording;
    private final Random random = Random.create(0L);
    private final BiomeAccess biomeAccess;
    private final DimensionType dimension;
    private final WorldBorder border = new WorldBorder();

    FeatureWorld(SeedWorld seed) {
        this.seed = seed;
        this.biomeAccess = new BiomeAccess(this, seed.hashedSeed);
        this.dimension = seed.registries.getOrThrow(RegistryKeys.field_41241).getOrThrow(seed.nether ? net.minecraft.world.dimension.DimensionTypes.THE_NETHER : net.minecraft.world.dimension.DimensionTypes.OVERWORLD).comp_349();
    }

    BlockState terrain(int x, int y, int z) {
        if (y < seed.minY || y >= seed.minY + seed.height) return Blocks.field_10243.getDefaultState(); // void air
        ProtoChunk chunk = seed.terrainCached(x >> 4, z >> 4);
        return chunk.getBlockState(new BlockPos(x, y, z));
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        BlockState changed = changes.get(pos.asLong());
        return changed != null ? changed : terrain(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public boolean setBlockState(BlockPos pos, BlockState state, int flags, int maxUpdateDepth) {
        if (pos.getY() < seed.minY || pos.getY() >= seed.minY + seed.height) return false;
        long key = pos.asLong();
        changes.put(key, state);
        if (recording != null) recording.add(key);
        return true;
    }

    @Override
    public boolean removeBlock(BlockPos pos, boolean move) {
        return setBlockState(pos, getFluidState(pos).getBlockState(), 3, 512);
    }

    @Override
    public boolean breakBlock(BlockPos pos, boolean drop, Entity breakingEntity, int maxUpdateDepth) {
        return setBlockState(pos, Blocks.field_10124.getDefaultState(), 3, maxUpdateDepth);
    }

    @Override
    public boolean testBlockState(BlockPos pos, Predicate<BlockState> state) {
        return state.test(getBlockState(pos));
    }

    @Override
    public boolean testFluidState(BlockPos pos, Predicate<FluidState> state) {
        return state.test(getFluidState(pos));
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        BlockState state = getBlockState(pos);
        // dungeons look their spawner up right after placing it; a detached one keeps the log quiet
        if (state.isOf(Blocks.field_10260)) return new net.minecraft.block.entity.MobSpawnerBlockEntity(pos, state);
        return null;
    }

    @Override
    public long getSeed() {
        return seed.seed;
    }

    @Override
    public Random getRandom() {
        return random;
    }

    @Override
    public int getTopY(Heightmap.Type heightmap, int x, int z) {
        Predicate<BlockState> blocks = heightmap.getBlockPredicate();
        for (int y = seed.minY + seed.height - 1; y >= seed.minY; y--) {
            if (blocks.test(getBlockState(new BlockPos(x, y, z)))) return y + 1;
        }
        return seed.minY;
    }

    @Override
    public BiomeAccess getBiomeAccess() {
        return biomeAccess;
    }

    @Override
    public RegistryEntry<Biome> getGeneratorStoredBiome(int biomeX, int biomeY, int biomeZ) {
        int y = MathHelper.clamp(biomeY, seed.minQuart, seed.maxQuart);
        return seed.biomeSource.getBiome(biomeX, y, biomeZ, seed.noise.getMultiNoiseSampler());
    }

    private ProtoChunk scratch;

    @Override
    public Chunk getChunk(int chunkX, int chunkZ, ChunkStatus leastStatus, boolean create) {
        // Biome lookups ask without "create" and fall back to the generator; features only want a chunk to
        // mark blocks for post-processing, which a throwaway chunk absorbs.
        if (!create) return null;
        if (scratch == null) {
            scratch = new ProtoChunk(new net.minecraft.util.math.ChunkPos(0, 0), net.minecraft.world.chunk.UpgradeData.NO_UPGRADE_DATA, seed.heightView, seed.palettes, null);
        }
        return scratch;
    }

    @Override
    public DimensionType getDimension() {
        return dimension;
    }

    @Override
    public DynamicRegistryManager getRegistryManager() {
        return seed.registries;
    }

    @Override
    public FeatureSet getEnabledFeatures() {
        return FeatureFlags.DEFAULT_ENABLED_FEATURES;
    }

    @Override
    public int getSeaLevel() {
        return seed.settings.seaLevel();
    }

    @Override
    public boolean isClient() {
        return false;
    }

    @Override
    public int getAmbientDarkness() {
        return 0;
    }

    @Override
    public float getBrightness(Direction direction, boolean shaded) {
        return 1.0f;
    }

    @Override
    public LightingProvider getLightingProvider() {
        return null;
    }

    @Override
    public WorldBorder getWorldBorder() {
        return border;
    }

    @Override
    public QueryableTickScheduler<Block> getBlockTickScheduler() {
        return EmptyTickSchedulers.getClientTickScheduler();
    }

    @Override
    public QueryableTickScheduler<Fluid> getFluidTickScheduler() {
        return EmptyTickSchedulers.getClientTickScheduler();
    }

    @Override
    public void scheduleBlockTick(BlockPos pos, Block block, int delay, TickPriority priority) {
    }

    @Override
    public void scheduleBlockTick(BlockPos pos, Block block, int delay) {
    }

    @Override
    public void scheduleFluidTick(BlockPos pos, Fluid fluid, int delay, TickPriority priority) {
    }

    @Override
    public void scheduleFluidTick(BlockPos pos, Fluid fluid, int delay) {
    }

    @Override
    public ChunkManager getChunkManager() {
        return null;
    }

    @Override
    public WorldProperties getLevelProperties() {
        return null;
    }

    @Override
    public LocalDifficulty getLocalDifficulty(BlockPos pos) {
        return null;
    }

    @Override
    public MinecraftServer getServer() {
        return null;
    }

    @Override
    public ServerWorld toServerWorld() {
        return null;
    }

    @Override
    public long getTickOrder() {
        return 0L;
    }

    @Override
    public void playSound(Entity source, BlockPos pos, SoundEvent sound, SoundCategory category, float volume, float pitch) {
    }

    @Override
    public void addParticleClient(ParticleEffect parameters, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
    }

    @Override
    public void syncWorldEvent(Entity source, int eventId, BlockPos pos, int data) {
    }

    @Override
    public void emitGameEvent(RegistryEntry<GameEvent> event, Vec3d emitterPos, GameEvent.Emitter emitter) {
    }

    @Override
    public <T extends Entity> List<T> getEntitiesByType(TypeFilter<Entity, T> filter, Box box, Predicate<? super T> predicate) {
        return List.of();
    }

    @Override
    public List<Entity> getOtherEntities(Entity except, Box box, Predicate<? super Entity> predicate) {
        return List.of();
    }

    @Override
    public List<? extends PlayerEntity> getPlayers() {
        return List.of();
    }

    @Override
    public net.minecraft.world.attribute.EnvironmentAttributeAccess getEnvironmentAttributes() {
        return null;
    }
}
