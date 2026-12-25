package net.caesar.addon.advanced.modules;
import java.util.*;
/** Prints the block lists of some sections: Pal rec.bin chunkIndex section.. */
public class Pal {
    public static void main(String[] a) throws Exception {
        RadarStates st = Replay.states(); Replay.Log l = Replay.read(a[0]); ChunkPrint p = new ChunkPrint(st); List<String> text = java.nio.file.Files.readAllLines(java.nio.file.Path.of("/tmp/w/radar/states.txt"));
        Replay.Chunk c = l.chunks.get(Integer.parseInt(a[1])); p.read(c.data, -4, 24); System.out.println("chunk " + c.cx + "," + c.cz + " changed " + Long.toBinaryString(p.changed));
        for (int k = 2; k < a.length; k++) { int s = Integer.parseInt(a[k]); int[] pal = p.palette(s); short[] cells = p.cells(s); if (pal == null) { System.out.println("section " + s + " no list"); continue; }
            int[] first = new int[pal.length], n = new int[pal.length]; Arrays.fill(first, -1); for (int i = 0; i < 4096; i++) { int v = cells[i]; if (v < pal.length) { if (first[v] < 0) first[v] = i; n[v]++; } }
            StringBuilder b = new StringBuilder("section " + s + ": "); for (int i = 0; i < pal.length; i++) b.append(text.get(pal[i])).append('@').append(first[i]).append('x').append(n[i]).append("  "); System.out.println(b); }
    }
}
