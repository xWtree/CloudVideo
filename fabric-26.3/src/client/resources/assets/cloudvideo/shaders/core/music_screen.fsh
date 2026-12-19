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
    const int columns = 6;
    ivec2 tile = ivec2(floor(texCoord0 * float(columns)));
    int nextIndex = (tile.y * columns + tile.x + 1) % (columns * columns);
    ivec2 nextTile = ivec2(nextIndex % columns, nextIndex / columns);
    vec2 nextUv = texCoord0 + vec2(nextTile - tile) / float(columns);
    vec4 first = texture(Sampler0, texCoord0);
    vec4 next = texture(Sampler0, nextUv);
    vec4 frame = mix(first, next, vertexColor.a);
    if (frame.a == 0.0) {
        discard;
    }
    fragColor = frame * vec4(vertexColor.rgb, 1.0) * ColorModulator;
}
