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

    public static void main(String[] a) throws Exception {
        double every = 10.0;
        List<InputStream> parts = new ArrayList<>();
        for (String s : a) {
            if (s.matches("[0-9.]+")) every = Double.parseDouble(s);
            else parts.add(new GZIPInputStream(new BufferedInputStream(Files.newInputStream(Path.of(s)), 1 << 20), 1 << 16));
        }
        RadarStates states = Replay.states();
        RadarCore core = new RadarCore(states);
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
                    case 2 -> { Replay.Chunk c = Replay.chunk(d); core.chunk(c.cx, c.cz, c.data, lowest, sections, CoreTest.dark(c), List.of(), now); }
                    case 3 -> { int id = d.readInt(); double ex = d.readDouble(); d.readDouble(); double ez = d.readDouble(); String type = new String(d.readNBytes(d.readInt())); core.mob(id, CoreTest.NATURAL.contains(type), !CoreTest.FAKE.contains(type), ex, ez, now); }
                    case 4 -> { double nx = d.readDouble(), ny = d.readDouble(), nz = d.readDouble(); if (Math.hypot(nx - x, nz - z) > 64) { core.arrive(nx, nz, now); next = t + 5.0; System.out.printf(Locale.ROOT, "%6.1f teleported to %.0f %.0f %.0f%n", t, nx, ny, nz); } x = nx; z = nz; }
                    case 5 -> { int bx = d.readInt(), by = d.readInt(), bz = d.readInt(); if (by >= 0) core.change(bx >> 4, bz >> 4, now); }
                    case 6 -> { int cx = d.readInt(), cy = d.readInt(), cz = d.readInt(); if (cy >= 0) core.change(cx, cz, now); }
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
        RadarCore.Shot s = core.look((long) (t * 1000.0), 0.05, 3);
        StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%6.1f at %.0f %.0f: chunks %d changed %d old %d/%d grown %d/%d fresh %d", t, x, z, s.chunks(), s.changed(), s.old(), s.mobs(), s.grown(), s.plants(), s.fresh()));
        for (RadarCore.Find f : s.finds()) b.append(String.format(Locale.ROOT, "%n         %d%% (%.0f) %s at %.0f %.0f, %.0f away, +-%.0f, minutes %.0f grown %.0f spots %d", f.percent(), f.area().chance() * 100, f.area().online() ? "ON" : "off", f.x(), f.z(), Math.hypot(f.x() - x, f.z() - z), f.area().off(), f.area().minutes(), f.area().grown(), f.spots().size()));
        System.out.println(b);
    }
}
