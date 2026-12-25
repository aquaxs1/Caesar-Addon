package net.caesar.addon.advanced.modules;
import java.util.*;
/** Which blocks tell of a change in how many of the chunks that have them: OddShare rec.bin [minimum] */
public class OddShare {
    public static void main(String[] a) throws Exception {
        RadarStates st = Replay.states(); Replay.Log l = Replay.read(a[0]); ChunkPrint p = new ChunkPrint(st); int n = st.blocks(), min = a.length > 1 ? Integer.parseInt(a[1]) : 20;
        int[] could = new int[2 * n], did = new int[2 * n]; int all = 0, odd = 0, rawH = 0, rawL = 0, lowOdd = 0, highOdd = 0, traces = 0; long[] sections = new long[24]; String[] names = new String[n];
        for (int i = 0; i < st.size(); i++) names[st.block(i)] = st.name(i);
        for (Replay.Chunk c : l.chunks) { if (!p.read(c.data, -4, 24)) { System.out.println("unreadable"); continue; } all++;
            for (int b = p.has.nextSetBit(0); b >= 0; b = p.has.nextSetBit(b + 1)) could[b]++;
            for (int i = 0; i < p.oddCount; i++) did[p.odd[i]]++;
            if (p.changed != 0) odd++; if ((p.changed & 15) != 0) lowOdd++; if ((p.changed & ~15L) != 0) highOdd++; if (p.rawHigh > 0) rawH++; if (p.rawLow > 0) rawL++; if (!p.traces.isEmpty()) traces++;
            for (int s = 0; s < 24; s++) sections[s] += p.changed >> s & 1; }
        System.out.println(all + " chunks, with changes " + odd + " (below Y 0 " + lowOdd + ", above " + highOdd + "), raw above " + rawH + " below " + rawL + ", traces " + traces); System.out.println("sections " + Arrays.toString(sections));
        List<Integer> o = new ArrayList<>(); for (int i = 0; i < 2 * n; i++) if (did[i] >= min) o.add(i); o.sort(Comparator.comparingInt(i -> -did[i]));
        for (int i : o.subList(0, Math.min(45, o.size()))) System.out.printf(Locale.ROOT, "  %-28s %s %5d of %5d  %3.0f%%%n", names[i % n], i >= n ? "low " : "high", did[i], could[i], 100.0 * did[i] / could[i]);
    }
}
