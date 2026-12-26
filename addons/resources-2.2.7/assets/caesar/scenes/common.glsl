// Shared by all animated backgrounds (LiveScenes.java): what the picture knows, random numbers, noise, stars, output.
uniform vec2 uSize;     // size of the picture in pixels
uniform float uTime;    // seconds
uniform vec4 uView;     // camera: right, up, closer, roll
uniform vec2 uLook;     // mouse, -1 to 1
uniform vec3 uRamp[5];  // palette from dark to light
uniform float uTint;    // how much the palette counts
in vec2 vUv;
out vec4 color;

const float TAU = 6.2831853;

uvec2 scramble(ivec2 cell) {
    uvec2 v = uvec2(cell) * uvec2(2246822519u, 3266489917u);
    v.x ^= v.y >> 15;
    v.y = v.y * 668265263u + v.x;
    v.y ^= v.x >> 13;
    v.x = v.x * 374761393u + v.y;
    v ^= v >> 16;
    return v;
}

vec2 random2(ivec2 cell) {
    return vec2(scramble(cell) & 0xFFFFFFu) / 16777216.0;
}

float random(ivec2 cell) {
    return random2(cell).x;
}

float random(int i) {
    return random2(ivec2(i, i * 57 + 13)).x;
}

vec2 slope(ivec2 c) {
    return random2(c) * 2.0 - 1.0;
}

// gradient noise, about -0.7 to 0.7
float noise(vec2 p) {
    ivec2 i = ivec2(floor(p));
    vec2 f = fract(p), k = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float a = dot(slope(i), f), b = dot(slope(i + ivec2(1, 0)), f - vec2(1, 0));
    float c = dot(slope(i + ivec2(0, 1)), f - vec2(0, 1)), d = dot(slope(i + ivec2(1, 1)), f - vec2(1, 1));
    return mix(mix(a, b, k.x), mix(c, d, k.x), k.y);
}

float noise(float x) {
    int i = int(floor(x));
    float f = fract(x);
    return mix(random(i), random(i + 1), f * f * (3.0 - 2.0 * f));
}

const mat2 TURN = mat2(1.616, 1.178, -1.178, 1.616);

float layers(vec2 p, int count) {
    float sum = 0.0, a = 0.5;
    for (int i = 0; i < count; i++) {
        sum += a * noise(p);
        p = TURN * p + 7.3;
        a *= 0.5;
    }
    return sum;
}

// a must be smaller than b, and pow() must not get a negative number: graphics cards differ there
float ease(float a, float b, float x) {
    return smoothstep(a, b, x);
}

float square(float x) {
    return x * x;
}

mat2 rotate(float a) {
    float s = sin(a), c = cos(a);
    return mat2(c, s, -s, c);
}

// picture coordinates: y from -0.5 to 0.5, moved by the camera; depth 1 = close, 0 = far away
vec2 place(float depth) {
    vec2 p = (vUv - 0.5) * vec2(uSize.x / uSize.y, 1.0);
    p = rotate(uView.w) * p / (1.0 + uView.z * (0.25 + 0.75 * depth));
    return p + (uView.xy + uLook * vec2(0.022, -0.014)) * (0.15 + 0.85 * depth);
}

// one layer of twinkling stars; size of a cell, share of cells with a star
vec3 stars(vec2 p, float cell, float share, float size) {
    vec2 g = p / cell;
    ivec2 id = ivec2(floor(g));
    vec2 r = random2(id), q = random2(id + 911);
    if (q.x > share) {
        return vec3(0);
    }
    float d = length(fract(g) - 0.12 - 0.76 * r) * cell;
    float bright = 0.25 + 0.75 * pow(q.y, 4.0);
    bright *= 0.72 + 0.28 * sin(uTime * (0.6 + 2.2 * r.x) + TAU * r.y);
    float s = size * (0.6 + 0.8 * q.y), px = 0.75 / uSize.y;
    float core = 1.0 - smoothstep(s - px, s + px * 1.6, d);
    float halo = exp(-d * d / (s * s * 9.0)) * 0.22;
    return bright * (core + halo) * mix(vec3(0.72, 0.84, 1.0), vec3(1.0, 0.86, 0.7), r.x);
}

vec3 palette(vec3 c) {
    float p = clamp(dot(c, vec3(0.299, 0.587, 0.114)), 0.0, 1.0) * 4.0;
    int i = int(min(p, 3.0));
    return mix(c, mix(uRamp[i], uRamp[i + 1], p - float(i)), uTint);
}

// last step of every scene: soft shoulder for the bright parts, palette, darker corners, no banding
void show(vec3 c, float corners) {
    c = max(c, 0.0);
    c = c * (1.0 + c * 0.15) / (1.0 + c * 0.45);
    c = palette(c);
    vec2 e = vUv - 0.5;
    c *= 1.0 - corners * smoothstep(0.12, 0.62, dot(e, e) * 1.25);
    c += (random(ivec2(gl_FragCoord.xy) + int(uTime * 60.0) * 7) - 0.5) / 255.0;
    color = vec4(c, 1.0);
}
