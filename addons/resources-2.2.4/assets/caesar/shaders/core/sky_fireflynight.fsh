#version 330
// Animated sky from SoberClient by Violet (GPL-3.0), see NOTICE-SmoothSober.md

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <caesar:sky_common.glsl>
#moj_import <caesar:sky_fireflynight.glsl>

in vec3 skyDir;

out vec4 fragColor;

void main() {
    vec3 dir = normalize(skyDir);
    vec3 col = ys_fireflynight(dir, ColorModulator.x) * ColorModulator.y;
    fragColor = vec4(ys_tonemap(col), 1.0);
}
