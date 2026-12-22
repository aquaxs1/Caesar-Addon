#version 330
// Animated sky from SoberClient by Violet (GPL-3.0), see NOTICE-SmoothSober.md

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <caesar:sky_common.glsl>
#moj_import <caesar:sky_aurora.glsl>

in vec3 skyDir;

out vec4 fragColor;

void main() {
    vec3 dir = normalize(skyDir);
    vec3 col = ys_aurora(dir, ColorModulator.x, ColorModulator.z, ModelOffset) * ColorModulator.y;
    if (dir.y > 0.05) {
        // shooting stars: a few lanes that each fire now and then, brightest high in the sky
        col += ys_meteors(dir, ColorModulator.x * 1.6, 0.8, vec3(0.92, 0.97, 1.0)) * smoothstep(0.05, 0.35, dir.y) * ColorModulator.y;
    }
    fragColor = vec4(ys_tonemap(col), 1.0);
}
