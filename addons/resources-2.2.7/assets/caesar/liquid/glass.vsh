in vec2 Position;
in vec2 UV;
in vec4 Color;
uniform vec2 uScreen;
uniform sampler2D uShapes;
out vec2 vUv;
flat out vec4 s0, s1, s2, s3, s4, s5, s6, s7;

void main() {
    int id = int(Color.r * 255.0 + 0.5) + int(Color.g * 255.0 + 0.5) * 256;
    ivec2 at = ivec2((id % 32) * 8, id / 32);
    s0 = texelFetch(uShapes, at, 0);
    s1 = texelFetch(uShapes, at + ivec2(1, 0), 0);
    s2 = texelFetch(uShapes, at + ivec2(2, 0), 0);
    s3 = texelFetch(uShapes, at + ivec2(3, 0), 0);
    s4 = texelFetch(uShapes, at + ivec2(4, 0), 0);
    s5 = texelFetch(uShapes, at + ivec2(5, 0), 0);
    s6 = texelFetch(uShapes, at + ivec2(6, 0), 0);
    s7 = texelFetch(uShapes, at + ivec2(7, 0), 0);
    vUv = UV;
    gl_Position = vec4(Position.x / uScreen.x * 2.0 - 1.0, 1.0 - Position.y / uScreen.y * 2.0, 0.0, 1.0);
}
