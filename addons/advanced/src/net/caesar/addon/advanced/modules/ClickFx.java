package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Small flying things for clicks and switches: rings, confetti, laurel leaves, sparks, stars, bubbles. They are simple weights with
 * gravity and air drag, drawn over everything with ImGui. Positions and sizes are screen pixels, colours ARGB.
 */
public final class ClickFx {
    static final int RING = 0, BAR = 1, LEAF = 2, SPARK = 3, STAR = 4, DOT = 5, BUBBLE = 6;
    private static final int MOST = 700;
    private static final List<Bit> BITS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static int lastFrame = -1;

    private ClickFx() {
    }

    private static final class Bit {
        int kind, color;
        float x, y, vx, vy, angle, spin, size, age, life, gravity, drag;
    }

    /** True while something is on the screen, so the client has to draw its frame. */
    public static boolean busy() {
        return !BITS.isEmpty() || TRAIL[0] > 0 || ClickEffectsModule.trail() != 0;
    }

    static void clear() {
        BITS.clear();
    }

    private static Bit add(int kind, float x, float y, int color, float size, float life) {
        Bit b = new Bit();
        b.kind = kind;
        b.x = x;
        b.y = y;
        b.color = color;
        b.size = size;
        b.life = life;
        if (BITS.size() >= MOST) {
            BITS.remove(0);
        }
        BITS.add(b);
        return b;
    }

    /** Ring that spreads to the radius and fades. */
    static void ring(float x, float y, int color, float radius, float life) {
        add(RING, x, y, color, radius, life);
    }

    /** Pieces thrown out of a point: mostly upwards, then they fall. u = pixels per unit, power = 1 for a click. */
    static void burst(int kind, float x, float y, int[] colors, int count, float u, float power) {
        for (int i = 0; i < count; i++) {
            double way = -Math.PI / 2 + (RANDOM.nextDouble() - 0.5) * (kind == SPARK ? Math.PI * 2 : Math.PI * 1.35);
            float speed = u * power * (kind == SPARK ? 190 + RANDOM.nextFloat() * 330 : 150 + RANDOM.nextFloat() * 260);
            Bit b = add(kind, x, y, colors[RANDOM.nextInt(colors.length)], u * switch (kind) {
                case BAR -> 6 + RANDOM.nextFloat() * 6;
                case LEAF -> 8 + RANDOM.nextFloat() * 7;
                case STAR -> 3.5f + RANDOM.nextFloat() * 4;
                case DOT -> 1.6f + RANDOM.nextFloat() * 1.8f;
                case BUBBLE -> 4 + RANDOM.nextFloat() * 9;
                default -> 9 + RANDOM.nextFloat() * 12;
            }, kind == SPARK ? 0.28f + RANDOM.nextFloat() * 0.28f : kind == LEAF || kind == BUBBLE ? 1.0f + RANDOM.nextFloat() * 0.8f : 0.6f + RANDOM.nextFloat() * 0.55f);
            b.vx = (float) Math.cos(way) * speed;
            b.vy = (float) Math.sin(way) * speed;
            b.angle = RANDOM.nextFloat() * 6.28f;
            b.spin = (RANDOM.nextFloat() - 0.5f) * (kind == LEAF ? 7 : 18);
            b.gravity = u * switch (kind) {
                case SPARK -> 240;
                case LEAF -> 260;
                case STAR -> 330;
                case BUBBLE -> -70;
                default -> 760;
            };
            b.drag = kind == LEAF ? 3.4f : kind == BUBBLE ? 3.8f : kind == SPARK ? 3.0f : 1.7f;
        }
    }

    /** What a module shows when it is switched on: confetti in the accent colour. */
    static void switchedOn(float x, float y, int accent, float u) {
        int light = GuiStyles.lerp(accent, 0xFFFFFFFF, 0.45f), gold = 0xFFE8BE5A;
        burst(BAR, x, y, new int[]{accent, light, accent, gold, 0xFFFFFFFF}, 16, u, 1);
        ring(x, y, light, 34 * u, 0.42f);
    }

    /** Moves and draws all pieces; once per frame, on top of everything. */
    public static void draw() {
        int f = ImGui.getFrameCount();
        if (f == lastFrame) {
            return;
        }
        lastFrame = f;
        float dt = Math.min(0.05f, Math.max(0.0005f, ImGui.getIO().getDeltaTime()));
        trail(dt);
        if (BITS.isEmpty()) {
            return;
        }
        ImDrawList dl = ImGui.getForegroundDrawList();
        BITS.removeIf(b -> {
            b.age += dt;
            if (b.age >= b.life) {
                return true;
            }
            float slow = (float) Math.exp(-b.drag * dt);
            b.vx *= slow;
            b.vy = b.vy * slow + b.gravity * dt;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            b.angle += b.spin * dt;
            return false;
        });
        for (Bit b : BITS) {
            float t = b.age / b.life, a = t < 0.6f ? 1 : (1 - t) / 0.4f;
            int col = SoftUi.abgr(SoftUi.fade(b.color, a));
            float c = (float) Math.cos(b.angle), s = (float) Math.sin(b.angle);
            switch (b.kind) {
                case RING -> {
                    float e = 1 - (1 - t) * (1 - t) * (1 - t), r = Math.max(1, b.size * e);
                    dl.addCircle(b.x, b.y, r, SoftUi.abgr(SoftUi.fade(b.color, (1 - t) * 0.75f)), 0, Math.max(1, b.size * 0.09f * (1 - t)));
                }
                case BAR -> {
                    // a strip that turns over in the air: its width follows the turn
                    float l = b.size * 0.5f, w = b.size * 0.24f * (0.35f + 0.65f * Math.abs((float) Math.sin(b.angle * 1.7f + b.size)));
                    quad(dl, b.x, b.y, c * l, s * l, -s * w, c * w, col);
                }
                case LEAF -> {
                    float l = b.size * 0.5f, w = l * 0.42f * (0.4f + 0.6f * Math.abs((float) Math.sin(b.angle * 1.3f)));
                    dl.addTriangleFilled(b.x - c * l, b.y - s * l, b.x - s * w, b.y + c * w, b.x + s * w, b.y - c * w, col);
                    dl.addTriangleFilled(b.x + c * l, b.y + s * l, b.x + s * w, b.y - c * w, b.x - s * w, b.y + c * w, col);
                    dl.addLine(b.x - c * l * 1.35f, b.y - s * l * 1.35f, b.x + c * l, b.y + s * l, SoftUi.abgr(SoftUi.fade(0x66000000, a)), Math.max(1, l * 0.1f));
                }
                case SPARK -> {
                    float v = Math.max(1, (float) Math.hypot(b.vx, b.vy)), l = b.size * (1 - t);
                    dl.addLine(b.x, b.y, b.x - b.vx / v * l, b.y - b.vy / v * l, col, Math.max(1, b.size * 0.13f * (1 - t * 0.6f)));
                }
                case STAR -> {
                    float r = b.size * (1 - t * 0.5f), i = r * 0.3f;
                    quad(dl, b.x, b.y, c * r, s * r, -s * i, c * i, col);
                    quad(dl, b.x, b.y, -s * r, c * r, c * i, s * i, col);
                }
                case BUBBLE -> {
                    float r = b.size * (0.6f + 0.4f * Math.min(1, t * 6)) * (t > 0.92f ? 1 + (t - 0.92f) * 5 : 1);
                    float wx = b.x + (float) Math.sin(b.age * 5 + b.angle) * b.size * 0.35f;
                    dl.addCircleFilled(wx, b.y, r, SoftUi.abgr(SoftUi.fade(b.color, a * 0.16f)), 20);
                    dl.addCircle(wx, b.y, r, SoftUi.abgr(SoftUi.fade(b.color, a * 0.8f)), 20, Math.max(1, b.size * 0.1f));
                    dl.addCircleFilled(wx - r * 0.35f, b.y - r * 0.38f, r * 0.2f, SoftUi.abgr(SoftUi.fade(0xFFFFFFFF, a * 0.9f)), 8);
                }
                default -> dl.addCircleFilled(b.x, b.y, b.size * (1 - t * 0.5f), col, 10);
            }
        }
    }

    // ---- light behind the cursor ----

    private static final int POINTS = 22;
    /** Entry 0: how many points are in use; then x and y of each, newest first. */
    private static final float[] TRAIL = new float[1 + POINTS * 2];
    private static float trailTime;
    private static int trailColor;

    /** The last places of the mouse as a line that gets thinner; every point runs after the one before it. */
    private static void trail(float dt) {
        int color = ClickEffectsModule.trail();
        if (color != 0) {
            trailColor = color;
        }
        net.minecraft.class_310 mc = net.minecraft.class_310.method_1551();
        if (color == 0 && TRAIL[0] == 0) {
            return;
        }
        net.minecraft.class_1041 w = mc.method_22683();
        float k = w.method_4489() / (float) Math.max(1, w.method_4480()), x = (float) mc.field_1729.method_1603() * k, y = (float) mc.field_1729.method_1604() * k;
        if (TRAIL[0] == 0) {
            for (int i = 0; i < POINTS; i++) {
                TRAIL[1 + i * 2] = x;
                TRAIL[2 + i * 2] = y;
            }
        }
        trailTime = color == 0 ? trailTime - dt * 6 : Math.min(1, trailTime + dt * 6);
        TRAIL[0] = trailTime > 0 ? 1 : 0;
        if (trailTime <= 0) {
            return;
        }
        for (int i = 0; i < POINTS; i++) {
            float tx = i == 0 ? x : TRAIL[i * 2 - 1], ty = i == 0 ? y : TRAIL[i * 2], e = i == 0 ? 1 : 1 - (float) Math.exp(-dt * 62);
            TRAIL[1 + i * 2] += (tx - TRAIL[1 + i * 2]) * e;
            TRAIL[2 + i * 2] += (ty - TRAIL[2 + i * 2]) * e;
        }
        ImDrawList dl = ImGui.getForegroundDrawList();
        float u = Glass.unit() * ClickEffectsModule.trailSize();
        for (int i = 1; i < POINTS; i++) {
            float t = 1 - i / (float) POINTS;
            dl.addLine(TRAIL[i * 2 - 1], TRAIL[i * 2], TRAIL[1 + i * 2], TRAIL[2 + i * 2], SoftUi.abgr(SoftUi.fade(trailColor, t * t * 0.75f * trailTime)), Math.max(1, 7 * u * t));
        }
    }

    /** Diamond or strip around a point from its two half axes. */
    private static void quad(ImDrawList dl, float x, float y, float ax, float ay, float bx, float by, int col) {
        if (Math.abs(ax * by - ay * bx) < 0.2f) {
            return;
        }
        if (Math.abs(ax) + Math.abs(ay) > 2.2f * (Math.abs(bx) + Math.abs(by)) || Math.abs(bx) + Math.abs(by) < 2) {
            dl.addQuadFilled(x - ax - bx, y - ay - by, x + ax - bx, y + ay - by, x + ax + bx, y + ay + by, x - ax + bx, y - ay + by, col);
        } else {
            dl.addQuadFilled(x - ax, y - ay, x - bx, y - by, x + ax, y + ay, x + bx, y + by, col);
        }
    }
}
