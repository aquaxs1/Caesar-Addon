package bftest;
import java.lang.reflect.*;
import java.util.*;
import static bftest.TitleProbe.*;
import static bftest.BaseProbe.*;
/** Test only: Mod Hider restore key, No Inv Leak pictures, config autosave. */
public class Fixes225Probe {
    static void key(int k) { for (int a = 1; a >= 0; a--) { int act = a; on(() -> { long win = mc().method_22683().method_4490(); var kc = org.lwjgl.glfw.GLFW.glfwSetKeyCallback(win, null); org.lwjgl.glfw.GLFW.glfwSetKeyCallback(win, kc); kc.invoke(win, k, 0, act, 0); }); sleep(200); } }
    static void count(String t) { on(() -> { try { List<?> l = (List<?>) Class.forName("net.caesar.client.module.ModuleRegistry").getMethod("enabled").invoke(null); StringBuilder b = new StringBuilder(); for (Object o : l) b.append(o.getClass().getMethod("id").invoke(o)).append(' '); Object h = get(module("Mod Hider"), "hidden"); log(t + " enabled " + l.size() + " hidden " + ((List<?>) h.getClass().getMethod("get").invoke(h)).size() + " screen " + mc().field_1755 + " : " + b); } catch (Throwable e) { log("FAIL " + e); } }); sleep(300); }
    static void hide() { on(() -> { try { Object m = module("Mod Hider"); m.getClass().getMethod("onClick").invoke(m); } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); } }); sleep(1500); }
    static void png(String n) { sleep(1200); try { new ProcessBuilder("import", "-window", "root", "/tmp/w/fix_" + n + ".png").start().waitFor(); } catch (Exception e) { } }
    static Method[] cls(String n) { try { return module(n).getClass().getMethods(); } catch (Throwable e) { return new Method[0]; } }
    static void ls(java.nio.file.Path dir, String t) { try (var w = java.nio.file.Files.walk(dir.resolve("config"))) { StringBuilder b = new StringBuilder(); w.filter(p -> p.toString().contains("Autosave")).forEach(p -> { try { b.append(p.getFileName()).append(' ').append(java.nio.file.Files.size(p)).append(' ').append(java.nio.file.Files.getLastModifiedTime(p)).append(" fullbright=").append(java.nio.file.Files.readString(p).contains("fullbright")).append(' '); } catch (Exception e) { b.append(e); } }); log(t + ": " + b); } catch (Exception e) { log("FAIL " + e); } }
    static void run() {
        String t = System.getProperty("probe.base").substring(3);
        cmd("time set noon"); cmd("gamerule spawn_mobs false"); sleep(1500);
        if (t.equals("hider")) {
            on(() -> { try { Object m = module("Mod Hider"); m.getClass().getMethod("setKeybind", int.class).invoke(m, -1); } catch (Throwable e) { log("FAIL " + e); } }); en("Fullbright"); en("Target ESP"); en("Base Finder"); count("before"); hide(); count("hidden"); key(269); count("single -> key");
            hide(); sleep(3000); hide(); count("hidden twice"); key(269); count("twice -> key");
            hide(); on(() -> mc().method_1507(new net.minecraft.class_433(true))); sleep(800); key(269); count("pause menu -> key"); on(() -> mc().method_1507(null)); sleep(500);
            hide(); on(() -> { try { Object m = module("Mod Hider"); m.getClass().getMethod("setKeybind", int.class).invoke(m, 269); } catch (Throwable e) { log("FAIL " + e); for (Method x : cls("Mod Hider")) log(x.toString()); } }); count("same key: hidden"); hide(); count("same key: 1st press"); hide(); count("same key: 2nd press"); key(269); count("same key: key event ignored");
        }
        if (t.equals("auto")) {
            java.nio.file.Path dir = mc().field_1697.toPath(); sleep(9000); ls(dir, "start");
            en("Fullbright"); sleep(1000); ls(dir, "1 s after change"); sleep(9000); ls(dir, "10 s after change");
            on(() -> { try { Object c = Class.forName("net.caesar.client.config.ConfigProfiles").getMethod("getInstance").invoke(null); log("list " + c.getClass().getMethod("list").invoke(c)); log("active " + c.getClass().getMethod("activeName").invoke(c)); } catch (Throwable e) { log("list? " + e); } });
            sleep(6000); ls(dir, "idle (mtime must stay)");
            hide(); sleep(9000); ls(dir, "mod hider on (must stay)"); key(269); sleep(9000); ls(dir, "restored");
            en("Target ESP"); sleep(500); on(() -> mc().method_1592()); sleep(9000); ls(dir, "closing");
        }
        if (t.equals("media")) {
            try {
                Class.forName("net.caesar.client.module.impl.misc.noinvleak.StreamOverlay", false, Fixes225Probe.class.getClassLoader()); Class<?> m = Class.forName("net.caesar.addon.advanced.modules.TitleWidgets$Media");
                Method ens = m.getDeclaredMethod("ensure"), click = m.getDeclaredMethod("click", int.class); ens.setAccessible(true); click.setAccessible(true);
                Field pl = m.getDeclaredField("playing"), av = m.getDeclaredField("available"), cv = m.getDeclaredField("coverVersion"); pl.setAccessible(true); av.setAccessible(true); cv.setAccessible(true);
                for (int i = 0; i < 60 && !av.getBoolean(null); i++) { ens.invoke(null); sleep(200); }
                log("available " + av.getBoolean(null) + " playing " + pl.getBoolean(null));
                for (int n : new int[]{1, 1, 2, 3}) {
                    boolean want = pl.getBoolean(null) ^ (n % 2 == 1); for (int k = 0; k < n; k++) click.invoke(null, 1);
                    long t0 = System.currentTimeMillis(); int flips = 0; boolean last = pl.getBoolean(null);
                    log(n + " click(s) at " + t0 + " shows " + last + " want " + want);
                    while (System.currentTimeMillis() - t0 < 5000) { ens.invoke(null); boolean p = pl.getBoolean(null); if (p != last) { flips++; last = p; } Thread.sleep(5); }
                    log("  after 5 s " + last + " flips " + flips + " player " + new String(java.nio.file.Files.readAllBytes(java.nio.file.Path.of("/tmp/w/fakebus/state"))).trim());
                }
                Method sh = m.getDeclaredMethod("shrink", byte[].class); sh.setAccessible(true); byte[] big = java.nio.file.Files.readAllBytes(java.nio.file.Path.of("/tmp/w/fakebus/cover.png"));
                byte[] small = (byte[]) sh.invoke(null, (Object) big); java.nio.file.Files.write(java.nio.file.Path.of("/tmp/w/fakebus/small.png"), small); log("cover " + big.length + " -> " + small.length);
            } catch (Throwable e) { log("FAIL " + e); e.printStackTrace(System.out); }
        }
        if (t.equals("leak")) {
            cmd("gamemode survival Probe"); cmd("clear Probe"); cmd("give Probe diamond_sword"); cmd("give Probe elytra"); cmd("give Probe netherite_ingot 33"); cmd("give Probe enchanted_golden_apple 7"); cmd("item replace entity Probe armor.chest with netherite_chestplate"); cmd("item replace entity Probe weapon.offhand with shield"); cmd("item replace entity Probe container.12 with spawner 5"); sleep(1500); png("leak0");
            en("No Inv Leak"); png("leak1");
            on(() -> mc().method_1507(new net.minecraft.class_490(mc().field_1724))); sleep(3000); on(() -> log("screen " + mc().field_1755)); png("leak2");
            on(() -> mc().method_1507(null)); sleep(300);
            on(() -> mc().field_1690.method_31043(net.minecraft.class_5498.field_26666)); png("leak3");
            on(() -> mc().field_1690.method_31043(net.minecraft.class_5498.field_26664)); cmd("gamemode creative Probe"); sleep(800);
            on(() -> mc().method_1507(new net.minecraft.class_481(mc().field_1724, mc().field_1724.field_3944.method_45735(), false))); png("leak4");
        }
        log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
}
