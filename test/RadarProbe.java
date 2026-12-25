package bftest;
import java.lang.reflect.*;
import java.util.*;
import static bftest.TitleProbe.*;
import static bftest.BaseProbe.*;
/** Test only: Base Radar on a real (local Paper) server. probe.tour = "label:x,z[,seconds];..." */
public class RadarProbe {
    static final String ME = System.getProperty("probe.me", "Probe");
    static Object call(Object o, String m) throws Exception { Method x = o.getClass().getDeclaredMethod(m); x.setAccessible(true); return x.invoke(o); }
    static void con(String c) { try { new ProcessBuilder("/bin/bash", "/tmp/w/bots/con.sh", c).start().waitFor(); } catch (Exception e) { log("FAIL con " + e); } sleep(150); }
    static void png(String n) { try { new ProcessBuilder("import", "-window", "root", "/tmp/w/radar_" + n + ".png").start().waitFor(); log("shot " + n); } catch (Exception e) { log("FAIL shot " + e); } }
    static void dump(String t) { on(() -> { try { Object m = module("Base Radar"), s = get(m, "shot"); StringBuilder b = new StringBuilder();
        Method why = null, title = null; for (Method x : m.getClass().getDeclaredMethods()) { if (x.getName().equals("why")) why = x; if (x.getName().equals("title")) title = x; } why.setAccessible(true); title.setAccessible(true);
        Object goal = get(m, "goal");
        for (Object f : (List<?>) call(s, "finds")) { Object a = call(f, "area"); b.append("\n[TP]     ").append(call(f, "percent")).append("% ").append(title.invoke(null, f)).append(f.equals(goal) ? " GOAL" : "").append(String.format(Locale.ROOT, " at %.0f %.0f y %.0f +-%.0f own=%s ", (double) call(f, "x"), (double) call(f, "z"), (double) call(f, "y"), (double) call(a, "off"), call(f, "own"))).append(why.invoke(null, f)); }
        log(t + ": chunks " + call(s, "chunks") + " changed " + call(s, "changed") + " old " + call(s, "old") + "/" + call(s, "mobs") + " grown " + call(s, "grown") + "/" + call(s, "plants") + " fresh " + call(s, "fresh") + " spots " + call(s, "spots") + " ids/s " + call(s, "idsPerSecond") + " flagged " + ((Map<?, ?>) get(m, "flagged")).size() + " fps " + mc().method_47599() + b);
    } catch (Throwable e) { log("FAIL dump " + e); e.printStackTrace(System.out); } }); sleep(150); }
    static void run() {
        for (int i = 0; i < 300 && mc().field_1724 == null; i++) sleep(500);
        log("joined " + (mc().field_1724 != null)); if (mc().field_1724 == null) { log("DONE"); sleep(200); Runtime.getRuntime().halt(1); }
        con("op " + ME); con("gamemode spectator " + ME); on(() -> mc().method_1507(null));
        String cfg = System.getProperty("probe.set", ""); if (!Boolean.getBoolean("probe.late")) en("Base Radar");
        for (String also : System.getProperty("probe.also", "").split(",")) if (!also.isEmpty()) en(also);
        for (String kv : cfg.split(";")) if (kv.contains("=")) { String[] p = kv.split("="); on(() -> { try { Object s = get(module("Base Radar"), p[0]); try { s.getClass().getMethod("set", String.class).invoke(s, p[1]); } catch (NoSuchMethodException e) { try { s.getClass().getMethod("set", float.class).invoke(s, Float.parseFloat(p[1])); } catch (NoSuchMethodException e2) { s.getClass().getMethod("set", boolean.class).invoke(s, Boolean.parseBoolean(p[1])); } } } catch (Throwable e) { log("FAIL set " + e); } }); }
        if (Boolean.getBoolean("probe.record")) { sleep(300); record("start"); }
        for (String stop : System.getProperty("probe.tour", "home:0,0").split(";")) {
            String[] q = stop.split(":"), xz = q[1].split(","); int secs = xz.length > 2 ? Integer.parseInt(xz[2]) : 12; String y = xz.length > 3 ? xz[3] : "120", look = xz.length > 4 ? " " + xz[4] + " " + xz[5] : "";
            if (!q[0].startsWith("stay")) con("tp " + ME + " " + xz[0] + " " + y + " " + xz[1] + look);
            for (int s = 0; s < secs; s += 3) { sleep(3000); dump(q[0] + " +" + (s + 3) + "s"); }
            if (q[0].contains("on")) en("Base Radar");
            if (q[0].contains("!")) png(ME + "_" + q[0].replace("!", ""));
        }
        if (Boolean.getBoolean("probe.record")) { png(ME + "_rec"); record("stop"); sleep(4000); java.io.File[] all = new java.io.File("config/caesar/recordings").listFiles(); for (java.io.File f : all == null ? new java.io.File[0] : all) log("file " + f.getAbsolutePath() + " " + f.length() / 1024 + " KB"); png(ME + "_recsaved"); }
        String hunt = System.getProperty("probe.hunt", "");
        if (!hunt.isEmpty()) hunt(hunt.split(";"));
        on(() -> { try { Method c = module("Base Radar").getClass().getDeclaredMethod("check"); c.setAccessible(true); c.invoke(module("Base Radar")); } catch (Throwable e) { log("FAIL check " + e); } }); sleep(500);
        log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
    static void record(String t) { on(() -> { try { call(module("Base Radar"), "record"); Object r = get(module("Base Radar"), "recorder"); log("record " + t + ": " + (r == null ? "none runs" : "runs into " + get(r, "file"))); } catch (Throwable e) { log("FAIL record " + e); e.printStackTrace(System.out); } }); sleep(300); }
    static void custom(String xz) { on(() -> { try { Object c = get(module("RTP Base Hunt"), "custom"); c.getClass().getMethod("set", String.class).invoke(c, "tp " + xz.split(",")[0] + " 150 " + xz.split(",")[1]); } catch (Throwable e) { log("FAIL custom " + e); } }); sleep(200); }
    /** RTP Base Hunt with /tp as its command: goes through the places until it stops by itself. */
    static void hunt(String[] places) {
        on(() -> { try { Object r = get(module("RTP Base Hunt"), "region"); r.getClass().getMethod("set", String.class).invoke(r, "Custom"); } catch (Throwable e) { log("FAIL region " + e); } });
        num("RTP Base Hunt", "delay", 3); custom(places[0]); en("RTP Base Hunt"); int[] at = {0, 1};
        for (int i = 0; i < 100 && at[1] == 1; i++) { sleep(1000);
            on(() -> { try { Object m = module("RTP Base Hunt"); at[1] = (boolean) m.getClass().getMethod("isEnabled").invoke(m) ? 1 : 0; at[0] = (int) call(get(m, "loop"), "landings"); } catch (Throwable e) { log("FAIL hunt " + e); } }); sleep(100);
            if (at[0] < places.length) custom(places[at[0]]);
            if (i % 4 == 0) dump("hunt " + i + "s landings " + at[0] + " on " + at[1]); }
        dump("hunt over, landings " + at[0] + " on " + at[1]); png(ME + "_hunt");
    }
}
