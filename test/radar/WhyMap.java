package net.caesar.addon.advanced.modules;
import java.util.*;
import java.nio.file.*;
/** Map of the evidence per chunk of one visit: WhyMap rec.bin run.json lab site */
public class WhyMap {
    static Object get(Object o, String n) throws Exception { var f = o.getClass().getDeclaredField(n); f.setAccessible(true); return f.get(o); }
    public static void main(String[] a) throws Exception {
        RadarStates st = Replay.states(); Replay.Log l = Replay.read(a[0]);
        List<Object> ev = new ArrayList<>(); ev.addAll(l.chunks); ev.addAll(l.ents); ev.addAll(l.pos); for (int i = 0; i < l.blocks.size(); i++) ev.add(new Object[]{l.blockT.get(i), l.blocks.get(i)});
        ev.sort(Comparator.comparingDouble(CoreTest::t));
        double t1 = 0, bx = 0, bz = 0; for (String s : Files.readString(Path.of(a[1])).split("(?<=\\}), ")) if (CoreTest.str(s, "lab").equals(a[2]) && CoreTest.str(s, "site").equals(a[3])) { t1 = CoreTest.num(s, "t1"); bx = CoreTest.num(s, "bx"); bz = CoreTest.num(s, "bz"); }
        RadarCore core = new RadarCore(st); core.distances(l.sim, l.view); core.login(l.id, 0); double px = 0, pz = 0;
        for (Object e : ev) { double t = CoreTest.t(e); if (t > t1) break; long now = (long) (t * 1000);
            if (e instanceof double[] p) { if (Math.hypot(p[1] - px, p[3] - pz) > 64) core.arrive(p[1], p[3], now); px = p[1]; pz = p[3]; }
            core.stand(px, pz, now);
            if (e instanceof Replay.Chunk c) core.chunk(c.cx, c.cz, c.data, -4, 24, CoreTest.dark(c), List.of(), now);
            else if (e instanceof Replay.Ent q) core.mob(q.id, CoreTest.NATURAL.contains(q.type), !CoreTest.FAKE.contains(q.type), q.x, q.z, now);
            else if (e instanceof Object[] o) { int[] p = (int[]) o[1]; if (p[1] >= 0) core.change(p[0] >> 4, p[2] >> 4, now); } }
        core.look((long) (t1 * 1000), 0.05, 3);
        var f = RadarCore.class.getDeclaredField("facts"); f.setAccessible(true); Map<Long, ?> facts = (Map<Long, ?>) f.get(core); Map<Long, RadarField.Cell> cells = new HashMap<>(); int x0 = 9999, x1 = -9999, z0 = 9999, z1 = -9999;
        for (var e : facts.entrySet()) { var cf = e.getValue().getClass().getDeclaredField("cell"); cf.setAccessible(true); RadarField.Cell c = (RadarField.Cell) cf.get(e.getValue()); cells.put(e.getKey(), c); x0 = Math.min(x0, c.cx); x1 = Math.max(x1, c.cx); z0 = Math.min(z0, c.cz); z1 = Math.max(z1, c.cz); }
        System.out.println("base chunk " + (int) Math.floor(bx / 16) + "," + (int) Math.floor(bz / 16) + "  me " + (int) Math.floor(px / 16) + "," + (int) Math.floor(pz / 16) + "  x " + x0 + ".." + x1 + "   first char C=changed, second O=old n=new, third = plant time index (likeliest), strong if 1/sum>0.8");
        for (int z = z0; z <= z1; z++) { StringBuilder b = new StringBuilder(String.format("%4d ", z)); for (int x = x0; x <= x1; x++) { RadarField.Cell c = cells.get(RadarCore.key(x, z)); if (c == null) { b.append("    "); continue; }
                char k = '.'; if (c.clock != null) { int best = 0; double sum = 0; for (int i = 0; i < c.clock.length; i++) { sum += Math.exp(c.clock[i]); if (c.clock[i] == 0) best = i; } k = 1 / sum > 0.8 ? (char) ('0' + best) : 1 / sum > 0.45 ? (char) ('a' + best) : '~'; }
                b.append(c.changed == 1 ? 'C' : c.changed < 0 ? '?' : '.').append(c.old == 1 ? 'O' : c.old == 0 ? 'n' : '.').append(k).append(' '); } System.out.println(b); }
        String[] names = new String[st.blocks()]; for (int i = 0; i < st.size(); i++) names[st.block(i)] = st.name(i);
        for (var e : facts.entrySet()) { Object q = e.getValue(); RadarField.Cell c = cells.get(e.getKey()); if (c.changed != 1) continue; int[] odd = (int[]) get(q, "odd"); StringBuilder b = new StringBuilder("  changed " + c.cx + "," + c.cz + ":"); for (int i : odd) b.append(' ').append(names[i % names.length]).append(i >= names.length ? "-" : ""); long dark = (long) get(q, "dark"); if (dark != 0) b.append("  dark sections ").append(Long.toBinaryString(dark)); if ((boolean) get(q, "live")) b.append("  live"); System.out.println(b); }
    }
}
