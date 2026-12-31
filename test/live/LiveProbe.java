package live;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.class_310;
import net.minecraft.class_429;
import net.minecraft.class_433;
import net.minecraft.class_437;
import net.minecraft.class_442;
import net.minecraft.class_490;
import net.minecraft.class_500;
import net.minecraft.class_525;
import net.minecraft.class_526;
import net.minecraft.class_5498;
import net.minecraft.class_8100;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCharCallback;
import org.lwjgl.glfw.GLFWCharModsCallback;
import org.lwjgl.glfw.GLFWCursorPosCallback;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWMouseButtonCallback;
import org.lwjgl.glfw.GLFWScrollCallback;

/** Test only: steers a running game by the lines appended to live.txt in the game folder. Commands: README.md. */
public final class LiveProbe implements ClientModInitializer {
    /** The client the game runs with: Caesar itself or Anubis with one of the addons. */
    private static final String CLIENT = there("net.anubis.client.AnubisClientMod") ? "net.anubis.client." : "net.caesar.client.";
    private static final String MODULES = "net.caesar.addon." + System.getProperty("probe.addon", "advanced") + ".modules.";
    private static final Path LINES = Path.of("live.txt");
    private static final Path PICTURES = Path.of(System.getProperty("probe.pictures", "pictures"));
    private static Object renderer;

    @Override
    public void onInitializeClient() {
        Thread t = new Thread(LiveProbe::run, "live probe");
        t.setDaemon(true);
        t.start();
    }

    private static void run() {
        int done = 0;
        try {
            Files.deleteIfExists(LINES);
            Files.createFile(LINES);
            Files.createDirectories(PICTURES);
        } catch (IOException e) {
            log("FAIL files " + e);
        }
        while (mc() == null || mc().method_18506() != null || mc().field_1724 == null && !(mc().field_1755 instanceof class_442)) {
            sleep(200);
        }
        sleep(1000);
        log("READY world=" + (mc().field_1724 != null));
        while (true) {
            List<String> lines;
            try {
                lines = Files.readAllLines(LINES);
            } catch (IOException e) {
                sleep(100);
                continue;
            }
            while (done < lines.size()) {
                String line = lines.get(done++).trim();
                try {
                    if (!line.isEmpty()) {
                        one(line);
                    }
                } catch (Throwable e) {
                    log("FAIL " + line + " " + e);
                }
            }
            sleep(40);
        }
    }

    private static void one(String line) throws Exception {
        String[] parts = line.split(" ", 2);
        String rest = parts.length > 1 ? parts[1] : "";
        String[] w = rest.split(" ");
        String[] q = rest.split("\\|\\|");
        switch (parts[0]) {
            case "create" -> create(w[0], w.length > 1 ? w[1] : "caesar");
            case "open" -> open();
            case "close" -> on(() -> mc().method_1507(null));
            case "style" -> set("GUI Style", "style", rest);
            case "tab" -> on(() -> modules("SettingsTab").getMethod("switchTo", Object.class, String.class).invoke(null, renderer, rest));
            case "screen" -> screen(rest);
            case "mouse" -> mouse(number(w, 0), number(w, 1), 0, -1);
            case "down" -> mouse(number(w, 0), number(w, 1), w.length > 2 ? (int) number(w, 2) : 0, 1);
            case "up" -> mouse(number(w, 0), number(w, 1), w.length > 2 ? (int) number(w, 2) : 0, 0);
            case "click" -> click(number(w, 0), number(w, 1), w.length > 2 ? (int) number(w, 2) : 0);
            case "drag" -> drag(number(w, 0), number(w, 1), number(w, 2), number(w, 3), w.length > 4 ? (int) number(w, 4) : 20);
            case "wheel" -> wheel(number(w, 0));
            case "type" -> type(rest);
            case "key" -> key((int) number(w, 0), w.length > 1 ? (int) number(w, 1) : 0);
            case "sleep" -> sleep((long) number(w, 0));
            case "shot" -> shot(rest);
            case "mod" -> module(rest.substring(0, rest.lastIndexOf(' ')), rest.endsWith("on"));
            case "set" -> {
                String[] s = rest.split("\\|", 3);
                set(s[0], s[1], s[2]);
            }
            case "cmd" -> on(() -> mc().field_1724.field_3944.method_45730(rest));
            case "third" -> on(() -> mc().field_1690.method_31043(class_5498.values()[(int) number(w, 0)]));
            case "hud" -> on(() -> mc().field_1690.field_1842 = rest.equals("off"));
            case "cycle" -> cycle(rest.isEmpty() ? 250 : (int) number(w, 0));
            case "sweep" -> sweep(q[0], q.length > 1 ? Integer.parseInt(q[1]) : 250, q.length > 2 ? q[2] : "^$");
            case "panels" -> panels(w[0], w.length > 1 ? (int) number(w, 1) : 250);
            case "stat" -> {
                String[] s = rest.split("\\|", 3);
                on(() -> field(modules(s[0]), s[1]).set(null, parse(field(modules(s[0]), s[1]).getType(), s[2])));
            }
            case "get" -> {
                String[] s = rest.split("\\|");
                on(() -> log(rest + " = " + field(modules(s[0]), s[1]).get(null)));
            }
            case "catch" -> Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
                StringWriter text = new StringWriter();
                e.printStackTrace(new PrintWriter(text));
                log("UNCAUGHT " + t.getName() + " " + text.toString().replace("\n", " / "));
            });
            case "size" -> on(() -> GLFW.glfwSetWindowSize(window(), (int) number(w, 0), (int) number(w, 1)));
            // breaks the framebuffers behind the menus once, as a driver may do while the window changes to full screen
            case "breakgl" -> on(() -> {
                Object picture = ((Object[]) field(modules("LiveScenes"), "SCREEN").get(null))[0];
                field(picture.getClass(), "buffer").set(picture, 999999);
                field(picture.getClass(), "w").set(picture, 0);
                field(modules("TitleBackdrop"), "fbo").set(null, 999999);
                field(modules("Glass"), "source").set(null, 999999);
            });
            case "window" -> on(() -> log("window full " + mc().method_22683().method_4498() + ", own video mode " + (GLFW.glfwGetWindowMonitor(window()) != 0)
                + ", frame " + GLFW.glfwGetWindowAttrib(window(), GLFW.GLFW_DECORATED)));
            case "fps" -> on(() -> log("fps " + mc().method_47599()));
            case "say" -> log(rest);
            case "quit" -> {
                log("bye");
                Runtime.getRuntime().halt(0);
            }
            default -> log("FAIL unknown command " + line);
        }
    }

    // ---- tests that go through everything ----

    /** Every module on for a moment and back again. */
    private static void cycle(int ms) throws Exception {
        Pattern no = Pattern.compile("Relog|Reconnect|Panic|Discord|Browser|Logout|Disconnect|Mod Hider");
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (Object m : all()) {
            String name = (String) call(m, "name");
            if (no.matcher(name).find()) {
                continue;
            }
            boolean was = (Boolean) call(m, "isEnabled");
            Method enable = m.getClass().getMethod("setEnabled", boolean.class);
            for (boolean b : new boolean[]{!was, was}) {
                tryOn(name, bad, () -> enable.invoke(m, b));
                sleep(b == was ? 60 : ms);
            }
            n++;
        }
        log("cycle " + n + " modules, errors " + bad.size() + " " + bad);
    }

    /** Every value of every setting of the modules whose whole name matches, while the current screen stays open. */
    private static void sweep(String names, int ms, String skip) throws Exception {
        Pattern yes = Pattern.compile(names), no = Pattern.compile(skip);
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (Object m : all()) {
            String name = (String) call(m, "name");
            if (!yes.matcher(name).matches()) {
                continue;
            }
            for (Object s : new ArrayList<>((List<?>) call(m, "settings"))) {
                String id = (String) call(s, "id");
                List<Object> values = no.matcher(id).find() ? List.of() : values(s);
                if (values.isEmpty()) {
                    continue;
                }
                Method set = setter(s);
                for (Object v : values) {
                    String what = name + "|" + id + "=" + v;
                    log("at " + what); // the last one in the log when the game ends
                    tryOn(what, bad, () -> {
                        set.invoke(s, v);
                        call(s, "notifyChanged");
                    });
                    sleep(ms);
                    n++;
                }
            }
        }
        log("sweep " + n + " values, errors " + bad.size() + " " + bad);
    }

    /** All values of a list, the other one of a switch, both ends of a slider, and the old value at the end. */
    private static List<Object> values(Object setting) throws Exception {
        List<Object> v = new ArrayList<>();
        switch (setting.getClass().getSimpleName()) {
            case "ModeSetting" -> v.addAll((List<?>) call(setting, "modes"));
            case "BooleanSetting" -> v.add(!(Boolean) call(setting, "get"));
            case "NumberSetting" -> {
                v.add(call(setting, "min"));
                v.add(call(setting, "max"));
            }
            default -> {
                return v;
            }
        }
        v.add(call(setting, "get"));
        return v;
    }

    /** Opens the settings of every module in the open menu and scrolls through them; style = class of the menu style. */
    private static void panels(String style, int ms) throws Exception {
        Class<?> c = modules(style);
        Method select = null;
        for (Method m : c.getDeclaredMethods()) {
            if (m.getName().equals("select") && m.getParameterCount() == 1) {
                select = m;
                m.setAccessible(true);
            }
        }
        Method how = select;
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (Object m : all()) {
            log("at " + style + " " + call(m, "name"));
            tryOn(style + " " + call(m, "name"), bad, () -> {
                if (how != null) {
                    how.invoke(null, m);
                } else {
                    field(c, "selected").set(null, m);
                }
            });
            sleep(ms);
            for (int d : new int[]{-8, -60}) {
                wheel(d);
                sleep(ms / 2);
            }
            n++;
        }
        log("panels " + style + " " + n + ", errors " + bad.size() + " " + bad);
    }

    // ---- game ----

    /** A new creative world with commands allowed; "live.sh start name" loads it again. */
    private static void create(String name, String seed) {
        on(() -> class_525.method_31130(mc(), () -> { }));
        await(() -> mc().field_1755 instanceof class_525);
        on(() -> {
            class_525 screen = (class_525) mc().field_1755;
            class_8100 world = (class_8100) field(class_525.class, "field_42172").get(screen);
            world.method_48710(name);
            world.method_48704(class_8100.class_4539.field_20626);
            world.method_48713(true);
            world.method_48716(seed);
            Method create = class_525.class.getDeclaredMethod("method_2736");
            create.setAccessible(true);
            create.invoke(screen);
        });
        await(() -> mc().field_1724 != null && mc().field_1755 == null);
        log("world " + name + " " + (mc().field_1724 != null));
    }

    private static void await(BooleanSupplier ready) {
        for (int i = 0; i < 600 && !ready.getAsBoolean(); i++) {
            sleep(100);
        }
        sleep(500);
    }

    private static void open() {
        on(() -> {
            Object screen = Class.forName(CLIENT + "gui.ImGuiScreen").getConstructor().newInstance();
            mc().method_1507((class_437) screen);
            renderer = field(screen.getClass(), "clickGui").get(screen);
        });
    }

    private static void screen(String name) {
        on(() -> mc().method_1507(switch (name) {
            case "title" -> new class_442();
            case "single" -> new class_526(new class_442());
            case "multi" -> new class_500(new class_442());
            case "options" -> new class_429(new class_442(), mc().field_1690);
            case "pause" -> new class_433(true);
            case "inv" -> new class_490(mc().field_1724);
            case "web" -> (class_437) modules("BrowserScreen").getConstructor(class_437.class).newInstance((Object) null);
            default -> null;
        }));
    }

    private static void module(String name, boolean enabled) {
        on(() -> {
            Object m = module(name);
            m.getClass().getMethod("setEnabled", boolean.class).invoke(m, enabled);
        });
    }

    private static void set(String module, String id, String value) {
        on(() -> {
            for (Object s : (List<?>) call(module(module), "settings")) {
                if (id.equals(call(s, "id"))) {
                    if (s.getClass().getSimpleName().equals("StringListSetting")) {
                        s.getClass().getMethod("clear").invoke(s);
                        for (String entry : value.split(",")) {
                            s.getClass().getMethod("addValue", String.class).invoke(s, entry);
                        }
                        log("set " + module + "|" + id + "=" + call(s, "get"));
                        return;
                    }
                    Method set = setter(s);
                    set.invoke(s, parse(set.getParameterTypes()[0], value));
                    log("set " + module + "|" + id + "=" + value);
                    return;
                }
            }
            log("FAIL no setting " + module + "|" + id);
        });
    }

    // ---- mouse and keys, given to the game's own GLFW callbacks ----

    private static void mouse(double x, double y, int button, int action) {
        on(() -> {
            long window = window();
            GLFWCursorPosCallback move = GLFW.glfwSetCursorPosCallback(window, null);
            GLFW.glfwSetCursorPosCallback(window, move);
            move.invoke(window, x, y);
            if (action >= 0) {
                GLFWMouseButtonCallback press = GLFW.glfwSetMouseButtonCallback(window, null);
                GLFW.glfwSetMouseButtonCallback(window, press);
                press.invoke(window, button, action, 0);
            }
        });
    }

    private static void click(double x, double y, int button) {
        for (int action = -1; action < 2; action++) {
            mouse(x, y, button, action < 0 ? -1 : 1 - action);
            sleep(140);
        }
    }

    private static void drag(double x, double y, double x2, double y2, int steps) {
        mouse(x, y, 0, -1);
        sleep(120);
        mouse(x, y, 0, 1);
        sleep(120);
        for (int i = 1; i <= steps; i++) {
            mouse(x + (x2 - x) * i / steps, y + (y2 - y) * i / steps, 0, -1);
            sleep(25);
        }
    }

    private static void wheel(double d) {
        on(() -> {
            GLFWScrollCallback scroll = GLFW.glfwSetScrollCallback(window(), null);
            GLFW.glfwSetScrollCallback(window(), scroll);
            scroll.invoke(window(), 0, d);
        });
    }

    private static void type(String text) {
        for (char c : text.toCharArray()) {
            on(() -> {
                GLFWCharModsCallback mods = GLFW.glfwSetCharModsCallback(window(), null);
                GLFW.glfwSetCharModsCallback(window(), mods);
                GLFWCharCallback plain = GLFW.glfwSetCharCallback(window(), null);
                GLFW.glfwSetCharCallback(window(), plain);
                if (mods != null) {
                    mods.invoke(window(), c, 0);
                }
                if (plain != null) {
                    plain.invoke(window(), c);
                }
            });
            sleep(60);
        }
    }

    private static void key(int code, int mods) {
        for (int action = 1; action >= 0; action--) {
            int a = action;
            on(() -> {
                GLFWKeyCallback key = GLFW.glfwSetKeyCallback(window(), null);
                GLFW.glfwSetKeyCallback(window(), key);
                key.invoke(window(), code, 0, a, mods);
            });
            sleep(80);
        }
    }

    private static void shot(String name) throws Exception {
        Path to = PICTURES.resolve(name.contains(".") ? name : name + ".jpg");
        new ProcessBuilder("import", "-window", "root", "-quality", "92", to.toString()).inheritIO().start().waitFor();
        log("shot " + name);
    }

    // ---- helpers ----

    private interface Work {
        void run() throws Exception;
    }

    private static void on(Work w) {
        onGameThread(w, e -> log("FAIL " + e + " " + e.getCause()));
    }

    private static void tryOn(String what, List<String> bad, Work w) {
        onGameThread(w, e -> bad.add(what + ": " + (e.getCause() == null ? e : e.getCause())));
    }

    /** Waits until the work is done, so the next command finds its result. */
    private static void onGameThread(Work w, Consumer<Throwable> failed) {
        CountDownLatch done = new CountDownLatch(1);
        mc().execute(() -> {
            try {
                w.run();
            } catch (Throwable e) {
                failed.accept(e);
            } finally {
                done.countDown();
            }
        });
        try {
            if (!done.await(60, TimeUnit.SECONDS)) {
                log("FAIL the game does not answer");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static class_310 mc() {
        return class_310.method_1551();
    }

    private static long window() {
        return mc().method_22683().method_4490();
    }

    private static List<Object> all() throws Exception {
        return new ArrayList<>((Collection<?>) Class.forName(CLIENT + "module.ModuleRegistry").getMethod("all").invoke(null));
    }

    private static Object module(String name) throws Exception {
        return Class.forName(CLIENT + "module.ModuleRegistry").getMethod("byName", String.class).invoke(null, name);
    }

    private static Class<?> modules(String name) throws ClassNotFoundException {
        return Class.forName(MODULES + name);
    }

    private static Field field(Class<?> c, String name) throws NoSuchFieldException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static Object call(Object o, String method) throws Exception {
        return o.getClass().getMethod(method).invoke(o);
    }

    private static Method setter(Object setting) throws NoSuchMethodException {
        for (Method m : setting.getClass().getMethods()) {
            if (m.getName().equals("set") && m.getParameterCount() == 1) {
                return m;
            }
        }
        throw new NoSuchMethodException("set");
    }

    private static Object parse(Class<?> type, String text) {
        return type == boolean.class ? (Object) Boolean.parseBoolean(text) : type == int.class ? (Object) Integer.parseInt(text)
            : type == float.class ? (Object) Float.parseFloat(text) : text;
    }

    private static double number(String[] words, int i) {
        return Double.parseDouble(words[i]);
    }

    private static boolean there(String name) {
        try {
            Class.forName(name, false, LiveProbe.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void log(String s) {
        System.out.println("[TP] " + s);
    }
}
