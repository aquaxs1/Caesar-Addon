package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import net.minecraft.class_10868;
import net.minecraft.class_310;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

/**
 * Liquid glass for everything drawn with ImGui: panes that blur the game and bend it at the rim, tiles whose edges light
 * up near the mouse, gel pills, glows.
 *
 * A shape goes into the draw list as a picture with a texture number no picture has; its colour carries the number of the
 * shape. When the client's OpenGL backend reaches such a picture (GlassHookMixin) the shader in assets/caesar/liquid takes
 * over. That way glass keeps ImGui's drawing order, clipping and moving windows, and neighbouring shapes are one draw call.
 * The picture behind the glass is Minecraft's finished frame, halved once and then blurred in small textures.
 *
 * If the shader cannot run (old driver, other renderer), the shapes are drawn with plain ImGui instead.
 */
public final class Glass {
    /** The texture number that means "glass"; far above anything a driver hands out. */
    private static final int ID = 0x6A5C0001;
    private static final int TEXELS = 8, FLOATS = TEXELS * 4, PER_ROW = 32, MAX = 8192, LEVELS = 5;
    private static final String DIR = "/assets/caesar/liquid/";

    private static final Shape SHAPE = new Shape();
    private static float[] data = new float[256 * FLOATS];
    private static int count;
    private static boolean needsScene;

    private static boolean hooked, broken, compiled, armed, active, aside;
    private static int program, down, up, vertexShader, fragmentShader, emptyVao, sampler, clear;
    private static int uiProgram, atPosition = -1, atUv = -1, atColor = -1;
    private static int uScreen, uMouse, uTime, uDownStep, uUpStep;
    private static int params, paramRows;
    private static FloatBuffer upload;
    private static final int[] DOWN_FBO = new int[LEVELS], DOWN_TEX = new int[LEVELS], UP_FBO = new int[LEVELS], UP_TEX = new int[LEVELS], W = new int[LEVELS], H = new int[LEVELS];
    private static int source, sourceTexture = -1, frost;
    private static final int[] KEEP_TEX = new int[3], KEEP_SAMPLER = new int[3];
    private static float light;
    private static final long START = System.nanoTime();
    private static final GlKeep KEEP = new GlKeep();

    private Glass() {
    }

    // ---- shapes ----

    /** Sheet of glass: blurred scene inside, bent scene at the rim, shadow below. Pixels; colours are ARGB. */
    static Shape pane(ImDrawList dl, float x, float y, float w, float h, float r) {
        float u = unit();
        return SHAPE.start(dl, 0, x, y, w, h, r).tint(0x9412141A, 0xA80A0B10).lens(Math.min(40 * u, Math.min(w, h) * 0.42f), 86 * u)
            .shadow(46 * u, 0.5f, 14 * u).edge(0xFFFFFFFF);
    }

    /** Light tile lying on the glass; its edge and face light up near the mouse. */
    static Shape tile(ImDrawList dl, float x, float y, float w, float h, float r) {
        return SHAPE.start(dl, 1, x, y, w, h, r).tint(0x11FFFFFF, 0x09FFFFFF).edge(0x1AFFFFFF);
    }

    /** Filled gel shape with lit rim, for what is switched on or selected. */
    static Shape gel(ImDrawList dl, float x, float y, float w, float h, float r, int top, int bottom) {
        return SHAPE.start(dl, 2, x, y, w, h, r).tint(top, bottom).edge(0xFFFFFFFF);
    }

    /** Soft glow or shadow around a box. */
    static Shape glow(ImDrawList dl, float x, float y, float w, float h, float r, int argb, float size) {
        return SHAPE.start(dl, 3, x, y, w, h, r).tint(argb, argb).shadow(size, 1, 0);
    }

    /** One pixel of a 1080 pixel high screen. */
    static float unit() {
        return Math.max(0.4f, ImGui.getIO().getDisplaySizeY() / 1080.0f);
    }

    /** The shape being set up; there is only one, used again for every shape. */
    static final class Shape {
        private ImDrawList dl;
        private int kind, c1, c2, edge;
        private int corners;
        private float x, y, w, h, r, alpha, shine, lens, bend, frosting, split, mouse, size, strength, drop, rx, ry, rr, ra;

        private Shape start(ImDrawList dl, int kind, float x, float y, float w, float h, float r) {
            this.dl = dl;
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.r = r;
            this.c1 = this.c2 = this.edge = this.corners = 0;
            this.alpha = this.shine = this.mouse = this.frosting = 1;
            this.split = 0.07f;
            this.lens = this.bend = this.size = this.strength = this.drop = this.rx = this.ry = this.rr = this.ra = 0;
            return this;
        }

        /** Colour at the top and at the bottom; for a pane the smoke over the scene. */
        Shape tint(int top, int bottom) {
            this.c1 = top;
            this.c2 = bottom;
            return this;
        }

        Shape edge(int argb) {
            this.edge = argb;
            return this;
        }

        Shape alpha(float a) {
            this.alpha = Math.max(0, Math.min(1, a));
            return this;
        }

        /** Width of the bent rim and how far it bends, in pixels. */
        Shape lens(float width, float pixels) {
            this.lens = width;
            this.bend = pixels;
            return this;
        }

        /** 1 = frosted, 0 = clear. */
        Shape frost(float f) {
            this.frosting = f;
            return this;
        }

        Shape shadow(float size, float strength, float drop) {
            this.size = size;
            this.strength = strength;
            this.drop = drop;
            return this;
        }

        /** Light on the rim. */
        Shape shine(float s) {
            this.shine = s;
            return this;
        }

        /** How strongly the mouse lights the shape. */
        Shape mouse(float m) {
            this.mouse = m;
            return this;
        }

        /** Only these corners are round: 1 top left, 2 top right, 4 bottom left, 8 bottom right. */
        Shape corners(int mask) {
            this.corners = mask | 16;
            return this;
        }

        /** Ring spreading from a point (screen pixels). */
        Shape ripple(float px, float py, float radius, float strength) {
            this.rx = px - this.x;
            this.ry = py - this.y;
            this.rr = radius;
            this.ra = strength;
            return this;
        }

        void draw() {
            if (this.w < 0.5f || this.h < 0.5f || this.alpha <= 0.004f || this.dl == null) {
                return;
            }
            if (!ready() || count >= MAX) {
                this.plain();
                return;
            }
            if ((count + 1) * FLOATS > data.length) {
                data = java.util.Arrays.copyOf(data, data.length * 2);
            }
            float m = this.kind == 1 ? 1.5f : Math.max(1.5f, this.strength > 0 ? this.size * 1.35f + Math.abs(this.drop) : 0);
            int i = count * FLOATS;
            data[i] = this.w;
            data[i + 1] = this.h;
            data[i + 2] = m;
            data[i + 3] = this.r;
            data[i + 4] = this.kind;
            data[i + 5] = this.alpha;
            data[i + 6] = this.shine;
            data[i + 7] = this.lens;
            color(i + 8, this.c1);
            color(i + 12, this.c2);
            data[i + 16] = this.bend;
            data[i + 17] = this.frosting;
            data[i + 18] = this.split;
            data[i + 19] = this.mouse;
            data[i + 20] = this.size;
            data[i + 21] = this.strength;
            data[i + 22] = this.drop;
            data[i + 23] = this.corners;
            data[i + 24] = this.rx;
            data[i + 25] = this.ry;
            data[i + 26] = this.rr;
            data[i + 27] = this.ra;
            color(i + 28, this.edge);
            this.dl.addImage(ID, this.x - m, this.y - m, this.x + this.w + m, this.y + this.h + m, 0, 0, 1, 1, 0xFF000000 | count);
            needsScene |= this.kind == 0;
            count++;
        }

        private static void color(int at, int argb) {
            data[at] = (argb >> 16 & 0xFF) / 255.0f;
            data[at + 1] = (argb >> 8 & 0xFF) / 255.0f;
            data[at + 2] = (argb & 0xFF) / 255.0f;
            data[at + 3] = (argb >>> 24) / 255.0f;
        }

        /** Without the shader: same boxes with ImGui's own means. */
        private void plain() {
            float a = this.alpha, line = Math.max(1, unit());
            switch (this.kind) {
                case 0 -> {
                    for (int i = 5; i >= 1 && this.strength > 0; i--) {
                        float g = this.size * 0.16f * i;
                        SoftUi.rect(this.dl, this.x - g, this.y - g + this.drop * 0.6f, this.w + g * 2, this.h + g * 2, this.r + g, SoftUi.fade(0x12000000, a));
                    }
                    FrostGlass.draw(this.dl, this.x, this.y, this.w, this.h, this.r, a);
                    SoftUi.rect(this.dl, this.x, this.y, this.w, this.h, this.r, SoftUi.fade(this.c1, a));
                    SoftUi.rim(this.dl, this.x, this.y, this.w, this.h, this.r, a, line);
                }
                case 1 -> {
                    SoftUi.rect(this.dl, this.x, this.y, this.w, this.h, this.r, SoftUi.fade(this.c1, a));
                    SoftUi.outline(this.dl, this.x, this.y, this.w, this.h, this.r, SoftUi.fade(this.edge, a), line);
                }
                case 2 -> SoftUi.rect(this.dl, this.x, this.y, this.w, this.h, this.r, SoftUi.fade(this.c1, a));
                default -> {
                    for (int i = 4; i >= 1; i--) {
                        float g = this.size * 0.2f * i;
                        SoftUi.rect(this.dl, this.x - g, this.y - g, this.w + g * 2, this.h + g * 2, this.r + g, SoftUi.fade(this.c1, a * 0.18f));
                    }
                }
            }
        }
    }

    // ---- shader ----

    /** True when shapes are drawn by the shader; false for one frame at the start and where it does not work. */
    static boolean ready() {
        if (broken || !hooked) {
            return false;
        }
        if (!compiled) {
            compiled = true;
            int before = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            try {
                String v = text("glass.vsh"), f = text("glass.fsh"), quad = text("quad.vsh");
                vertexShader = shader(GL20.GL_VERTEX_SHADER, v);
                fragmentShader = shader(GL20.GL_FRAGMENT_SHADER, f);
                link(0, 1, 2);
                int q = shader(GL20.GL_VERTEX_SHADER, quad);
                down = program(q, shader(GL20.GL_FRAGMENT_SHADER, text("down.fsh")));
                up = program(q, shader(GL20.GL_FRAGMENT_SHADER, text("up.fsh")));
                uDownStep = GL20.glGetUniformLocation(down, "uStep");
                uUpStep = GL20.glGetUniformLocation(up, "uStep");
                emptyVao = GL30.glGenVertexArrays();
                sampler = GL33.glGenSamplers();
                for (int p : new int[]{GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_TEXTURE_MAG_FILTER}) {
                    GL33.glSamplerParameteri(sampler, p, GL11.GL_LINEAR);
                }
                GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_WRAP_S, 0x812F);
                GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_WRAP_T, 0x812F);
            } catch (Throwable t) {
                fail(t);
            } finally {
                GL20.glUseProgram(before);
            }
        }
        return !broken;
    }

    private static void fail(Throwable t) {
        broken = true;
        System.err.println("[Caesar] Liquid glass is off, menus use the plain look: " + t.getMessage());
    }

    private static String text(String name) throws java.io.IOException {
        try (InputStream in = Glass.class.getResourceAsStream(DIR + name)) {
            if (in == null) {
                throw new java.io.IOException(name + " is missing");
            }
            return "#version 330 core\n" + new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    static int shader(int type, String text) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, text);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) {
            throw new IllegalStateException("shader: " + GL20.glGetShaderInfoLog(s));
        }
        return s;
    }

    static int program(int vertex, int fragment) {
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, vertex);
        GL20.glAttachShader(p, fragment);
        GL20.glLinkProgram(p);
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0) {
            throw new IllegalStateException("program: " + GL20.glGetProgramInfoLog(p));
        }
        GL20.glUseProgram(p);
        int t = GL20.glGetUniformLocation(p, "uTex");
        if (t >= 0) {
            GL20.glUniform1i(t, 0);
        }
        return p;
    }

    /** The glass program reads the vertices ImGui's backend has set up, so it needs the same places for them. */
    private static void link(int position, int uv, int color) {
        if (program != 0) {
            GL20.glDeleteProgram(program);
        }
        program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vertexShader);
        GL20.glAttachShader(program, fragmentShader);
        GL20.glBindAttribLocation(program, position, "Position");
        GL20.glBindAttribLocation(program, uv, "UV");
        GL20.glBindAttribLocation(program, color, "Color");
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) {
            throw new IllegalStateException("glass program: " + GL20.glGetProgramInfoLog(program));
        }
        atPosition = position;
        atUv = uv;
        atColor = color;
        uScreen = GL20.glGetUniformLocation(program, "uScreen");
        uMouse = GL20.glGetUniformLocation(program, "uMouse");
        uTime = GL20.glGetUniformLocation(program, "uTime");
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uSharp"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uFrost"), 2);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uShapes"), 3);
    }

    // ---- the backend's frame (GlassHookMixin) ----

    /** Before the backend draws a frame: blurs the scene and hands the shapes to the graphics card. */
    public static void before(float screenW, float screenH) {
        hooked = true;
        if (aside) {
            return;
        }
        active = armed = false;
        uiProgram = 0;
        int n = count;
        boolean scene = needsScene;
        count = 0;
        needsScene = false;
        if (n == 0 || broken || program == 0) {
            return;
        }
        int unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE), used = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        try {
            if (scene) {
                blur(Math.max(2, Math.round(screenW)), Math.max(2, Math.round(screenH)));
            }
            upload(n);
            int[] mine = {DOWN_TEX[0], frost, params};
            for (int i = 0; i < 3; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE1 + i);
                KEEP_TEX[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                KEEP_SAMPLER[i] = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
                GL33.glBindSampler(1 + i, i < 2 ? sampler : 0);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, mine[i]);
            }
            armed = true;
            GL20.glUseProgram(program);
            uniforms(screenW, screenH);
        } catch (Throwable t) {
            fail(t);
        } finally {
            GL20.glUseProgram(used);
            GL13.glActiveTexture(unit);
        }
    }

    private static void uniforms(float w, float h) {
        class_310 mc = class_310.method_1551();
        float mx = ImGui.getIO().getMousePosX(), my = ImGui.getIO().getMousePosY();
        boolean on = mc.field_1755 != null && mx > -9999 && my > -9999;
        light += ((on ? 1 : 0) - light) * (1 - (float) Math.exp(-Math.min(0.1f, ImGui.getIO().getDeltaTime()) * 9));
        GL20.glUniform2f(uScreen, w, h);
        GL20.glUniform4f(uMouse, on ? mx : -9999, on ? my : -9999, 190 * Math.max(0.4f, h / 1080.0f), light);
        GL20.glUniform1f(uTime, (float) ((System.nanoTime() - START) / 1.0e9 % 3600));
    }

    /**
     * The backend is about to bind a texture. Returns true when it was the glass number: then the glass program is on and
     * the call must be left out. Any other number switches back to the backend's own program.
     */
    public static boolean bind(int texture) {
        if (texture != ID) {
            if (active) {
                active = false;
                GL20.glUseProgram(uiProgram);
            }
            return false;
        }
        if (!armed) {
            // shapes without a frame to draw them in: show nothing instead of a black box
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, clear());
            return true;
        }
        if (!active) {
            if (uiProgram == 0) {
                uiProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
                int p = GL20.glGetAttribLocation(uiProgram, "Position"), t = GL20.glGetAttribLocation(uiProgram, "UV"), c = GL20.glGetAttribLocation(uiProgram, "Color");
                if (p != atPosition || t != atUv || c != atColor) {
                    link(p, t, c);
                    int[] view = new int[4];
                    GL11.glGetIntegerv(GL11.GL_VIEWPORT, view);
                    uniforms(view[2], view[3]);
                }
            }
            GL20.glUseProgram(program);
            active = true;
        }
        return true;
    }

    /** True while the backend draws something else in the middle of a frame (TitleBackdrop); the glass waits. */
    static void aside(boolean on) {
        aside = on;
    }

    /** After the backend's last draw call: the texture slots get back what Minecraft had there. */
    public static void after() {
        if (aside) {
            return;
        }
        active = false;
        if (!armed) {
            return;
        }
        armed = false;
        int unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        for (int i = 0; i < 3; i++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE1 + i);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, KEEP_TEX[i]);
            GL33.glBindSampler(1 + i, KEEP_SAMPLER[i]);
        }
        GL13.glActiveTexture(unit);
    }

    private static int clear() {
        if (clear == 0) {
            clear = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, clear);
            filter(GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, 1, 1, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, new int[]{0});
        }
        return clear;
    }

    static void filter(int f) {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, f);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, f);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
    }

    /** One row of texels holds 32 shapes with 8 texels each. */
    private static void upload(int n) {
        int rows = (n + PER_ROW - 1) / PER_ROW;
        GlKeep.upload(() -> {
            if (params == 0) {
                params = GL11.glGenTextures();
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, params);
            if (rows > paramRows) {
                paramRows = Math.max(8, Integer.highestOneBit(rows * 2 - 1));
                filter(GL11.GL_NEAREST);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, PER_ROW * TEXELS, paramRows, 0, GL11.GL_RGBA, GL11.GL_FLOAT, (ByteBuffer) null);
                if (upload != null) {
                    MemoryUtil.memFree(upload);
                }
                upload = MemoryUtil.memAllocFloat(PER_ROW * FLOATS * paramRows);
            }
            upload.clear();
            upload.put(data, 0, Math.min(data.length, rows * PER_ROW * FLOATS));
            while (upload.position() < rows * PER_ROW * FLOATS) {
                upload.put(0);
            }
            upload.flip();
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, PER_ROW * TEXELS, rows, GL11.GL_RGBA, GL11.GL_FLOAT, upload);
        });
    }

    // ---- pictures under the glass ----

    private static int stage, stageTexture = -1, sheet;

    /**
     * Copies a picture into Minecraft's finished frame, so that glass lying on it blurs and bends it (a web page, an
     * animated background). Pixels of the window; topDown = the picture's first row is its upper edge.
     */
    static void lay(int texture, int tw, int th, boolean topDown, float x, float y, float w, float h) {
        Object target = class_310.method_1551().method_1522().method_30277();
        if (texture == 0 || tw < 1 || th < 1 || !(target instanceof class_10868 gl)) {
            return;
        }
        int sw = class_310.method_1551().method_1522().field_1482, sh = class_310.method_1551().method_1522().field_1481;
        float kx = sw / Math.max(1, ImGui.getIO().getDisplaySizeX()), ky = sh / Math.max(1, ImGui.getIO().getDisplaySizeY());
        KEEP.save();
        try {
            if (stage == 0) {
                stage = GL30.glGenFramebuffers();
                sheet = GL30.glGenFramebuffers();
            }
            if (stageTexture != gl.method_68427()) {
                stageTexture = gl.method_68427();
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, stage);
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, stageTexture, 0);
            }
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, sheet);
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, stage);
            if (GL30.glCheckFramebufferStatus(GL30.GL_READ_FRAMEBUFFER) == GL30.GL_FRAMEBUFFER_COMPLETE
                && GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER) == GL30.GL_FRAMEBUFFER_COMPLETE) {
                int x1 = Math.round(x * kx), x2 = Math.round((x + w) * kx), top = Math.round(sh - y * ky), bottom = Math.round(sh - (y + h) * ky);
                GL30.glBlitFramebuffer(0, 0, tw, th, x1, topDown ? top : bottom, x2, topDown ? bottom : top, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
            }
        } finally {
            KEEP.restore();
        }
    }

    // ---- blur ----

    /** Minecraft's picture at half size, then smaller and smaller and back up to a quarter (dual filter blur). */
    private static void blur(int w, int h) {
        Object target = class_310.method_1551().method_1522().method_30277();
        if (!(target instanceof class_10868 gl)) {
            throw new IllegalStateException("Minecraft does not draw with OpenGL");
        }
        int sw = class_310.method_1551().method_1522().field_1482, sh = class_310.method_1551().method_1522().field_1481;
        KEEP.save();
        try {
            GL33.glBindSampler(0, sampler);
            resize(w, h);
            attach(gl.method_68427());
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, DOWN_FBO[0]);
            GL30.glBlitFramebuffer(0, 0, sw, sh, 0, 0, W[0], H[0], GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
            GL30.glBindVertexArray(emptyVao);
            GL20.glUseProgram(down);
            for (int i = 1; i < LEVELS; i++) {
                pass(uDownStep, DOWN_TEX[i - 1], W[i - 1], H[i - 1], DOWN_FBO[i], W[i], H[i]);
            }
            GL20.glUseProgram(up);
            int from = DOWN_TEX[LEVELS - 1];
            for (int i = LEVELS - 2; i >= 1; i--) {
                pass(uUpStep, from, W[i + 1], H[i + 1], UP_FBO[i], W[i], H[i]);
                from = UP_TEX[i];
            }
            frost = from;
        } finally {
            KEEP.restore();
        }
    }

    private static void pass(int step, int from, int fw, int fh, int to, int tw, int th) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, to);
        GL11.glViewport(0, 0, tw, th);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, from);
        GL20.glUniform2f(step, 0.5f / fw, 0.5f / fh);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    private static void attach(int texture) {
        if (source == 0) {
            source = GL30.glGenFramebuffers();
        }
        if (sourceTexture != texture) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, source);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
            complete();
            sourceTexture = texture;
        }
    }

    private static void resize(int w, int h) {
        for (int i = 0; i < LEVELS; i++) {
            int lw = Math.max(1, w >> i + 1), lh = Math.max(1, h >> i + 1);
            if (W[i] == lw && H[i] == lh) {
                continue;
            }
            W[i] = lw;
            H[i] = lh;
            for (int k = 0; k < 2; k++) {
                int[] tex = k == 0 ? DOWN_TEX : UP_TEX, fbo = k == 0 ? DOWN_FBO : UP_FBO;
                if (tex[i] == 0) {
                    tex[i] = GL11.glGenTextures();
                    fbo[i] = GL30.glGenFramebuffers();
                }
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex[i]);
                filter(GL11.GL_LINEAR);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, lw, lh, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo[i]);
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex[i], 0);
                complete();
            }
            // the picture behind the glass is a new texture after a resize, even if it got the old number
            sourceTexture = stageTexture = -1;
        }
    }

    private static void complete() {
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("blur framebuffer incomplete");
        }
    }
}
