package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.impl.render.FreelookModule;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_5498;

/**
 * Freelook Animations: the camera glides smoothly out of your head when Freelook turns on and back when it turns off,
 * and the mouse wheel zooms the Freelook camera in and out. Works on top of the normal Freelook module.
 * Ported from the Freelook module of SoberClient by Violet (GPL-3.0).
 */
public final class FreelookAnimModule extends ClientModule {
    private static final double HEAD = 0.7;
    private static final double VANILLA = 4.0;
    private static volatile FreelookAnimModule instance;

    private final NumberSetting distance = this.addSetting("distance", new NumberSetting("Distance", 4.0f, 1.0f, 30.0f).step(0.5f));
    private final BooleanSetting scrollZoom = this.addSetting("scroll-zoom", new BooleanSetting("Scroll Zoom", true));
    private final NumberSetting smoothness = this.addSetting("smoothness", new NumberSetting("Smoothness", 6.0f, 0.0f, 10.0f).step(1.0f));
    private final NumberSetting enterTime = this.addSetting("enter-ms", new NumberSetting("Glide Out (ms)", 280.0f, 80.0f, 1000.0f).step(10.0f));
    private final NumberSetting exitTime = this.addSetting("exit-ms", new NumberSetting("Glide Back (ms)", 220.0f, 80.0f, 1000.0f).step(10.0f));

    private boolean wasOn, animating, exiting;
    private class_5498 lastView = class_5498.field_26664;
    private long enterAt, exitAt, lastFrame;
    private double enterFrom, exitFrom, shown = VANILLA;
    private float camYaw, camPitch, exitYaw, exitPitch;

    public FreelookAnimModule() {
        super("freelook-animations", "Freelook Animations", "The Freelook camera glides out of your head and back, and the mouse wheel zooms it.", ModuleCategory.VISUALS);
        instance = this;
    }

    private static FreelookModule freelook() {
        return ModuleRegistry.get(FreelookModule.class);
    }

    /** Camera update start: notices Freelook turning on or off. */
    public static void frame() {
        FreelookAnimModule m = instance;
        if (m == null) {
            return;
        }
        class_310 mc = class_310.method_1551();
        FreelookModule fl = freelook();
        boolean on = fl != null && fl.isEnabled() && mc.field_1724 != null;
        if (!m.isEnabled() || mc.field_1724 == null) {
            if (m.exiting) {
                m.finishExit();
            }
            m.animating = false;
            m.wasOn = on;
            if (!on) {
                m.lastView = mc.field_1690.method_31044();
            }
            return;
        }
        class_5498 view = mc.field_1690.method_31044();
        if (on && !m.wasOn) {
            // Freelook only moves the camera out when it switched to third person (its "Toggle Perspective" option).
            m.animating = view == class_5498.field_26665 || m.exiting;
            if (m.animating) {
                m.enterFrom = m.exiting ? m.shown : (m.lastView == class_5498.field_26664 ? 0.0 : VANILLA);
                m.exiting = false;
                m.enterAt = System.nanoTime();
                m.shown = m.enterFrom;
                m.lastFrame = 0;
                if (m.enterFrom < HEAD) {
                    mc.field_1690.method_31043(class_5498.field_26664);
                }
            }
        } else if (!on && m.wasOn) {
            if (m.animating && view == m.lastView) {
                m.exiting = true;
                m.exitAt = System.nanoTime();
                m.exitFrom = m.shown;
                m.exitYaw = m.camYaw;
                m.exitPitch = m.camPitch;
                mc.field_1690.method_31043(class_5498.field_26665);
            }
            m.animating = false;
        }
        if (on) {
            m.camYaw = fl.cameraYaw();
            m.camPitch = fl.cameraPitch();
        } else if (!m.exiting) {
            m.lastView = view;
        }
        m.wasOn = on;
    }

    private void finishExit() {
        this.exiting = false;
        class_310.method_1551().field_1690.method_31043(this.lastView);
    }

    private static double easeOut(double t) {
        double f = 1.0 - Math.max(0.0, Math.min(1.0, t));
        return 1.0 - f * f * f;
    }

    private static double easeInOut(double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        return t < 0.5 ? 4.0 * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 3.0) / 2.0;
    }

    private double exitProgress() {
        return easeInOut((System.nanoTime() - this.exitAt) / 1.0e6 / this.exitTime.get());
    }

    /** Camera distance for third person: original is Minecraft's own distance (4 blocks times the player scale). */
    public static float distance(float original) {
        FreelookAnimModule m = instance;
        if (m == null || !m.isEnabled() || !m.animating && !m.exiting) {
            return original;
        }
        class_310 mc = class_310.method_1551();
        double scale = original / VANILLA;
        long now = System.nanoTime();
        double dt = m.lastFrame == 0 ? 0.0 : Math.min(0.1, (now - m.lastFrame) / 1.0e9);
        m.lastFrame = now;
        if (m.exiting) {
            double p = m.exitProgress();
            double end = m.lastView == class_5498.field_26664 ? 0.0 : VANILLA;
            m.shown = class_3532.method_16436(p, m.exitFrom, end);
            if (m.lastView == class_5498.field_26664 && m.shown < HEAD) {
                mc.field_1690.method_31043(class_5498.field_26664);
            }
            if (p >= 1.0) {
                m.finishExit();
            }
            return (float) (m.shown * scale);
        }
        double target = m.distance.get();
        double age = (now - m.enterAt) / 1.0e6;
        if (age < m.enterTime.get()) {
            m.shown = class_3532.method_16436(easeOut(age / m.enterTime.get()), m.enterFrom, target);
        } else if (m.smoothness.get() <= 0.0f) {
            m.shown = target;
        } else {
            m.shown += (target - m.shown) * (1.0 - Math.exp(-dt * (22.0 - m.smoothness.get() * 2.0)));
        }
        return (float) (m.shown * scale);
    }

    /** Runs every frame: switches to third person once the camera left the head. */
    public static void afterDistance() {
        FreelookAnimModule m = instance;
        if (m != null && m.animating && !m.exiting && m.shown >= HEAD) {
            class_310 mc = class_310.method_1551();
            if (mc.field_1690.method_31044() == class_5498.field_26664) {
                mc.field_1690.method_31043(class_5498.field_26665);
            }
        }
    }

    /** While gliding back the camera turns from the Freelook direction back to where the player looks. */
    public static boolean exiting() {
        FreelookAnimModule m = instance;
        if (m != null && m.exiting && (class_310.method_1551().field_1724 == null || !m.isEnabled())) {
            m.finishExit();
        }
        return m != null && m.exiting;
    }

    public static float yaw(float playerYaw) {
        return class_3532.method_17821((float) instance.exitProgress(), instance.exitYaw, playerYaw);
    }

    public static float pitch(float playerPitch) {
        return class_3532.method_16439((float) instance.exitProgress(), instance.exitPitch, playerPitch);
    }

    /** Mouse wheel while Freelook is on: zooms the camera, returns true when the scroll was used. */
    public static boolean scroll(double amount) {
        FreelookAnimModule m = instance;
        FreelookModule fl = freelook();
        if (m == null || !m.isEnabled() || !m.scrollZoom.get() || fl == null || !fl.isEnabled() || amount == 0.0) {
            return false;
        }
        float next = m.distance.get() - (float) Math.signum(amount) * m.distance.step();
        m.distance.set(Math.max(m.distance.min(), Math.min(m.distance.max(), next)));
        return true;
    }
}
