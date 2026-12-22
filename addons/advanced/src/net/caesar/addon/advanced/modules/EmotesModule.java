package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.KeyInputEvent;
import net.anubis.client.event.impl.PacketReceiveEvent;
import net.anubis.client.event.impl.PlayerAttackEntityEvent;
import net.anubis.client.event.impl.Render2DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.KeySetting;
import net.anubis.client.module.setting.ModeSetting;
import net.minecraft.class_10055;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_2663;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_5498;
import net.minecraft.class_591;
import net.minecraft.class_630;
import org.lwjgl.glfw.GLFW;

/**
 * Emotes: your player waves, claps, dances and more. Hold the wheel key to pick one with the mouse, play one from the
 * settings, or let Auto Emotes play one after a kill, a totem pop or when you join. Only you see it (it is drawn on
 * your own model, nothing is sent to the server). The poses are Caesar's own.
 */
public final class EmotesModule extends ClientModule implements net.anubis.client.module.HudOverlayProvider {
    static final String[] EMOTES = {"Wave", "Clap", "Dance", "Cheer", "Salute", "Bow", "Facepalm", "Zombie",
        "Backflip", "Headspin", "Sit", "Meditate", "Push-Ups", "Dab", "Robot", "Floss", "Lasso", "Money Rain"};
    private static final float[] LENGTH = {3.0f, 3.0f, 5.0f, 3.0f, 2.5f, 2.5f, 2.5f, 3.0f, 2.4f, 4.5f, 60.0f, 60.0f, 6.0f, 2.2f, 5.0f, 5.0f, 4.0f, 5.0f};
    /** The first emotes sit in the inner ring of the wheel, the rest in the outer one. */
    private static final int INNER = 8;
    private static volatile EmotesModule instance;

    private final KeySetting wheelKey = this.addSetting("wheel-key", new KeySetting("Wheel Key", GLFW.GLFW_KEY_G));
    private final ModeSetting pick = this.addSetting("emote", new ModeSetting("Emote", "Wave", EMOTES));
    private final ActionSetting play = this.addSetting("play", new ActionSetting("Play Emote", () -> this.start(this.pick.get())));
    private final BooleanSetting thirdPerson = this.addSetting("third-person", new BooleanSetting("Switch To Third Person", true));
    private final ModeSetting onKill = this.addSetting("on-kill", new ModeSetting("Auto On Kill", "Dance", withOff()));
    private final ModeSetting onPop = this.addSetting("on-pop", new ModeSetting("Auto On Totem Pop", "Off", withOff()));
    private final ModeSetting onJoin = this.addSetting("on-join", new ModeSetting("Auto On Join", "Wave", withOff()));

    private int playing = -1;
    private long startedAt;
    private class_5498 viewBefore;
    private boolean wheelOpen;
    private int hovered = -1;
    private class_1297 lastTarget;
    private long lastHitAt;
    private boolean inWorld;
    private long joinedAt;

    public EmotesModule() {
        super("emotes", "Emotes", "Wave, clap, dance and more with your own player. Hold the Wheel Key to pick one, or let Auto Emotes play one after a kill, a totem pop or when you join. Moving or sneaking ends an emote. Only you see them.", ModuleCategory.VISUALS);
        instance = this;
    }

    private static String[] withOff() {
        String[] out = new String[EMOTES.length + 1];
        out[0] = "Off";
        System.arraycopy(EMOTES, 0, out, 1, EMOTES.length);
        return out;
    }

    @Override
    protected void onDisable() {
        this.stop();
        this.closeWheel(false);
    }

    // ---- playing ----

    private void start(String name) {
        int idx = -1;
        for (int i = 0; i < EMOTES.length; i++) {
            if (EMOTES[i].equals(name)) {
                idx = i;
            }
        }
        class_310 mc = class_310.method_1551();
        if (idx < 0 || mc.field_1724 == null || !this.isEnabled()) {
            return;
        }
        if (this.playing < 0 && this.thirdPerson.get() && mc.field_1690.method_31044() == class_5498.field_26664) {
            this.viewBefore = mc.field_1690.method_31044();
            mc.field_1690.method_31043(class_5498.field_26665);
        }
        this.playing = idx;
        this.startedAt = System.currentTimeMillis();
    }

    private void stop() {
        if (this.playing < 0) {
            return;
        }
        this.playing = -1;
        class_310 mc = class_310.method_1551();
        if (this.viewBefore != null) {
            mc.field_1690.method_31043(this.viewBefore);
            this.viewBefore = null;
        }
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        if (this.playing >= 0) {
            float t = (System.currentTimeMillis() - this.startedAt) / 1000.0f;
            boolean moving = mc.field_1724 != null && mc.field_1724.method_18798().method_37268() > 0.01;
            if (t > LENGTH[this.playing] || mc.field_1724 == null || (moving && t > 0.4f && this.playing != 2) || t > 0.4f && mc.field_1724.method_5715()) {
                this.stop();
            } else {
                this.particles(mc, t);
            }
        }
        // auto: join
        boolean world = mc.field_1687 != null && mc.field_1724 != null;
        if (world && !this.inWorld) {
            this.joinedAt = System.currentTimeMillis();
        }
        this.inWorld = world;
        if (this.joinedAt > 0 && System.currentTimeMillis() - this.joinedAt > 2500) {
            this.joinedAt = 0;
            this.auto(this.onJoin);
        }
        // auto: kill (a player you hit in the last 4 s died)
        if (this.lastTarget != null) {
            if (System.currentTimeMillis() - this.lastHitAt > 4000) {
                this.lastTarget = null;
            } else if (this.lastTarget instanceof class_1657 p && (p.method_29504() || p.method_6032() <= 0.0f)) {
                this.lastTarget = null;
                this.auto(this.onKill);
            }
        }
    }

    /** Small effects that belong to an emote (client side only). */
    private void particles(class_310 mc, float t) {
        if (mc.field_1687 == null || mc.field_1724 == null) {
            return;
        }
        double x = mc.field_1724.method_23317(), y = mc.field_1724.method_23318(), z = mc.field_1724.method_23321();
        double r = Math.random() * Math.PI * 2;
        if (this.playing == 17) { // money rain: emeralds and gold fly up and fall down
            for (int i = 0; i < 2; i++) {
                net.minecraft.class_1799 item = new net.minecraft.class_1799(Math.random() < 0.7 ? net.minecraft.class_1802.field_8687 : net.minecraft.class_1802.field_8397);
                r = Math.random() * Math.PI * 2;
                mc.field_1687.method_8406(new net.minecraft.class_2392(net.minecraft.class_2398.field_11218, item), x + Math.cos(r) * 0.4, y + 2.1, z + Math.sin(r) * 0.4,
                    Math.cos(r) * 0.12, 0.25 + Math.random() * 0.15, Math.sin(r) * 0.12);
            }
        } else if (this.playing == 11 && Math.random() < 0.35) { // meditate: slow lights around you
            mc.field_1687.method_8406(net.minecraft.class_2398.field_11207, x + Math.cos(r) * 0.9, y + 0.2 + Math.random(), z + Math.sin(r) * 0.9, 0.0, 0.02, 0.0);
        } else if (this.playing == 2 && Math.random() < 0.15) { // dance: notes
            mc.field_1687.method_8406(net.minecraft.class_2398.field_11224, x + Math.cos(r) * 0.6, y + 2.0, z + Math.sin(r) * 0.6, Math.random(), 0.0, 0.0);
        }
    }

    private void auto(ModeSetting which) {
        if (!"Off".equals(which.get())) {
            this.start(which.get());
        }
    }

    @EventHandler
    public void onAttack(PlayerAttackEntityEvent event) {
        this.lastTarget = event.target;
        this.lastHitAt = System.currentTimeMillis();
    }

    @EventHandler
    public void onPacket(PacketReceiveEvent event) {
        if (event.packet instanceof class_2663 status && status.method_11470() == 35) {
            class_310 mc = class_310.method_1551();
            mc.execute(() -> {
                if (mc.field_1687 != null && mc.field_1724 != null && status.method_11469(mc.field_1687) == mc.field_1724) {
                    this.auto(this.onPop);
                }
            });
        }
    }

    // ---- wheel ----

    @EventHandler
    public void onKey(KeyInputEvent event) {
        class_310 mc = class_310.method_1551();
        if (event.key != this.wheelKey.value() || event.key <= 0) {
            return;
        }
        if (event.action == GLFW.GLFW_PRESS && mc.field_1755 == null && mc.field_1724 != null && !this.wheelOpen) {
            this.wheelOpen = true;
            this.hovered = -1;
            mc.field_1729.method_1610();
        } else if (event.action == GLFW.GLFW_RELEASE && this.wheelOpen) {
            this.closeWheel(true);
        }
    }

    private void closeWheel(boolean pickHovered) {
        if (!this.wheelOpen) {
            return;
        }
        this.wheelOpen = false;
        class_310 mc = class_310.method_1551();
        if (mc.field_1755 == null) {
            mc.field_1729.method_1612();
        }
        if (pickHovered && this.hovered >= 0) {
            this.start(EMOTES[this.hovered]);
        }
    }

    private long overlayFrame;
    private final float[] grow = new float[EMOTES.length];

    @Override
    public boolean isHudOverlayEnabled() {
        return this.wheelOpen;
    }

    /** The wheel in the style of a weapon wheel: a ring of segments, the hovered one lit and pushed out. */
    @Override
    public void renderHudOverlay(imgui.ImDrawList dl, float sw, float sh) {
        class_310 mc = class_310.method_1551();
        if (!this.wheelOpen || mc.field_1755 != null) {
            return;
        }
        this.overlayFrame = System.nanoTime();
        double[] px = new double[1], py = new double[1];
        GLFW.glfwGetCursorPos(mc.method_22683().method_4490(), px, py);
        float k = sw / Math.max(1, mc.method_22683().method_4480());
        float cx = sw / 2, cy = sh / 2;
        float mx = (float) px[0] * k - cx, my = (float) py[0] * k - cy;
        float u = Math.max(0.75f, sh / 720.0f);
        float inner = 62 * u, split = 158 * u, outer = 262 * u;
        double md = Math.hypot(mx, my), ma = Math.atan2(my, mx);
        this.hovered = md < inner * 0.45f ? -1 : md < split + 4 * u ? segment(ma, INNER) : INNER + segment(ma, EMOTES.length - INNER);
        dl.addRectFilled(0, 0, sw, sh, 0x66000000);
        dl.addCircleFilled(cx, cy, outer + 22 * u, 0x40000000, 72);
        this.ring(dl, cx, cy, 0, INNER, inner, split, u);
        this.ring(dl, cx, cy, INNER, EMOTES.length, split + 8 * u, outer, u);
        dl.addCircleFilled(cx, cy, inner - 8 * u, 0xE0100C0D, 48);
        dl.addCircle(cx, cy, inner - 8 * u, 0x50FFFFFF, 48, 1.0f);
        String title = this.hovered >= 0 ? EMOTES[this.hovered] : "Emotes";
        String hint = this.hovered >= 0 ? "Release to play" : "Move the mouse";
        float tw = imgui.ImGui.calcTextSizeX(title), hw = imgui.ImGui.calcTextSizeX(hint), fh = imgui.ImGui.getFontSize();
        dl.addText(cx - tw / 2, cy - fh, 0xFFFFFFFF, title);
        dl.addText(cx - hw / 2, cy + 2 * u, 0xFF9C9494, hint);
    }

    private static int segment(double angle, int n) {
        double a = angle + Math.PI / 2 + Math.PI / n;
        return Math.min(n - 1, (int) Math.floor((a % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI) / (2 * Math.PI / n)));
    }

    /** One ring of the wheel with the emotes from (inclusive) to (exclusive). */
    private void ring(imgui.ImDrawList dl, float cx, float cy, int from, int to, float inner, float outer, float u) {
        int n = to - from, accent = net.anubis.client.gui.GuiPalette.accent() | 0xFF000000;
        float dt = Math.min(0.1f, imgui.ImGui.getIO().getDeltaTime()), gap = 2.6f * u;
        for (int i = from; i < to; i++) {
            boolean sel = i == this.hovered;
            this.grow[i] += ((sel ? 1.0f : 0.0f) - this.grow[i]) * Math.min(1.0f, dt * 14.0f);
            float g = this.grow[i], ro = outer + 6 * u * g;
            float lo = (float) (-Math.PI / 2 + (i - from - 0.5) * 2 * Math.PI / n), hi = (float) (-Math.PI / 2 + (i - from + 0.5) * 2 * Math.PI / n);
            // the gap between two segments has the same width at both ends
            float o0 = lo + gap / ro, o1 = hi - gap / ro, i0 = lo + gap / inner, i1 = hi - gap / inner;
            float mid = (lo + hi) / 2, push = 4 * u * g, ox = (float) Math.cos(mid) * push, oy = (float) Math.sin(mid) * push;
            int fill = GuiStyles.lerp(0xD0181414, GuiStyles.lerp(0xD0181414, accent & 0xE0FFFFFF, 0.85f), g);
            int steps = 16;
            for (int j = 0; j < steps; j++) {
                float p = j / (float) steps, q = (j + 1) / (float) steps;
                float b0 = o0 + (o1 - o0) * p, b1 = o0 + (o1 - o0) * q, d0 = i0 + (i1 - i0) * p, d1 = i0 + (i1 - i0) * q;
                dl.addQuadFilled(cx + ox + (float) Math.cos(b0) * ro, cy + oy + (float) Math.sin(b0) * ro, cx + ox + (float) Math.cos(b1) * ro, cy + oy + (float) Math.sin(b1) * ro,
                    cx + ox + (float) Math.cos(d1) * inner, cy + oy + (float) Math.sin(d1) * inner, cx + ox + (float) Math.cos(d0) * inner, cy + oy + (float) Math.sin(d0) * inner, fill);
            }
            dl.pathClear();
            dl.pathArcTo(cx + ox, cy + oy, ro, o0, o1, 24);
            dl.pathArcTo(cx + ox, cy + oy, inner, i1, i0, 12);
            dl.pathStroke(sel ? 0xFFFFFFFF : 0x40FFFFFF, imgui.flag.ImDrawFlags.Closed, sel ? 2.0f * u : 1.0f);
            float lr = (inner + ro) / 2, lx = cx + ox + (float) Math.cos(mid) * lr, ly = cy + oy + (float) Math.sin(mid) * lr;
            icon(dl, i, lx, ly - 8 * u, 10 * u, sel ? 0xFFFFFFFF : 0xFFCFC8C8);
            float tw = imgui.ImGui.calcTextSizeX(EMOTES[i]);
            dl.addText(lx - tw / 2, ly + 7 * u, sel ? 0xFFFFFFFF : 0xFFB8B0B0, EMOTES[i]);
        }
    }

    /** Small line icons for the emotes. */
    private static void icon(imgui.ImDrawList dl, int i, float x, float y, float r, int c) {
        float t = Math.max(1.2f, r * 0.18f);
        switch (i) {
            case 0 -> { // wave: raised hand
                dl.addRect(x - r * 0.45f, y - r * 0.1f, x + r * 0.45f, y + r * 0.8f, c, r * 0.2f, 0, t);
                for (int f = 0; f < 4; f++) {
                    float fx = x - r * 0.36f + f * r * 0.24f;
                    dl.addLine(fx, y - r * 0.1f, fx, y - r * 0.85f + (f == 0 || f == 3 ? r * 0.25f : 0), c, t);
                }
            }
            case 1 -> { // clap: two palms
                dl.addLine(x - r * 0.25f, y + r * 0.8f, x - r * 0.05f, y - r * 0.8f, c, t * 1.4f);
                dl.addLine(x + r * 0.25f, y + r * 0.8f, x + r * 0.05f, y - r * 0.8f, c, t * 1.4f);
                dl.addLine(x - r * 0.75f, y - r * 0.6f, x - r * 0.45f, y - r * 0.4f, c, t);
                dl.addLine(x + r * 0.75f, y - r * 0.6f, x + r * 0.45f, y - r * 0.4f, c, t);
            }
            case 2 -> { // dance: music note
                dl.addCircleFilled(x - r * 0.35f, y + r * 0.55f, r * 0.3f, c, 12);
                dl.addLine(x - r * 0.08f, y + r * 0.55f, x - r * 0.08f, y - r * 0.8f, c, t);
                dl.addLine(x - r * 0.08f, y - r * 0.8f, x + r * 0.6f, y - r * 0.5f, c, t);
            }
            case 3 -> { // cheer: star
                for (int k = 0; k < 5; k++) {
                    double a = -Math.PI / 2 + k * 2 * Math.PI / 5, b = a + 2 * Math.PI * 2 / 5;
                    dl.addLine(x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r, x + (float) Math.cos(b) * r, y + (float) Math.sin(b) * r, c, t);
                }
            }
            case 4 -> { // salute: flag
                dl.addLine(x - r * 0.5f, y + r * 0.9f, x - r * 0.5f, y - r * 0.9f, c, t);
                dl.addTriangleFilled(x - r * 0.5f, y - r * 0.9f, x + r * 0.7f, y - r * 0.5f, x - r * 0.5f, y - r * 0.1f, c);
            }
            case 5 -> { // bow: arc
                dl.addBezierCubic(x - r * 0.8f, y + r * 0.6f, x - r * 0.4f, y - r * 0.9f, x + r * 0.4f, y - r * 0.9f, x + r * 0.8f, y + r * 0.6f, c, t);
                dl.addCircleFilled(x + r * 0.8f, y + r * 0.6f, r * 0.18f, c, 10);
            }
            case 6 -> { // facepalm: face + hand
                dl.addCircle(x, y, r * 0.75f, c, 20, t);
                dl.addRectFilled(x - r * 0.55f, y - r * 0.35f, x + r * 0.55f, y + r * 0.05f, c, r * 0.15f);
            }
            case 8, 9, 10, 11, 12, 13, 14, 15, 16, 17 -> figure(dl, i - 8, x, y, r * 1.15f, c, t);
            default -> { // zombie: outstretched arms
                dl.addCircle(x - r * 0.45f, y - r * 0.45f, r * 0.3f, c, 12, t);
                dl.addLine(x - r * 0.45f, y - r * 0.15f, x - r * 0.45f, y + r * 0.9f, c, t);
                dl.addLine(x - r * 0.45f, y + r * 0.1f, x + r * 0.9f, y + r * 0.1f, c, t);
                dl.addLine(x - r * 0.45f, y + r * 0.35f, x + r * 0.9f, y + r * 0.35f, c, t);
            }
        }
    }

    /** Stick figures of the outer ring: head x, y, then line segments (x1, y1, x2, y2), all in units of r. */
    private static final float[][] FIGURES = {
        {-0.1f, 0.75f, -0.05f, 0.45f, 0.1f, -0.3f, -0.05f, 0.3f, -0.6f, 0.6f, 0.1f, -0.3f, 0.6f, -0.6f, 0.1f, -0.3f, 0.7f, -0.15f}, // backflip: upside down
        {0.0f, 0.75f, 0.0f, 0.45f, 0.0f, -0.2f, 0.0f, -0.2f, -0.7f, -0.7f, 0.0f, -0.2f, 0.7f, -0.7f, -0.45f, 0.9f, 0.0f, 0.4f}, // headspin
        {-0.35f, -0.7f, -0.35f, -0.4f, -0.35f, 0.4f, -0.35f, 0.4f, 0.4f, 0.4f, 0.4f, 0.4f, 0.4f, 0.95f, -0.35f, -0.1f, 0.15f, 0.2f}, // sit
        {0.0f, -0.7f, 0.0f, -0.4f, 0.0f, 0.35f, 0.0f, 0.35f, -0.75f, 0.7f, 0.0f, 0.35f, 0.75f, 0.7f, 0.0f, -0.2f, -0.6f, 0.35f, 0.0f, -0.2f, 0.6f, 0.35f}, // meditate
        {0.8f, -0.1f, 0.5f, 0.05f, -0.9f, 0.6f, 0.4f, 0.1f, 0.4f, 0.75f, -0.9f, 0.6f, -0.9f, 0.8f}, // push-ups
        {-0.1f, -0.55f, 0.0f, -0.3f, 0.0f, 0.3f, 0.0f, 0.3f, -0.35f, 0.95f, 0.0f, 0.3f, 0.35f, 0.95f, 0.0f, -0.2f, 0.85f, -0.75f, 0.0f, -0.2f, -0.55f, -0.65f}, // dab
        {0.0f, -0.7f, 0.0f, -0.4f, 0.0f, 0.35f, 0.0f, 0.35f, -0.25f, 0.95f, 0.0f, 0.35f, 0.25f, 0.95f, -0.5f, -0.25f, 0.5f, -0.25f, 0.5f, -0.25f, 0.5f, -0.75f, -0.5f, -0.25f, -0.5f, 0.25f}, // robot
        {0.0f, -0.7f, 0.0f, -0.4f, 0.1f, 0.3f, 0.1f, 0.3f, -0.25f, 0.95f, 0.1f, 0.3f, 0.35f, 0.95f, 0.0f, -0.25f, -0.7f, 0.2f, 0.0f, -0.1f, -0.65f, 0.4f}, // floss
        {0.0f, -0.3f, 0.0f, 0.0f, 0.0f, 0.5f, 0.0f, 0.5f, -0.3f, 1.0f, 0.0f, 0.5f, 0.3f, 1.0f, 0.0f, 0.1f, 0.4f, -0.5f, -0.3f, -0.8f, 0.9f, -0.8f, -0.3f, -0.8f, 0.4f, -0.5f, 0.9f, -0.8f, 0.4f, -0.5f}, // lasso
        {0.0f, -0.35f, 0.0f, -0.05f, 0.0f, 0.5f, 0.0f, 0.5f, -0.3f, 1.0f, 0.0f, 0.5f, 0.3f, 1.0f, 0.0f, 0.05f, -0.6f, -0.45f, 0.0f, 0.05f, 0.6f, -0.45f, -0.75f, -0.8f, -0.45f, -0.8f, 0.45f, -0.8f, 0.75f, -0.8f, -0.15f, -0.95f, 0.15f, -0.95f}}; // money rain

    private static void figure(imgui.ImDrawList dl, int i, float x, float y, float r, int c, float t) {
        float[] f = FIGURES[i];
        dl.addCircleFilled(x + f[0] * r, y + f[1] * r, r * 0.24f, c, 14);
        for (int k = 2; k + 3 < f.length; k += 4) {
            dl.addLine(x + f[k] * r, y + f[k + 1] * r, x + f[k + 2] * r, y + f[k + 3] * r, c, t);
        }
    }

    @EventHandler
    public void onRender(Render2DEvent event) {
        if (!this.wheelOpen) {
            return;
        }
        class_310 mc = class_310.method_1551();
        if (mc.field_1755 != null) {
            this.closeWheel(false);
            return;
        }
        if (System.nanoTime() - this.overlayFrame < 200_000_000L) {
            return; // the HUD draws the wheel
        }
        class_332 g = event.graphics;
        int sw = mc.method_22683().method_4486(), sh = mc.method_22683().method_4502();
        double[] cx = new double[1], cy = new double[1];
        GLFW.glfwGetCursorPos(mc.method_22683().method_4490(), cx, cy);
        double scale = (double) sw / Math.max(1, mc.method_22683().method_4480());
        double mx = cx[0] * scale - sw / 2.0, my = cy[0] * scale - sh / 2.0;
        int n = EMOTES.length;
        this.hovered = -1;
        if (mx * mx + my * my > 18 * 18) {
            double a = Math.atan2(my, mx) + Math.PI / 2 + Math.PI / n;
            this.hovered = (int) Math.floor(((a % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI)) / (2 * Math.PI / n));
        }
        int r = (int) (Math.min(sw, sh) / 2.5);
        g.method_25294(0, 0, sw, sh, 0x50000000);
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + i * 2 * Math.PI / n;
            int x = sw / 2 + (int) Math.round(Math.cos(a) * r), y = sh / 2 + (int) Math.round(Math.sin(a) * r);
            int w = 6 + mc.field_1772.method_1727(EMOTES[i]) / 2, h = 8;
            boolean sel = i == this.hovered;
            g.method_25294(x - w, y - h, x + w, y + h, sel ? 0xE0C83A40 : 0xC0141012);
            g.method_73198(x - w, y - h, w * 2, h * 2, sel ? 0xFFFFD27A : 0x40FFFFFF);
            g.method_25300(mc.field_1772, EMOTES[i], x, y - 4, 0xFFFFFFFF);
        }
        g.method_25300(mc.field_1772, "Emotes", sw / 2, sh / 2 - 4, 0xFFE6B84A);
    }

    // ---- poses (EmotePoseMixin) ----

    /** Called after the player model has posed itself; bends the parts for the running emote on your own player. */
    public static void pose(net.minecraft.class_572<?> model, class_10055 state) {
        EmotesModule m = instance;
        if (m == null || m.playing < 0) {
            return;
        }
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || state.field_53528 != mc.field_1724.method_5628()) {
            return;
        }
        float t = (System.currentTimeMillis() - m.startedAt) / 1000.0f, len = LENGTH[m.playing];
        float b = Math.min(1.0f, Math.min(t / 0.25f, (len - t) / 0.25f));
        b = Math.max(0.0f, b * b * (3 - 2 * b));
        float s = (float) Math.sin(t * Math.PI * 2 * 1.6), s2 = (float) Math.sin(t * Math.PI * 2 * 0.8);
        class_630 ra = model.field_3401, la = model.field_27433, head = model.field_3398, body = model.field_3391, rl = model.field_3392, ll = model.field_3397;
        switch (m.playing) {
            case 0 -> { // wave
                set(ra, b, -2.7f, 0.0f, 0.25f + 0.35f * s);
            }
            case 1 -> { // clap
                float open = 0.45f + 0.35f * Math.abs(s);
                set(ra, b, -1.25f, -open + 0.15f, 0.0f);
                set(la, b, -1.25f, open - 0.15f, 0.0f);
            }
            case 2 -> { // dance
                set(ra, b, -2.4f + 1.4f * (0.5f + 0.5f * s), 0.0f, 0.4f);
                set(la, b, -2.4f + 1.4f * (0.5f - 0.5f * s), 0.0f, -0.4f);
                set(body, b, 0.0f, 0.35f * s2, 0.0f);
                set(head, b, head.field_3654, 0.35f * s2, 0.12f * s);
                set(rl, b, 0.35f * s, 0.0f, 0.05f);
                set(ll, b, -0.35f * s, 0.0f, -0.05f);
            }
            case 3 -> { // cheer
                float jump = 0.15f * Math.abs(s);
                set(ra, b, -2.9f, 0.0f, 0.35f + jump);
                set(la, b, -2.9f, 0.0f, -0.35f - jump);
                set(head, b, -0.3f, head.field_3675, 0.0f);
            }
            case 4 -> { // salute
                set(ra, b, -2.1f, -0.55f, 0.0f);
            }
            case 5 -> { // bow
                float d = Math.min(1.0f, t / 0.6f) * (t > len - 0.6f ? Math.max(0.0f, (len - t) / 0.6f) : 1.0f);
                set(head, b, 0.75f * d, 0.0f, 0.0f);
                set(ra, b, 0.3f * d, 0.0f, 0.1f);
                set(la, b, 0.3f * d, 0.0f, -0.1f);
            }
            case 6 -> { // facepalm
                set(ra, b, -2.25f, 0.55f, 0.0f);
                set(head, b, 0.45f, 0.0f, 0.0f);
            }
            case 7 -> { // zombie
                set(ra, b, -1.55f, 0.05f, 0.0f);
                set(la, b, -1.55f, -0.05f, 0.0f);
            }
            case 8 -> { // backflip: arms swing up, knees tuck in the air
                float air = flip(t)[1];
                set(ra, b, air > 0 ? -0.9f : -2.6f * Math.min(1, t / 0.3f), 0.0f, 0.15f);
                set(la, b, air > 0 ? -0.9f : -2.6f * Math.min(1, t / 0.3f), 0.0f, -0.15f);
                set(rl, b, -1.3f * tuck(air), 0.0f, 0.05f);
                set(ll, b, -1.3f * tuck(air), 0.0f, -0.05f);
            }
            case 9 -> { // headspin: legs scissor while the body turns upside down
                set(head, b, 0.0f, 0.0f, 0.0f);
                set(ra, b, -2.6f, 0.0f, 0.75f);
                set(la, b, -2.6f, 0.0f, -0.75f);
                set(rl, b, 0.5f * s, 0.0f, 0.55f + 0.15f * s2);
                set(ll, b, -0.5f * s, 0.0f, -0.55f - 0.15f * s2);
            }
            case 10 -> { // sit
                set(rl, b, -1.45f, 0.18f, 0.0f);
                set(ll, b, -1.45f, -0.18f, 0.0f);
                set(ra, b, 0.45f, 0.0f, 0.22f);
                set(la, b, 0.45f, 0.0f, -0.22f);
            }
            case 11 -> { // meditate: crossed legs, hands on the knees
                set(rl, b, -1.5f, -0.75f, 0.35f);
                set(ll, b, -1.5f, 0.75f, -0.35f);
                set(ra, b, -0.75f, 0.0f, 0.3f);
                set(la, b, -0.75f, 0.0f, -0.3f);
                set(head, b, 0.18f + 0.03f * s2, 0.0f, 0.0f);
            }
            case 12 -> { // push-ups
                float low = pushUp(t);
                set(head, b, -0.5f, 0.0f, 0.0f);
                set(ra, b, -1.45f - 0.35f * low, 0.0f, 0.1f + 0.75f * low);
                set(la, b, -1.45f - 0.35f * low, 0.0f, -0.1f - 0.75f * low);
                set(rl, b, 0.0f, 0.0f, 0.06f);
                set(ll, b, 0.0f, 0.0f, -0.06f);
            }
            case 13 -> { // dab
                float d = Math.min(1.0f, t / 0.22f);
                set(ra, b, -2.0f * d, 0.75f * d, 0.0f);
                set(la, b, -1.9f * d, 0.9f * d, -0.55f * d);
                set(head, b, 0.55f * d, 0.55f * d, 0.0f);
                set(body, b, 0.0f, 0.2f * d, 0.0f);
            }
            case 14 -> { // robot: holds, then snaps to the next pose
                int step = (int) (t / 0.45f);
                float in = Math.min(1.0f, (t % 0.45f) / 0.09f);
                float[] was = ROBOT[Math.max(0, step - 1) % ROBOT.length], now = ROBOT[step % ROBOT.length];
                set(ra, b, was[0] + (now[0] - was[0]) * in, 0.0f, was[1] + (now[1] - was[1]) * in);
                set(la, b, was[2] + (now[2] - was[2]) * in, 0.0f, was[3] + (now[3] - was[3]) * in);
                set(head, b, 0.0f, was[4] + (now[4] - was[4]) * in, 0.0f);
                set(rl, b, 0.0f, 0.0f, 0.04f);
                set(ll, b, 0.0f, 0.0f, -0.04f);
            }
            case 15 -> { // floss: both arms swing to one side, the hips to the other; every fourth swing goes behind
                float side = (float) Math.sin(t * Math.PI * 2 * 1.25), depth = (int) (t * 2.5f) % 4 < 2 ? -0.35f : 0.35f;
                set(ra, b, depth, 0.0f, 0.1f + 0.85f * side);
                set(la, b, -depth, 0.0f, -0.1f + 0.85f * side);
                set(body, b, 0.0f, 0.0f, 0.1f * side);
                set(rl, b, 0.0f, 0.0f, 0.12f * -side + 0.04f);
                set(ll, b, 0.0f, 0.0f, 0.12f * -side - 0.04f);
            }
            case 16 -> { // lasso
                double turn = t * Math.PI * 2 * 1.8;
                set(ra, b, -2.85f + 0.3f * (float) Math.sin(turn), 0.0f, 0.3f * (float) Math.cos(turn));
                set(la, b, -0.2f, 0.0f, -0.75f);
                set(rl, b, 0.18f * s2, 0.0f, 0.12f);
                set(ll, b, -0.18f * s2, 0.0f, -0.12f);
            }
            case 17 -> { // money rain: both hands throw in turn
                float r = 0.5f + 0.5f * s, l = 0.5f - 0.5f * s;
                set(ra, b, -1.3f - 1.4f * r, -0.2f, 0.25f * r);
                set(la, b, -1.3f - 1.4f * l, 0.2f, -0.25f * l);
                set(head, b, -0.35f, 0.2f * s2, 0.0f);
            }
            default -> {
            }
        }
    }

    /** Robot poses: right arm pitch and roll, left arm pitch and roll, head yaw. */
    private static final float[][] ROBOT = {{-1.57f, 0.0f, 0.0f, 0.0f, 0.0f}, {-1.57f, 0.0f, -1.57f, 0.0f, 0.7f}, {0.0f, 1.57f, -1.57f, 0.0f, 0.7f},
        {0.0f, 1.57f, 0.0f, -1.57f, 0.0f}, {-3.0f, 0.0f, 0.0f, -1.57f, -0.7f}, {-3.0f, 0.0f, -3.0f, 0.0f, 0.0f}, {0.0f, 0.0f, -1.57f, 0.0f, -0.7f}};

    /** Two flips one after the other: {turn in radians, height above the ground 0..1}. */
    private static float[] flip(float t) {
        float c = t % 1.2f, p = (c - 0.3f) / 0.7f;
        if (p <= 0 || p >= 1) {
            return new float[] {0, 0};
        }
        float e = p * p * (3 - 2 * p);
        return new float[] {(float) (e * Math.PI * 2), 4 * p * (1 - p)};
    }

    private static float tuck(float air) {
        return Math.min(1.0f, air * 1.4f);
    }

    private static float pushUp(float t) {
        return t < 0.5f ? 0.0f : 0.5f - 0.5f * (float) Math.cos((t - 0.5f) * Math.PI * 2 * 0.8);
    }

    /**
     * Whole-body motion (EmoteBodyMixin), after the game has turned your player: up is y, the feet are at 0 and you
     * look towards -z. Armour, items, cape and wings follow because everything is drawn in this space.
     */
    public static void body(class_10055 state, net.minecraft.class_4587 pose) {
        EmotesModule m = instance;
        class_310 mc = class_310.method_1551();
        if (m == null || m.playing < 8 || mc.field_1724 == null || state.field_53528 != mc.field_1724.method_5628()) {
            return;
        }
        float t = (System.currentTimeMillis() - m.startedAt) / 1000.0f, len = LENGTH[m.playing];
        float b = Math.max(0.0f, Math.min(1.0f, Math.min(t / 0.25f, (len - t) / 0.25f)));
        b = b * b * (3 - 2 * b);
        org.joml.Quaternionf turn = new org.joml.Quaternionf();
        float up = 0.0f, pivot = 0.95f;
        switch (m.playing) {
            case 8 -> {
                float[] f = flip(t);
                up = f[1] * 1.15f;
                turn.rotationX(f[0]);
            }
            case 9 -> {
                float in = Math.min(1.0f, t / 0.5f) * Math.min(1.0f, Math.max(0.0f, (len - t) / 0.5f));
                in = in * in * (3 - 2 * in);
                turn.rotationY((float) (t * Math.PI * 2 * 1.3) * (in > 0.98f ? 1 : in)).rotateX((float) Math.PI * in);
                up = 0.08f * in;
            }
            case 10 -> up = -0.62f * b;
            case 11 -> up = b * (-0.35f + 0.08f * (float) Math.sin(t * 1.6));
            case 12 -> {
                pivot = 0.0f;
                turn.rotationX(-1.36f * b);
                up = b * (0.42f - 0.22f * pushUp(t));
            }
            case 15 -> pose.method_46416(0.05f * b * (float) Math.sin(t * Math.PI * 2 * 1.25), 0.0f, 0.0f);
            default -> {
                return;
            }
        }
        pose.method_46416(0.0f, up + pivot, 0.0f);
        pose.method_22907(turn);
        pose.method_46416(0.0f, -pivot, 0.0f);
    }

    private static void set(class_630 part, float b, float pitch, float yaw, float roll) {
        part.field_3654 += (pitch - part.field_3654) * b;
        part.field_3675 += (yaw - part.field_3675) * b;
        part.field_3674 += (roll - part.field_3674) * b;
    }
}
