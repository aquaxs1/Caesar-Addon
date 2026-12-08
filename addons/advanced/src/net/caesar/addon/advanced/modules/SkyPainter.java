package net.caesar.addon.advanced.modules;

import java.util.Random;

/**
 * Paints the built-in Custom Sky panoramas. Equirectangular, 2:1: x runs clockwise from north (the middle column faces
 * north), y runs from straight up to straight down. Pure Java, so it runs on a background thread (about a second each).
 */
final class SkyPainter {
    static final String CLEAR_DAY = "Clear Day";
    static final String SUNSET = "Sunset";
    static final String STARRY_NIGHT = "Starry Night";
    static final String NEBULA = "Nebula";
    static final String[] NAMES = {CLEAR_DAY, SUNSET, STARRY_NIGHT, NEBULA};
    private static final float PI = (float) Math.PI;

    private SkyPainter() {
    }

    static boolean builtIn(String name) {
        for (String each : NAMES) {
            if (each.equals(name)) {
                return true;
            }
        }
        return false;
    }

    static int width(String name) {
        return STARRY_NIGHT.equals(name) ? 3072 : 2048;
    }

    /** ARGB pixels, row by row, width(name) by width(name) / 2. */
    static int[] paint(String name) {
        int w = width(name);
        int h = w / 2;
        int[] px = new int[w * h];
        float[] c = new float[3];
        for (int y = 0; y < h; y++) {
            float pitch = (0.5f - (y + 0.5f) / h) * PI;
            float cp = (float) Math.cos(pitch);
            float sp = (float) Math.sin(pitch);
            for (int x = 0; x < w; x++) {
                float yaw = ((x + 0.5f) / w - 0.5f) * 2.0f * PI;
                float dx = (float) Math.sin(yaw) * cp;
                float dz = -(float) Math.cos(yaw) * cp;
                switch (name) {
                    case SUNSET -> sunset(dx, sp, dz, c);
                    case STARRY_NIGHT -> starryNight(dx, sp, dz, c);
                    case NEBULA -> nebula(dx, sp, dz, c);
                    default -> clearDay(dx, sp, dz, c);
                }
                px[y * w + x] = pack(c);
            }
        }
        if (STARRY_NIGHT.equals(name)) {
            stars(px, w, h, 12000, 7000, 40, 0x5EED);
        } else if (NEBULA.equals(name)) {
            stars(px, w, h, 9000, 0, 30, 0xBEEF);
        }
        return px;
    }

    // ---- the skies (d = unit direction, y up) ----

    private static void clearDay(float dx, float dy, float dz, float[] c) {
        if (dy >= 0.0f) {
            float t = (float) Math.sqrt(dy);
            set(c, mix(0.70f, 0.22f, t), mix(0.84f, 0.47f, t), mix(0.97f, 0.88f, t));
            float haze = (float) Math.exp(-dy * 14.0f) * 0.3f;
            blend(c, 0.93f, 0.96f, 1.0f, haze);
        } else {
            float t = smooth(0.0f, 0.25f, -dy);
            set(c, mix(0.70f, 0.45f, t), mix(0.84f, 0.56f, t), mix(0.97f, 0.68f, t));
        }
        if (dy > 0.0f) {
            float k = 1.0f / (dy + 0.12f);
            float px = dx * k;
            float pz = dz * k;
            float n = fbm(px * 1.6f + 11.3f, 0.37f, pz * 1.6f + 4.1f, 6, 1);
            float cover = smooth(0.53f, 0.68f, n) * smooth(0.0f, 0.2f, dy);
            float shade = 0.84f + 0.16f * fbm(px * 3.1f, 1.7f, pz * 3.1f, 3, 2);
            float thick = smooth(0.60f, 0.82f, n) * 0.45f;
            blend(c, mix(0.98f, 0.74f, thick) * shade, mix(0.99f, 0.78f, thick) * shade, mix(1.0f, 0.86f, thick) * shade, cover * 0.94f);
        }
    }

    private static void sunset(float dx, float dy, float dz, float[] c) {
        float sx = -0.985f;
        float sy = 0.06f;
        float sz = 0.16f;
        float flat = (float) Math.sqrt(dx * dx + dz * dz);
        float warm = flat < 1.0e-4f ? 0.5f : ((dx * sx + dz * sz) / flat / (float) Math.sqrt(sx * sx + sz * sz) + 1.0f) * 0.5f;
        warm = (float) Math.pow(Math.max(0.0f, Math.min(1.0f, warm)), 1.5);
        float[] sun = ramp(dy, new float[]{-0.3f, 0.0f, 0.05f, 0.15f, 0.35f, 0.65f, 1.0f},
            new float[][]{{0.16f, 0.10f, 0.18f}, {1.0f, 0.62f, 0.30f}, {1.0f, 0.50f, 0.32f}, {0.90f, 0.42f, 0.45f}, {0.55f, 0.30f, 0.55f}, {0.22f, 0.20f, 0.45f}, {0.10f, 0.12f, 0.30f}});
        float[] away = ramp(dy, new float[]{-0.3f, 0.0f, 0.1f, 0.3f, 0.6f, 1.0f},
            new float[][]{{0.10f, 0.09f, 0.16f}, {0.80f, 0.45f, 0.55f}, {0.62f, 0.40f, 0.62f}, {0.38f, 0.30f, 0.58f}, {0.18f, 0.18f, 0.42f}, {0.10f, 0.12f, 0.30f}});
        set(c, mix(away[0], sun[0], warm), mix(away[1], sun[1], warm), mix(away[2], sun[2], warm));
        float len = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        float g = Math.max(0.0f, (dx * sx + dy * sy + dz * sz) / len);
        float glow = (float) (Math.pow(g, 90) * 0.9 + Math.pow(g, 14) * 0.4 + Math.pow(g, 4) * 0.12);
        add(c, 1.0f * glow, 0.80f * glow, 0.50f * glow);
        if (dy > 0.0f) {
            float k = 1.0f / (dy + 0.1f);
            float px = dx * k;
            float pz = dz * k;
            float n = fbm(px * 0.5f + 3.0f, 0.21f, pz * 1.7f - 7.0f, 6, 5);
            float cover = smooth(0.50f, 0.68f, n) * smooth(0.0f, 0.12f, dy) * (1.0f - smooth(0.55f, 0.9f, dy));
            float thick = smooth(0.60f, 0.85f, n) * 0.6f;
            float w2 = warm * warm;
            float r = mix(mix(0.85f, 1.0f, w2), 0.35f, thick);
            float gr = mix(mix(0.42f, 0.68f, w2), 0.22f, thick);
            float b = mix(mix(0.48f, 0.38f, w2), 0.38f, thick);
            float rim = (float) Math.pow(g, 8) * 0.5f * (1.0f - thick);
            blend(c, r + rim, gr + rim * 0.8f, b + rim * 0.5f, cover * 0.95f);
        }
    }

    private static final float[] BAND = normal(0.30f, 0.62f, 0.72f);
    private static final float[] CORE = core();

    private static void starryNight(float dx, float dy, float dz, float[] c) {
        if (dy >= 0.0f) {
            float t = (float) Math.pow(dy, 0.4);
            set(c, mix(0.07f, 0.010f, t), mix(0.11f, 0.016f, t), mix(0.21f, 0.040f, t));
        } else {
            float t = smooth(0.0f, 0.3f, -dy);
            set(c, mix(0.07f, 0.03f, t), mix(0.11f, 0.045f, t), mix(0.21f, 0.08f, t));
        }
        float dist = dx * BAND[0] + dy * BAND[1] + dz * BAND[2];
        float band = (float) Math.exp(-dist * dist / (2.0f * 0.13f * 0.13f));
        if (band > 0.002f) {
            float cloud = fbm(dx * 4.0f + 2.0f, dy * 4.0f, dz * 4.0f - 3.0f, 6, 7);
            float glow = band * (0.25f + 0.75f * smooth(0.35f, 0.75f, cloud));
            float dust = smooth(0.52f, 0.70f, fbm(dx * 7.0f + 5.0f, dy * 7.0f, dz * 7.0f + 1.0f, 5, 8)) * band;
            float warm = (float) Math.pow(Math.max(0.0f, dx * CORE[0] + dy * CORE[1] + dz * CORE[2]), 4);
            float low = 0.3f + 0.7f * smooth(-0.05f, 0.25f, dy);
            float k = glow * (0.22f + 0.35f * warm) * (1.0f - 0.75f * dust) * low;
            add(c, mix(0.55f, 0.95f, warm) * k, mix(0.60f, 0.82f, warm) * k, mix(0.85f, 0.65f, warm) * k);
        }
    }

    private static void nebula(float dx, float dy, float dz, float[] c) {
        if (dy >= 0.0f) {
            float t = (float) Math.sqrt(dy);
            set(c, mix(0.035f, 0.008f, t), mix(0.035f, 0.008f, t), mix(0.08f, 0.022f, t));
        } else {
            set(c, 0.02f, 0.02f, 0.05f);
        }
        float qx = dx * 1.7f;
        float qy = dy * 1.7f;
        float qz = dz * 1.7f;
        float wx = fbm(qx + 1.7f, qy + 9.2f, qz + 3.1f, 4, 11);
        float wy = fbm(qx + 8.3f, qy + 2.8f, qz + 5.6f, 4, 12);
        float wz = fbm(qx + 4.4f, qy + 6.1f, qz + 7.7f, 4, 13);
        float px = (qx + (wx - 0.5f) * 2.2f) * 1.6f;
        float py = (qy + (wy - 0.5f) * 2.2f) * 1.6f;
        float pz = (qz + (wz - 0.5f) * 2.2f) * 1.6f;
        float n = fbm(px, py, pz, 6, 14);
        float density = smooth(0.42f, 0.78f, n);
        if (density <= 0.0f) {
            return;
        }
        float hue = smooth(0.3f, 0.7f, fbm(dx * 1.2f + 20.0f, dy * 1.2f, dz * 1.2f, 3, 15));
        float[] colour = ramp(hue, new float[]{0.0f, 0.33f, 0.66f, 1.0f},
            new float[][]{{0.75f, 0.20f, 0.62f}, {0.40f, 0.22f, 0.72f}, {0.16f, 0.62f, 0.68f}, {0.20f, 0.35f, 0.80f}});
        float bright = density * density * 0.85f + density * 0.2f;
        float hot = smooth(0.62f, 0.82f, n);
        hot *= hot * 0.35f;
        float dust = smooth(0.55f, 0.75f, fbm(dx * 5.5f + 30.0f, dy * 5.5f, dz * 5.5f, 5, 16)) * density * 0.55f;
        float k = 1.0f - dust;
        add(c, (colour[0] * bright + hot) * k, (colour[1] * bright + hot * 0.9f) * k, (colour[2] * bright + hot * 0.95f) * k);
    }

    /** Adds stars: some spread evenly, some along the Milky Way band, a few bright ones with a soft halo. */
    private static void stars(int[] px, int w, int h, int even, int inBand, int bright, long seed) {
        Random random = new Random(seed);
        float[] d = new float[3];
        int placed = 0;
        while (placed < even + inBand + bright) {
            randomDirection(random, d);
            boolean big = placed >= even + inBand;
            if (!big && placed >= even) {
                float dist = d[0] * BAND[0] + d[1] * BAND[1] + d[2] * BAND[2];
                if (random.nextFloat() > Math.exp(-dist * dist / (2.0f * 0.11f * 0.11f))) {
                    continue;
                }
            }
            placed++;
            float b = big ? 0.85f + 0.15f * random.nextFloat() : 0.10f + 0.80f * (float) Math.pow(random.nextFloat(), 6);
            float low = 0.35f + 0.65f * smooth(-0.02f, 0.2f, d[1]);
            b *= low;
            float sigma = 0.5f + 1.0f * (float) Math.pow(b, 1.5) + (big ? 0.5f : 0.0f);
            float tint = random.nextFloat();
            float r = tint < 0.15f ? 0.72f : tint > 0.85f ? 1.0f : 1.0f;
            float g = tint < 0.15f ? 0.82f : tint > 0.85f ? 0.86f : 1.0f;
            float bl = tint < 0.15f ? 1.0f : tint > 0.85f ? 0.68f : 1.0f;
            splat(px, w, h, d, sigma, b * 1.4f, r, g, bl);
            if (big) {
                splat(px, w, h, d, sigma * 4.0f, 0.10f, r, g, bl);
            }
        }
    }

    private static void splat(int[] px, int w, int h, float[] d, float sigma, float intensity, float r, float g, float b) {
        float pitch = (float) Math.asin(Math.max(-1.0f, Math.min(1.0f, d[1])));
        float yaw = (float) Math.atan2(d[0], -d[2]);
        float cx = (yaw / (2.0f * PI) + 0.5f) * w - 0.5f;
        float cy = (0.5f - pitch / PI) * h - 0.5f;
        float sy = sigma;
        float sx = Math.min(48.0f, sigma / Math.max(0.02f, (float) Math.cos(pitch)));
        int rx = (int) Math.ceil(sx * 3.0f);
        int ry = (int) Math.ceil(sy * 3.0f);
        for (int y = Math.max(0, (int) cy - ry); y <= Math.min(h - 1, (int) cy + ry + 1); y++) {
            float fy = (y - cy) / sy;
            for (int x = (int) cx - rx; x <= (int) cx + rx + 1; x++) {
                float fx = (x - cx) / sx;
                float k = intensity * (float) Math.exp(-(fx * fx + fy * fy) * 0.5f);
                if (k < 0.004f) {
                    continue;
                }
                int i = y * w + Math.floorMod(x, w);
                int p = px[i];
                px[i] = 0xFF000000 | channel((p >> 16 & 0xFF) / 255.0f + r * k) << 16 | channel((p >> 8 & 0xFF) / 255.0f + g * k) << 8 | channel((p & 0xFF) / 255.0f + b * k);
            }
        }
    }

    private static void randomDirection(Random random, float[] d) {
        float y = random.nextFloat() * 2.0f - 1.0f;
        float a = random.nextFloat() * 2.0f * PI;
        float r = (float) Math.sqrt(1.0f - y * y);
        d[0] = r * (float) Math.cos(a);
        d[1] = y;
        d[2] = r * (float) Math.sin(a);
    }

    // ---- noise ----

    private static float hash(int x, int y, int z, int seed) {
        int h = x * 0x27D4EB2D ^ y * 0x165667B1 ^ z * 0x1B873593 ^ seed * 0x5BD1E995;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private static float noise(float x, float y, float z, int seed) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        int zi = (int) Math.floor(z);
        float xf = x - xi;
        float yf = y - yi;
        float zf = z - zi;
        float u = fade(xf);
        float v = fade(yf);
        float s = fade(zf);
        float a = mix(hash(xi, yi, zi, seed), hash(xi + 1, yi, zi, seed), u);
        float b = mix(hash(xi, yi + 1, zi, seed), hash(xi + 1, yi + 1, zi, seed), u);
        float e = mix(hash(xi, yi, zi + 1, seed), hash(xi + 1, yi, zi + 1, seed), u);
        float f = mix(hash(xi, yi + 1, zi + 1, seed), hash(xi + 1, yi + 1, zi + 1, seed), u);
        return mix(mix(a, b, v), mix(e, f, v), s);
    }

    private static float fbm(float x, float y, float z, int octaves, int seed) {
        float sum = 0.0f;
        float amp = 1.0f;
        float total = 0.0f;
        for (int i = 0; i < octaves; i++) {
            sum += noise(x, y, z, seed + i * 7919) * amp;
            total += amp;
            amp *= 0.5f;
            x = x * 2.03f + 17.1f;
            y = y * 2.03f - 9.7f;
            z = z * 2.03f + 4.3f;
        }
        return sum / total;
    }

    // ---- small helpers ----

    private static float fade(float t) {
        return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float smooth(float from, float to, float x) {
        float t = Math.max(0.0f, Math.min(1.0f, (x - from) / (to - from)));
        return t * t * (3.0f - 2.0f * t);
    }

    private static float[] ramp(float x, float[] stops, float[][] colours) {
        if (x <= stops[0]) {
            return colours[0];
        }
        for (int i = 1; i < stops.length; i++) {
            if (x <= stops[i]) {
                float t = (x - stops[i - 1]) / (stops[i] - stops[i - 1]);
                float[] a = colours[i - 1];
                float[] b = colours[i];
                return new float[]{mix(a[0], b[0], t), mix(a[1], b[1], t), mix(a[2], b[2], t)};
            }
        }
        return colours[colours.length - 1];
    }

    private static void set(float[] c, float r, float g, float b) {
        c[0] = r;
        c[1] = g;
        c[2] = b;
    }

    private static void add(float[] c, float r, float g, float b) {
        c[0] += r;
        c[1] += g;
        c[2] += b;
    }

    private static void blend(float[] c, float r, float g, float b, float t) {
        c[0] = mix(c[0], r, t);
        c[1] = mix(c[1], g, t);
        c[2] = mix(c[2], b, t);
    }

    private static float[] normal(float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        return new float[]{x / len, y / len, z / len};
    }

    /** The bright, warm middle of the Milky Way: a direction on the band. */
    private static float[] core() {
        float[] g = normal(0.75f, 0.25f, -0.61f);
        float along = g[0] * BAND[0] + g[1] * BAND[1] + g[2] * BAND[2];
        return normal(g[0] - along * BAND[0], g[1] - along * BAND[1], g[2] - along * BAND[2]);
    }

    private static int channel(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255.0f)));
    }

    private static int pack(float[] c) {
        return 0xFF000000 | channel(c[0]) << 16 | channel(c[1]) << 8 | channel(c[2]);
    }
}
