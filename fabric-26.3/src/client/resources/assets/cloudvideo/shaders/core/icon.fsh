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
#elif ICON_KIND == 5
    float distance = min(segment(p, vec2(-0.30, -0.12), vec2(0.0, 0.16)),
                         segment(p, vec2(0.0, 0.16), vec2(0.30, -0.12))) - 0.055;
#elif ICON_KIND == 6
    vec2 frameEdge = abs(p + vec2(0.0, 0.07)) - vec2(0.31, 0.20);
    float frame = abs(length(max(frameEdge, 0.0)) + min(max(frameEdge.x, frameEdge.y), 0.0)) - 0.043;
    float stand = segment(p, vec2(0.0, 0.14), vec2(0.0, 0.29));
    float base = segment(p, vec2(-0.16, 0.29), vec2(0.16, 0.29));
    float distance = min(frame, min(stand, base) - 0.043);
#elif ICON_KIND == 7
    float top = segment(p, vec2(-0.22, -0.23), vec2(0.30, -0.23));
    float middle = segment(p, vec2(-0.22, 0.0), vec2(0.30, 0.0));
    float bottom = segment(p, vec2(-0.22, 0.23), vec2(0.13, 0.23));
    float distance = min(top, min(middle, bottom)) - 0.05;
#elif ICON_KIND == 8
    vec2 folderEdge = abs(p - vec2(0.0, 0.05)) - vec2(0.30, 0.17);
    float outline = abs(length(max(folderEdge, 0.0)) + min(max(folderEdge.x, folderEdge.y), 0.0)) - 0.048;
    float tab = segment(p, vec2(-0.30, -0.12), vec2(-0.30, -0.25));
    float top = segment(p, vec2(-0.30, -0.25), vec2(-0.10, -0.25));
    float slope = segment(p, vec2(-0.10, -0.25), vec2(0.0, -0.12));
    float distance = min(outline, min(tab, min(top, slope)) - 0.048);
#elif ICON_KIND == 9
    vec2 axis = vec2(0.7071, 0.7071);
    vec2 rotated = vec2(dot(p, axis), dot(p, vec2(axis.x, -axis.y)));
    vec2 penEdge = abs(rotated) - vec2(0.095, 0.29);
    float pen = length(max(penEdge, 0.0)) + min(max(penEdge.x, penEdge.y), 0.0) - 0.015;
    float nib = length(p - vec2(-0.25, 0.25)) - 0.06;
    float distance = min(pen, nib);
#elif ICON_KIND == 10
    float top = segment(p, vec2(-0.32, -0.19), vec2(0.32, -0.19)) - 0.036;
    float bottom = segment(p, vec2(-0.32, 0.19), vec2(0.32, 0.19)) - 0.036;
    float handles = min(length(p - vec2(-0.13, -0.19)), length(p - vec2(0.13, 0.19))) - 0.096;
    float distance = min(handles, min(top, bottom));
#elif ICON_KIND == 11
    vec2 trianglePoint = p + vec2(0.12, 0.0);
    float triangle = max(-0.24 - trianglePoint.x, (abs(trianglePoint.y) + (trianglePoint.x - 0.28) * 0.55) * 0.87);
    float bar = segment(p, vec2(0.28, -0.24), vec2(0.28, 0.24)) - 0.047;
    float distance = min(triangle, bar);
#elif ICON_KIND == 12
    vec2 q = vec2(abs(p.x), p.y);
    float top = segment(q, vec2(0., -.32), vec2(.22, -.32));
    float side = segment(q, vec2(.22, -.32), vec2(.22, .32));
    float edgeBottom = segment(q, vec2(.22, .32), vec2(0., .16));
    float distance = min(top, min(side, edgeBottom)) - .041;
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
