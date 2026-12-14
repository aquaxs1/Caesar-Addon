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
public final class EmotesModule extends ClientModule {
    static final String[] EMOTES = {"Wave", "Clap", "Dance", "Cheer", "Salute", "Bow", "Facepalm", "Zombie"};
    private static final float[] LENGTH = {3.0f, 3.0f, 5.0f, 3.0f, 2.5f, 2.5f, 2.5f, 3.0f};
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
        super("emotes", "Emotes", "Wave, clap, dance and more with your own player. Hold the Wheel Key to pick one, or let Auto Emotes play one after a kill, a totem pop or when you join. Only you see them.", ModuleCategory.VISUALS);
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
            if (t > LENGTH[this.playing] || mc.field_1724 == null || (moving && t > 0.4f && this.playing != 2)) {
                this.stop();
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
        int r = Math.min(sw, sh) / 4;
        g.method_25294(0, 0, sw, sh, 0x50000000);
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + i * 2 * Math.PI / n;
            int x = sw / 2 + (int) Math.round(Math.cos(a) * r), y = sh / 2 + (int) Math.round(Math.sin(a) * r);
            int w = 30 + mc.field_1772.method_1727(EMOTES[i]) / 2, h = 12;
            boolean sel = i == this.hovered;
            g.method_25294(x - w, y - h, x + w, y + h, sel ? 0xE0C83A40 : 0xC0141012);
            g.method_73198(x - w, y - h, w * 2, h * 2, sel ? 0xFFFFD27A : 0x40FFFFFF);
            g.method_25300(mc.field_1772, EMOTES[i], x, y - 4, 0xFFFFFFFF);
        }
        g.method_25300(mc.field_1772, "Emotes", sw / 2, sh / 2 - 4, 0xFFE6B84A);
    }

    // ---- poses (EmotePoseMixin) ----

    /** Called after the player model has posed itself; bends the parts for the running emote on your own player. */
    public static void pose(class_591 model, class_10055 state) {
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
            default -> {
            }
        }
    }

    private static void set(class_630 part, float b, float pitch, float yaw, float roll) {
        part.field_3654 += (pitch - part.field_3654) * b;
        part.field_3675 += (yaw - part.field_3675) * b;
        part.field_3674 += (roll - part.field_3674) * b;
    }
}
