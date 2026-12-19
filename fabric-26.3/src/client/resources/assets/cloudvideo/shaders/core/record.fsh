#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 point = texCoord0 - 0.5;
    float radius = length(point);
    float aa = max(fwidth(radius), 0.005);
    float coverage = 1.0 - smoothstep(0.49 - aa, 0.49 + aa, radius);
    float angle = atan(point.y, point.x);
    float groove = 0.5 + 0.5 * cos(radius * 165.0);
    float reflection = pow(max(0.0, cos(2.0 * (angle - 0.65))), 7.0);
    float outerRim = smoothstep(0.45, 0.48, radius);
    vec3 color = vec3(0.072, 0.078, 0.093)
        + vec3(0.08, 0.09, 0.12) * (0.24 * groove + 0.65 * reflection + 0.38 * outerRim);
    fragColor = vec4(color, coverage) * vertexColor * ColorModulator;
}
