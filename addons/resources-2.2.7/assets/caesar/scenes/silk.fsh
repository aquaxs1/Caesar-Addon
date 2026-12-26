// Silk: cloth with long folds that move slowly, lit from the side.
float cloth(vec2 p, float t) {
    p.y += 0.30 * sin(1.15 * p.x + t) + 0.13 * sin(2.6 * p.x - 0.8 * t + 1.7);
    p.x += 0.26 * sin(1.35 * p.y - 0.7 * t + 0.6) + 0.08 * sin(3.4 * p.y + 1.1 * t);
    float slow = sin(0.75 * p.x + 0.35 * t) * 0.9;
    float h = 0.62 * sin(3.1 * p.y + 0.5 * p.x + slow + 0.4 * t);
    h += 0.34 * sin(6.3 * p.y - 0.9 * p.x + 1.6 * h - 0.5 * t + slow * 1.7);
    h += 0.13 * sin(13.0 * p.y + 1.7 * p.x + 2.4 * h + 0.6 * t);
    return h + 0.03 * sin(27.0 * p.y - 2.0 * p.x + 5.0 * h);
}

void main() {
    vec2 p = rotate(0.50) * place(0.8) * 1.65 + vec2(0.4, 0.25);
    float t = uTime * 0.13, e = 0.005;
    float h = cloth(p, t), hx = cloth(p + vec2(e, 0), t), hy = cloth(p + vec2(0, e), t);
    vec3 n = normalize(vec3((h - hx) / e, (h - hy) / e, 2.3));
    vec3 light = normalize(vec3(-0.25 + 0.15 * uLook.x, 0.80 - 0.1 * uLook.y, 0.75)), back = normalize(vec3(0.45, -0.85, 0.32));
    float lit = max(dot(n, light), 0.0), high = ease(-1.0, 1.0, h);
    float shine = pow(max(dot(n, normalize(light + vec3(0, 0, 1))), 0.0), 34.0);
    float wide = pow(max(dot(n, normalize(light + vec3(0, 0, 1))), 0.0), 7.0);
    float sheen = pow(max(dot(n, back), 0.0), 2.2);
    vec3 deep = vec3(0.018, 0.012, 0.055), body = vec3(0.23, 0.09, 0.50), crest = vec3(0.62, 0.30, 0.92);
    vec3 c = mix(deep, body, lit * (0.35 + 0.65 * high));
    c = mix(c, crest, wide * 0.62 * (0.25 + 0.75 * high));
    c += shine * vec3(1.0, 0.82, 0.96) * 0.42 * (0.4 + 0.6 * high);
    c += sheen * vec3(0.16, 0.20, 0.78) * 0.62;
    c *= 0.42 + 0.72 * ease(-1.05, 0.35, h);
    show(c * 1.15, 0.6);
}
