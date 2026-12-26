// Gold Dust: drops of light at different distances, the near ones out of focus.
vec3 dust(vec2 p, float cell, float size, float blur, float share, float speed, int seed) {
    p += vec2(uTime * speed * 0.35, -uTime * speed);
    vec3 sum = vec3(0);
    ivec2 base = ivec2(floor(p / cell));
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            ivec2 id = base + ivec2(i, j);
            vec2 r = random2(id + seed), q = random2(id + seed + 400);
            if (q.x > share) {
                continue;
            }
            vec2 at = (vec2(id) + 0.5 + 0.42 * vec2(sin(uTime * 0.13 + TAU * r.x), cos(uTime * 0.11 + TAU * r.y))) * cell;
            float s = size * (0.45 + 0.75 * r.y), l = length(p - at) / s;
            float soft = max(blur, 1.4 / (uSize.y * s));
            float plate = 1.0 - ease(1.0 - soft, 1.0 + soft * 0.4, l);
            float ring = ease(0.55, 0.97, l) * plate;
            float beat = 0.45 + 0.55 * sin(uTime * (0.25 + 0.5 * q.y) + TAU * r.x);
            sum += (0.55 * plate + 0.55 * ring) * (0.35 + 0.65 * beat * beat) * mix(vec3(1.0, 0.50, 0.16), vec3(1.0, 0.86, 0.56), q.y);
        }
    }
    return sum;
}

void main() {
    vec2 p = place(0.2), m = place(0.5), n = place(1.0);
    vec3 c = mix(vec3(0.085, 0.040, 0.018), vec3(0.018, 0.010, 0.012), ease(0.0, 0.85, length(p - vec2(0.30, 0.16))));
    float t = uTime * 0.03;
    vec2 w = vec2(noise(p * 1.4 + t), noise(p * 1.4 - t + 5.0));
    float smoke = ease(-0.25, 0.55, layers(p * 1.9 + 1.5 * w + vec2(0, -t), 5));
    c += smoke * vec3(0.20, 0.090, 0.030) * exp(-length(p - vec2(0.28, 0.10)) * 1.5);
    // broad band of light from the upper right
    vec2 b = rotate(0.62) * (p - vec2(0.1, 0.0));
    float beam = exp(-pow(b.y * 3.2 + 0.25 * noise(b.x * 1.2 + t * 2.0), 2.0)) * ease(-1.1, 0.9, b.x);
    c += vec3(0.62, 0.32, 0.11) * beam * (0.36 + 0.14 * noise(b.x * 3.0 - t * 3.0));
    float lit = 0.42 + 1.10 * beam + 0.25 * smoke;
    c += dust(p, 0.026, 0.0012, 0.6, 0.62, 0.004, 10) * lit * 1.3;
    c += dust(p + 3.0, 0.055, 0.0024, 0.5, 0.60, 0.006, 60) * lit * 1.5;
    c += dust(m, 0.115, 0.0062, 0.40, 0.58, 0.010, 110) * lit * 1.05;
    c += dust(m + 7.0, 0.210, 0.0240, 0.20, 0.60, 0.013, 160) * lit * 0.42;
    c += dust(n, 0.380, 0.0640, 0.12, 0.62, 0.018, 210) * lit * 0.21;
    show(c * 1.2, 0.6);
}
