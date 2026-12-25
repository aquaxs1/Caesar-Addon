package net.caesar.addon.advanced.modules;
import java.util.*;
/** Light peaks below Y 0 in natural terrain and which block makes them: LampStats rec.bin... */
public class LampStats {
    static byte[][] block(Replay.Chunk c) { byte[][] o = new byte[26][]; int k = 0; for (int i = 0; i < 26; i++) if ((c.blockMask >> i & 1) != 0) o[i] = c.block[k++]; return o; }
    static Map<Long, byte[][]> L = new HashMap<>();
    static int at(int x, int y, int z) { byte[][] a = L.get(RadarCore.key(x >> 4, z >> 4)); if (a == null) return -1; int s = (y >> 4) + 5; if (s < 0 || s > 25 || a[s] == null) return 0; int i = (y & 15) << 8 | (z & 15) << 4 | x & 15; return a[s][i >> 1] >> ((i & 1) << 2) & 15; }
    public static void main(String[] f) throws Exception {
        RadarStates st = Replay.states(); ChunkPrint p = new ChunkPrint(st); Set<Long> done = new HashSet<>(); Map<String, int[]> src = new TreeMap<>(); int chunks = 0; Map<String, Integer> perChunk = new TreeMap<>();
        int[][] D = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        for (String file : f) { Replay.Log l = Replay.read(file); L.clear(); Map<Long, Replay.Chunk> cs = new HashMap<>(); for (Replay.Chunk c : l.chunks) { long k = RadarCore.key(c.cx, c.cz); if (cs.putIfAbsent(k, c) == null) L.put(k, block(c)); }
            for (Replay.Chunk c : cs.values()) { long k = RadarCore.key(c.cx, c.cz); if (done.contains(k)) continue; boolean all = true; for (int[] d : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) all &= L.containsKey(RadarCore.key(c.cx + d[0], c.cz + d[1])); if (!all) continue; done.add(k); chunks++;
                p.read(c.data, -4, 24); Map<String, Integer> here = new TreeMap<>(); byte[][] a = L.get(k);
                for (int s = 1; s <= 4; s++) { if (a[s] == null) continue; for (int i = 0; i < 4096; i++) { int v = a[s][i >> 1] >> ((i & 1) << 2) & 15; if (v < 10) continue; int x = c.cx * 16 + (i & 15), y = (s - 5) * 16 + (i >> 8), z = c.cz * 16 + (i >> 4 & 15); boolean peak = true; if (v < 15) for (int[] d : D) { int n = at(x + d[0], y + d[1], z + d[2]); if (n > v || n == 0 && v < 13 && ((x + d[0]) >> 4 != c.cx || (z + d[2]) >> 4 != c.cz)) peak = false; } if (!peak) continue;
                    String name = st.name(p.state(x & 15, y + 64, z & 15)); if (v == 15) { // pool?
                        Set<Long> seen = new HashSet<>(); ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[]{x, y, z}); seen.add(((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | y & 0xFFF); while (!q.isEmpty() && seen.size() < 6) { int[] e = q.poll(); for (int[] d : D) if (at(e[0] + d[0], e[1] + d[1], e[2] + d[2]) == 15 && seen.add(((long) (e[0] + d[0]) & 0x3FFFFFF) << 38 | ((long) (e[2] + d[2]) & 0x3FFFFFF) << 12 | (e[1] + d[1]) & 0xFFF)) q.add(new int[]{e[0] + d[0], e[1] + d[1], e[2] + d[2]}); } if (seen.size() >= 4) continue; }
                    here.merge(v + " " + name, 1, Integer::sum); } }
                for (var e : here.entrySet()) { int[] n = src.computeIfAbsent(e.getKey(), q -> new int[3]); n[0]++; n[1] += e.getValue(); n[2] = Math.max(n[2], e.getValue()); }
            } }
        System.out.println(chunks + " chunks; source: chunks with it, total, most in one chunk"); for (var e : src.entrySet()) System.out.println("  " + e.getKey() + " " + Arrays.toString(e.getValue()));
    }
}
