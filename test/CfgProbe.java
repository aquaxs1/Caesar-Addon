package bftest;
import java.util.*;
import static bftest.TitleProbe.*;
/** Test only: saved settings after a restart and after an update. probe.set = "Module|id=value;...", probe.get = "Module|id;..." */
public class CfgProbe {
    static Object setting(String mod, String id) throws Exception { Object m = module(mod); if (m == null) return null; for (Object s : (List<?>) m.getClass().getMethod("settings").invoke(m)) if (id.equals(s.getClass().getMethod("id").invoke(s))) return s; return null; }
    static void run() {
        for (int i = 0; i < 120 && !(mc() != null && mc().field_1755 instanceof net.minecraft.class_442); i++) sleep(250);
        sleep(1500);
        on(() -> { try {
            for (String g : System.getProperty("probe.get", "").split(";")) { if (g.isEmpty()) continue; Object s = setting(g.split("\\|")[0], g.split("\\|")[1]); log("loaded " + g + " = " + (s == null ? "MISSING" : s.getClass().getMethod("get").invoke(s))); }
            for (String g : System.getProperty("probe.set", "").split(";")) { if (g.isEmpty()) continue; String[] kv = g.split("="), mi = kv[0].split("\\|"); Object s = setting(mi[0], mi[1]); if (s == null) { log("MISSING " + g); continue; }
                if (kv[1].matches("true|false")) s.getClass().getMethod("set", boolean.class).invoke(s, Boolean.parseBoolean(kv[1])); else s.getClass().getMethod("set", float.class).invoke(s, Float.parseFloat(kv[1])); log("set " + kv[0] + " = " + s.getClass().getMethod("get").invoke(s)); }
            Object st = Class.forName("net.caesar.client.config.ModuleConfigStore").getMethod("getInstance").invoke(null); st.getClass().getMethod("saveAndWait").invoke(st); log("saved"); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } });
        sleep(1500); log("DONE"); Runtime.getRuntime().halt(0);
    }
}
