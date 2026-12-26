// Sunken Rome: columns on the sea floor, light falling in from above, rising bubbles.
float box(vec2 p, vec2 b) {
    vec2 d = abs(p) - b;
    return max(d.x, d.y);
}

// column with base and capital; broken ones end in a slanted edge
float column(vec2 p, float h, float w, float broken, float seed) {
    float y = p.y / h, taper = w * (1.0 - 0.13 * clamp(y, 0.0, 1.0));
    float d = max(abs(p.x) - taper, max(-p.y, p.y - h));
    if (broken > 0.5) {
        return max(d, p.y - h * (0.74 + 0.10 * noise(p.x / w * 2.4 + seed) + 0.09 * p.x / w));
    }
    d = min(d, box(p - vec2(0, h - w * 0.18), vec2(w * 1.30, w * 0.18)));
    d = min(d, box(p - vec2(0, h - w * 0.52), vec2(w * 1.12, w * 0.12)));
    return d;
}

float hall(vec2 p, float cell, float height, float seed) {
    float n = floor(p.x / cell), d = 1.0;
    for (float i = -1.0; i <= 1.0; i++) {
        int id = int(n + i + seed * 53.0);
        float r = random(id), s = random(id * 7 + 1);
        if (s < 0.16) {
            continue;
        }
        vec2 q = p - vec2((n + i + 0.5) * cell, 0.0);
        q = rotate((r - 0.5) * 0.05) * q;
        float w = height * 0.066, h = height;
        d = min(d, column(q, h, w, step(0.52, s) * step(s, 0.80), r * 40.0));
        d = min(d, box(q - vec2(0, w * 0.22), vec2(w * 1.42, w * 0.24)));
        // beam that still lies on two columns
        if (s >= 0.80) {
            d = min(d, box(q - vec2(cell * 0.5, h + w * 0.42), vec2(cell * 0.5 + w * 1.3, w * 0.42)));
            d = min(d, box(q - vec2(cell * 0.5, h + w * 1.02), vec2(cell * 0.5 + w * 1.6, w * 0.16)));
        }
    }
    return d;
}

float net(vec2 p, float t) {
    float c = 1.0;
    for (int i = 0; i < 3; i++) {
        p = rotate(0.9) * p * 1.21 + 1.7;
        vec2 q = p + 0.55 * vec2(noise(p * 0.9 + t), noise(p * 0.9 - t + 8.0)) * 2.0;
        c = min(c, abs(noise(q)) * (1.5 + float(i) * 0.5));
    }
    return pow(1.0 - clamp(c * 1.9, 0.0, 1.0), 3.6);
}

void main() {
    float px = 1.0 / uSize.y, t = uTime;
    vec2 p = place(0.1), a = place(0.28), b = place(0.52), g = place(1.0);
    vec3 top = vec3(0.13, 0.64, 0.74), middle = vec3(0.025, 0.26, 0.41), bottom = vec3(0.008, 0.060, 0.135);
    vec3 water = mix(middle, top, ease(0.0, 0.62, p.y + 0.06));
    water = mix(bottom, water, ease(-0.52, 0.10, p.y));
    // shafts of light from one point above the picture
    vec2 s = p - vec2(-0.18 + 0.05 * sin(t * 0.05), 0.92);
    float ang = atan(s.x, -s.y), len = length(s);
    float shaft = noise(vec2(ang * 7.0 + t * 0.05, t * 0.06)) + 0.65 * noise(vec2(ang * 17.0 - t * 0.07, 7.0 + t * 0.09)) + 0.35 * noise(vec2(ang * 41.0 + t * 0.05, 3.0 - t * 0.13));
    shaft = ease(-0.12, 0.75, shaft) * exp(-len * 0.75) * (1.0 - ease(0.25, 1.05, abs(ang)));
    vec3 beam = vec3(0.45, 0.95, 0.95) * shaft;
    vec3 c = water + beam * 0.75;
    c += vec3(0.65, 1.0, 1.0) * net(vec2(p.x * 7.0, 2.6 / max(0.62 - p.y * 0.9, 0.05)), t * 0.16) * ease(0.24, 0.54, p.y) * 0.36;

    float floor1 = -0.215 + 0.018 * noise(a.x * 3.0 + 4.0), floor2 = -0.330 + 0.030 * noise(b.x * 2.1 + 9.0), floor3 = -0.455 + 0.035 * noise(g.x * 1.7 + 2.0);
    float sway = 0.0012 * sin(t * 0.8 + p.y * 30.0);
    float d = hall(vec2(a.x + sway, a.y - floor1), 0.115, 0.27, 1.0);
    vec3 tone = mix(water, vec3(0.012, 0.13, 0.225), 0.60) + beam * 0.30;
    c = mix(c, tone, (1.0 - ease(-px, px, d)) * 0.92);
    vec3 sand = mix(water, vec3(0.03, 0.22, 0.30), 0.6) + beam * 0.35;
    sand += vec3(0.4, 0.9, 0.9) * net(vec2(a.x * 9.0, 1.3 / max(0.07 + floor1 - a.y, 0.02)), t * 0.2) * 0.12 * ease(0.0, 0.07, floor1 - a.y);
    c = mix(c, sand, 1.0 - ease(floor1 - px * 2.0, floor1 + px * 2.0, a.y));

    d = hall(vec2(b.x + 0.21 + sway, b.y - floor2), 0.270, 0.46, 3.0);
    float edge = 1.0 - ease(0.0, 0.010, abs(d + 0.004));
    float flute = 0.5 + 0.5 * cos(fract(b.x / 0.27 + 0.5 + 0.21 / 0.27) * 270.0);
    tone = mix(vec3(0.006, 0.070, 0.140), water, 0.20) + beam * 0.20 + edge * vec3(0.05, 0.22, 0.25) * ease(-0.3, 0.3, b.y) + flute * vec3(0.004, 0.025, 0.035);
    c = mix(c, tone, 1.0 - ease(-px, px, d));
    sand = mix(water, vec3(0.012, 0.12, 0.19), 0.72) + beam * 0.24;
    sand += vec3(0.35, 0.85, 0.88) * net(vec2(b.x * 5.5, 0.9 / max(0.10 + floor2 - b.y, 0.02)), t * 0.2 + 3.0) * 0.20 * ease(0.0, 0.05, floor2 - b.y);
    c = mix(c, sand, 1.0 - ease(floor2 - px * 2.0, floor2 + px * 2.0, b.y));

    // near rocks and swaying weed
    float weed = 0.0;
    for (int i = 0; i < 16; i++) {
        float f = float(i), r = random(i + 60), side = r < 0.5 ? -1.0 : 1.0;
        float x = side * (0.42 + 0.52 * random(i + 90)), high = 0.10 + 0.20 * random(i + 130), y = (g.y - floor3 + 0.02) / high;
        float bend = 0.030 * sin(t * 0.55 + f * 1.3 + y * 2.6) * y * y;
        float w = 0.0062 * (1.0 - y) * (0.75 + 0.25 * sin(y * 26.0 + f));
        weed = max(weed, (1.0 - ease(w - px, w + px, abs(g.x - x - bend))) * step(y, 1.0));
    }
    c = mix(c, vec3(0.004, 0.035, 0.070), max(weed, 1.0 - ease(floor3 - px, floor3 + px, g.y)));

    for (int k = 0; k < 2; k++) {
        float cell = k == 0 ? 0.13 : 0.24;
        vec2 q = (k == 0 ? b : g) - vec2(0.0, t * (0.022 + 0.018 * float(k)));
        vec2 id = floor(q / cell), r = random2(ivec2(id) + 7 * k), v = random2(ivec2(id) + 300);
        if (v.x < 0.34) {
            vec2 at = (id + 0.25 + 0.5 * r) * cell;
            at.x += 0.008 * sin(t * 1.7 + r.x * TAU);
            float size = (0.0016 + 0.0050 * v.y * v.y) * (1.0 + float(k)), l = length(q - at);
            c += vec3(0.5, 0.95, 1.0) * ((1.0 - ease(0.0, 0.0011, abs(l - size))) * 0.42 + (1.0 - ease(size * 0.1, size * 0.35, length(q - at - vec2(-0.35, 0.35) * size))) * 0.6 + 0.05 * step(l, size));
        }
    }
    c += stars(g + vec2(t * 0.004, -t * 0.003), 0.085, 0.5, 0.0011) * vec3(0.25, 0.6, 0.65) * 0.55;
    show(c * 1.05, 0.55);
}
