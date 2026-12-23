#version 150
in vec3 Position;
out vec2 ndcPos;
void main() {
    ndcPos = Position.xy * 2.0 - 1.0;
    gl_Position = vec4(ndcPos, 1.0, 1.0);
}
