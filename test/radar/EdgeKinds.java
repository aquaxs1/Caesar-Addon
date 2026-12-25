package net.caesar.addon.advanced.modules;
import java.util.*;
import java.nio.file.*;
/** What the core takes for changes near the base (within 5 chunks) and far from it (12 and more): EdgeKinds rec.bin run.json label */
public class EdgeKinds {
    public static void main(String[] a) throws Exception {
        RadarStates st = Replay.states(); Replay.Log l = Replay.read(a[0]); ChunkPrint p = new ChunkPrint(st); int B = st.blocks(); String[] names = new String[B];
        for (int i = 0; i < st.size(); i++) names[st.block(i)] = st.name(i);
        for (int side = 0; side < 2; side++) {
            Map<String, Integer> m = new HashMap<>(); int all = 0, odd = 0, fresh = 0; int[] secs = new int[12]; Map<String, Integer> sets = new HashMap<>();
            for (String s : Files.readString(Path.of(a[1])).split("(?<=\\}), ")) {
                if (!CoreTest.str(s, "lab").equals(a[2])) continue;
                double t0 = CoreTest.num(s, "t0"), t1 = CoreTest.num(s, "t1"); int bx = (int) Math.floor(CoreTest.num(s, "bx") / 16), bz = (int) Math.floor(CoreTest.num(s, "bz") / 16);
                for (Replay.Chunk c : l.chunks) {
                    if (c.t < t0 || c.t > t1) continue; int d = Math.max(Math.abs(c.cx - bx), Math.abs(c.cz - bz)); if (side == 0 ? d > 5 : d < 12) continue;
                    if (!p.read(c.data, -4, 24)) continue; all++;
                    if (p.disorder || p.rawHigh > 0 || p.rawLow >= 2) { fresh++; continue; }
                    if (p.oddCount == 0) continue; odd++; long u = 0; TreeSet<String> set = new TreeSet<>();
                    for (int i = 0; i < p.oddCount; i++) { String n = names[p.odd[i] % B] + (p.odd[i] >= B ? "-" : ""); m.merge(n, 1, Integer::sum); set.add(n); u |= p.oddSections[i]; }
                    secs[Math.min(11, Long.bitCount(u))]++; sets.merge(set.toString(), 1, Integer::sum);
                }
            }
            System.out.println((side == 0 ? "near base " : "far away ") + all + " chunks, fresh " + fresh + ", changed " + odd + ", sections per chunk " + Arrays.toString(secs));
            StringBuilder b = new StringBuilder("   "); m.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(45).forEach(e -> b.append(e.getKey()).append(' ').append(e.getValue()).append("  ")); System.out.println(b);
            sets.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(side == 0 ? 14 : 22).forEach(e -> System.out.println("     " + e.getValue() + "x " + e.getKey()));
        }
    }
}
