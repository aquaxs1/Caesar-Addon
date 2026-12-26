// Liquid Drops: glass drops that melt into each other over soft colours.
const int COUNT = 9;

vec3 behind(vec2 p, float t) {
    vec2 w = vec2(sin(1.7 * p.y + t) + 0.5 * sin(3.1 * p.x - t * 0.7), cos(1.5 * p.x - t * 0.8) + 0.5 * cos(2.7 * p.y + t * 0.6));
    vec2 q = p + 0.28 * w;
    vec3 c = mix(vec3(0.030, 0.022, 0.075), vec3(0.10, 0.06, 0.32), ease(-0.6, 0.7, q.y + 0.3 * q.x));
    c = mix(c, vec3(0.80, 0.16, 0.42), 0.85 * exp(-dot(q - vec2(0.55, -0.22), q - vec2(0.55, -0.22)) * 3.6));
    c = mix(c, vec3(1.0, 0.50, 0.22), 0.80 * exp(-dot(q - vec2(0.82, -0.42), q - vec2(0.82, -0.42)) * 5.5));
    c = mix(c, vec3(0.12, 0.34, 0.86), 0.80 * exp(-dot(q - vec2(-0.62, 0.26), q - vec2(-0.62, 0.26)) * 3.4));
    c = mix(c, vec3(0.10, 0.66, 0.76), 0.55 * exp(-dot(q - vec2(-0.88, -0.34), q - vec2(-0.88, -0.34)) * 5.0));
    return c;
}

vec3 drop(int i, float t) {
    float f = float(i), r = random(i + 3), s = random(i + 41);
    vec2 at = vec2(0.80 * sin(t * (0.26 + 0.17 * r) + f * 2.4), 0.36 * sin(t * (0.21 + 0.19 * s) + f * 1.7 + 0.6));
    return vec3(at, 0.050 + 0.085 * s);
}

// distance to the melted shape, negative inside
float melted(vec2 p, float t) {
    float sum = 0.0;
    for (int i = 0; i < COUNT; i++) {
        vec3 d = drop(i, t);
        sum += exp(-(length(p - d.xy) - d.z) * 19.0);
    }
    return -log(sum + 1.0e-6) / 19.0;
}

void main() {
    vec2 p = place(0.7), far = place(0.2);
    float t = uTime * 0.36, e = 0.004;
    vec3 c = behind(far, t * 0.35);
    float d = melted(p, t);
    float shade = melted(p + vec2(-0.012, 0.030), t);
    c *= 1.0 - 0.42 * (1.0 - ease(-0.02, 0.075, shade)) * ease(-0.01, 0.02, d);
    if (d < 0.004) {
        vec2 g = vec2(melted(p + vec2(e, 0), t) - d, melted(p + vec2(0, e), t) - d) / e;
        float depth = clamp(-d / 0.072, 0.0, 1.0), high = sqrt(depth * (2.0 - depth)), edge = 1.0 - depth;
        vec3 n = normalize(vec3(g * edge * edge * 1.6, 0.30 + high));
        vec2 bent = g * edge * edge * 0.26;
        vec3 glass;
        glass.r = behind(far - bent * 0.92 - p * 0.03, t * 0.35).r;
        glass.g = behind(far - bent - p * 0.03, t * 0.35).g;
        glass.b = behind(far - bent * 1.08 - p * 0.03, t * 0.35).b;
        glass = glass * 1.16 + 0.018;
        vec3 l1 = normalize(vec3(-0.5, 0.75, 0.55)), l2 = normalize(vec3(0.6, -0.65, 0.45));
        float s1 = pow(max(dot(n, normalize(l1 + vec3(0, 0, 1))), 0.0), 60.0), s2 = pow(max(dot(n, normalize(l2 + vec3(0, 0, 1))), 0.0), 34.0);
        float rim = pow(edge, 5.0);
        glass += s1 * 0.95 + s2 * vec3(1.0, 0.72, 0.62) * 0.34;
        glass += rim * (0.10 + 0.55 * ease(-0.2, 1.0, dot(g, vec2(-0.55, 0.83)))) * vec3(0.92, 0.95, 1.0);
        c = mix(glass, c, ease(-0.75 / uSize.y, 0.75 / uSize.y, d));
    }
    show(c * 1.1, 0.4);
}
