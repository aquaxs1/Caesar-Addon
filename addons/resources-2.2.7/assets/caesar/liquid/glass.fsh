// s0: width, height, margin, corner radius (pixels before any zoom)
// s1: kind, alpha, light, lens width
// s2: colour 1   s3: colour 2   (straight alpha)
// s4: bend, frost, colour split, mouse light
// s5: shadow size, shadow strength, shadow drop, round corners (0 = all, else 16 + 1 top left, 2 top right, 4 bottom left, 8 bottom right)
// s6: ripple x, y, radius, strength (pixels from the top left corner)
// s7: edge colour, edge strength
in vec2 vUv;
flat in vec4 s0, s1, s2, s3, s4, s5, s6, s7;
uniform sampler2D uSharp;
uniform sampler2D uFrost;
uniform vec2 uScreen;
uniform vec4 uMouse; // x, y, reach, strength
uniform float uTime;
out vec4 fragColor;

const vec2 LIGHT = vec2(-0.55, -0.835);

// signed distance to a box with soft corners and the direction to the edge
float shape(vec2 p, vec2 b, float r, out vec2 n) {
    float m = max(min(b.x, b.y), 0.01);
    r = min(r, m);
    float e = mix(2.6, 2.0, smoothstep(0.55, 1.0, r / m));
    vec2 q = abs(p) - b + r;
    vec2 s = vec2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    if (q.x > 0.0 && q.y > 0.0) {
        vec2 k = pow(q, vec2(e));
        float l = pow(k.x + k.y, 1.0 / e);
        vec2 g = pow(q / l, vec2(e - 1.0));
        float len = length(g);
        n = g / len * s;
        return (l - r) / len;
    }
    // inside the straight part: blend the direction so that the lens has no hard diagonal seam
    float w = max(r, 6.0) * 0.5;
    float t = smoothstep(-w, w, q.x - q.y);
    n = normalize(vec2(t, 1.0 - t)) * s;
    return max(q.x, q.y) - r;
}

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

vec3 scene(sampler2D t, vec2 px) {
    vec2 uv = clamp(px / uScreen, 0.001, 0.999);
    return textureLod(t, vec2(uv.x, 1.0 - uv.y), 0.0).rgb;
}

vec4 over(vec4 a, vec4 b) { // b over a, both straight alpha
    float o = b.a + a.a * (1.0 - b.a);
    return o <= 0.0001 ? vec4(0.0) : vec4((b.rgb * b.a + a.rgb * a.a * (1.0 - b.a)) / o, o);
}

void main() {
    int kind = int(s1.x + 0.5);
    vec2 full = s0.xy + 2.0 * s0.z;
    vec2 p = (vUv - 0.5) * full;                       // own pixels, centre = 0
    vec2 gx = vec2(dFdx(vUv.x), -dFdy(vUv.x)), gy = vec2(dFdx(vUv.y), -dFdy(vUv.y)); // own axes on the screen, for tilted windows
    float zoom = 1.0 / max(1e-6, length(gx) * full.x);
    vec2 here = vec2(gl_FragCoord.x, uScreen.y - gl_FragCoord.y);
    vec2 half_ = s0.xy * 0.5;
    vec2 n;
    float round_ = s0.w;
    int corners = int(s5.w + 0.5);
    if (corners > 0 && (corners & (p.y < 0.0 ? 1 : 4) * (p.x < 0.0 ? 1 : 2)) == 0) {
        round_ = 0.0;
    }
    float d = shape(p, half_, round_, n);
    n = normalize(n.x * normalize(gx) + n.y * normalize(gy));
    float cover = clamp(0.5 - d * zoom, 0.0, 1.0);
    float in_ = max(0.0, -d);
    vec4 o = vec4(0.0);
    vec2 toMouse = (here - uMouse.xy) / max(1.0, uMouse.z);
    float mouse = exp(-dot(toMouse, toMouse)) * uMouse.w * s4.w;

    if (kind == 0) {
        // glass: the scene, blurred in the middle and bent at the rim
        if (s5.y > 0.0 && d > -1.0) {
            vec2 sn;
            float sd = shape(p - vec2(0.0, s5.z), half_, s0.w, sn);
            float sh = s5.y / (1.0 + exp(clamp(sd / (max(1.0, s5.x) * 0.33), -20.0, 20.0)));
            o = vec4(0.0, 0.0, 0.0, sh);
        }
        if (cover > 0.0) {
            float t = clamp(in_ / max(1.0, s1.w), 0.0, 1.0);
            float edge = 1.0 - t;
            float slope = 1.0 - sqrt(max(0.0, 1.0 - edge * edge));   // quarter circle: flat inside, steep at the rim
            vec2 off = -n * slope * s4.x * zoom;
            vec3 c;
            if (slope > 0.002) {
                float cs = s4.z;
                vec3 a = vec3(scene(uSharp, here + off * (1.0 + cs)).r, scene(uSharp, here + off).g, scene(uSharp, here + off * (1.0 - cs)).b);
                vec3 f = scene(uFrost, here + off);
                c = mix(f, a, (1.0 - s4.y) * 1.0 + s4.y * smoothstep(0.0, 0.55, slope) * 0.75);
            } else {
                c = mix(scene(uFrost, here), scene(uSharp, here), 1.0 - s4.y);
            }
            float l = dot(c, vec3(0.299, 0.587, 0.114));
            c = mix(vec3(l), c, 1.28);                                 // keeps the colours alive behind the smoke
            float v = clamp(p.y / s0.y + 0.5, 0.0, 1.0);
            vec4 tint = mix(s2, s3, v);
            c = mix(c, tint.rgb, tint.a * mix(1.0, 0.42, smoothstep(0.0, 0.75, slope)));
            // light: sky side of the rim, its echo on the other side, and the mouse
            float side = dot(n, LIGHT);
            float line = exp(-in_ * zoom / 1.15);
            float inner = exp(-in_ / max(2.0, s1.w * 0.42));
            float spec = 0.16 + 0.95 * pow(max(side, 0.0), 1.6) + 0.55 * pow(max(-side, 0.0), 2.6);
            c += s1.z * (line * spec * 0.66 + inner * (0.030 + 0.070 * max(side, 0.0)));
            c *= 1.0 - 0.10 * inner * max(-side, 0.0);
            c += mouse * (line * 0.75 * s7.rgb + inner * 0.10 * s7.rgb + 0.030);
            c += (hash(gl_FragCoord.xy + fract(uTime) * 61.0) - 0.5) / 255.0 * 1.5;
            o = over(o, vec4(clamp(c, 0.0, 1.0), cover));
        }
    } else if (kind == 1) {
        // tile on the glass: soft fill, hairline that lights up near the mouse, ripple
        if (cover > 0.0) {
            float v = clamp(p.y / s0.y + 0.5, 0.0, 1.0);
            o = mix(s2, s3, v);
            float line = clamp(1.6 - in_ * zoom, 0.0, 1.0);
            float side = dot(n, LIGHT);
            float e = s7.a * (0.45 + 0.75 * max(side, 0.0) + 0.25 * max(-side, 0.0)) * line;
            vec2 q = p + half_ - s6.xy;
            float rd = length(q);
            if (s6.w > 0.0) {
                float far = (rd - s6.z) / 9.0;
                float ring = exp(-far * far) * 0.55 + (1.0 - smoothstep(s6.z - 26.0, s6.z, rd)) * 0.30;
                o = over(o, vec4(s7.rgb, clamp(ring * s6.w, 0.0, 1.0)));
            }
            float glow = mouse * (0.055 + 0.10 * exp(-in_ / 9.0));
            o = over(o, vec4(mix(vec3(1.0), s7.rgb, 0.5), clamp(glow, 0.0, 1.0)));
            o = over(o, vec4(mix(s7.rgb, vec3(1.0), 0.35), clamp(e + mouse * line * 0.85, 0.0, 1.0)));
            o.a *= cover;
        }
    } else if (kind == 2) {
        // gel: filled pill with a lit upper half and an inner glow
        if (cover > 0.0) {
            float v = clamp(p.y / s0.y + 0.5, 0.0, 1.0);
            o = mix(s2, s3, v);
            float side = dot(n, LIGHT);
            float line = exp(-in_ * zoom / 1.3);
            float inner = exp(-in_ / max(2.0, s0.y * 0.16));
            o.rgb += s1.z * (line * (0.10 + 0.55 * pow(max(side, 0.0), 1.5) + 0.22 * pow(max(-side, 0.0), 2.0)) + inner * 0.05);
            o.rgb += s1.z * 0.05 * (1.0 - smoothstep(0.0, 0.55, v));
            o.rgb += mouse * (0.05 + line * 0.5);
            o.rgb = clamp(o.rgb, 0.0, 1.0);
            o.a *= cover;
        }
        if (s5.y > 0.0) {
            float g = s5.y * exp(-pow(max(d, 0.0) / max(1.0, s5.x), 2.0) * 2.2) * (1.0 - cover);
            o = over(vec4(s2.rgb, g * s2.a), o);
        }
    } else {
        // glow or shadow alone
        float g = 1.0 / (1.0 + exp(clamp(d / (max(1.0, s5.x) * 0.33), -20.0, 20.0)));
        o = vec4(s2.rgb, s2.a * g);
    }
    o.a *= s1.y;
    if (o.a <= 0.0005) {
        discard;
    }
    fragColor = o;
}
