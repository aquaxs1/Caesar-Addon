package net.caesar.addon.advanced.seed;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;

/**
 * Background service around {@link SeedWorld}: loads the worldgen data for one seed, diffs chunks on
 * low-priority threads and answers spawner questions. All methods are safe to call from the game thread
 * and never block it.
 */
public final class SeedEngine {
    private static SeedEngine current;

    public final long seed;
    private final Path workDir;
    private volatile SeedWorld world;
    private volatile String error;
    private final ThreadPoolExecutor pool;
    private final Map<Long, SeedDiff.Report> reports = new ConcurrentHashMap<>();
    private final Map<Long, Job> jobs = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> spawners = new ConcurrentHashMap<>();
    private final java.util.Set<Long> spawnerPending = ConcurrentHashMap.newKeySet();
    private final AtomicInteger done = new AtomicInteger();
    private final AtomicLong matchColumns = new AtomicLong(), totalColumns = new AtomicLong(), busyMillis = new AtomicLong();
    private final AtomicLong order = new AtomicLong();
    private volatile boolean closed;

    private abstract class Task implements Runnable, Comparable<Task> {
        final double priority;
        final long seq = order.incrementAndGet();

        Task(double priority) {
            this.priority = priority;
        }

        @Override
        public int compareTo(Task o) {
            int c = Double.compare(priority, o.priority);
            return c != 0 ? c : Long.compare(seq, o.seq);
        }
    }

    private final class SpawnerTask extends Task {
        final int x, y, z;
        final long key;

        SpawnerTask(int x, int y, int z, long key) {
            super(-1.0);
            this.x = x;
            this.y = y;
            this.z = z;
            this.key = key;
        }

        @Override
        public void run() {
            SeedWorld w = world;
            try {
                if (w != null && !closed) spawners.put(key, w.isNaturalSpawner(x, y, z));
            } catch (Throwable e) {
                spawners.put(key, Boolean.TRUE); // unknown counts as natural: never accuse on a failure
            } finally {
                spawnerPending.remove(key);
            }
        }
    }

    private final class Job extends Task {
        final long key;
        final int cx, cz;
        final ChunkSection[] sections;
        final LongSet ignore;
        volatile boolean cancelled;

        Job(int cx, int cz, ChunkSection[] sections, LongSet ignore, double priority) {
            super(priority);
            this.key = ChunkPos.toLong(cx, cz);
            this.cx = cx;
            this.cz = cz;
            this.sections = sections;
            this.ignore = ignore;
        }

        @Override
        public void run() {
            // stays in "jobs" while it runs, so queued() is true until the report is there
            long t = System.currentTimeMillis();
            try {
                SeedWorld w = world;
                if (cancelled || closed || w == null) return;
                SeedDiff.Report report = SeedDiff.diff(w, cx, cz, sections, ignore);
                if (cancelled || closed) return;
                if (reports.size() > 8192) reports.clear(); // the module forgets far chunks; this only guards against a leak
                reports.put(key, report);
                done.incrementAndGet();
                matchColumns.addAndGet(report.surfaceMatch());
                totalColumns.addAndGet(report.surfaceColumns());
            } catch (Throwable e) {
                if (error == null) error = e.getClass().getSimpleName() + ": " + e.getMessage();
            } finally {
                busyMillis.addAndGet(System.currentTimeMillis() - t);
                jobs.remove(key, this);
            }
        }
    }

    private SeedEngine(long seed, Path workDir, int threads) {
        this.seed = seed;
        this.workDir = workDir;
        AtomicInteger n = new AtomicInteger();
        this.pool = new ThreadPoolExecutor(threads, threads, 30L, TimeUnit.SECONDS, new PriorityBlockingQueue<>(), r -> {
            Thread t = new Thread(r, "Caesar Seed " + n.incrementAndGet());
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
        this.pool.allowCoreThreadTimeOut(true);
        Thread loader = new Thread(() -> {
            try {
                long t = System.currentTimeMillis();
                SeedWorld w = SeedWorld.create(seed, workDir);
                if (closed) {
                    w.close();
                    return;
                }
                world = w;
                busyMillis.addAndGet(System.currentTimeMillis() - t);
            } catch (Throwable e) {
                error = "worldgen data failed to load (" + e.getClass().getSimpleName() + ")";
            }
        }, "Caesar Seed Loader");
        loader.setDaemon(true);
        loader.setPriority(Thread.MIN_PRIORITY);
        loader.start();
    }

    /** The engine for this seed, starting it (and stopping an engine for another seed) when needed. */
    public static synchronized SeedEngine get(long seed, Path workDir, int threads) {
        if (current != null && current.seed == seed && !current.closed) {
            if (current.pool.getCorePoolSize() != threads) {
                if (threads > current.pool.getMaximumPoolSize()) {
                    current.pool.setMaximumPoolSize(threads);
                    current.pool.setCorePoolSize(threads);
                } else {
                    current.pool.setCorePoolSize(threads);
                    current.pool.setMaximumPoolSize(threads);
                }
            }
            return current;
        }
        if (current != null) current.close();
        current = new SeedEngine(seed, workDir, Math.max(1, threads));
        return current;
    }

    /** Stops the running engine, if any (seed cleared or module off). */
    public static synchronized void stop() {
        if (current != null) {
            current.close();
            current = null;
        }
    }

    public static long parseSeed(String text) {
        String s = text == null ? "" : text.trim();
        if (s.isEmpty()) throw new IllegalArgumentException("empty");
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return s.hashCode(); // vanilla turns text seeds into their hash code
        }
    }

    public void close() {
        closed = true;
        pool.shutdownNow();
        jobs.clear();
        reports.clear();
        SeedWorld w = world;
        world = null;
        if (w != null) w.close();
    }

    public boolean ready() {
        return world != null && !closed;
    }

    public String error() {
        return error;
    }

    public boolean queued(long key) {
        return jobs.containsKey(key);
    }

    public SeedDiff.Report report(long key) {
        return reports.get(key);
    }

    /**
     * Queues a diff of these (copied) sections; nearer chunks (smaller priority) go first.
     *
     * @param ignore block positions changed by the player themself (left out), may be null
     */
    public void submit(int cx, int cz, ChunkSection[] sections, LongSet ignore, double priority) {
        if (closed) return;
        long key = ChunkPos.toLong(cx, cz);
        Job job = new Job(cx, cz, sections, ignore, priority);
        Job old = jobs.put(key, job);
        if (old != null) old.cancelled = true;
        pool.execute(job);
    }

    public void forget(long key) {
        reports.remove(key);
        Job job = jobs.remove(key);
        if (job != null) job.cancelled = true;
    }

    public void forgetAll() {
        for (Job job : jobs.values()) job.cancelled = true;
        jobs.clear();
        reports.clear();
        spawners.clear();
        spawnerPending.clear();
    }

    /** New world or server: the seed check starts over. */
    public void resetStats() {
        forgetAll();
        done.set(0);
        matchColumns.set(0);
        totalColumns.set(0);
    }

    /**
     * Whether world generation put a spawner at this spot. Null while the answer is being worked out.
     */
    public Boolean naturalSpawner(int x, int y, int z) {
        SeedWorld w = world;
        if (w == null || closed) return null;
        long key = net.minecraft.util.math.BlockPos.asLong(x, y, z);
        Boolean known = spawners.get(key);
        if (known != null) return known;
        if (spawners.size() > 4096) spawners.clear();
        if (spawnerPending.add(key)) pool.execute(new SpawnerTask(x, y, z, key));
        return null;
    }

    public int pending() {
        return jobs.size();
    }

    public int checked() {
        return done.get();
    }

    /** Share of the ground that looks like the seed says, or -1 before enough was seen (a few chunks). */
    public int surfaceMatchPercent() {
        long total = totalColumns.get();
        if (total < 256 * 4 * 4) return -1;
        return (int) Math.round(100.0 * matchColumns.get() / total);
    }

    public long busyMillis() {
        return busyMillis.get();
    }

    public SeedWorld world() {
        return world;
    }

    /** Status lines for the chat; minMatch is the share the module needs before it trusts the seed. */
    public List<String> describe(int minMatch) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        if (error != null) out.add("Error: " + error);
        if (world == null) {
            out.add(error == null ? "Loading world generation for the seed..." : "World generation could not be loaded.");
        } else {
            int match = surfaceMatchPercent();
            out.add("Ready. Chunks checked: " + checked() + ", waiting: " + pending() + ", busy " + busyMillis() / 1000 + " s");
            out.add(match < 0 ? "Seed check: not enough ground seen yet" : "Seed check: " + match + "% of the ground matches"
                    + (match < minMatch ? " - wrong seed or not a vanilla world, seed results are off" : " - seed results are on"));
        }
        return out;
    }
}
