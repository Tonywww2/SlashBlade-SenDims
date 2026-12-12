#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 markerUV;
out vec3 shardCorner;

void main() {
    markerUV = UV0;
    shardCorner = Color.rgb;
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}
