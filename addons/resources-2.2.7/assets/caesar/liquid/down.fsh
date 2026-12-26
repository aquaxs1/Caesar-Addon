in vec2 vUv;
uniform sampler2D uTex;
uniform vec2 uStep; // half a pixel of the source
out vec4 fragColor;
void main() {
    vec3 c = texture(uTex, vUv).rgb * 4.0;
    c += texture(uTex, vUv - uStep).rgb + texture(uTex, vUv + uStep).rgb;
    c += texture(uTex, vUv + vec2(uStep.x, -uStep.y)).rgb + texture(uTex, vUv - vec2(uStep.x, -uStep.y)).rgb;
    fragColor = vec4(c / 8.0, 1.0);
}
