package net.caesar.addon.advanced.modules;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * Plays a recording of the module's own "Record" button (config/caesar/recordings/*.rec.gz) back to the radar's core: Play file.rec.gz [its other files in order] [seconds between looks].
 * Prints every place the core would show, and the notes the client wrote (finds of all modules).
 */
public class Play {
    static final Map<Integer, Integer> KINDS = new TreeMap<>();

    /** The blocks as the client had them at each moment, to know what was there before a change. */
    static final class World {
        private record Section(int[] palette, short[] cells) { }
        private final Map<Long, Section[]> chunks = new HashMap<>();
        private final Map<Long, Map<Integer, Integer>> changes = new HashMap<>();
        private final ChunkPrint print;
        World(RadarStates states) { this.print = new ChunkPrint(states); }
        void clear() { this.chunks.clear(); this.changes.clear(); }
        void chunk(int cx, int cz, byte[] data, int lowest, int sections) {
            if (!this.print.read(data, lowest, sections)) return;
            Section[] s = new Section[sections];
            for (int i = 0; i < sections; i++) { int[] p = this.print.palette(i); s[i] = new Section(p, p != null && p.length == 1 ? null : this.print.cells(i).clone()); }
            this.chunks.put(RadarCore.key(cx, cz), s); this.changes.remove(RadarCore.key(cx, cz));
        }
        /** Changes one block and gives the state it had before, -1 when the chunk is not there. y counts from the bottom of the world. */
        int set(int x, int y, int z, int state) {
            long key = RadarCore.key(x >> 4, z >> 4); Section[] s = this.chunks.get(key); if (s == null || y < 0 || y >> 4 >= s.length) return -1;
            int at = y << 8 | (z & 15) << 4 | x & 15; Integer before = this.changes.computeIfAbsent(key, k -> new HashMap<>()).put(at, state); if (before != null) return before;
            Section c = s[y >> 4]; int v = c.cells == null ? 0 : c.cells[at & 4095] & 0xFFFF; return c.palette == null ? v : v < c.palette.length ? c.palette[v] : -1;
        }
    }

    public static void main(String[] a) throws Exception {
        double every = 10.0;
        List<InputStream> parts = new ArrayList<>();
        for (String s : a) {
            if (s.matches("[0-9.]+")) every = Double.parseDouble(s);
            else parts.add(new GZIPInputStream(new BufferedInputStream(Files.newInputStream(Path.of(s)), 1 << 20), 1 << 16));
        }
        RadarStates states = Replay.states();
        RadarCore core = new RadarCore(states);
        World world = new World(states);
        int view = 8, sim = 5, lowest = -4, sections = 24;
        double x = 0, z = 0, next = 5.0, t = 0.0;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new SequenceInputStream(Collections.enumeration(parts)), 1 << 20))) {
            while (true) {
                int kind;
                byte[] b;
                // a recording the game did not end itself is cut off somewhere
                try { kind = in.read(); if (kind < 0) break; t = in.readDouble(); b = in.readNBytes(in.readInt()); } catch (EOFException e) { break; }
                KINDS.merge(kind, 1, Integer::sum);
                long now = (long) (t * 1000.0);
                while (t >= next) { look(core, next, x, z); next += every; }
                DataInputStream d = new DataInputStream(new ByteArrayInputStream(b));
                switch (kind) {
                    case 1 -> { int id = d.readInt(); view = d.readInt(); sim = d.readInt(); core.distances(sim, view); if (id >= 0) core.login(id, now); System.out.printf(Locale.ROOT, "%6.1f login %d view %d simulation %d%n", t, id, view, sim); }
                    case 2 -> { Replay.Chunk c = Replay.chunk(d); core.chunk(c.cx, c.cz, c.data, lowest, sections, CoreTest.dark(c), List.of(), now); world.chunk(c.cx, c.cz, c.data, lowest, sections); }
                    case 3 -> { int id = d.readInt(); double ex = d.readDouble(), ey = d.readDouble(), ez = d.readDouble(); String type = new String(d.readNBytes(d.readInt())); core.mob(id, CoreTest.NATURAL.contains(type), !CoreTest.FAKE.contains(type), ex, ez, now); if (RadarStates.worthOf(type) > 0) core.thing(type, ex, ey, ez); }
                    case 4 -> { double nx = d.readDouble(), ny = d.readDouble(), nz = d.readDouble(); if (Math.hypot(nx - x, nz - z) > 64) { core.arrive(nx, nz, now); world.clear(); next = t + 5.0; System.out.printf(Locale.ROOT, "%6.1f teleported to %.0f %.0f %.0f%n", t, nx, ny, nz); } x = nx; z = nz; }
                    case 5 -> { int bx = d.readInt(), by = d.readInt(), bz = d.readInt(), state = d.readInt(), y = by - lowest * 16; core.blocks(bx >> 4, bz >> 4, new int[]{y << 8 | (bz & 15) << 4 | bx & 15, world.set(bx, y, bz, state), state}, now); }
                    case 6 -> {
                        int cx = d.readInt(), cy = d.readInt(), cz = d.readInt(), n = d.readInt(); int[] changes = new int[n * 3];
                        for (int i = 0; i < n * 3; i += 3) {
                            int state = d.readInt(), at = d.readInt(), y = (cy - lowest) * 16 + (at & 15);
                            changes[i] = y << 8 | (at >> 4 & 15) << 4 | at >> 8 & 15; changes[i + 1] = world.set(cx * 16 + (at >> 8 & 15), y, cz * 16 + (at >> 4 & 15), state); changes[i + 2] = state;
                        }
                        core.blocks(cx, cz, changes, now);
                    }
                    case 11 -> core.distances(sim, view = d.readInt());
                    case 12 -> core.distances(sim = d.readInt(), view);
                    case 14 -> { x = d.readDouble(); d.readDouble(); z = d.readDouble(); core.stand(x, z, now); }
                    case 19 -> System.out.printf(Locale.ROOT, "%6.1f note: %s%n", t, new String(d.readNBytes(d.readInt()), java.nio.charset.StandardCharsets.UTF_8));
                    case 20 -> { lowest = d.readInt(); sections = d.readInt(); }
                    default -> { }
                }
            }
        }
        look(core, t, x, z);
        System.out.println("records by kind " + KINDS);
    }

    static void look(RadarCore core, double t, double x, double z) {
        RadarCore.Shot s = core.look((long) (t * 1000.0), 0.05, 5);
        StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%6.1f at %.0f %.0f: chunks %d changed %d old %d/%d grown %d/%d fresh %d built %d closed %d open %d%s%s%s", t, x, z, s.chunks(), s.changed(), s.old(), s.mobs(), s.grown(), s.plants(), s.fresh(), s.built(), s.closed().size(), s.open().size(),
            s.tricks().covers() ? " covers" : "", s.tricks().numbers() ? " numbers" : "", s.tricks().ages() ? " ages" : ""));
        for (RadarCore.Find f : s.finds()) b.append(String.format(Locale.ROOT, "%n         %d%% (%.0f) %s at %.0f %.0f, %.0f away, +-%.0f, minutes %.0f grown %.0f changed %d old %d spots %d y %.0f %s%s", f.percent(), f.area().chance() * 100, f.area().online() ? "ON" : "off", f.x(), f.z(), Math.hypot(f.x() - x, f.z() - z), f.area().off(), f.area().minutes(), f.area().grown(), f.area().changed(), f.area().old(), f.spots().size(), f.y(), f.built(), f.shut() ? " shut" : f.open() ? " open" : ""));
        System.out.println(b);
    }
}
