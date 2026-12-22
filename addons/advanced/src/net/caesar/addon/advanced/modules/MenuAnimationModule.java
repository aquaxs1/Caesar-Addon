package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;

/**
 * Menu Animations: how menus fly in when they open (slide, bounce, drop, cascade, side): the category panels of the
 * Click GUI, every window of the other GUI styles, and the settings cards.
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
    /** Windows of the other menus: id -> {opened at (ns), last ImGui frame drawn}; a gap means it opened again. */
    private final Map<String, long[]> seen = new HashMap<>();

    public MenuAnimationModule() {
        super("menu-animations", "Menu Animations", "Every menu flies in with a bounce, slide, drop or cascade when it opens: Click GUI panels, all GUI styles and settings cards.", ModuleCategory.VISUALS);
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

    private float[] motion(float t) {
        t = Math.max(0.0f, t);
        float d = this.distance.get();
        float dx = 0.0f, dy;
        switch (this.style.get()) {
            case "Slide Up" -> dy = (1.0f - outCubic(t)) * d;
            case "Drop" -> dy = -(1.0f - outBounce(t)) * d * 2.0f;
            case "Side Slide" -> {
                dx = -(1.0f - outCubic(t)) * d * 2.0f;
                dy = 0.0f;
            }
            default -> dy = (1.0f - outBack(t)) * d;
        }
        return new float[] {dx, dy};
    }

    /**
     * Offset of a menu window this frame, or null when it rests. A window that was not drawn for a moment counts as
     * opened again. index is its place in the menu (for the cascade delay).
     */
    public static float[] offset(String id, int index) {
        MenuAnimationModule m = instance;
        if (m == null || !m.isEnabled() || id == null) {
            return null;
        }
        long now = System.nanoTime();
        long frame = ImGui.getFrameCount();
        long[] s = m.seen.get(id);
        if (s == null || frame - s[1] > 2 || frame < s[1]) {
            // not drawn in the last frames: the menu was opened again (frames, not time, so a slow frame is no reopen)
            s = new long[] {now, frame};
            m.seen.put(id, s);
        }
        s[1] = frame;
        float delay = m.style.is("Cascade") ? index * m.stagger.get() : 0.0f;
        float t = ((now - s[0]) / 1.0e6f - delay) / m.duration.get();
        if (t >= 1.0f) {
            return null;
        }
        float[] o = m.motion(t);
        return Math.abs(o[0]) < 0.05f && Math.abs(o[1]) < 0.05f ? null : o;
    }

    // ---- moving a whole ImGui window: its vertices are shifted once it is drawn ----

    private static final Deque<Object[]> STACK = new ArrayDeque<>();
    private static final Object[] REST = new Object[0];
    private static boolean noShift;

    /**
     * Call right after ImGui.begin / beginChild of a menu window at (x, y, w, h). Everything drawn into it until
     * {@link #endWindow()} moves by the window's offset; whole = true also moves what begin itself drew (background).
     * offset null = the window rests.
     */
    public static void beginWindow(float[] offset, float x, float y, float w, float h, boolean whole) {
        beginWindow(null, offset, x, y, w, h, whole);
    }

    /** Same for a given draw list (null = the current window's), e.g. the background list of the title screen. */
    public static void beginWindow(ImDrawList list, float[] offset, float x, float y, float w, float h, boolean whole) {
        if (STACK.size() > 32) {
            STACK.clear(); // unbalanced begin/end somewhere: start over instead of growing
        }
        if (offset == null || noShift) {
            STACK.push(REST);
            return;
        }
        try {
            ImDrawList dl = list != null ? list : ImGui.getWindowDrawList();
            // both the resting place and the moved one: ImGui drops letters outside the clip rectangle while they are
            // still at the resting place, before the vertices are moved
            dl.pushClipRect(x + Math.min(0, offset[0]), y + Math.min(0, offset[1]), x + w + Math.max(0, offset[0]), y + h + Math.max(0, offset[1]), false);
            STACK.push(new Object[] {dl, whole ? 0 : dl.getVtxCurrentIdx(), offset});
        } catch (Throwable t) {
            noShift = true;
            STACK.push(REST);
        }
    }

    /** Right after ImGui.beginChild: the child window (it has its own draw list) moves with the window it is in. */
    public static void beginChildWindow() {
        beginWindow(current(), ImGui.getWindowPosX(), ImGui.getWindowPosY(), ImGui.getWindowWidth(), ImGui.getWindowHeight(), true);
    }

    /** Call right before ImGui.end / endChild of a window started with {@link #beginWindow}. */
    public static void endWindow() {
        Object[] e = STACK.isEmpty() ? REST : STACK.pop();
        if (e == REST) {
            return;
        }
        ImDrawList dl = (ImDrawList) e[0];
        float[] o = (float[]) e[2];
        try {
            dl.popClipRect();
            int start = (Integer) e[1], end = dl.getVtxCurrentIdx();
            if (end > start) {
                imgui.internal.ImGui.shadeVertsTransformPos(dl, start, end, 0.0f, 0.0f, 1.0f, 0.0f, o[0], o[1]);
            }
        } catch (Throwable t) {
            noShift = true; // binding without ShadeVertsTransformPos: menus just appear
        }
    }

    /** Start of a frame: forgets windows a failed frame left open. */
    public static void resetFrame() {
        STACK.clear();
    }

    /** Offset of the innermost moving window, for child windows inside it. */
    public static float[] current() {
        Object[] e = STACK.peek();
        return e == null || e == REST ? null : (float[]) e[2];
    }
}
