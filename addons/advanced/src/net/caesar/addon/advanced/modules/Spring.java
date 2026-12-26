package net.caesar.addon.advanced.modules;

import imgui.ImGui;
import java.util.HashMap;
import java.util.Map;

/**
 * A value that follows its goal like a weight on a spring: it speeds up, runs a little past the goal and settles. Solved
 * exactly for each frame, so it looks the same at 30 and at 300 frames per second and never blows up after a hitch.
 */
final class Spring {
    private static final Map<String, Spring> ALL = new HashMap<>();

    float at, speed, goal;
    private int frame = -1;

    Spring(float at) {
        this.at = this.goal = at;
    }

    /**
     * Moves toward the goal. response = seconds for one swing (smaller = quicker), damping = 1 without overshoot,
     * 0.6 to 0.8 with a small one.
     */
    float step(float goal, float response, float damping, float dt) {
        this.goal = goal;
        float d = this.at - goal, w = (float) (2 * Math.PI) / Math.max(0.01f, response);
        if (Math.abs(d) < 0.0005f && Math.abs(this.speed) < 0.005f) {
            this.at = goal;
            this.speed = 0;
            return goal;
        }
        if (damping >= 0.999f) {
            float e = (float) Math.exp(-w * dt), k = this.speed + w * d;
            this.at = goal + (d + k * dt) * e;
            this.speed = (this.speed - k * w * dt) * e;
        } else {
            float q = w * (float) Math.sqrt(1 - damping * damping), e = (float) Math.exp(-damping * w * dt);
            float c = (float) Math.cos(q * dt), s = (float) Math.sin(q * dt), v = this.speed;
            this.at = goal + e * (d * c + (v + damping * w * d) / q * s);
            this.speed = e * (v * c - (v * damping * w + d * w * w) / q * s);
        }
        return this.at;
    }

    void jump(float to) {
        this.at = this.goal = to;
        this.speed = 0;
    }

    /** Kick without moving the goal, for a press or a hit. */
    void push(float speed) {
        this.speed += speed;
    }

    // ---- by name, one step per frame ----

    /** The named value on its way to the goal; starts at the goal when it is new. */
    static float to(String key, float goal, float response, float damping) {
        return of(key, goal).once(goal, response, damping);
    }

    static float to(String key, boolean on, float response, float damping) {
        return to(key, on ? 1 : 0, response, damping);
    }

    static Spring of(String key, float start) {
        return ALL.computeIfAbsent(key, k -> new Spring(start));
    }

    /** One step per frame, no matter how often it is asked for. */
    float once(float goal, float response, float damping) {
        int f = ImGui.getFrameCount();
        if (f == this.frame) {
            return this.at;
        }
        this.frame = f;
        return this.step(goal, response, damping, Math.min(0.05f, Math.max(0.0005f, ImGui.getIO().getDeltaTime())));
    }

    static void forget(String prefix) {
        ALL.keySet().removeIf(k -> k.startsWith(prefix));
    }
}
