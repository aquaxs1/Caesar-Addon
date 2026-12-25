package net.caesar.addon.advanced.modules;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPOutputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_10264;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2540;
import net.minecraft.class_2596;
import net.minecraft.class_2604;
import net.minecraft.class_2623;
import net.minecraft.class_2626;
import net.minecraft.class_2637;
import net.minecraft.class_2666;
import net.minecraft.class_2672;
import net.minecraft.class_2673;
import net.minecraft.class_2676;
import net.minecraft.class_2684;
import net.minecraft.class_2716;
import net.minecraft.class_2765;
import net.minecraft.class_2767;
import net.minecraft.class_3414;
import net.minecraft.class_4273;
import net.minecraft.class_6606;
import net.minecraft.class_6682;
import net.minecraft.class_6880;
import net.minecraft.class_7923;

/**
 * Writes what the server sent into a file, so that a find (or a false one) can be played back and looked into later. The file stays on this computer
 * until its owner passes it on. It holds chunks, light, block changes, mobs by kind, sounds and where you stood, but no names and no chat.
 *
 * Each record is one byte for its kind, a double for the seconds since the start, an int for the length and the content; test/radar/README.md lists the kinds.
 */
final class RadarRecorder {
    private static final long MAX_BYTES = 200L << 20, MAX_WAITING = 96L << 20;
    /** From this size on the recording goes on in another file: many chats take files of up to 30 MB. */
    private static final long PART_BYTES = 25L << 20;
    static final long MAX_MS = 20L * 60_000L;
    private static final int LOGIN = 1, CHUNK = 2, ENTITY = 3, POSITION = 4, BLOCK = 5, BLOCKS = 6, MOVE = 7, SYNC = 8, REMOVE = 9, UNLOAD = 10, VIEW = 11, SIMULATION = 12, LIGHT = 13, STAND = 14, LEVEL_EVENT = 15,
        BLOCK_EVENT = 16, SOUND = 17, ENTITY_SOUND = 18, NOTE = 19, WORLD = 20;
    /** Sections a light mask has: those of the world and one more at each end. */
    private static final int MASK = 0x7FFFFFF;

    private static volatile RadarRecorder running;

    final Path file;
    final long start = System.currentTimeMillis();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Caesar recorder");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });
    private final AtomicLong waiting = new AtomicLong();
    /** Belongs to the writer's thread, like the start of the current part. */
    private DataOutputStream out;
    private long partStart;
    private volatile int parts;
    private volatile long written;
    private volatile boolean closed;

    /** view and simulation: distances in chunks, lowest and sections: the height of the world. */
    RadarRecorder(int view, int simulation, int lowest, int sections) throws IOException {
        this.file = folder().resolve("radar-" + DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").format(LocalDateTime.now()) + ".rec.gz");
        Files.createDirectories(this.file.getParent());
        this.nextPart();
        this.login(-1, view, simulation);
        this.world(lowest, sections);
        running = this;
    }

    /** Begins the next file. The records just go on in it: all files one after the other are the whole recording. */
    private void nextPart() throws IOException {
        int part = this.parts + 1;
        Path to = part == 1 ? this.file : this.file.resolveSibling(this.file.getFileName().toString().replace(".rec.gz", "_" + part + ".rec.gz"));
        this.out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(new Counting(Files.newOutputStream(to)), 1 << 16), 1 << 16));
        this.partStart = this.written;
        this.parts = part;
    }

    static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("recordings");
    }

    /** Puts a line into the recording that runs, if one does. */
    static void note(String text) {
        RadarRecorder r = running;
        if (r != null) {
            r.add(NOTE, o -> text(o, text));
        }
    }

    boolean isFull() {
        return this.written > MAX_BYTES || System.currentTimeMillis() - this.start > MAX_MS;
    }

    /** Compressed size so far. */
    long size() {
        return this.written;
    }

    /** How many files it takes. */
    int parts() {
        return this.parts;
    }

    /** Ends the recording; done runs on the recorder's thread once everything is in the file. */
    void close(Runnable done) {
        if (this.closed) {
            return;
        }
        this.closed = true;
        if (running == this) {
            running = null;
        }
        this.writer.execute(() -> {
            try {
                this.out.close();
            } catch (IOException e) {
                // the disk is full: what was written before can still be read
            }
            done.run();
        });
        this.writer.shutdown();
    }

    // ---- what is written ----------------------------------------------------------------------------------------

    /** ownId: the number of your entity, -1 when you joined long ago. */
    void login(int ownId, int view, int simulation) {
        this.add(LOGIN, o -> ints(o, ownId, view, simulation));
    }

    void position(double x, double y, double z) {
        this.add(POSITION, o -> doubles(o, x, y, z));
    }

    /** Where you are now. */
    void stand(double x, double y, double z) {
        this.add(STAND, o -> doubles(o, x, y, z));
    }

    void world(int lowest, int sections) {
        this.add(WORLD, o -> ints(o, lowest, sections));
    }

    /** Runs on the network thread: copies what is needed, the game goes on using the packet. */
    void packet(class_2596<?> packet) {
        if (packet instanceof class_2672 chunk) {
            this.add(CHUNK, o -> chunk(o, chunk));
        } else if (packet instanceof class_2676 light) {
            this.add(LIGHT, o -> {
                ints(o, light.method_11558(), light.method_11554());
                light(o, light.method_38600());
            });
        } else if (packet instanceof class_2604 mob) {
            this.add(ENTITY, o -> {
                o.writeInt(mob.method_11167());
                doubles(o, mob.method_11175(), mob.method_11174(), mob.method_11176());
                text(o, class_7923.field_41177.method_10221(mob.method_11169()).method_12832());
            });
        } else if (packet instanceof class_2626 block) {
            class_2338 at = block.method_11309();
            this.add(BLOCK, o -> ints(o, at.method_10263(), at.method_10264(), at.method_10260(), class_2248.method_9507(block.method_11308())));
        } else if (packet instanceof class_2637 blocks) {
            this.add(BLOCKS, o -> blocks(o, blocks));
        } else if (packet instanceof class_2684 move && move.method_22826() && MOVED != null) {
            this.add(MOVE, o -> {
                o.writeInt(moved(move));
                doubles(o, move.method_36150() / 4096.0, move.method_36151() / 4096.0, move.method_36152() / 4096.0);
            });
        } else if (packet instanceof class_10264 sync) {
            class_243 at = sync.comp_3224().comp_3148();
            this.add(SYNC, o -> {
                o.writeInt(sync.comp_3223());
                doubles(o, at.field_1352, at.field_1351, at.field_1350);
            });
        } else if (packet instanceof class_2716 gone) {
            this.add(REMOVE, o -> {
                o.writeInt(gone.method_36548().size());
                ints(o, gone.method_36548().toIntArray());
            });
        } else if (packet instanceof class_2666 unload) {
            this.add(UNLOAD, o -> ints(o, unload.comp_1726().field_9181, unload.comp_1726().field_9180));
        } else if (packet instanceof class_4273 view) {
            this.add(VIEW, o -> o.writeInt(view.method_20206()));
        } else if (packet instanceof class_6682 simulation) {
            this.add(SIMULATION, o -> o.writeInt(simulation.comp_170()));
        } else if (packet instanceof class_2673 event) {
            class_2338 at = event.method_11531();
            this.add(LEVEL_EVENT, o -> ints(o, event.method_11532(), at.method_10263(), at.method_10264(), at.method_10260(), event.method_11534()));
        } else if (packet instanceof class_2623 event) {
            class_2338 at = event.method_11298();
            this.add(BLOCK_EVENT, o -> {
                ints(o, at.method_10263(), at.method_10264(), at.method_10260(), event.method_11294(), event.method_11296());
                text(o, class_7923.field_41175.method_10221(event.method_11295()).method_12832());
            });
        } else if (packet instanceof class_2767 sound) {
            this.add(SOUND, o -> {
                text(o, name(sound.method_11894()));
                doubles(o, sound.method_11890(), sound.method_11889(), sound.method_11893());
                o.writeFloat(sound.method_11891());
                o.writeFloat(sound.method_11892());
            });
        } else if (packet instanceof class_2765 sound) {
            this.add(ENTITY_SOUND, o -> {
                text(o, name(sound.method_11882()));
                o.writeInt(sound.method_11883());
                o.writeFloat(sound.method_11885());
                o.writeFloat(sound.method_11880());
            });
        }
    }

    private static void chunk(DataOutputStream o, class_2672 packet) throws IOException {
        int cx = packet.method_11523(), cz = packet.method_11524();
        class_2540 buffer = packet.method_38598().method_38586();
        byte[] data = new byte[buffer.readableBytes()];
        buffer.method_52979(data);
        ints(o, cx, cz, data.length);
        o.write(data);
        light(o, packet.method_38599());
        List<int[]> entities = new ArrayList<>();
        packet.method_38598().method_38587(cx, cz).accept((pos, type, tag) -> entities.add(new int[]{pos.method_10263() & 15, pos.method_10260() & 15, pos.method_10264(), class_7923.field_41181.method_10206(type)}));
        o.writeInt(entities.size());
        for (int[] e : entities) {
            ints(o, e);
        }
    }

    private static void light(DataOutputStream o, class_6606 light) throws IOException {
        ints(o, mask(light.method_38601()), mask(light.method_38604()), mask(light.method_38608()), mask(light.method_38609()));
        // of the sky's light only whether there is any matters, that saves a third of the file
        List<byte[]> sky = new ArrayList<>();
        for (byte[] full : light.method_38606()) {
            byte[] any = new byte[full.length];
            for (byte b : full) {
                if (b != 0) {
                    Arrays.fill(any, (byte) 0xFF);
                    break;
                }
            }
            sky.add(any);
        }
        arrays(o, sky);
        arrays(o, light.method_38610());
    }

    private static void blocks(DataOutputStream o, class_2637 packet) throws IOException {
        List<int[]> all = new ArrayList<>();
        int[] section = new int[3];
        packet.method_30621((pos, state) -> {
            int x = pos.method_10263(), y = pos.method_10264(), z = pos.method_10260();
            section[0] = x >> 4;
            section[1] = y >> 4;
            section[2] = z >> 4;
            all.add(new int[]{class_2248.method_9507(state), (x & 15) << 8 | (z & 15) << 4 | y & 15});
        });
        ints(o, section);
        o.writeInt(all.size());
        for (int[] b : all) {
            ints(o, b);
        }
    }

    /** The packet only tells which mob it is about to those who know the world. */
    private static final Field MOVED = Arrays.stream(class_2684.class.getDeclaredFields()).filter(f -> f.getType() == int.class && !Modifier.isStatic(f.getModifiers())).findFirst().orElse(null);

    private static int moved(class_2684 move) throws IOException {
        try {
            MOVED.setAccessible(true);
            return MOVED.getInt(move);
        } catch (ReflectiveOperationException e) {
            throw new IOException(e);
        }
    }

    private static String name(class_6880<class_3414> sound) {
        return sound.comp_349().comp_3319().method_12832();
    }

    private static int mask(BitSet bits) {
        long[] all = bits.toLongArray();
        return all.length == 0 ? 0 : (int) all[0] & MASK;
    }

    private static void arrays(DataOutputStream o, List<byte[]> list) throws IOException {
        o.writeInt(list.size());
        for (byte[] a : list) {
            o.write(a);
        }
    }

    private static void ints(DataOutputStream o, int... values) throws IOException {
        for (int v : values) {
            o.writeInt(v);
        }
    }

    private static void doubles(DataOutputStream o, double... values) throws IOException {
        for (double v : values) {
            o.writeDouble(v);
        }
    }

    private static void text(DataOutputStream o, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        o.writeInt(b.length);
        o.write(b);
    }

    // ---- the file -----------------------------------------------------------------------------------------------

    private interface Content {
        void write(DataOutputStream out) throws IOException;
    }

    private void add(int kind, Content content) {
        if (this.closed) {
            return;
        }
        double at = (System.currentTimeMillis() - this.start) / 1000.0;
        byte[] body;
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(64);
            content.write(new DataOutputStream(bytes));
            body = bytes.toByteArray();
        } catch (IOException | RuntimeException e) {
            return; // one odd packet must not end the recording
        }
        if (this.waiting.addAndGet(body.length) > MAX_WAITING) {
            this.waiting.addAndGet(-body.length); // the disk is far too slow
            return;
        }
        try {
            this.writer.execute(() -> {
                try {
                    this.out.writeByte(kind);
                    this.out.writeDouble(at);
                    this.out.writeInt(body.length);
                    this.out.write(body);
                    if (this.written - this.partStart > PART_BYTES) {
                        this.out.close();
                        this.nextPart();
                    }
                } catch (IOException e) {
                    this.closed = true;
                } finally {
                    this.waiting.addAndGet(-body.length);
                }
            });
        } catch (RejectedExecutionException e) {
            this.waiting.addAndGet(-body.length); // ended meanwhile
        }
    }

    private final class Counting extends FilterOutputStream {
        Counting(OutputStream to) {
            super(to);
        }

        @Override
        public void write(int b) throws IOException {
            this.out.write(b);
            RadarRecorder.this.written++;
        }

        @Override
        public void write(byte[] b, int from, int count) throws IOException {
            this.out.write(b, from, count);
            RadarRecorder.this.written += count;
        }
    }
}
