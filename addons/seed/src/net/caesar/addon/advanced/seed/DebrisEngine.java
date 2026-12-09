package net.caesar.addon.advanced.seed;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

/**
 * Ancient debris of the Nether for one world seed. It runs the game's own worldgen (the same code a vanilla server
 * runs) on background threads and answers per chunk with the block positions the two debris features placed.
 * Checked on a vanilla 1.21.11 server: every debris block in the generated chunks was predicted; a few predicted blocks
 * (about 3 %) were not there, which happens where a structure or a neighbour feature took the space.
 * All methods are safe to call from the game thread and never block it.
 */
public final class DebrisEngine {
    private static DebrisEngine current;

    public final long seed;
    private final Path workDir;
    private volatile SeedWorld world;
    private volatile String error;
    private volatile boolean closed;
    private final ThreadPoolExecutor pool;
    private final Map<Long, long[]> done = new ConcurrentHashMap<>();
    private final Set<Long> pending = ConcurrentHashMap.newKeySet();

    private DebrisEngine(long seed, Path workDir, int threads) {
        this.seed = seed;
        this.workDir = workDir;
        AtomicInteger n = new AtomicInteger();
        this.pool = new ThreadPoolExecutor(threads, threads, 30L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), r -> {
            Thread t = new Thread(r, "caesar-debris-" + n.incrementAndGet());
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
        Thread loader = new Thread(() -> {
            try {
                world = SeedWorld.create(seed, workDir, true);
                if (closed) {
                    world.close();
                }
            } catch (Throwable t) {
                error = t.getClass().getSimpleName() + ": " + t.getMessage();
            }
        }, "caesar-debris-load");
        loader.setDaemon(true);
        loader.setPriority(Thread.MIN_PRIORITY);
        loader.start();
    }

    /** The engine for this seed; a different seed closes the previous engine. */
    public static synchronized DebrisEngine get(long seed, Path workDir, int threads) {
        if (current != null && current.seed == seed && !current.closed) {
            return current;
        }
        shutdown();
        current = new DebrisEngine(seed, workDir, Math.max(1, threads));
        return current;
    }

    public static synchronized void shutdown() {
        if (current != null) {
            current.close();
            current = null;
        }
    }

    /** Seed text like the world creation screen reads it: a number, or any other text hashed like Java's String. */
    public static long parseSeed(String text) {
        return SeedEngine.parseSeed(text);
    }

    public boolean ready() {
        return world != null && error == null;
    }

    public String error() {
        return error;
    }

    /** Chunks waiting for or being computed. */
    public int queued() {
        return pending.size();
    }

    /**
     * Packed positions ({@link BlockPos#asLong}) of the predicted debris inside chunk (cx, cz), or null while that
     * chunk is still being computed (this call queues it). Features reach into neighbours, so the eight chunks around
     * are part of every answer.
     */
    public long[] debris(int cx, int cz) {
        long key = ChunkPos.toLong(cx, cz);
        long[] got = done.get(key);
        if (got != null || closed || error != null) {
            return got;
        }
        if (pending.add(key)) {
            pool.execute(() -> {
                try {
                    SeedWorld w = world;
                    while (w == null && !closed && error == null) {
                        Thread.sleep(50);
                        w = world;
                    }
                    if (w == null || closed) {
                        return;
                    }
                    LongOpenHashSet mine = new LongOpenHashSet();
                    for (SeedFeatures.Result r : w.featuresAround(cx, cz)) {
                        for (long packed : r.debris()) {
                            BlockPos p = BlockPos.fromLong(packed);
                            if ((p.getX() >> 4) == cx && (p.getZ() >> 4) == cz) {
                                mine.add(packed);
                            }
                        }
                    }
                    if (done.size() > 4096) {
                        done.clear();
                    }
                    done.put(key, mine.toLongArray());
                } catch (Throwable t) {
                    if (error == null) {
                        error = t.getClass().getSimpleName() + ": " + t.getMessage();
                    }
                } finally {
                    pending.remove(key);
                }
            });
        }
        return null;
    }

    /** Positions of this chunk as a list (empty while not ready); convenience for callers that do not need packing. */
    public List<BlockPos> debrisList(int cx, int cz) {
        long[] a = debris(cx, cz);
        List<BlockPos> out = new ArrayList<>();
        if (a != null) {
            for (long k : a) {
                out.add(BlockPos.fromLong(k));
            }
        }
        return out;
    }

    private void close() {
        closed = true;
        pool.shutdownNow();
        SeedWorld w = world;
        if (w != null) {
            w.close();
        }
    }
}
