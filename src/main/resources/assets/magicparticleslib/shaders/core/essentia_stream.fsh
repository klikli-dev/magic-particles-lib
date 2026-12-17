#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 vertexColor;
layout(location = 3) in vec2 texCoord0;

layout(location = 0) out vec4 fragColor;

void main() {
    // V runs along the whole stream and can exceed 1 on long trails or while draining.
    // The texture is tileable, so wrapping with fract() keeps the sampler wrap mode out of the pipeline setup.
    vec2 wrappedUv = fract(texCoord0);
    vec4 sampled = texture(Sampler0, wrappedUv) * vertexColor;
    fragColor = apply_fog(
            sampled,
            sphericalVertexDistance,
            cylindricalVertexDistance,
            FogEnvironmentalStart,
            FogEnvironmentalEnd,
            FogRenderDistanceStart,
            FogRenderDistanceEnd,
            FogColor
    );
}
