package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;

/**
 * Animated backgrounds for the title screen and the menus outside a world. Each one is a shader in assets/caesar/scenes
 * that paints a whole picture into a texture; the texture is shown with ImGui like any other picture.
 *
 * With the quality "Auto" the graphics card's own time for the picture decides how large it is painted, so a slow laptop
 * gets a softer picture instead of a slow menu. When another scene is chosen, the new one fades in over the old one.
 */
final class LiveScenes {
    static final String OFF = "Off", SILK = "Silk";
    /** Name in the menu, file. */
    private static final String[][] SCENES = {{SILK, "silk"}, {"Nebula", "nebula"}, {"Black Hole", "hole"}, {"Aqueduct", "dusk"}, {"Sunken Rome", "rome"},
        {"Aurora Lake", "aurora"}, {"Liquid Drops", "drops"}, {"Gold Dust", "gold"}};
    static final String AUTO = "Auto", HIGH = "High", MEDIUM = "Medium", LOW = "Low";
    private static final float[] SIZES = {1, 0.85f, 0.7f, 0.55f, 0.42f, 0.32f};
    private static final int MOST_PIXELS = 1920 * 1080;
    private static final String DIR = "/assets/caesar/";
    private static final long START = System.nanoTime();

    private static final Map<String, Scene> LOADED = new HashMap<>();
    private static final GlKeep KEEP = new GlKeep();
    private static final GlKeep.Tries TRIES = new GlKeep.Tries();
    private static final Picture[] SCREEN = {new Picture(), new Picture()};
    private static final Map<String, Picture> SMALL = new HashMap<>();
    private static int vertex, vao;
    private static boolean broken;
    private static String shown = "";
    private static float fade = 1;
    private static int step;

    private LiveScenes() {
    }

    static String[] names() {
        String[] out = new String[SCENES.length + 1];
        out[0] = OFF;
        for (int i = 0; i < SCENES.length; i++) {
            out[i + 1] = SCENES[i][0];
        }
        return out;
    }

    static boolean works(String name) {
        return !broken && file(name) != null && (!LOADED.containsKey(name) || LOADED.get(name).program != 0);
    }

    private static String file(String name) {
        for (String[] s : SCENES) {
            if (s[0].equals(name)) {
                return s[1];
            }
        }
        return null;
    }

    /** Seconds since the game started; the same for every menu, so the picture goes on when the screen changes. */
    static float time() {
        return (float) ((System.nanoTime() - START) / 1.0e9 % 36000) + 40;
    }

    /**
     * Paints the scene and adds it to the list as a picture over the whole screen. view = camera: right, up, closer, roll.
     * False when this computer cannot draw it.
     */
    static boolean draw(ImDrawList dl, String name, float w, float h, float dt, float lookX, float lookY, float[] view, int[] palette) {
        if (!works(name) || w < 2 || h < 2) {
            return false;
        }
        if (!name.equals(shown)) {
            // the old picture stays under the new one until that has faded in
            Picture p = SCREEN[0];
            SCREEN[0] = SCREEN[1];
            SCREEN[1] = p;
            fade = shown.isEmpty() || SCREEN[1].texture == 0 ? 1 : 0;
            shown = name;
        }
        fade = Math.min(1, fade + dt / 0.7f);
        float size = size(w, h);
        if (!paint(SCREEN[0], name, Math.round(w * size), Math.round(h * size), lookX, lookY, view, palette, true)) {
            return false;
        }
        if (fade < 1 && SCREEN[1].texture != 0) {
            dl.addImage(SCREEN[1].texture, 0, 0, w, h, 0, 1, 1, 0);
        }
        float a = fade * fade * (3 - 2 * fade);
        dl.addImage(SCREEN[0].texture, 0, 0, w, h, 0, 1, 1, 0, Math.round(a * 255) << 24 | 0xFFFFFF);
        return true;
    }

    /** Paints the scene for a whole window and returns {texture, width, height}, or null when this computer cannot. */
    static int[] picture(String name, float w, float h, float lookX, float lookY, int[] palette) {
        if (!works(name) || w < 2 || h < 2) {
            return null;
        }
        float size = size(w, h);
        shown = name;
        fade = 1;
        Picture p = SCREEN[0];
        return paint(p, name, Math.round(w * size), Math.round(h * size), lookX, lookY, null, palette, true) ? new int[]{p.texture, p.w, p.h} : null;
    }

    /** Small moving picture of a scene for the settings; its texture number or 0. */
    static int preview(String name, int w, int h, int[] palette) {
        if (!works(name)) {
            return 0;
        }
        Picture p = SMALL.computeIfAbsent(name, k -> new Picture());
        return paint(p, name, w, h, 0, 0, null, palette, false) ? p.texture : 0;
    }

    /** The picture of {@link #preview} as it was painted last, 0 before the first time. */
    static int lastPreview(String name) {
        Picture p = SMALL.get(name);
        return p == null ? 0 : p.texture;
    }

    private static float size(float w, float h) {
        float most = Math.min(1, (float) Math.sqrt(MOST_PIXELS / (w * h)));
        String q = PerformanceModeModule.noVisuals() ? LOW : TitleScreenModule.liveQuality();
        return switch (q) {
            case HIGH -> 1;
            case MEDIUM -> 0.6f * most;
            case LOW -> 0.36f * most;
            default -> SIZES[step] * most;
        };
    }

    // ---- painting ----

    /** Texture with a framebuffer around it. */
    private static final class Picture {
        private int texture, buffer, w, h;

        /** Forgets the texture, so that the next frame makes a new one. */
        private void drop() {
            GL11.glDeleteTextures(this.texture);
            GL30.glDeleteFramebuffers(this.buffer);
            this.texture = this.buffer = this.w = this.h = 0;
        }

        private void size(int w, int h) {
            if (this.texture == 0) {
                this.texture = GL11.glGenTextures();
                this.buffer = GL30.glGenFramebuffers();
            }
            if (this.w == w && this.h == h) {
                GlKeep.aim(this.buffer, this.texture);
                return;
            }
            this.w = w;
            this.h = h;
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.texture);
            for (int p : new int[]{GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_TEXTURE_MAG_FILTER}) {
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, p, GL11.GL_LINEAR);
            }
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GlKeep.aim(this.buffer, this.texture);
        }
    }

    /** Compiled shader and the places of its values. */
    private static final class Scene {
        private int program, size, time, view, look, ramp, tint;
    }

    private static boolean paint(Picture to, String name, int w, int h, float lookX, float lookY, float[] view, int[] palette, boolean measure) {
        KEEP.save();
        try {
            Scene s = load(name);
            if (s.program == 0) {
                return false;
            }
            to.size(Math.max(2, w), Math.max(2, h));
            GL11.glViewport(0, 0, to.w, to.h);
            GL30.glBindVertexArray(vao);
            GL20.glUseProgram(s.program);
            GL20.glUniform2f(s.size, to.w, to.h);
            GL20.glUniform1f(s.time, time());
            GL20.glUniform2f(s.look, lookX, lookY);
            if (view == null) {
                GL20.glUniform4f(s.view, 0, 0, 0, 0);
            } else {
                GL20.glUniform4f(s.view, view[0], view[1], view[2], view[3]);
            }
            GL20.glUniform1f(s.tint, palette == null ? 0 : 0.85f);
            float[] ramp = new float[15];
            for (int i = 0; palette != null && i < 5; i++) {
                ramp[i * 3] = (palette[i] >> 16 & 0xFF) / 255.0f;
                ramp[i * 3 + 1] = (palette[i] >> 8 & 0xFF) / 255.0f;
                ramp[i * 3 + 2] = (palette[i] & 0xFF) / 255.0f;
            }
            GL20.glUniform3fv(s.ramp, ramp);
            boolean clock = measure && Clock.start();
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            if (clock) {
                Clock.stop();
            }
            TRIES.worked();
            return true;
        } catch (Throwable t) {
            broken = TRIES.failed("The animated background", t);
            to.drop();
            return false;
        } finally {
            KEEP.restore();
        }
    }

    /** One scene that does not compile only switches itself off. */
    private static Scene load(String name) {
        Scene s = LOADED.get(name);
        if (s != null) {
            return s;
        }
        s = new Scene();
        LOADED.put(name, s);
        try {
            if (vertex == 0) {
                vertex = Glass.shader(GL20.GL_VERTEX_SHADER, text("liquid/quad.vsh"));
                vao = GL30.glGenVertexArrays();
            }
            int f = Glass.shader(GL20.GL_FRAGMENT_SHADER, text("scenes/common.glsl", "scenes/" + file(name) + ".fsh"));
            int p = Glass.program(vertex, f);
            GL20.glDeleteShader(f);
            s.size = GL20.glGetUniformLocation(p, "uSize");
            s.time = GL20.glGetUniformLocation(p, "uTime");
            s.view = GL20.glGetUniformLocation(p, "uView");
            s.look = GL20.glGetUniformLocation(p, "uLook");
            s.ramp = GL20.glGetUniformLocation(p, "uRamp");
            s.tint = GL20.glGetUniformLocation(p, "uTint");
            s.program = p;
        } catch (Throwable t) {
            System.err.println("[Caesar] Background " + name + " is off: " + t.getMessage());
        }
        return s;
    }

    private static String text(String... files) throws java.io.IOException {
        StringBuilder b = new StringBuilder("#version 330 core\n");
        for (String f : files) {
            try (InputStream in = LiveScenes.class.getResourceAsStream(DIR + f)) {
                if (in == null) {
                    throw new java.io.IOException(f + " is missing");
                }
                b.append(new String(in.readAllBytes(), StandardCharsets.UTF_8)).append('\n');
            }
        }
        return b.toString();
    }

    /** Asks the graphics card how long the picture took and changes its size for "Auto". */
    private static final class Clock {
        private static final int[] MARKS = new int[2];
        private static final boolean THERE = there();
        private static boolean waiting;
        private static float sum;
        private static int count;

        /** Phones run the game through a translator that may lack these functions, and calling a missing one ends the game. */
        private static boolean there() {
            GLCapabilities c = GL.getCapabilities();
            boolean all = c.glQueryCounter != 0 && c.glGetQueryObjecti64v != 0 && c.glGetQueryObjectiv != 0 && c.glGenQueries != 0;
            if (!all) {
                step = SIZES.length - 2;
            }
            return all;
        }

        private static boolean start() {
            if (!THERE) {
                return false;
            }
            if (MARKS[0] == 0) {
                MARKS[0] = GL15.glGenQueries();
                MARKS[1] = GL15.glGenQueries();
            }
            if (waiting) {
                if (GL15.glGetQueryObjecti(MARKS[1], GL15.GL_QUERY_RESULT_AVAILABLE) == 0) {
                    return false;
                }
                waiting = false;
                add((GL33.glGetQueryObjecti64(MARKS[1], GL15.GL_QUERY_RESULT) - GL33.glGetQueryObjecti64(MARKS[0], GL15.GL_QUERY_RESULT)) / 1.0e6f);
            }
            GL33.glQueryCounter(MARKS[0], GL33.GL_TIMESTAMP);
            return true;
        }

        private static void stop() {
            GL33.glQueryCounter(MARKS[1], GL33.GL_TIMESTAMP);
            waiting = true;
        }

        private static void add(float ms) {
            if (ms <= 0 || ms > 1000) {
                return;
            }
            sum += ms;
            if (++count < 12) {
                return;
            }
            float mean = sum / count;
            sum = count = 0;
            if (mean > 6.5f && step < SIZES.length - 1) {
                step++;
            } else if (step > 0 && mean * Math.pow(SIZES[step - 1] / SIZES[step], 2) < 4) {
                step--;
            }
        }
    }
}
