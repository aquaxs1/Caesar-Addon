// Aqueduct: evening haze over hills, an aqueduct in front of the sinking sun.
float hill(float x, float base, float height, float scale, float seed) {
    return base + height * (noise(x * scale + seed) + 0.35 * noise(x * scale * 2.3 + seed * 1.7) + 0.12 * noise(x * scale * 6.1 + seed));
}

// 1 inside the walls, 0 in the open arches; two rows of arches
float aqueduct(vec2 p, float px) {
    float top = 0.150, half_ = 0.030, wall = 1.0 - ease(top - px, top + px, p.y);
    float x1 = abs(fract(p.x / 0.060) - 0.5) * 0.060, y1 = p.y - 0.060;
    float low = y1 < 0.0 ? x1 - 0.0215 : length(vec2(x1, y1)) - 0.0215;
    float x2 = abs(fract(p.x / 0.030) - 0.5) * 0.030, y2 = p.y - 0.118;
    float high = y2 < 0.0 ? max(x2 - 0.0100, 0.094 - p.y) : length(vec2(x2, y2)) - 0.0100;
    float open = max(1.0 - ease(-px, px, low), 1.0 - ease(-px, px, high));
    float rim = (1.0 - ease(0.0022 - px, 0.0022 + px, abs(p.y - 0.0885))) + (1.0 - ease(0.0028 - px, 0.0028 + px, abs(p.y - top)));
    float lip = rim * step(p.y, top + 0.004);
    return clamp(max(wall * (1.0 - open), lip), 0.0, 1.0);
}

float cypress(vec2 p, float cell, float height, float seed, float px) {
    float hit = 0.0, n = floor(p.x / cell);
    for (float i = -1.0; i <= 1.0; i++) {
        int id = int(n + i + seed * 71.0);
        float r = random(id), s = random(id * 5 + 3);
        if (s > 0.62) {
            continue;
        }
        float top = height * (0.55 + 0.45 * r), x = abs(p.x - (n + i + 0.2 + 0.6 * r) * cell), y = p.y / top;
        float w = top * 0.135 * sqrt(clamp(1.0 - y, 0.0, 1.0)) * ease(-0.05, 0.28, y) * (0.92 + 0.16 * noise(vec2(p.y * 160.0, float(id))));
        hit = max(hit, (1.0 - ease(w - px, w + px, x)) * step(y, 1.0));
        hit = max(hit, (1.0 - ease(0.0015 - px, 0.0015 + px, x)) * step(y, 0.3));
    }
    return hit;
}

void main() {
    float px = 1.0 / uSize.y;
    vec2 sky = place(0.05), a = place(0.16), b = place(0.30), d = place(0.50), e = place(0.72), g = place(1.0);
    vec2 sun = vec2(0.475, 0.010 - 0.01 * sin(uTime * 0.02));
    float dist = length(sky - sun);
    vec3 low = vec3(1.0, 0.56, 0.26), mid = vec3(0.86, 0.29, 0.31), high = vec3(0.13, 0.08, 0.25);
    vec3 c = mix(low, mid, ease(-0.08, 0.16, sky.y));
    c = mix(c, high, ease(0.05, 0.52, sky.y + 0.05 * noise(sky * 2.0)));
    c += vec3(1.0, 0.55, 0.25) * 0.50 * exp(-dist * 4.6);
    // long thin clouds with a bright lower edge
    float t = uTime * 0.006;
    vec2 q = vec2(sky.x * 1.5 + t * 2.0, sky.y * 9.0);
    float cloud = layers(q + vec2(0.0, 4.0), 5), under = layers(q + vec2(0.05, 3.72), 5);
    float cover = ease(0.02, 0.34, cloud + 0.10) * ease(0.02, 0.13, sky.y) * (1.0 - ease(0.30, 0.50, sky.y));
    c = mix(c, mix(vec3(0.44, 0.17, 0.30), vec3(1.0, 0.66, 0.40), ease(-0.02, 0.22, cloud - under + 0.05)), cover * 0.75);
    c += stars(sky, 0.045, 0.22, 0.0009) * ease(0.22, 0.5, sky.y) * 0.7 * (1.0 - cover);
    c = mix(c, vec3(1.0, 0.93, 0.74) * 1.5, 1.0 - ease(0.075 - px, 0.075 + px, dist));
    vec3 haze = mix(vec3(0.97, 0.47, 0.28), vec3(0.62, 0.23, 0.33), ease(0.0, 0.9, abs(sky.x - sun.x)));

    float h = hill(a.x, -0.045, 0.085, 2.1, 3.0);
    c = mix(c, mix(haze, vec3(0.56, 0.22, 0.34), 0.45), 1.0 - ease(h - px, h + px, a.y));
    h = hill(b.x, -0.095, 0.075, 2.7, 11.0);
    vec3 tone = mix(vec3(0.42, 0.15, 0.29), haze, 0.55 * exp(-max(h - b.y, 0.0) * 5.0) + 0.12);
    c = mix(c, tone, 1.0 - ease(h - px, h + px, b.y));

    // aqueduct with light coming through the arches
    vec2 w = vec2(d.x + 0.02, d.y + 0.215 + 0.012 * d.x);
    float wall = aqueduct(w, px * 1.2) * step(0.0, w.y + 0.06);
    vec3 stone = mix(vec3(0.24, 0.075, 0.19), haze, 0.30 * (1.0 - ease(0.0, 0.15, w.y)));
    stone += vec3(1.0, 0.5, 0.25) * 0.20 * exp(-abs(d.x - sun.x) * 5.0) * ease(0.02, 0.15, w.y);
    c = mix(c, stone, wall);
    h = hill(d.x, -0.205, 0.050, 3.1, 21.0);
    tone = mix(vec3(0.21, 0.065, 0.175), haze, 0.40 * exp(-max(h - d.y, 0.0) * 8.0));
    c = mix(c, tone, 1.0 - ease(h - px, h + px, d.y));

    h = hill(e.x, -0.285, 0.050, 2.6, 31.0);
    float trees = cypress(vec2(e.x, e.y - h + 0.012), 0.062, 0.150, 2.0, px);
    c = mix(c, vec3(0.105, 0.032, 0.105), max(trees, 1.0 - ease(h - px, h + px, e.y)));
    c = mix(c, haze, 0.16 * exp(-abs(e.y + 0.27) * 16.0) * (0.6 + 0.6 * layers(vec2(e.x * 2.2 - uTime * 0.018, e.y * 6.0), 3)));
    h = hill(g.x, -0.425, 0.060, 1.9, 41.0) + 0.004 * noise(g.x * 90.0);
    trees = cypress(vec2(g.x + 0.33, g.y - h + 0.012), 0.21, 0.34, 6.0, px) * ease(0.42, 0.62, abs(g.x));
    c = mix(c, vec3(0.035, 0.010, 0.045), max(trees, 1.0 - ease(h - px, h + px, g.y)));

    // birds
    for (int i = 0; i < 5; i++) {
        float f = float(i), r = random(i + 5);
        vec2 at = vec2(mod(0.23 * f + uTime * (0.010 + 0.004 * r), 2.4) - 1.2, 0.13 + 0.10 * r + 0.012 * sin(uTime * 0.5 + f * 2.0));
        vec2 v = (b - at) / (0.011 + 0.006 * r);
        float flap = 0.42 + 0.38 * sin(uTime * (4.0 + r) + f * 1.9);
        float wing = abs(v.y - flap * abs(v.x) * (1.0 - 0.45 * abs(v.x)));
        c = mix(c, vec3(0.16, 0.05, 0.14), (1.0 - ease(0.10 * (1.1 - abs(v.x)), 0.10 * (1.1 - abs(v.x)) + 110.0 * px, wing)) * step(abs(v.x), 1.0) * 0.9);
    }
    c += vec3(1.0, 0.45, 0.2) * 0.10 * exp(-dist * 2.0);
    show(c * 1.05, 0.55);
}
