#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 uv;
out vec4 col;
out float param;
out vec3 viewPos;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    viewPos = Position;
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    // the effect's parameter rides in the whole part of u (u = local u + 2 * param)
    float id = floor(UV0.x * 0.5);
    uv = vec2(UV0.x - id * 2.0, UV0.y);
    param = id;
    col = Color;
}
