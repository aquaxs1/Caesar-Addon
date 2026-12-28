package net.caesar.addon.advanced.modules;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * Counts what {@link HiddenMap} finds: HiddenCount none|cover recording... (of the bots, or .rec.gz of the "Record" button). Every chunk counts once, the way it was sent first.
 * cover hides natural land like the server of the player's recording: in each chunk all sections below the one with the lowest spot of the surface become plain rock.
 */
public class HiddenCount {
    private static final int LOWEST = -4, SECTIONS = 24;

    private static int find(RadarStates states, String name) {
        for (int i = 0; i < states.size(); i++) {
            if (states.name(i).equals(name)) {
                return i;
            }
        }
        throw new IllegalArgumentException(name);
    }

    private static void cover(ChunkPrint print, RadarStates states, int stone, int deepslate) {
        int lowest = SECTIONS * 16;
        for (int column = 0; column < 256; column++) {
            int y = SECTIONS * 16 - 1;
            while (y > 0 && states.isClear(print.state(column & 15, y, column >> 4))) {
                y--;
            }
            lowest = Math.min(lowest, y);
        }
        int first = lowest >> 4, kept = 0;
        for (int s = 0; s < first; s++) {
            int rock = s + LOWEST < 0 ? deepslate : stone;
            int[] palette = print.palette(s);
            if (palette != null) {
                palette[0] = rock;
            }
            Arrays.fill(print.cells(s), palette == null ? (short) rock : 0);
        }
        for (int i = 0; i < print.placeCount; i++) {
            if ((print.places[i] & 0xFFFFFF) >> 12 >= first) {
                print.places[kept++] = print.places[i];
            }
        }
        print.placeCount = kept;
    }

    public static void main(String[] a) throws Exception {
        RadarStates states = Replay.states();
        ChunkPrint print = new ChunkPrint(states);
        boolean cover = a[0].equals("cover");
        int stone = find(states, "stone"), deepslate = find(states, "deepslate");
        Set<Long> chunks = new HashSet<>();
        Map<String, String> places = new TreeMap<>();
        for (String file : List.of(a).subList(1, a.length)) {
            GroundMap ground = new GroundMap(states);
            HiddenMap hidden = new HiddenMap(ground, states);
            Set<Long> seen = new HashSet<>();
            InputStream from = new BufferedInputStream(Files.newInputStream(Path.of(file)), 1 << 20);
            try (DataInputStream in = new DataInputStream(file.endsWith(".gz") ? new BufferedInputStream(new GZIPInputStream(from, 1 << 16), 1 << 20) : from)) {
                while (true) {
                    byte[] b;
                    // a recording the game did not end itself is cut off somewhere
                    try {
                        int kind = in.read();
                        if (kind < 0) {
                            break;
                        }
                        in.readDouble();
                        int length = in.readInt();
                        if (kind != 2) {
                            in.skipNBytes(length);
                            continue;
                        }
                        b = new byte[length];
                        in.readFully(b);
                    } catch (EOFException e) {
                        break;
                    }
                    DataInputStream d = new DataInputStream(new ByteArrayInputStream(b));
                    int cx = d.readInt(), cz = d.readInt();
                    if (!seen.add(RadarCore.key(cx, cz)) || !print.read(d.readNBytes(d.readInt()), LOWEST, SECTIONS)) {
                        continue;
                    }
                    if (cover) {
                        cover(print, states, stone, deepslate);
                    }
                    ground.chunk(cx, cz, print);
                }
            }
            chunks.addAll(seen);
            int before = places.size();
            for (ShaftMap.Shaft s : hidden.shafts()) {
                places.put("shaft " + s.x() + " " + s.z(), "Y " + s.bottom() + " to " + s.top() + " under " + s.thick() + " of " + s.lid());
            }
            for (HiddenMap.Room r : hidden.rooms()) {
                int place = Collections.min(r.things().keySet());
                places.put("room " + (r.cx() * 16 + (place & 15)) + " " + (r.cz() * 16 + (place >> 4 & 15)), "Y " + ((place >> 8) + ground.bottom) + " with " + r.things().size() + " things");
            }
            System.out.println(file + ": " + seen.size() + " chunks, " + (places.size() - before) + " new places");
        }
        places.forEach((place, what) -> System.out.println("  " + place + " " + what));
        long shafts = places.keySet().stream().filter(p -> p.startsWith("shaft")).count();
        System.out.println(chunks.size() + " different chunks: " + shafts + " closed shafts, " + (places.size() - shafts) + " closed rooms");
    }
}
