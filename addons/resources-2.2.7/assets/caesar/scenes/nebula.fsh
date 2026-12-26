// Nebula: glowing gas and dark dust in front of many stars.
void main() {
    vec2 p = place(0.45) * 1.25 + vec2(0.22, -0.10);
    float t = uTime * 0.010;
    vec2 w = vec2(layers(p * 0.9 + vec2(t, 4.0), 4), layers(p * 0.9 + vec2(9.0, -t), 4));
    vec2 v = vec2(layers(p * 1.6 + 0.9 * w + vec2(3.0, t * 1.6), 4), layers(p * 1.6 + 0.9 * w + vec2(-t, 17.0), 4));
    float gas = layers(p * 1.25 + 0.95 * v + 0.6 * w, 7), fine = layers(p * 2.7 + 1.1 * v + 1.3 - t, 6);
    float arm = exp(-pow((p.y - 0.42 * p.x - 0.35 * w.x + 0.05) * 1.75, 2.0));
    float body = ease(-0.42, 0.62, gas + 0.42 * arm - 0.08) * (0.30 + 0.70 * arm);
    vec2 h1 = p - vec2(0.42, 0.10), h2 = p - vec2(-0.55, -0.22);
    float heart = exp(-dot(h1, h1) * 3.8), second = exp(-dot(h2, h2) * 5.0);
    float dust = ease(-0.04, 0.42, fine + 0.30 * w.y);
    vec3 c = vec3(0.007, 0.009, 0.024) + vec3(0.012, 0.020, 0.060) * arm;
    vec3 tone = mix(vec3(0.07, 0.20, 0.68), vec3(0.78, 0.12, 0.46), ease(-0.34, 0.34, v.y + 0.5 * w.x + 0.22 * p.x));
    tone = mix(tone, vec3(0.08, 0.62, 0.72), second * 0.75);
    c += tone * body * (0.26 + 0.62 * body);
    c += vec3(1.0, 0.50, 0.22) * heart * body * body * 0.85;
    c += vec3(1.0, 0.82, 0.66) * pow(heart, 6.0) * body * 0.42;
    c += vec3(0.20, 0.72, 0.90) * pow(second, 3.0) * body * 0.22;
    // threads of brighter gas
    float thread = pow(1.0 - clamp(abs(gas - 0.06) * 5.0, 0.0, 1.0), 4.0);
    c += tone * thread * 0.30 * arm;
    float dark = dust * (0.25 + 0.75 * arm);
    c *= mix(vec3(1.0), vec3(0.24, 0.16, 0.15), dark * 0.88);
    float clear = 1.0 - 0.85 * dark;
    vec2 f = place(0.10), m = place(0.22), n = place(0.40);
    c += stars(f, 0.019, 0.20, 0.0005) * 0.55 * clear;
    c += stars(rotate(0.5) * m + 5.0, 0.052, 0.27, 0.0009) * 0.85 * clear;
    c += stars(n + 11.0, 0.17, 0.30, 0.0016) * 1.1;
    // a few near stars with a cross of light
    vec2 g = n / 0.66 + 2.4;
    ivec2 id = ivec2(floor(g));
    vec2 r = random2(id + 40), d = (fract(g) - 0.25 - 0.5 * r) * 0.66;
    float beat = 0.8 + 0.2 * sin(uTime * 0.9 + TAU * r.x), size = 0.012 + 0.014 * r.y;
    float cross = exp(-abs(d.x) / size) * exp(-abs(d.y) * 700.0) + exp(-abs(d.y) / size) * exp(-abs(d.x) * 700.0);
    c += (cross * 0.6 + exp(-dot(d, d) / (size * size * 0.030)) + 0.14 * exp(-length(d) / (size * 1.4))) * beat * mix(vec3(0.7, 0.85, 1.0), vec3(1.0, 0.8, 0.62), r.y);
    show(c * 1.45, 0.5);
}
