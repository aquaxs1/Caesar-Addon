package net.caesar.addon.advanced.modules;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Offline test: reads the recordings of the bots and runs the radar's own code on them. */
public class Replay {
    static RadarStates states;
    static RadarStates states() throws IOException {
        List<String> s = Files.readAllLines(Path.of("/tmp/w/radar/states.txt"));
        String solid = Files.readString(Path.of("/tmp/w/radar/solid.txt"));
        return states = new RadarStates(s.size(), s::get, i -> false, i -> solid.charAt(i) == '1');
    }
    static final class Chunk { double t; int cx, cz; byte[] data; int skyMask, skyEmpty, blockMask, blockEmpty; byte[][] sky, block; int[][] be; }
    static final class Ent { double t; int id; double x, y, z; String type; }
    static final class Log {
        List<Chunk> chunks = new ArrayList<>(); List<Ent> ents = new ArrayList<>(); List<double[]> pos = new ArrayList<>(); List<int[]> blocks = new ArrayList<>(); List<Double> blockT = new ArrayList<>(); int id, view, sim; double last;
    }
    static Log read(String f) throws IOException {
        Log l = new Log();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f), 1 << 20))) {
            while (true) {
                int type = in.read();
                if (type < 0) break;
                double t; int n;
                try { t = in.readDouble(); n = in.readInt(); } catch (EOFException e) { break; }
                byte[] b = in.readNBytes(n);
                if (b.length < n) break;
                l.last = t;
                DataInputStream d = new DataInputStream(new ByteArrayInputStream(b));
                switch (type) {
                    case 1 -> { l.id = d.readInt(); l.view = d.readInt(); l.sim = d.readInt(); }
                    case 2 -> { Chunk c = chunk(d); c.t = t; l.chunks.add(c); }
                    case 3 -> { Ent e = new Ent(); e.t = t; e.id = d.readInt(); e.x = d.readDouble(); e.y = d.readDouble(); e.z = d.readDouble(); e.type = new String(d.readNBytes(d.readInt())); l.ents.add(e); }
                    case 4 -> l.pos.add(new double[]{t, d.readDouble(), d.readDouble(), d.readDouble()});
                    case 5 -> { l.blocks.add(new int[]{d.readInt(), d.readInt(), d.readInt(), d.readInt()}); l.blockT.add(t); }
                    default -> { }
                }
            }
        }
        return l;
    }
    static Chunk chunk(DataInputStream d) throws IOException {
        Chunk c = new Chunk(); c.cx = d.readInt(); c.cz = d.readInt(); c.data = d.readNBytes(d.readInt()); c.skyMask = d.readInt(); c.skyEmpty = d.readInt(); c.blockMask = d.readInt(); c.blockEmpty = d.readInt();
        c.sky = arr(d); c.block = arr(d); c.be = new int[d.readInt()][4]; for (int[] e : c.be) for (int i = 0; i < 4; i++) e[i] = d.readInt();
        return c;
    }
    static byte[][] arr(DataInputStream d) throws IOException { byte[][] a = new byte[d.readInt()][]; for (int i = 0; i < a.length; i++) a[i] = d.readNBytes(2048); return a; }
}
