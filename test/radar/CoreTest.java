package net.caesar.addon.advanced.modules;
import java.util.*;
import java.nio.file.*;
/** Plays recorded visits back to the radar's core: CoreTest rec.bin run2.json [seconds] [verbose] */
public class CoreTest {
    static final Set<String> NATURAL = Set.of("cow","pig","sheep","chicken","horse","donkey","rabbit","fox","wolf","goat","llama","parrot","ocelot","panda","turtle","polar_bear","mooshroom","frog","camel","armadillo","villager","item_frame","glow_item_frame","painting","cat","iron_golem","chest_minecart","minecart","hopper_minecart");
    static final Set<String> FAKE = Set.of("armor_stand","text_display","item_display","block_display","interaction","player");
    static long dark(Replay.Chunk c) {
        long d = 0; int k = 0;
        for (int i = 0; i < 26; i++) if ((c.skyMask >> i & 1) != 0) { if (zero(c.sky[k++]) && i > 0 && i < 25) d |= 1L << i - 1; }
        k = 0;
        for (int i = 0; i < 26; i++) if ((c.blockMask >> i & 1) != 0) { if (zero(c.block[k++]) && i > 0 && i < 25) d |= 1L << i - 1; }
        return d;
    }
    static boolean zero(byte[] a) { for (byte b : a) if (b != 0) return false; return true; }
    static double num(String s, String k) { int i = s.indexOf("\"" + k + "\": "); int j = i + k.length() + 4; int e = j; while (e < s.length() && ",}".indexOf(s.charAt(e)) < 0) e++; return Double.parseDouble(s.substring(j, e).trim()); }
    static String str(String s, String k) { int i = s.indexOf("\"" + k + "\": \""); int j = i + k.length() + 5; return s.substring(j, s.indexOf('"', j)); }
    public static void main(String[] a) throws Exception {
        RadarStates st = Replay.states();
        Replay.Log l = Replay.read(a[0]);
        double secs = a.length > 2 ? Double.parseDouble(a[2]) : 99; Mask mask = a.length > 3 ? new Mask(st, a[3]) : null;
        List<String> visits = new ArrayList<>(); for (String s : Files.readString(Path.of(a[1])).split("(?<=\\}), ")) visits.add(s);
        // one stream in packet order
        List<Object> ev = new ArrayList<>(); ev.addAll(l.chunks); ev.addAll(l.ents); ev.addAll(l.pos); for (int i = 0; i < l.blocks.size(); i++) ev.add(new Object[]{l.blockT.get(i), l.blocks.get(i)});
        ev.sort(Comparator.comparingDouble(CoreTest::t));
        RadarCore core = new RadarCore(st); core.distances(l.sim, l.view); core.login(l.id, 0);
        int v = 0, good = 0, all = 0; double px = 0, pz = 0; long nextLook = 0; RadarCore.Shot last = null; double at = 0, sum = 0; int looks = 0; String first = "";
        String[] cur = null; double t1 = -1, tArr = 0;
        for (int i = 0; i <= ev.size(); i++) {
            double t = i < ev.size() ? t(ev.get(i)) : 1e18;
            // visits end
            while (v < visits.size() && t >= Math.min(num(visits.get(v), "t1"), num(visits.get(v), "t0") + secs)) {
                String s = visits.get(v++);
                long n = System.nanoTime();
                RadarCore.Shot shot = core.look((long) (Math.min(num(s, "t1"), num(s, "t0") + secs) * 1000), 0.05, 3);
                sum += (System.nanoTime() - n) / 1e6; looks++;
                double bx = num(s, "bx"), bz = num(s, "bz");
                StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%-5s %-8s ", str(s, "lab"), str(s, "site")));
                b.append(String.format(Locale.ROOT, "chunks %d changed %d old %d/%d grown %d/%d fresh %d | ", shot.chunks(), shot.changed(), shot.old(), shot.mobs(), shot.grown(), shot.plants(), shot.fresh()));
                if (shot.finds().isEmpty()) b.append("nothing");
                for (RadarCore.Find f : shot.finds()) b.append(String.format(Locale.ROOT, "%d%% (%.0f) %s off %.0f (+-%.0f) dx %.0f dz %.0f %s%s%s ;  ", f.percent(), f.area().chance() * 100, f.area().online() ? "ON" : "off", Math.hypot(f.area().x() - bx, f.area().z() - bz), f.area().off(), f.area().x() - bx, f.area().z() - bz,
                    f.area().minutes() > 0 ? String.format(Locale.ROOT, "%.0fmin ", f.area().minutes()) : "", f.area().grown() > 0 ? String.format(Locale.ROOT, "grown%.0f ", f.area().grown()) : "", f.built().isEmpty() ? "" : "y " + (int) f.y() + " " + f.built()));
                System.out.println(b);
            }
            if (i == ev.size()) break;
            Object e = ev.get(i); long now = (long) (t * 1000);
            if (e instanceof double[] p) { if (Math.hypot(p[1] - px, p[3] - pz) > 64) core.arrive(p[1], p[3], now); px = p[1]; pz = p[3]; }
            core.stand(px, pz, now);
            if (e instanceof Replay.Chunk c) core.chunk(c.cx, c.cz, mask == null ? c.data : mask.apply(c.data), -4, 24, dark(c), List.of(), now);
            else if (e instanceof Replay.Ent q) core.mob(q.id, NATURAL.contains(q.type), !FAKE.contains(q.type), q.x, q.z, now);
            else if (e instanceof Object[] o) { int[] p = (int[]) o[1]; if (p[1] >= 0) core.change(p[0] >> 4, p[2] >> 4, now); }
        }
        System.out.printf(Locale.ROOT, "look %.1f ms%n", sum / Math.max(1, looks));
    }
    static double t(Object o) { return o instanceof Replay.Chunk c ? c.t : o instanceof Replay.Ent e ? e.t : o instanceof double[] d ? d[0] : (Double) ((Object[]) o)[0]; }
}
