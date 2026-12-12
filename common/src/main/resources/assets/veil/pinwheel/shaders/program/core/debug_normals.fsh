#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D DiffuseSampler0;
uniform sampler2D VeilDynamicAlbedo;
uniform sampler2D VeilDynamicNormal;
layout(std140) uniform PostUniforms { vec2 InSize; vec2 OutSize; };

layout(location=0) in vec2 texCoord;

layout(location=0) out vec4 fragColor;

// Left half: albedo MRT. Right half: view-space normal MRT encoded to RGB.
void main() {
    vec3 albedo = texture(VeilDynamicAlbedo, texCoord).rgb;
    vec3 normal = clamp(texture(VeilDynamicNormal, texCoord).rgb, -1.0, 1.0) * 0.5 + 0.5;
    fragColor = vec4(texCoord.x < 0.5 ? albedo : normal, 1.0);
}
