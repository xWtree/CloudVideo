#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

float segment(vec2 p, vec2 start, vec2 end) {
    vec2 line = end - start;
    float along = clamp(dot(p - start, line) / dot(line, line), 0.0, 1.0);
    return length(p - start - along * line);
}

void main() {
    vec2 p = texCoord0 - 0.5;
#if ICON_KIND == 0
    float distance = max(-0.26 - p.x, (abs(p.y) + (p.x - 0.30) * 0.5) * 0.8944);
#elif ICON_KIND == 1
    float ring = abs(length(p + vec2(0.10)) - 0.24) - 0.053;
    float distance = min(ring, segment(p, vec2(0.08), vec2(0.38)) - 0.05);
#elif ICON_KIND == 2
    float distance = min(segment(p, vec2(-0.28), vec2(0.28)),
                         segment(p, vec2(-0.28, 0.28), vec2(0.28, -0.28))) - 0.053;
#elif ICON_KIND == 3
    float distance = min(segment(p, vec2(-0.14, -0.27), vec2(0.14, 0.0)),
                         segment(p, vec2(0.14, 0.0), vec2(-0.14, 0.27))) - 0.053;
#else
    float note = length((p - vec2(-0.12, 0.23)) * vec2(0.83, 1.0)) - 0.115;
    float stem = segment(p, vec2(0.02, 0.21), vec2(0.02, -0.34)) - 0.04;
    float flag = segment(p, vec2(0.02, -0.34), vec2(0.27, -0.23)) - 0.045;
    float distance = min(note, min(stem, flag));
#endif
    float edge = max(0.001, length(vec2(dFdx(distance), dFdy(distance))) * 0.65);
    fragColor = vertexColor * ColorModulator * texture(Sampler0, texCoord0);
    fragColor.a *= 1.0 - smoothstep(-edge, edge, distance);
}
