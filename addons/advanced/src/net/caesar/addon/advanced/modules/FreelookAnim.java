package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.impl.render.FreelookModule;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_5498;

/**
 * Freelook animations, built into the Freelook module as extra settings: the camera glides out of your head when
 * Freelook turns on, glides back (and turns back to where you look) when it turns off, and the mouse wheel zooms.
 * Based on the Freelook animation of SoberClient by Violet (GPL-3.0).
 *
 * 2.2.1 started the glide in first person, where Minecraft never asks for a camera distance, so the glide never
 * started. The glide now runs in third person from distance 0 (inside the head nothing of the player is drawn).
 */
public final class FreelookAnim {
    private static final double VANILLA = 4.0;
    private static final double HEAD = 0.35;

    private static BooleanSetting animations;
    private static NumberSetting distance;
    private static BooleanSetting scrollZoom;
    private static NumberSetting smoothness;
    private static NumberSetting enterTime;
    private static NumberSetting exitTime;

    private static boolean wasOn, animating, exiting;
    private static class_5498 lastView = class_5498.field_26664;
    private static long enterAt, exitAt, lastFrame;
    private static double enterFrom, exitFrom, shown = VANILLA;
    private static float camYaw, camPitch, exitYaw, exitPitch;

    private FreelookAnim() {
    }

    /** Adds the animation settings to Caesar's own Freelook module. Called once while the addon registers modules. */
    public static void attach() {
        FreelookModule fl = ModuleRegistry.get(FreelookModule.class);
        if (fl == null || animations != null) {
            return;
        }
        animations = fl.addSetting("animations", new BooleanSetting("Animations", true));
        distance = fl.addSetting("anim-distance", new NumberSetting("Distance", 4.0f, 1.0f, 30.0f).step(0.5f));
        scrollZoom = fl.addSetting("scroll-zoom", new BooleanSetting("Scroll Zoom", true));
        smoothness = fl.addSetting("anim-smoothness", new NumberSetting("Smoothness", 6.0f, 0.0f, 10.0f).step(1.0f));
        enterTime = fl.addSetting("glide-out-ms", new NumberSetting("Glide Out (ms)", 300.0f, 80.0f, 1000.0f).step(10.0f));
        exitTime = fl.addSetting("glide-back-ms", new NumberSetting("Glide Back (ms)", 250.0f, 80.0f, 1000.0f).step(10.0f));
        distance.visibleWhen(animations::get);
        scrollZoom.visibleWhen(animations::get);
        smoothness.visibleWhen(animations::get);
        enterTime.visibleWhen(animations::get);
        exitTime.visibleWhen(animations::get);
    }

    private static FreelookModule freelook() {
        return ModuleRegistry.get(FreelookModule.class);
    }

    private static boolean enabled() {
        return animations != null && animations.get();
    }

    /** Camera update start: notices Freelook turning on or off. */
    public static void frame(net.minecraft.class_1297 entity) {
        scale = 1.0;
        if (entity instanceof net.minecraft.class_1309 living) {
            scale = living.method_55693();
        }
        frame();
    }

    private static double scale = 1.0;

    /** moveBy argument of the third-person camera (minus the distance); replaced while gliding. */
    public static float offset(float x) {
        if (!enabled() || !animating && !exiting) {
            return x;
        }
        float d = distance((float) (VANILLA * scale));
        return -d;
    }

    private static void frame() {
        class_310 mc = class_310.method_1551();
        FreelookModule fl = freelook();
        boolean on = fl != null && fl.isEnabled() && mc.field_1724 != null;
        if (!enabled() || mc.field_1724 == null) {
            if (exiting) {
                finishExit();
            }
            animating = false;
            wasOn = on;
            if (!on) {
                lastView = mc.field_1690.method_31044();
            }
            return;
        }
        class_5498 view = mc.field_1690.method_31044();
        if (on && !wasOn) {
            // Freelook switches to third person itself ("Toggle Perspective"); only then the camera moves out.
            animating = view == class_5498.field_26665;
            if (animating) {
                enterFrom = exiting ? shown : (lastView == class_5498.field_26664 ? 0.0 : VANILLA);
                exiting = false;
                enterAt = System.nanoTime();
                shown = enterFrom;
                lastFrame = 0;
            }
        } else if (!on && wasOn) {
            // Freelook already put the old view back; keep third person until the camera is back in the head.
            if (animating) {
                exiting = true;
                exitAt = System.nanoTime();
                exitFrom = shown;
                exitYaw = camYaw;
                exitPitch = camPitch;
                lastView = view;
                mc.field_1690.method_31043(class_5498.field_26665);
            }
            animating = false;
        }
        if (on) {
            camYaw = fl.cameraYaw();
            camPitch = fl.cameraPitch();
        } else if (!exiting) {
            lastView = view;
        }
        wasOn = on;
    }

    private static void finishExit() {
        exiting = false;
        class_310.method_1551().field_1690.method_31043(lastView);
    }

    private static double easeOut(double t) {
        double f = 1.0 - Math.max(0.0, Math.min(1.0, t));
        return 1.0 - f * f * f;
    }

    private static double easeInOut(double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        return t < 0.5 ? 4.0 * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 3.0) / 2.0;
    }

    private static double exitProgress() {
        return easeInOut((System.nanoTime() - exitAt) / 1.0e6 / exitTime.get());
    }

    /** Camera distance in third person; original is Minecraft's own distance (4 blocks times the player scale). */
    public static float distance(float original) {
        if (!enabled() || !animating && !exiting) {
            return original;
        }
        double scale = original / VANILLA;
        long now = System.nanoTime();
        double dt = lastFrame == 0 ? 0.0 : Math.min(0.1, (now - lastFrame) / 1.0e9);
        lastFrame = now;
        if (exiting) {
            double p = exitProgress();
            double end = lastView == class_5498.field_26664 ? 0.0 : VANILLA;
            shown = class_3532.method_16436(p, exitFrom, end);
            if (p >= 1.0 || lastView == class_5498.field_26664 && shown < HEAD && p > 0.5) {
                finishExit();
            }
            return (float) (shown * scale);
        }
        double target = distance.get();
        double age = (now - enterAt) / 1.0e6;
        if (age < enterTime.get()) {
            shown = class_3532.method_16436(easeOut(age / enterTime.get()), enterFrom, target);
        } else if (smoothness.get() <= 0.0f) {
            shown = target;
        } else {
            shown += (target - shown) * (1.0 - Math.exp(-dt * (22.0 - smoothness.get() * 2.0)));
        }
        return (float) (shown * scale);
    }

    /** Kept for the camera mixin; nothing to do any more (the glide no longer switches views on the way out). */
    public static void afterDistance() {
    }

    /** While gliding back the camera turns from the Freelook direction back to where the player looks. */
    public static boolean exiting() {
        if (exiting && (class_310.method_1551().field_1724 == null || !enabled())) {
            finishExit();
        }
        return exiting;
    }

    public static float yaw(float playerYaw) {
        return class_3532.method_17821((float) exitProgress(), exitYaw, playerYaw);
    }

    public static float pitch(float playerPitch) {
        return class_3532.method_16439((float) exitProgress(), exitPitch, playerPitch);
    }

    /** Mouse wheel while Freelook is on: zooms the camera, returns true when the scroll was used. */
    public static boolean scroll(double amount) {
        FreelookModule fl = freelook();
        if (!enabled() || !scrollZoom.get() || fl == null || !fl.isEnabled() || amount == 0.0) {
            return false;
        }
        float next = distance.get() - (float) Math.signum(amount) * distance.step();
        distance.set(Math.max(distance.min(), Math.min(distance.max(), next)));
        return true;
    }
}
