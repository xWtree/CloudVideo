#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
layout(location = 2) in vec4 vertexColor;
layout(location = 3) in vec2 texCoord0;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 dx = dFdx(texCoord0);
    vec2 dy = dFdy(texCoord0);
    vec2 texels = fwidth(texCoord0) * vec2(textureSize(Sampler0, 0));
    float coverage;
    // 缩小时按屏幕像素面积取样，保留小字号汉字的细笔画。
    if (max(texels.x, texels.y) > 1.35) {
        // 字形共用图集。采样偏移过大会读到相邻字形，在文字边沿留下竖线。
        vec2 limit = 0.45 / vec2(textureSize(Sampler0, 0));
        vec2 a = clamp((dx + dy) * 0.25, -limit, limit);
        vec2 b = clamp((dx - dy) * 0.25, -limit, limit);
        coverage = 0.25 * (texture(Sampler0, texCoord0 + a).r + texture(Sampler0, texCoord0 - a).r
                         + texture(Sampler0, texCoord0 + b).r + texture(Sampler0, texCoord0 - b).r);
    } else {
        coverage = texture(Sampler0, texCoord0).r;
    }
    fragColor = vertexColor * ColorModulator;
    // 去掉极弱的图集边缘残留，同时保留笔画的灰度过渡。
    fragColor.a *= max(0.0, (coverage - 0.035) / 0.965);
}
