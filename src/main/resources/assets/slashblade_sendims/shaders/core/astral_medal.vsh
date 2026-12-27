#version 150

uniform mat4 AstralProjection;
in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec2 q;
flat out float layer;
flat out float aux;
flat out float vertical;
flat out float fade;

void main() {
    gl_Position = AstralProjection * vec4(Position, 1.0);
    q = UV0;
    layer = floor(Color.r * 255.0 + 0.5);
    aux = Color.g;
    vertical = Color.b;
    fade = Color.a;
}
