#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 vertexColor;
out vec2 texCoord0;
// x = packed per-cloud seed, y = face or style. Constant across a quad, so interpolating the
// pair as floats is exact.
flat out vec2 cloudSeed;
out float vertexDistance;
out vec3 viewPoint;

void main() {
    vec4 viewPos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * viewPos;

    vertexColor = Color;
    texCoord0 = UV0;
    cloudSeed = vec2(UV2);
    // View-space Z is negative in front of the camera, so use the vector length.
    viewPoint = viewPos.xyz;
    vertexDistance = length(viewPoint);
}
