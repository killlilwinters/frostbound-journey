#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

// Vanilla's rendertype_lightning, for a light that is seen from beyond the land that is drawn: it stands where it stands, so that whatever is nearer hides it.

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;

layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;
layout(location = 2) out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    // never cut off by the far plane, only behind everything else
    gl_Position.z = max(gl_Position.z, 0.0);

    // The haze at the edge of the land does not swallow it. A blizzard does.
    vec3 seen = Position * min(1.0, FogRenderDistanceStart / max(length(Position), 0.001));
    sphericalVertexDistance = fog_spherical_distance(seen);
    cylindricalVertexDistance = fog_cylindrical_distance(seen);
    vertexColor = Color;
}
