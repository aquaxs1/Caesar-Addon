package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;
import net.anubis.client.gui.WorldLabel;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_4184;
import net.minecraft.class_5321;
import org.joml.Matrix3x2fStack;

/** Small world-space labels in the same style as the Anubis waypoints. */
public final class Markers {
    private Markers() {
    }

    /** Camera eye position, or null when nothing should be drawn. */
    public static class_243 eye(class_310 mc) {
        if (mc.field_1687 == null || mc.field_1724 == null || mc.field_1690.field_1842) {
            return null;
        }
        class_4184 camera = mc.field_1773.method_19418();
        if (camera == null || !camera.method_19332()) {
            return null;
        }
        return camera.method_71156();
    }

    public static void draw(class_332 graphics, class_310 mc, class_243 eye, class_243 at, String title, String detail, String sub, int accent, float scale) {
        draw(graphics, mc, eye, at, title, detail, sub, accent, scale, new ArrayList<>());
    }

    /** cards: left, top, right and bottom of the texts drawn so far in this picture. Where one is in the way only the small square is drawn. */
    static void draw(class_332 graphics, class_310 mc, class_243 eye, class_243 at, String title, String detail, String sub, int accent, float scale, List<float[]> cards) {
        double distance = at.method_1022(eye);
        float alpha = Math.min(1.0f, Math.max(0.0f, (float) (distance - 2.0) / 4.0f));
        if (alpha <= 0.02f) {
            return;
        }
        class_243 toward = at.method_1020(eye);
        class_243 aim = distance > 64.0 ? eye.method_1019(toward.method_1021(64.0 / distance)) : at;
        float[] screen = WorldLabel.project(mc, aim, graphics.method_51421(), graphics.method_51443());
        if (screen == null) {
            return;
        }
        class_327 font = mc.field_1772;
        int titleW = font.method_1727(title) + (detail != null ? 4 + font.method_1727(detail) : 0);
        int width = Math.max(titleW, sub != null ? font.method_1727(sub) : 0) + 6;
        int height = 6 + 9 + (sub != null ? 10 : 0);
        Matrix3x2fStack pose = graphics.method_51448();
        pose.pushMatrix();
        pose.translate(screen[0], screen[1]);
        pose.scale(scale, scale);
        int marker = fade(accent, alpha);
        graphics.method_25294(-2, -2, 3, 3, fade(0xFF000000, alpha * 0.6f));
        graphics.method_25294(-1, -1, 2, 2, marker);
        int left = -width / 2;
        int top = -7 - height;
        float[] card = {screen[0] + left * scale, screen[1] + top * scale, screen[0] + (left + width) * scale, screen[1] + (top + height) * scale};
        if (cards.stream().anyMatch(c -> c[0] < card[2] && card[0] < c[2] && c[1] < card[3] && card[1] < c[3])) {
            pose.popMatrix();
            return;
        }
        cards.add(card);
        graphics.method_25294(left, top, left + width, top + height, fade(0xFF101014, alpha * 0.55f));
        graphics.method_25294(left, top + height - 1, left + width, top + height, marker);
        graphics.method_51433(font, title, left + 3, top + 3, marker, true);
        if (detail != null) {
            graphics.method_51433(font, detail, left + 3 + font.method_1727(title) + 4, top + 3, fade(0xFFB4B4BE, alpha), true);
        }
        if (sub != null) {
            graphics.method_51433(font, sub, left + 3, top + 13, fade(0xFFFFFFFF, alpha), true);
        }
        pose.popMatrix();
    }

    public static int fade(int argb, float alpha) {
        int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0.0f, Math.min(1.0f, alpha)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static String distance(double blocks) {
        return blocks >= 1000.0 ? String.format(java.util.Locale.ROOT, "%.1fk", blocks / 1000.0) + "m" : Math.round(blocks) + "m";
    }

    public static String ago(long millis) {
        long s = Math.max(0L, millis / 1000L);
        if (s < 60L) {
            return s + "s ago";
        }
        if (s < 3600L) {
            return s / 60L + "m ago";
        }
        return s / 3600L + "h " + s % 3600L / 60L + "m ago";
    }

    public static String dimension(class_5321<class_1937> key) {
        if (key == class_1937.field_25179) {
            return "Overworld";
        }
        if (key == class_1937.field_25180) {
            return "Nether";
        }
        if (key == class_1937.field_25181) {
            return "End";
        }
        return key == null ? "?" : key.method_29177().method_12832();
    }

    public static String dimensionId(class_5321<class_1937> key) {
        return key == null ? "" : key.method_29177().toString();
    }
}
