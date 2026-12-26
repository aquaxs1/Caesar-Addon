// Black Hole: light bends around it, so the far side of the glowing disc shows above and below.
const float INNER = 2.7, OUTER = 9.5;

vec4 disc(vec3 p, vec3 ray) {
    float r = length(p.xz);
    if (r < INNER || r > OUTER) {
        return vec4(0);
    }
    float a = atan(p.z, p.x), spin = 1.55 * pow(r, -1.5) * 3.2;
    // two copies of the pattern take turns, so that it never winds up
    float phase = uTime * 0.05, v = 0.0;
    for (int i = 0; i < 2; i++) {
        float k = fract(phase + 0.5 * float(i)), turn = a - spin * (k - 0.5) * 20.0;
        vec2 q = vec2(cos(turn), sin(turn)) * (2.2 + r * 0.12);
        float n = noise(vec2(r * 3.1, 3.0) + q * 1.1 + float(i) * 19.0) + 0.6 * noise(vec2(r * 8.7, 9.0) + q * 2.1) + 0.35 * noise(vec2(r * 21.0, 5.0) + q * 1.3);
        v += (0.5 + 0.62 * n) * (1.0 - abs(2.0 * k - 1.0));
    }
    float fade = ease(INNER, INNER + 0.5, r) * (1.0 - ease(OUTER * 0.42, OUTER, r));
    float heat = pow(INNER / r, 1.35);
    vec3 way = normalize(vec3(-p.z, 0.0, p.x));
    float speed = 0.62 * inversesqrt(r / INNER);
    float boost = pow(1.0 / (1.0 + speed * dot(way, ray)), 1.7);
    vec3 tone = mix(vec3(1.0, 0.27, 0.06), vec3(1.0, 0.80, 0.55), clamp(heat * boost * 0.72, 0.0, 1.0));
    float bright = (0.25 + 1.5 * v * v) * heat * boost * fade;
    return vec4(tone * bright * 1.55, clamp(fade * (0.35 + 0.75 * v), 0.0, 0.92));
}

void main() {
    vec2 s = place(0.6) * rotate(0.20);
    float turn = 0.35 + uView.x * 0.9 + uLook.x * 0.05, tilt = 0.135 + uView.y * 0.5 - uLook.y * 0.03;
    vec3 eye = 15.5 * vec3(sin(turn) * cos(tilt), sin(tilt), cos(turn) * cos(tilt));
    vec3 ahead = normalize(-eye), right = normalize(cross(ahead, vec3(0, 1, 0))), up = cross(right, ahead);
    vec3 v = normalize(ahead * 1.18 + (s.x - 0.0) * right + s.y * up), p = eye;
    vec3 around = cross(p, v);
    float spin = dot(around, around), open = 1.0, near = 100.0;
    vec3 c = vec3(0);
    p += v * (4.0 + 0.8 * random(ivec2(gl_FragCoord.xy)));
    bool gone = false;
    for (int i = 0; i < 96; i++) {
        float r2 = dot(p, p), r = sqrt(r2);
        near = min(near, r);
        if (r < 1.0) {
            gone = true;
            break;
        }
        if (r > 19.0 && dot(p, v) > 0.0) {
            break;
        }
        float dt = clamp(0.17 * (r - 0.75), 0.04, 1.1);
        // smaller steps where the disc is
        dt = min(dt, max(abs(p.y) * 0.75 / max(abs(v.y), 0.12), 0.09));
        vec3 q = p;
        v += -1.5 * spin * p / (r2 * r2 * r) * dt;
        p += v * dt;
        if (q.y * p.y < 0.0) {
            vec4 hit = disc(mix(q, p, q.y / (q.y - p.y)), normalize(v));
            c += open * hit.rgb;
            open *= 1.0 - hit.a;
            if (open < 0.02) {
                break;
            }
        }
    }
    if (!gone && open > 0.02) {
        vec3 d = normalize(v);
        vec2 sky = vec2(atan(d.x, d.z), asin(clamp(d.y, -1.0, 1.0)));
        vec3 far = vec3(0.006, 0.006, 0.013) + stars(sky, 0.026, 0.30, 0.0009) * 0.5 + stars(sky + 4.0, 0.075, 0.30, 0.0015) * 0.9 + stars(sky + 8.0, 0.26, 0.25, 0.0026);
        float cloud = ease(-0.05, 0.5, layers(sky * 2.0 + 3.0, 4));
        far += cloud * vec3(0.05, 0.022, 0.035);
        // a star exactly behind the hole would show as a full circle
        far *= ease(0.10, 0.30, distance(d, ahead));
        c += open * far;
    }
    // thin ring of light that circled the hole, and the glow around everything
    c += vec3(1.0, 0.62, 0.34) * 0.55 * exp(-pow((near - 1.52) * 9.0, 2.0)) * open;
    float d = length(s * vec2(0.8, 1.9));
    c += vec3(1.0, 0.36, 0.12) * 0.085 * exp(-d * 4.2);
    show(c * 1.12, 0.35);
}
