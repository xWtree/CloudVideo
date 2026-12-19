#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 dx = dFdx(texCoord0);
    vec2 dy = dFdy(texCoord0);
    vec2 size = 1.0 / max(vec2(length(vec2(dx.x, dy.x)), length(vec2(dx.y, dy.y))), vec2(0.00001));
    vec2 halfSize = size * 0.5;
    float shortSide = min(size.x, size.y);
#if RADIUS_AXIS == 1
    float reference = size.x;
#elif RADIUS_AXIS == 2
    float reference = size.y;
#else
    float reference = shortSide;
#endif
    // 四角位序为左上、右上、左下、右下。
    int corner = (texCoord0.x >= 0.5 ? 1 : 0) + (texCoord0.y >= 0.5 ? 2 : 0);
    float radius = (CORNER_MASK & (1 << corner)) != 0 ? min(CORNER_RADIUS * reference, shortSide * 0.5) : 0.0;
    vec2 edge = abs((texCoord0 - 0.5) * size) - halfSize + vec2(radius + 0.5);
    float distance = length(max(edge, 0.0)) + min(max(edge.x, edge.y), 0.0) - radius;
    float coverage = 1.0 - smoothstep(-0.75, 0.75, distance);
    fragColor = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
#ifdef PREVIEW_RED
    float glow = 1.0 - smoothstep(0.08, 0.9, length(texCoord0 * vec2(0.9, 1.0) - vec2(0.16, 0.24)));
    fragColor.rgb = mix(fragColor.rgb, vec3(PREVIEW_RED, PREVIEW_GREEN, PREVIEW_BLUE), glow * 0.78);
#endif
    fragColor.a *= coverage;
}
