package net.caesar.addon.advanced.modules;

import net.anubis.client.util.FoglessLines;
import net.anubis.client.util.WorldQuads;

/** Small drawing helpers shared by the visual modules: filled boxes turned around Y, and line circles. */
final class Shapes {
    private Shapes() {
    }

    /** Filled box centred on (cx, cy, cz) with half sizes hx/hy/hz, turned by yaw degrees (Minecraft yaw). */
    static void box(WorldQuads q, double cx, double cy, double cz, double hx, double hy, double hz, float yaw, int argb) {
        double r = Math.toRadians(-yaw), cos = Math.cos(r), sin = Math.sin(r);
        double[] xs = new double[8], ys = new double[8], zs = new double[8];
        for (int i = 0; i < 8; i++) {
            double lx = (i & 1) == 0 ? -hx : hx, ly = (i & 2) == 0 ? -hy : hy, lz = (i & 4) == 0 ? -hz : hz;
            xs[i] = cx + lx * cos + lz * sin;
            ys[i] = cy + ly;
            zs[i] = cz - lx * sin + lz * cos;
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        for (int[] f : faces) {
            q.quad(xs[f[0]], ys[f[0]], zs[f[0]], xs[f[1]], ys[f[1]], zs[f[1]], xs[f[2]], ys[f[2]], zs[f[2]], xs[f[3]], ys[f[3]], zs[f[3]], argb);
        }
    }

    /** Circle of lines; axis 0 = flat (around Y), 1 = upright facing X, 2 = upright facing Z. */
    static void ring(FoglessLines l, double cx, double cy, double cz, double radius, int axis, int argb, float width, int segments) {
        double px = 0, py = 0, pz = 0;
        for (int i = 0; i <= segments; i++) {
            double a = Math.PI * 2 * i / segments, c = Math.cos(a) * radius, s = Math.sin(a) * radius;
            double x = cx + (axis == 1 ? 0 : c), y = cy + (axis == 0 ? 0 : s), z = cz + (axis == 0 ? s : axis == 1 ? c : 0);
            if (i > 0) {
                l.line(px, py, pz, x, y, z, argb, width);
            }
            px = x;
            py = y;
            pz = z;
        }
    }

    static int withAlpha(int rgb, float alpha) {
        return Math.max(0, Math.min(255, Math.round(alpha * 255))) << 24 | (rgb & 0xFFFFFF);
    }
}
