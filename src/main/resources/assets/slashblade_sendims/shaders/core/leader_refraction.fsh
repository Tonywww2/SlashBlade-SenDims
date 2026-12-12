#version 150

uniform sampler2D SceneSampler;
uniform vec2 InvScreenSize;
uniform vec2 RippleSize;
uniform float RipplePhase;

in vec2 markerUV;
out vec4 fragColor;

void main() {
    vec2 p = (markerUV * 2.0 - 1.0) * vec2(1.0, -1.0);
    float distanceToCenter = length(p);
    float edge = 1.0 - smoothstep(0.67, 1.0, distanceToCenter);
    float fade = 1.0 - smoothstep(0.0, 1.0, RipplePhase);
    float radius = 0.10 + 0.87 * (1.0 - (1.0 - RipplePhase) * (1.0 - RipplePhase));
    float waveDistance = (distanceToCenter - radius) * 11.0;
    float band = exp(-waveDistance * waveDistance);
    float shadowDistance = (distanceToCenter - radius - 0.08) * 10.0;
    float darkBand = exp(-shadowDistance * shadowDistance);
    vec2 direction = p / max(distanceToCenter, 0.08);
    vec2 shiver = vec2(sin(RipplePhase * 74.0 + p.y * 10.0), cos(RipplePhase * 88.0 - p.x * 9.0));
    vec2 shift = direction * (band - darkBand * 0.67) * 0.11 + shiver * 0.030 * edge;
    vec2 uv = gl_FragCoord.xy * InvScreenSize;
    vec2 delta = shift * RippleSize * fade;
    vec3 warped = texture(SceneSampler, clamp(uv + delta, vec2(0.0), vec2(1.0))).rgb;
    float split = 0.19 * band;
    warped.r = mix(warped.r, texture(SceneSampler, clamp(uv + delta * 1.33, vec2(0.0), vec2(1.0))).r, split);
    warped.b = mix(warped.b, texture(SceneSampler, clamp(uv + delta * 0.69, vec2(0.0), vec2(1.0))).b, split);
    float alpha = fade * edge * (0.31 + band * 0.69);
    if (alpha < 0.008) discard;
    fragColor = vec4(warped, alpha);
}
