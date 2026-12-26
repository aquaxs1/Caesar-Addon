package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HUD widgets as liquid glass (setting "Glass Widgets" of GUI Style): cards bend the world at their rim, the stepped lists
 * are frosted. In the HUD tab a dragged widget hangs on a spring, so it swings after the mouse and glides into the guides.
 */
public final class HudGlass {
    private static final Map<String, Spring[]> PLACES = new HashMap<>();
    private static final Map<String, Method> PARTS = new HashMap<>();
    private static Constructor<?> transform;
    private static boolean noRows, noMotion;

    private HudGlass() {
    }

    public static boolean on() {
        return GuiStyleModule.glassWidgets() && Glass.ready();
    }

    /** Fill colour of a widget (ABGR) as smoke over the glass. */
    private static int smoke(int abgr) {
        int c = SoftUi.abgr(abgr);
        return Math.round(Math.min(1, (c >>> 24) / 255.0f * (0.16f + 0.62f * GuiStyleModule.smoke())) * 255) << 24 | c & 0xFFFFFF;
    }

    /** The background of a widget; u is the widget's own size factor. */
    public static void card(ImDrawList dl, float x, float y, float w, float h, float r, int fill, float alpha, boolean shadow, float u) {
        float full = alpha <= 0.001f ? 0 : 1 / alpha; // the fill already carries the widget's alpha
        int c = Math.min(255, Math.round((fill >>> 24) * full)) << 24 | fill & 0xFFFFFF, s = smoke(c);
        float lens = Math.min(11 * u, Math.min(w, h) * 0.3f);
        Glass.pane(dl, x, y, w, h, Math.max(r, 5 * u)).tint(s, s).lens(lens, lens * 2 * GuiStyleModule.bend()).frost(GuiStyleModule.liquidFrost()).shine(0.75f).mouse(0)
            .shadow(shadow ? 11 * u : 0, shadow ? 0.34f : 0, 3 * u).alpha(alpha).draw();
    }

    // ---- lists: rows of different width joined to one shape ----

    private static float part(Object step, String name) throws ReflectiveOperationException {
        Method m = PARTS.get(name);
        if (m == null || m.getDeclaringClass() != step.getClass()) {
            m = step.getClass().getDeclaredMethod(name);
            m.setAccessible(true);
            PARTS.put(name, m);
        }
        return (Float) m.invoke(step);
    }

    /** Draws the rows; false when the client has to do it. right = the list hangs on the right side of the screen. */
    public static boolean rows(ImDrawList dl, List<?> steps, int fill, float r, float u, boolean shadow, boolean right) {
        if (noRows || !on()) {
            return false;
        }
        try {
            int n = steps.size();
            float[][] b = new float[n][];
            for (int i = 0; i < n; i++) {
                Object s = steps.get(i);
                b[i] = new float[]{part(s, "l"), part(s, "t"), part(s, "r"), part(s, "b"), part(s, "alpha")};
            }
            r = Math.max(r, 6 * u);
            if (shadow) {
                for (float[] p : b) {
                    Glass.glow(dl, p[0], p[1], p[2] - p[0], p[3] - p[1], r, 0x3C000000, 7 * u).alpha(p[4]).draw();
                }
            }
            int s = smoke(fill), accent = SoftUi.accent();
            for (int i = 0; i < n; i++) {
                float[] p = b[i], above = i > 0 ? b[i - 1] : null, below = i < n - 1 ? b[i + 1] : null;
                int corners = (above == null || above[0] > p[0] + 0.5f ? 1 : 0) | (above == null || above[2] < p[2] - 0.5f ? 2 : 0)
                    | (below == null || below[0] > p[0] + 0.5f ? 4 : 0) | (below == null || below[2] < p[2] - 0.5f ? 8 : 0);
                float h = p[3] - p[1];
                Glass.pane(dl, p[0], p[1], p[2] - p[0], h, Math.min(r, h / 2)).corners(corners).tint(s, s).lens(0, 0).frost(GuiStyleModule.liquidFrost()).shine(0).mouse(0).shadow(0, 0, 0).alpha(p[4]).draw();
            }
            float top = b[0][1] + r, bottom = b[n - 1][3] - r, bar = Math.max(1.5f, 2 * u);
            for (int i = 0; i < n; i++) { // light bar on the outer side
                float from = Math.max(top, b[i][1]), to = Math.min(bottom, b[i][3]);
                if (to > from) {
                    dl.addRectFilled(right ? b[i][2] - bar : b[i][0], from, right ? b[i][2] : b[i][0] + bar, to, SoftUi.abgr(SoftUi.fade(accent, 0.9f * b[i][4])));
                }
            }
            return true;
        } catch (Throwable t) {
            noRows = true;
            return false;
        }
    }

    // ---- HUD tab: widgets on springs ----

    /** The HUD tab is open, so widgets can be moved. */
    public static boolean editing() {
        return net.minecraft.class_310.method_1551().field_1755 instanceof net.anubis.client.gui.HudEditorScreen;
    }

    /** How far a widget is drawn beside its place this frame, or null when it rests. moving = it can be dragged now. */
    public static float[] lag(String id, float x, float y, boolean moving) {
        Spring[] s = PLACES.get(id);
        if (noMotion || !MenuAnimationModule.swings() || s == null && !moving) {
            PLACES.remove(id);
            return null;
        }
        if (s == null) {
            PLACES.put(id, s = new Spring[]{new Spring(x), new Spring(y)});
        }
        float dx = s[0].once(x, 0.2f, 0.66f) - x, dy = s[1].once(y, 0.2f, 0.66f) - y;
        if (Math.abs(dx) < 0.3f && Math.abs(dy) < 0.3f) {
            if (!moving) {
                PLACES.remove(id);
            }
            return null;
        }
        return new float[]{dx, dy};
    }

    /** The client's record with the widget's offset and alpha, moved by the lag. */
    public static Object moved(Object transform, float[] lag) {
        if (lag == null || noMotion) {
            return transform;
        }
        try {
            Class<?> c = transform.getClass();
            if (HudGlass.transform == null) {
                HudGlass.transform = c.getDeclaredConstructor(float.class, float.class, float.class);
                HudGlass.transform.setAccessible(true);
            }
            return HudGlass.transform.newInstance(part(transform, "xOffset") + lag[0], part(transform, "yOffset") + lag[1], part(transform, "alpha"));
        } catch (Throwable t) {
            noMotion = true;
            return transform;
        }
    }

    /** The guides a dragged widget has caught, as glowing lines that grow out of the widget. */
    public static void guides(ImDrawList dl, Float x, Float y, float w, float h) {
        float u = Glass.unit(), mx = ImGui.getMousePosX(), my = ImGui.getMousePosY();
        guide(dl, "x", x, true, mx, my, w, h, u);
        guide(dl, "y", y, false, mx, my, w, h, u);
    }

    private static float lastX, lastY;

    private static void guide(ImDrawList dl, String id, Float at, boolean upright, float mx, float my, float w, float h, float u) {
        Spring s = Spring.of("hudguide." + id, 0);
        if (at != null) {
            if (upright) {
                lastX = at;
            } else {
                lastY = at;
            }
        }
        float t = Math.max(0, s.once(at != null ? 1 : 0, at != null ? 0.42f : 0.2f, 1));
        if (t < 0.01f) {
            return;
        }
        int c = SoftUi.accent(), light = GuiStyles.lerp(c, 0xFFFFFFFF, 0.45f);
        float len = (upright ? h : w) * t, half = Math.max(0.5f, 0.6f * u);
        if (upright) {
            float from = my - my * t;
            Glass.glow(dl, lastX - half, from, half * 2, len, half, SoftUi.fade(c, 0.75f), 7 * u).alpha(t).draw();
            dl.addRectFilled(lastX - half, from, lastX + half, from + len, SoftUi.abgr(SoftUi.fade(light, 0.95f * t)));
        } else {
            float from = mx - mx * t;
            Glass.glow(dl, from, lastY - half, len, half * 2, half, SoftUi.fade(c, 0.75f), 7 * u).alpha(t).draw();
            dl.addRectFilled(from, lastY - half, from + len, lastY + half, SoftUi.abgr(SoftUi.fade(light, 0.95f * t)));
        }
    }
}
