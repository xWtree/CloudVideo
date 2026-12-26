#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

void main() {
    // RG 是时间相位的高低字节，B 是屏幕亮度，A 用于两首歌之间的平滑过渡。
    float phase = dot(floor(vertexColor.rg * 255.0 + 0.5), vec2(256.0, 1.0)) * (628.31853072 / 65536.0);
    vec2 s = vec2(.22 + .21 * cos(phase), .21 + .20 * sin(phase * 1.30));
    vec2 t = vec2(.40 + .28 * sin(phase * .86), .40 + .22 * cos(phase * .73));
    vec2 ds = texCoord0 - s;
    vec2 dt = texCoord0 - t;
    float rise = 1.0 / (1.0 + 6.0 * dot(ds * ds, vec2(1., 1.3)));
    float warmth = .69 / (1.0 + 10.0 * dot(dt * dt, vec2(1., 1.35)));
    float lum = .70 - .16 * texCoord0.x - .23 * texCoord0.y;
    vec3 cool = mix(texelFetch(Sampler0, ivec2(0, 0), 0).rgb, texelFetch(Sampler0, ivec2(1, 0), 0).rgb, rise);
    vec3 base = mix(cool, texelFetch(Sampler0, ivec2(3, 0), 0).rgb, .26 + .65 * texCoord0.y);
    vec3 rgb = vec3(9., 10.5, 12.) / 255. + lum * mix(base, texelFetch(Sampler0, ivec2(2, 0), 0).rgb, warmth);
    // 浅色唱片也需要给白色歌词留下对比度。
    rgb *= min(1., .48 / max(.001, dot(rgb, vec3(.2126, .7152, .0722))));
    fragColor = vec4(rgb * vertexColor.b, vertexColor.a) * ColorModulator;
}
