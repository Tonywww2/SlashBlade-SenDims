#version 150

// 刀特效的屏幕层：SA 命中瞬间的冲击帧（去色加对比、可选反相）、朝命中点的径向模糊和闪光。
// 在整帧世界画完之后、界面之前处理最终画面，开着光影包时也作用在光影合成后的结果上。
uniform sampler2D DiffuseSampler;
uniform float Mono;
uniform float Invert;
uniform float Flash;
uniform vec3 FlashColor;
uniform vec2 Center;
uniform float Radial;
uniform float Aspect;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    vec3 col;
    if (Radial > 0.001) {
        vec2 dir = uv - Center;
        col = vec3(0.0);
        for (int i = 0; i < 10; i++) {
            float k = 1.0 - Radial * 0.14 * float(i) / 10.0;
            col += texture(DiffuseSampler, Center + dir * k).rgb;
        }
        col /= 10.0;
    } else {
        col = texture(DiffuseSampler, uv).rgb;
    }
    float l = dot(col, vec3(0.299, 0.587, 0.114));
    vec3 mono = vec3(smoothstep(0.06, 0.72, l));
    col = mix(col, mono, clamp(Mono, 0.0, 1.0));
    col = mix(col, vec3(1.0) - col, clamp(Invert, 0.0, 1.0));
    vec2 d = uv - Center;
    d.x *= Aspect;
    float r = length(d);
    col += FlashColor * Flash * (exp(-r * r * 3.0) * 0.85 + 0.2);
    fragColor = vec4(col, 1.0);
}
