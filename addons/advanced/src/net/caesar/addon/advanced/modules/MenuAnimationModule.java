package net.caesar.addon.advanced.modules;

import java.util.HashMap;
import java.util.Map;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;

/**
 * Menu Animations: how the category panels fly in when the Click GUI opens (slide, bounce, drop, cascade, side).
 * The motion curves (out-back bounce, out-cubic slide, staggered cascade) follow the panel animations of SoberClient
 * by Violet (GPL-3.0), rebuilt for the Caesar menu.
 */
public final class MenuAnimationModule extends ClientModule {
    private static volatile MenuAnimationModule instance;

    private final ModeSetting style = this.addSetting("style", new ModeSetting("Style", "Bounce", "Bounce", "Slide Up", "Drop", "Cascade", "Side Slide"));
    private final NumberSetting duration = this.addSetting("duration", new NumberSetting("Duration (ms)", 380.0f, 120.0f, 1200.0f).step(10.0f));
    private final NumberSetting distance = this.addSetting("distance", new NumberSetting("Distance", 60.0f, 10.0f, 300.0f).step(5.0f));
    private final NumberSetting stagger = this.addSetting("stagger", new NumberSetting("Cascade Delay (ms)", 55.0f, 10.0f, 200.0f).step(5.0f));

    /** The menu instance the animation belongs to; a new instance means the menu was opened again. */
    private Object menu;
    private long openedAt;
    private final Map<String, float[]> base = new HashMap<>();
    private final Map<String, Integer> order = new HashMap<>();
    private final Map<String, Boolean> done = new HashMap<>();

    public MenuAnimationModule() {
        super("menu-animations", "Menu Animations", "The panels of the Click GUI fly in with a bounce, slide, drop or cascade when you open it.", ModuleCategory.VISUALS);
        this.stagger.visibleWhen(() -> this.style.is("Cascade"));
        instance = this;
    }

    @Override
    public boolean enabledByDefault() {
        return true;
    }

    private static float outCubic(float t) {
        float f = 1.0f - t;
        return 1.0f - f * f * f;
    }

    private static float outBack(float t) {
        float c = 1.4f, c3 = c + 1.0f, f = t - 1.0f;
        return 1.0f + c3 * f * f * f + c * f * f;
    }

    private static float outBounce(float t) {
        float n = 7.5625f, d = 2.75f;
        if (t < 1.0f / d) {
            return n * t * t;
        } else if (t < 2.0f / d) {
            t -= 1.5f / d;
            return n * t * t + 0.75f;
        } else if (t < 2.5f / d) {
            t -= 2.25f / d;
            return n * t * t + 0.9375f;
        }
        t -= 2.625f / d;
        return n * t * t + 0.984375f;
    }

    /**
     * Called for every category panel before it is drawn, with the spot the menu wants it at.
     * Returns the position to use this frame and whether it must be forced (ImGui cond Always), or null for "leave it".
     */
    public static float[] place(Object menu, String id, float x, float y) {
        MenuAnimationModule m = instance;
        if (m == null) {
            return null;
        }
        if (menu != m.menu) {
            m.menu = menu;
            m.openedAt = System.nanoTime();
            m.order.clear();
            m.done.clear();
        }
        if (Boolean.TRUE.equals(m.done.get(id))) {
            return null;
        }
        float[] spot = m.base.get(id);
        if (spot == null) {
            // A spot left from a menu that was closed mid-animation is still the real resting place.
            spot = new float[] {x, y};
            m.base.put(id, spot);
        }
        int index = m.order.computeIfAbsent(id, k -> m.order.size());
        float delay = m.style.is("Cascade") ? index * m.stagger.get() : 0.0f;
        float t = ((System.nanoTime() - m.openedAt) / 1.0e6f - delay) / m.duration.get();
        if (!m.isEnabled() || t >= 1.0f) {
            m.done.put(id, true);
            m.base.remove(id);
            return spot;
        }
        t = Math.max(0.0f, t);
        float d = m.distance.get();
        float dx = 0.0f, dy;
        switch (m.style.get()) {
            case "Slide Up" -> dy = (1.0f - outCubic(t)) * d;
            case "Drop" -> dy = -(1.0f - outBounce(t)) * d * 2.0f;
            case "Side Slide" -> {
                dx = -(1.0f - outCubic(t)) * d * 2.0f;
                dy = 0.0f;
            }
            default -> dy = (1.0f - outBack(t)) * d;
        }
        return new float[] {spot[0] + dx, spot[1] + dy};
    }
}
