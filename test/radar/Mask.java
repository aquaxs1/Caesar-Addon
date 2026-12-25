package net.caesar.addon.advanced.modules;
import java.io.*;
import java.util.*;
/** Rewrites chunk data the way an anti-xray server could. Modes: hide (below Y 0 one block), remap (below Y 0 data points to the first block, list kept), ages (kelp, cave vines: one age, amethyst: air) in the list, agesd (the same in the data) */
public class Mask {
    final RadarStates st; final boolean hide, remap, ages, agesd; byte[] d; int at; final int deepslate, kelp, vines, vinesb, air, tuff;
    Mask(RadarStates st, String modes) { this.st = st; List<String> m = List.of(modes.split(",")); hide = m.contains("hide"); remap = m.contains("remap"); ages = m.contains("ages"); agesd = m.contains("agesd");
        deepslate = find("deepslate"); kelp = find("kelp"); vines = find("cave_vines"); vinesb = vines; air = find("air"); tuff = find("tuff"); }
    int find(String n) { for (int i = 0; i < st.size(); i++) if (st.name(i).equals(n)) return i; throw new RuntimeException(n); }
    int mask(int id) { String n = st.name(id); if (n.equals("kelp")) return kelp; if (n.equals("cave_vines")) return vines; if (n.contains("amethyst_bud") || n.equals("amethyst_cluster")) return air; return id; }
    int vi() { int v = 0; for (int s = 0; ; s += 7) { byte b = d[at++]; v |= (b & 127) << s; if (b >= 0) return v; } }
    static void wi(ByteArrayOutputStream o, int v) { while ((v & ~127) != 0) { o.write(v & 127 | 128); v >>>= 7; } o.write(v); }
    byte[] apply(byte[] in) {
        d = in; at = 0; ByteArrayOutputStream o = new ByteArrayOutputStream(in.length);
        for (int s = 0; s < 24; s++) {
            o.write(d, at, 2); at += 2; int bits = d[at++] & 255; boolean deep = s < 4;
            if (bits == 0) { int v = vi(); o.write(0); wi(o, deep && hide ? deepslate : v); }
            else {
                int[] pal = null; if (bits <= 8) { pal = new int[vi()]; for (int i = 0; i < pal.length; i++) pal[i] = vi(); }
                int real = pal == null ? bits : Math.max(4, bits), per = 64 / real, longs = (4096 + per - 1) / per, from = at; at += longs * 8;
                if (deep && hide) { o.write(0); wi(o, deepslate); }
                else if (pal == null) { o.write(bits); o.write(d, from, longs * 8); }
                else {
                    int[] map = new int[pal.length], out = pal.clone(); for (int i = 0; i < map.length; i++) map[i] = i;
                    if (ages) for (int i = 0; i < pal.length; i++) out[i] = mask(pal[i]);
                    if (agesd) { List<Integer> l = new ArrayList<>(); for (int id : pal) l.add(id); for (int i = 0; i < pal.length; i++) { int t = mask(pal[i]); if (t == pal[i]) continue; int k = l.indexOf(t); if (k < 0) { k = l.size(); l.add(t); } map[i] = k; } if (l.size() <= 1 << real) out = l.stream().mapToInt(x -> x).toArray(); else for (int i = 0; i < map.length; i++) map[i] = i; }
                    if (deep && remap) { int k = -1; for (int i = 0; i < pal.length && k < 0; i++) if (pal[i] == deepslate) k = i; if (k < 0) k = 0; for (int i = 0; i < map.length; i++) map[i] = k; }
                    o.write(bits); wi(o, out.length); for (int id : out) wi(o, id);
                    for (int i = 0; i < longs; i++) { long w = 0; for (int b = 0; b < 8; b++) w = w << 8 | d[from + i * 8 + b] & 255; long r = 0; for (int k = 0; k < per; k++) { int v = (int) (w >>> k * real) & (1 << real) - 1; r |= (long) (v < map.length ? map[v] : v) << k * real; } for (int b = 7; b >= 0; b--) o.write((int) (r >>> b * 8)); }
                }
            }
            int from = at, bb = d[at++] & 255; if (bb == 0) vi(); else { if (bb <= 3) for (int n = vi(); n > 0; n--) vi(); int per = 64 / bb; at += (64 + per - 1) / per * 8; }
            o.write(d, from, at - from);
        }
        return o.toByteArray();
    }
}
