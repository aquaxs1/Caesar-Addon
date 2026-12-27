package bftest;

import static bftest.BaseProbe.bool;
import static bftest.BaseProbe.cmd;
import static bftest.BaseProbe.en;
import static bftest.BaseProbe.get;
import static bftest.BaseProbe.num;
import static bftest.TitleProbe.log;
import static bftest.TitleProbe.mc;
import static bftest.TitleProbe.module;
import static bftest.TitleProbe.on;
import static bftest.TitleProbe.sleep;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.PrintWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_2846;
import net.minecraft.class_310;
import net.minecraft.class_315;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_746;
import net.minecraft.server.MinecraftServer;

/**
 * Test only: the Auto Tunnel Runner in tunnels built for it, one scene after the other, each in its own part of the world. -Dprobe.base=tunnel -Dprobe.scenes=slant27,wall
 * Every tick is written to walk_&lt;scene&gt;.csv in the game folder, the tunnels to walk_&lt;scene&gt;.map; tunnel.py turns both into numbers and a picture.
 */
public final class TunnelProbe {
    private static final int Y = -32, SIZE = 95;
    private static final String RUNNER = "Auto Tunnel Runner";

    private static class_2680 air, rock;
    private static int ox, oz;
    /** What the server does after every tick of a scene. */
    private static volatile Consumer<class_3222> rule;

    private TunnelProbe() {
    }

    static void run() {
        air = class_2246.field_10124.method_9564();
        rock = class_2246.field_28888.method_9564();
        ClientTickEvents.END_CLIENT_TICK.register(Recorder::tick);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Consumer<class_3222> now = rule;
            List<class_3222> players = server.method_3760().method_14571();
            if (now != null && !players.isEmpty()) {
                now.accept(players.get(0));
            }
        });
        for (String line : new String[] {"difficulty peaceful", "time set noon", "gamerule spawn_mobs false", "gamerule random_tick_speed 0", "gamemode spectator Probe"}) {
            cmd(line);
        }
        String[] scenes = System.getProperty("probe.scenes", "slant27").split(",");
        for (int i = 0; i < scenes.length; i++) {
            ox = 8 + 1504 * (i + 1);
            oz = 8;
            log("SCENE " + scenes[i]);
            try {
                scene(scenes[i]);
            } catch (Throwable e) {
                log("FAIL scene " + scenes[i] + " " + e);
                e.printStackTrace(System.out);
            }
        }
        log("DONE");
        sleep(300);
        Runtime.getRuntime().halt(0);
    }

    // ---- scenes -------------------------------------------------------------------------------------------------

    private static void scene(String name) throws Exception {
        switch (name) {
            case "natural" -> {
                natural();
                return;
            }
            case "signs" -> {
                signs();
                return;
            }
            default -> {
            }
        }
        rule = null;
        cmd("gamemode spectator Probe");
        cmd("clear Probe");
        cmd("tp Probe " + (ox + 40) + " " + (Y + 6) + " " + (oz + 40));
        sleep(5000);
        num(RUNNER, "lootRange", 5);
        num(RUNNER, "range", 64);
        num(RUNNER, "digY", -50);
        int seconds = 90;
        double[] start = {10.5, Y, 10.5};
        if (name.startsWith("rec")) {
            int[] box = load(System.getProperty("probe.rec", "/tmp/w/walk/") + name + ".gz");
            start = name.equals("rec1") ? new double[] {30.5, -58, 80.5} : new double[] {59.5, -59, 130.5};
            fill((int) start[0], (int) start[1], (int) start[2], (int) start[0], (int) start[1] + 1, (int) start[2], air);
            Recorder.map(name, ox, oz, box[3], box[5], (int) start[1]);
            seconds = name.equals("rec1") ? 90 : 240;
        } else {
            fill(0, Y - 14, 0, SIZE, Y + 10, SIZE, rock);
            fill(10, Y, 10, 10, Y + 1, 10, air);
        }
        switch (name) {
            case "slant27", "resets", "comeback" -> way(3, 3, 15, 15, 75, 45);
            case "slant45" -> way(3, 3, 15, 13, 80, 78);
            case "bends" -> way(3, 3, 15, 15, 40, 15, 64, 39, 64, 60, 46, 78);
            case "narrow" -> way(1, 2, 15, 15, 50, 15, 85, 22, 85, 60);
            case "wall" -> {
                way(3, 3, 15, 15, 70, 15);
                way(3, 3, 20, 40, 75, 55);
            }
            case "stuck" -> way(3, 3, 15, 15, 70, 15);
            case "crooked" -> {
                way(1, 2, 14, 10, 30, 10, 30, 20, 44, 20, 44, 30, 60, 30);
                fill(36, Y, 20, 36, Y, 20, rock); // a step to jump over
                fill(36, Y + 2, 20, 37, Y + 2, 20, air);
                fill(35, Y + 2, 20, 35, Y + 2, 20, air);
            }
            case "bend" -> {
                fill(4, Y, 10, 40, Y + 1, 10, air);
                fill(40, Y, 10, 40, Y + 1, 40, air);
                chest(40, Y, 41);
            }
            case "wide" -> {
                fill(4, Y - 10, 30, 55, Y - 8, 32, air);
                set(30, Y - 11, 31, class_2246.field_10336.method_9564());
                set(56, Y - 10, 31, class_2246.field_16328.method_9564());
            }
            case "one" -> {
                fill(24, Y - 2, 2, 24, Y - 2, 50, air);
                chest(24, Y - 2, 51);
            }
            case "none" -> {
                fill(10, Y, 16, 11, Y + 1, 17, class_2246.field_10164.method_9564());
                fill(4, Y, 48, 50, Y + 1, 48, air);
                chest(51, Y, 48);
                num(RUNNER, "range", 16);
                num(RUNNER, "digY", -20);
            }
            case "pond" -> {
                fill(4, Y, 4, 16, Y + 2, 16, air);
                fill(7, Y - 2, 7, 13, Y - 1, 13, class_2246.field_10382.method_9564());
                fill(4, Y, 34, 50, Y + 1, 34, air);
                chest(51, Y, 34);
                start = new double[] {10.5, Y - 1, 10.5};
            }
            case "cover" -> {
                // carpet on the floor, and lichen on the wall behind which the tunnel goes on
                fill(4, Y, 10, 20, Y + 1, 10, air);
                fill(24, Y, 10, 50, Y + 1, 10, air);
                chest(51, Y, 10);
                put(4, Y, 10, 20, Y, 10, "moss_carpet");
                put(20, Y, 10, 20, Y + 1, 10, "glow_lichen[east=true]");
            }
            case "carpet" -> {
                // nothing around: straight down through a carpet
                put(10, Y, 10, 10, Y, 10, "red_carpet");
                num(RUNNER, "range", 16);
                seconds = 30;
            }
            case "surface" -> {
                fill(4, Y - 10, 30, 50, Y - 9, 30, air);
                chest(51, Y - 10, 30);
                seconds = 150;
            }
            case "rtp" -> {
                fill(4, Y, 10, 40, Y + 1, 10, air);
                seconds = 120;
            }
            default -> {
            }
        }
        if (!name.startsWith("rec")) {
            Recorder.map(name, ox, oz, SIZE + 1, SIZE + 1, name.equals("wide") || name.equals("surface") ? Y - 10 : name.equals("one") ? Y - 2 : Y);
        }
        sleep(1500);
        cmd("give Probe netherite_pickaxe[enchantments={efficiency:5}]");
        cmd("give Probe diamond_shovel");
        if (name.equals("surface")) {
            cmd("spreadplayers " + (ox + 40) + " " + (oz + 40) + " 0 38 false Probe");
        } else {
            cmd(String.format(Locale.ROOT, "tp Probe %.2f %.2f %.2f 0 0", ox + start[0], start[1], oz + start[2]));
        }
        cmd("gamemode survival Probe");
        cmd("effect give Probe night_vision infinite 0 true");
        sleep(2500);
        Recorder.start(name);
        en(RUNNER);
        rule = rule(name);
        long t0 = System.currentTimeMillis();
        boolean moved = false;
        while (System.currentTimeMillis() - t0 < seconds * 1000L && Recorder.on) {
            sleep(500);
            if (name.equals("rtp") && !moved && System.currentTimeMillis() - t0 > 15000) {
                moved = true;
                cmd("effect give Probe slow_falling 20 1 true");
                cmd("tp Probe " + (ox + 700) + " 120 " + (oz + 700));
            }
            if (Integer.getInteger("probe.shot", 0) > 0 && (System.currentTimeMillis() - t0) / 500 == Integer.getInteger("probe.shot") * 2) {
                picture(name);
            }
        }
        rule = null;
        Recorder.stop();
        if (Recorder.on) {
            BaseProbe.pos(name + " still running after " + seconds + " s");
            CapeProbe.enable(RUNNER, false);
        }
        sleep(1000);
    }

    /** What the server does while the player walks. */
    private static Consumer<class_3222> rule(String name) {
        ArrayDeque<double[]> old = new ArrayDeque<>();
        Random random = new Random(5);
        int[] left = {120}, n = {0};
        double[] spot = new double[3];
        return switch (name) {
            // puts the player back to where it was half a second ago, again and again
            case "resets" -> p -> {
                old.add(new double[] {p.method_23317(), p.method_23318(), p.method_23321()});
                if (old.size() > 12) {
                    old.poll();
                }
                if (--left[0] <= 0) {
                    left[0] = 130 + random.nextInt(120);
                    double[] to = old.peek();
                    back(p, to[0], to[1], to[2]);
                    old.clear();
                }
            };
            // nobody gets past x 40 in the first tunnel
            case "wall" -> p -> {
                if (p.method_23317() > ox + 40 && p.method_23321() < oz + 30) {
                    back(p, ox + 39.4, p.method_23318(), p.method_23321());
                }
            };
            // the server takes no step at all once the player is at x 25
            case "stuck" -> p -> {
                if (n[0] == 0 && p.method_23317() > ox + 25) {
                    n[0] = 1;
                    spot[0] = p.method_23317();
                    spot[1] = p.method_23318();
                    spot[2] = p.method_23321();
                }
                if (n[0] == 1 && Math.hypot(p.method_23317() - spot[0], p.method_23321() - spot[2]) > 0.2) {
                    back(p, spot[0], spot[1], spot[2]);
                }
            };
            // the first two blocks that are mined come back once, a third one always
            case "comeback" -> {
                Map<class_2338, int[]> gone = new HashMap<>();
                yield p -> {
                    class_3218 w = p.method_51469();
                    for (int x = 8; x <= 14; x++) {
                        for (int z = 8; z <= 14; z++) {
                            for (int y = Y; y <= Y + 1; y++) {
                                class_2338 at = new class_2338(ox + x, y, oz + z);
                                if (x == 10 && z == 10 || !w.method_8320(at).method_26215()) {
                                    continue;
                                }
                                int[] g = gone.computeIfAbsent(at, k -> new int[] {gone.size(), 0, 0});
                                boolean back = g[0] < 2 && g[2] == 0 || g[0] == 2;
                                if (back && ++g[1] > 5) {
                                    g[1] = 0;
                                    g[2]++;
                                    w.method_8652(at, rock, 3);
                                    log("back " + x + " " + y + " " + z + " time " + g[2]);
                                }
                            }
                        }
                    }
                };
            }
            default -> null;
        };
    }

    private static void back(class_3222 p, double x, double y, double z) {
        p.field_13987.method_14363(x, y, z, p.method_36454(), p.method_36455());
        Recorder.event("reset");
    }

    // ---- building -----------------------------------------------------------------------------------------------

    /** Runs something on the server and waits for it. */
    private static void server(Consumer<class_3218> what) {
        CountDownLatch done = new CountDownLatch(1);
        MinecraftServer s = mc().method_1576();
        s.execute(() -> {
            try {
                what.accept(s.method_30002());
            } catch (Throwable e) {
                log("FAIL server " + e);
            }
            done.countDown();
        });
        try {
            done.await(120, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static void fill(int x0, int y0, int z0, int x1, int y1, int z1, class_2680 state) {
        server(w -> {
            class_2338.class_2339 at = new class_2338.class_2339();
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    for (int y = y0; y <= y1; y++) {
                        w.method_8652(at.method_10103(ox + x, y, oz + z), state, 2 | 16 | 32);
                    }
                }
            }
        });
    }

    private static void set(int x, int y, int z, class_2680 state) {
        fill(x, y, z, x, y, z, state);
    }

    private static void put(int x0, int y0, int z0, int x1, int y1, int z1, String block) {
        cmd("fill " + (ox + x0) + " " + y0 + " " + (oz + z0) + " " + (ox + x1) + " " + y1 + " " + (oz + z1) + " " + block);
    }

    private static void chest(int x, int y, int z) {
        set(x, y, z, class_2246.field_10034.method_9564());
    }

    /** A tunnel the way players dig it: the wall in front is taken out, width blocks across, while they walk in any direction. A chest is at the end. */
    private static void way(int width, int height, int... points) {
        for (int i = 0; i + 3 < points.length; i += 2) {
            int x0 = points[i], z0 = points[i + 1], x1 = points[i + 2], z1 = points[i + 3], n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)), h = width / 2;
            boolean alongX = Math.abs(x1 - x0) >= Math.abs(z1 - z0);
            int before = Integer.MIN_VALUE;
            for (int k = 0; k <= n; k++) {
                int x = (int) Math.floor(x0 + 0.5 + (x1 - x0) * (double) k / n), z = (int) Math.floor(z0 + 0.5 + (z1 - z0) * (double) k / n), across = alongX ? z : x;
                fill(alongX ? x : x - h, Y, alongX ? z - h : z, alongX ? x : x + h, Y + height - 1, alongX ? z + h : z, air);
                if (width == 1 && before != Integer.MIN_VALUE && across != before) {
                    // one block wide: the corner has to go too
                    fill(alongX ? x : before, Y, alongX ? before : z, alongX ? x : before, Y + height - 1, alongX ? before : z, air);
                }
                before = across;
            }
        }
        chest(points[points.length - 2], Y, points[points.length - 1]);
    }

    /** A piece of a recording: six numbers (x0 y0 z0 x1 y1 z1), then the state of every block. */
    private static int[] load(String file) throws Exception {
        int[] v = new int[6];
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(file), 1 << 16))) {
            for (int i = 0; i < 6; i++) {
                v[i] = in.readInt();
            }
            int sx = v[3] - v[0] + 1, sy = v[4] - v[1] + 1, sz = v[5] - v[2] + 1;
            int[] states = new int[sx * sy * sz];
            for (int i = 0; i < states.length; i++) {
                states[i] = in.readInt();
            }
            server(w -> {
                class_2338.class_2339 at = new class_2338.class_2339();
                for (int i = 0; i < states.length; i++) {
                    at.method_10103(ox + i % sx, v[1] + i / (sx * sz), oz + i / sx % sz);
                    w.method_8652(at, states[i] < 0 ? rock : class_2248.method_9531(states[i]), 2 | 16 | 32);
                }
            });
            v[3] = sx;
            v[5] = sz;
        }
        return v;
    }

    private static void picture(String name) {
        try {
            new ProcessBuilder("import", "-window", "root", mc().field_1697.toPath().resolve("walk_" + name + ".png").toString()).start().waitFor();
        } catch (Exception e) {
            log("FAIL picture " + e);
        }
    }

    // ---- detection only -----------------------------------------------------------------------------------------

    /** How many tunnels it sees in land nobody dug in. */
    private static void natural() {
        for (int[] at : new int[][] {{20, 20}, {1500, 1500}, {-2500, 900}, {4000, -3000}}) {
            cmd("tp Probe " + at[0] + " 0 " + at[1]);
            sleep(16000);
            on(() -> {
                try {
                    Class<?> c = Class.forName("net.caesar.addon.advanced.modules.TunnelMap");
                    Constructor<?> make = c.getDeclaredConstructor();
                    make.setAccessible(true);
                    Object map = make.newInstance();
                    Method tick = null;
                    for (Method m : c.getDeclaredMethods()) {
                        tick = m.getName().equals("tick") ? m : tick;
                    }
                    tick.setAccessible(true);
                    long begin = System.nanoTime(), worst = 0;
                    int n = 0;
                    boolean done = false;
                    while (!done && n < 400) {
                        long t = System.nanoTime();
                        done = (Boolean) tick.invoke(map, mc().field_1687, at[0], at[1], 4, 10);
                        worst = Math.max(worst, System.nanoTime() - t);
                        n++;
                    }
                    Method tunnels = c.getDeclaredMethod("tunnels");
                    tunnels.setAccessible(true);
                    log("natural " + at[0] + "," + at[1] + " done=" + done + " ticks=" + n + " total ms=" + (System.nanoTime() - begin) / 1000000 + " worst ms=" + worst / 1000000
                        + " tunnels=" + tunnels.invoke(map));
                } catch (Throwable e) {
                    log("FAIL natural " + e + e.getCause());
                }
            });
            sleep(1500);
        }
    }

    /** Signs have to show up in Base Finder. */
    private static void signs() {
        cmd("tp Probe 20 -20 20");
        sleep(5000);
        cmd("fill 16 -30 16 31 -20 31 stone");
        cmd("fill 18 -28 18 28 -26 28 air");
        for (int i = 0; i < 10; i++) {
            cmd("setblock " + (18 + i) + " -28 20 oak_sign");
        }
        en("Base Finder");
        sleep(14000);
        on(() -> {
            try {
                for (Object f : ((Map<?, ?>) get(module("Base Finder"), "finds")).values()) {
                    if (get(f, "why").toString().contains("sign")) {
                        log("find " + get(f, "cx") + "," + get(f, "cz") + " score " + get(f, "score") + " " + get(f, "why"));
                    }
                }
            } catch (Throwable e) {
                log("FAIL signs " + e);
            }
        });
        sleep(500);
    }

    // ---- the record ---------------------------------------------------------------------------------------------

    /** Writes down every tick of the client, and what it tells the server about mining. */
    private static final class Recorder {
        /** Until the runner is off again. */
        static volatile boolean on;
        private static boolean ran;
        private static String scene = "", phase = "";
        private static PrintWriter out;
        private static int ticks;
        private static Channel channel;
        private static final StringBuilder EVENTS = new StringBuilder();

        static void event(String what) {
            synchronized (EVENTS) {
                EVENTS.append(what).append(' ');
            }
        }

        static synchronized void start(String name) throws Exception {
            out = new PrintWriter(Files.newBufferedWriter(file(name + ".csv")));
            out.println("t,x,y,z,yaw,pitch,keys,sprint,ground,wall,phase,step,left,waiting,resets,mining,bar,events");
            ticks = 0;
            ran = false;
            scene = name;
            phase = "";
            on = true;
            listen();
        }

        static synchronized void stop() {
            if (out != null) {
                out.close();
            }
            out = null;
        }

        private static Path file(String name) {
            return mc().field_1697.toPath().resolve("walk_" + name);
        }

        /** The open blocks of a scene at the height of the feet. */
        static void map(String name, int x0, int z0, int sx, int sz, int y) {
            server(w -> {
                try (PrintWriter p = new PrintWriter(Files.newBufferedWriter(file(name + ".map")))) {
                    p.println(x0 + " " + z0 + " " + sx + " " + sz + " " + y);
                    for (int z = 0; z < sz; z++) {
                        StringBuilder line = new StringBuilder();
                        for (int x = 0; x < sx; x++) {
                            line.append(w.method_8320(new class_2338(x0 + x, y, z0 + z)).method_26215() ? '.' : '#');
                        }
                        p.println(line);
                    }
                } catch (Exception e) {
                    log("FAIL map " + e);
                }
            });
        }

        static synchronized void tick(class_310 mc) {
            class_746 me = mc.field_1724;
            if (out == null || me == null) {
                return;
            }
            try {
                Object m = module(RUNNER), walk = get(m, "walk");
                boolean running = (Boolean) m.getClass().getMethod("isEnabled").invoke(m);
                class_315 o = mc.field_1690;
                int keys = (o.field_1894.method_1434() ? 1 : 0) | (o.field_1881.method_1434() ? 2 : 0) | (o.field_1913.method_1434() ? 4 : 0) | (o.field_1849.method_1434() ? 8 : 0)
                    | (o.field_1903.method_1434() ? 16 : 0) | (o.field_1867.method_1434() ? 32 : 0);
                String events;
                synchronized (EVENTS) {
                    events = EVENTS.toString().trim();
                    EVENTS.setLength(0);
                }
                Method left = walk.getClass().getDeclaredMethod("left"), resets = walk.getClass().getDeclaredMethod("resets");
                left.setAccessible(true);
                resets.setAccessible(true);
                out.printf(Locale.ROOT, "%d,%.4f,%.4f,%.4f,%.3f,%.3f,%d,%d,%d,%d,%s,%s,%s,%s,%s,%d,%s,%s%n", ticks++, me.method_23317(), me.method_23318(), me.method_23321(), me.method_36454(),
                    me.method_36455(), keys, me.method_5624() ? 1 : 0, me.method_24828() ? 1 : 0, me.field_5976 ? 1 : 0, get(m, "phase"), get(walk, "step"), left.invoke(walk), get(walk, "waiting"),
                    resets.invoke(walk), get(walk, "mining") == null ? 0 : 1, get(m, "bar").toString().replace(',', ';'), events);
                String now = get(m, "phase").toString();
                if (!now.equals(phase) && Boolean.getBoolean("probe.view")) {
                    view(mc, me, now);
                }
                phase = now;
                ran |= running;
                on = running || !ran;
            } catch (Throwable e) {
                log("FAIL record " + e);
                on = false;
            }
        }

        /** What the client knows at the height of the feet when a new stage begins, where a server shows the ground bit by bit: walk_&lt;scene&gt;_view.txt */
        private static void view(class_310 mc, class_746 me, String stage) throws Exception {
            int y = (int) Math.floor(me.method_23318() + 0.2), x0 = me.method_31477() - 30, z0 = me.method_31479() - 30;
            StringBuilder text = new StringBuilder("tick " + ticks + " " + stage + ", from " + x0 + " " + y + " " + z0 + "\n");
            for (int z = 0; z <= 60; z++) {
                for (int x = 0; x <= 60; x++) {
                    text.append(x == 30 && z == 30 ? 'P' : mc.field_1687.method_8320(new class_2338(x0 + x, y, z0 + z)).method_26215() ? '.' : '#');
                }
                text.append('\n');
            }
            Files.writeString(file(scene + "_view.txt"), text, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        }

        /** Sees what goes out to the server. */
        private static void listen() throws Exception {
            Object listener = mc().method_1562();
            Object connection = field(listener.getClass(), "field_45589").get(listener);
            Channel now = (Channel) field(connection.getClass(), "field_11651").get(connection);
            if (now == channel) {
                return;
            }
            channel = now;
            now.pipeline().addLast("probe", new ChannelDuplexHandler() {
                @Override
                public void write(ChannelHandlerContext ctx, Object packet, ChannelPromise promise) throws Exception {
                    if (packet instanceof class_2846 a) {
                        String what = a.method_12363().toString();
                        class_2338 at = a.method_12362();
                        if (what.contains("DESTROY")) {
                            event(what.substring(0, what.indexOf('_')).toLowerCase(Locale.ROOT) + "@" + (at.method_10263() - ox) + ":" + at.method_10264() + ":" + (at.method_10260() - oz));
                        }
                    }
                    super.write(ctx, packet, promise);
                }
            });
        }

        private static Field field(Class<?> c, String name) throws NoSuchFieldException {
            for (Class<?> k = c; k != null; k = k.getSuperclass()) {
                for (Field f : k.getDeclaredFields()) {
                    if (f.getName().equals(name)) {
                        f.setAccessible(true);
                        return f;
                    }
                }
            }
            throw new NoSuchFieldException(name);
        }
    }
}
