#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D DiffuseSampler0;
layout(std140) uniform PostUniforms { vec2 InSize; vec2 OutSize; };

layout(location=0) in vec2 texCoord;

layout(location=0) out vec4 fragColor;

const float THRESHOLD = 0.65;
const float KNEE = 0.2;

void main() {
    vec3 color = texture(DiffuseSampler0, texCoord).rgb;
    float brightness = max(max(color.r, color.g), color.b);
    // The alpha channel is the bloom mask: veil:core/bloom only blooms where it is 1.
    float amount = smoothstep(THRESHOLD, THRESHOLD + KNEE, brightness);
    fragColor = vec4(color * amount, amount);
}
