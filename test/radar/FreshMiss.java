package net.caesar.addon.advanced.modules;
import java.util.*;
/** Chunks around a place nobody ever was at that do not look freshly made: FreshMiss rec.bin x z */
public class FreshMiss {
    public static void main(String[] a) throws Exception {
        RadarStates st = Replay.states(); Replay.Log l = Replay.read(a[0]); ChunkPrint p = new ChunkPrint(st); int bx = Integer.parseInt(a[1]) >> 4, bz = Integer.parseInt(a[2]) >> 4, n = 0, miss = 0, calm = 0; Map<String, Integer> how = new TreeMap<>(); List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < l.chunks.size(); i++) { Replay.Chunk c = l.chunks.get(i); if (Math.abs(c.cx - bx) > 10 || Math.abs(c.cz - bz) > 10) continue; n++; p.read(c.data, -4, 24);
            how.merge((p.disorder ? "disorder " : "order ") + "rawHigh " + Math.min(3, p.rawHigh) + " rawLow " + Math.min(4, p.rawLow) + " changed " + Math.min(9, Long.bitCount(p.changed)), 1, Integer::sum);
            if (!p.disorder && p.rawHigh == 0 && p.rawLow < 2) { if (p.changed == 0) calm++; else { miss++; idx.add(i); } } }
        System.out.println(n + " chunks, not seen as fresh: " + miss + " with changes, " + calm + " without"); how.forEach((k, v) -> System.out.println("  " + k + ": " + v)); System.out.println(idx.subList(0, Math.min(12, idx.size())));
    }
}
