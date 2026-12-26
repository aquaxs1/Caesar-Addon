// Aurora Lake: northern lights over mountains, mirrored in a quiet lake.
const float SHORE = -0.16;

float curtain(vec2 q, float t) {
    q.x += 0.9 * noise(q * vec2(0.55, 0.32) + vec2(t * 0.6, 3.0)) + 0.35 * noise(q * vec2(1.7, 0.6) - vec2(t, 8.0));
    float line = noise(vec2(q.x * 0.75, q.y * 0.16 + t * 0.35));
    float band = exp(-line * line * 190.0);
    float rays = 0.45 + 0.9 * (0.5 + 0.7 * noise(vec2(q.x * 7.0 + t * 2.0, q.y * 0.4)));
    return band * rays * (0.40 + 0.75 * ease(-0.30, 0.25, noise(q * 0.21 + vec2(t * 0.4, 21.0))));
}

vec3 heaven(vec2 p, float detail) {
    float up = p.y - SHORE;
    vec3 c = mix(vec3(0.035, 0.085, 0.13), vec3(0.008, 0.013, 0.04), ease(0.0, 0.55, up));
    if (detail > 0.5) {
        vec2 s = p + uView.xy * 0.1;
        c += stars(s, 0.026, 0.18, 0.0006) * 0.55 + stars(rotate(0.4) * s + 3.7, 0.073, 0.26, 0.0010) * 0.9 + stars(s + 9.1, 0.23, 0.22, 0.0017);
    }
    vec3 ray = normalize(vec3(p.x, up + 0.03, 0.85)), sum = vec3(0);
    float t = uTime * 0.045, shake = random(ivec2(gl_FragCoord.xy));
    for (int i = 0; i < 22; i++) {
        float k = (float(i) + shake) / 22.0;
        float far = (0.75 + 0.62 * k) / (ray.y + 0.09);
        float d = curtain(ray.xz * far + vec2(uView.x * 0.4, 0.0), t);
        vec3 tone = mix(vec3(0.10, 1.0, 0.52), vec3(0.42, 0.30, 1.0), ease(0.12, 0.75, k));
        tone = mix(tone, vec3(0.95, 0.24, 0.62), ease(0.70, 1.0, k));
        sum += tone * d * exp(-2.6 * k) * ease(0.0, 0.10, k);
    }
    c += sum * 0.23 * ease(0.0, 0.10, up);
    return c;
}

float ridge(float x, float height, float scale, float seed) {
    float h = 0.0, a = 0.5;
    x = x * scale + seed;
    for (int i = 0; i < 6; i++) {
        h += a * abs(noise(x) * 2.0 - 1.0);
        x = x * 2.07 + 3.1;
        a *= 0.48;
    }
    return height * (1.0 - h);
}

// row of firs standing on the shore
float firs(vec2 p, float cell, float height, float seed) {
    float hit = 0.0;
    float n = floor(p.x / cell);
    for (float i = -1.0; i <= 1.0; i++) {
        float id = n + i, r = random(int(id + seed * 77.0)), s = random(int(id * 3.0 + seed * 31.0));
        float top = height * (0.45 + 0.55 * r), x = abs(p.x - (id + 0.25 + 0.5 * s) * cell);
        float y = p.y / top;
        float branch = fract(y * 7.0) * 0.16;
        float w = (1.0 - y) * (0.30 + branch) * top * 0.62;
        hit = max(hit, (1.0 - ease(w - 0.0012, w + 0.0012, x)) * step(0.0, y) * step(y, 1.0));
    }
    return hit;
}

void main() {
    vec2 far = place(0.10), mid = place(0.35), near = place(0.75);
    float line = far.y - SHORE;
    bool water = line < 0.0;
    vec2 s = far;
    float wave = 0.0;
    if (water) {
        float depth = -line;
        wave = noise(vec2(far.x * 9.0 / (0.12 + depth * 2.2), log(depth + 0.02) * 16.0 + uTime * 0.55));
        s = vec2(far.x + wave * depth * 0.10, SHORE + depth * (1.0 + 0.12 * wave) + 0.004);
    }
    vec3 c = heaven(s, water ? 0.0 : 1.0);
    float y = s.y - SHORE;
    float back = ridge(mid.x + (s.x - far.x), 0.235, 1.9, 4.0), front = ridge(near.x * 0.8 + (s.x - far.x), 0.125, 3.0, 17.0);
    float px = 1.2 / uSize.y;
    float light = 0.55 + 0.45 * noise(uTime * 0.23);
    vec3 rock = mix(vec3(0.020, 0.045, 0.070), vec3(0.045, 0.12, 0.13) * (0.7 + 0.5 * light), ease(0.03, 0.17, y));
    float snow = ease(0.55, 0.95, y / max(back, 0.01)) * (0.5 + 0.5 * noise(vec2(s.x * 40.0, y * 90.0)));
    rock += snow * vec3(0.05, 0.12, 0.12) * light;
    c = mix(rock, c, ease(back - px, back + px, y));
    c = mix(vec3(0.010, 0.022, 0.036), c, ease(front - px, front + px, y));
    c = mix(c, vec3(0.05, 0.15, 0.17) * (0.55 + 0.45 * light), 0.55 * exp(-y * 26.0));
    float trees = firs(vec2(near.x + 1.7 + (s.x - far.x), y), 0.021, 0.060, 5.0) * ease(0.18, 0.55, abs(near.x + 0.08));
    c = mix(c, vec3(0.004, 0.009, 0.016), trees);
    if (water) {
        float depth = -line;
        c *= 0.66 - 0.30 * ease(0.0, 0.36, depth);
        c += vec3(0.02, 0.06, 0.07) * exp(-depth * 60.0);
        c += max(wave, 0.0) * vec3(0.012, 0.045, 0.045) * light;
    }
    show(c * 1.25, 0.5);
}
