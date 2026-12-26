in vec2 vUv;
uniform sampler2D uTex;
uniform vec2 uStep;
out vec4 fragColor;
void main() {
    vec3 c = texture(uTex, vUv + vec2(-uStep.x * 2.0, 0.0)).rgb + texture(uTex, vUv + vec2(0.0, uStep.y * 2.0)).rgb;
    c += texture(uTex, vUv + vec2(uStep.x * 2.0, 0.0)).rgb + texture(uTex, vUv + vec2(0.0, -uStep.y * 2.0)).rgb;
    c += (texture(uTex, vUv + vec2(-uStep.x, uStep.y)).rgb + texture(uTex, vUv + uStep).rgb) * 2.0;
    c += (texture(uTex, vUv + vec2(uStep.x, -uStep.y)).rgb + texture(uTex, vUv - uStep).rgb) * 2.0;
    fragColor = vec4(c / 12.0, 1.0);
}
