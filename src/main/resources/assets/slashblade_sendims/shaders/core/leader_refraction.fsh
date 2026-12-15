#version 150

uniform sampler2D SceneSampler;
uniform vec2 InvScreenSize;
uniform vec2 RippleSize;
uniform float RipplePhase;
uniform float Strength;
uniform float WaveRadius;

in vec2 markerUV;
out vec4 fragColor;

vec3 scene(vec2 uv) {
    return texture(SceneSampler, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
}

void main() {
    vec2 p = (markerUV * 2.0 - 1.0) * vec2(1.0, -1.0);
    vec2 aspect = vec2(InvScreenSize.x / InvScreenSize.y, 1.0);
    vec2 uv = gl_FragCoord.xy * InvScreenSize;
    float t = RipplePhase;

    // Spectators get only the small target-centered ripple.
    if (WaveRadius <= 0.0) {
        float r = length(p);
        float radius = 0.075 + 0.88 * (1.0 - (1.0 - t) * (1.0 - t));
        float d = (r - radius) * 12.0;
        float band = exp(-d * d);
        float fade = (1.0 - smoothstep(0.18, 1.0, t)) * (1.0 - smoothstep(0.62, 1.0, r));
        float alpha = Strength * fade * min(1.0, 0.18 + band);
        if (alpha < 0.008) discard;
        vec2 warp = p / max(r, 0.05) * min(RippleSize * 0.135, aspect * 0.023);
        fragColor = vec4(scene(uv + warp * band * fade * Strength), alpha);
        return;
    }

    // The clipped quad is square in pixels. Use screen heights so the front stays circular.
    p *= RippleSize.y;
    float r = length(p);
    float halfWidth = mix(0.036, 0.082, t);
    float d = (r - WaveRadius) / halfWidth;
    float kick = (1.0 - smoothstep(0.0, 0.40, t)) * (1.0 - smoothstep(0.16, 0.38, r));
    if (abs(d) > 3.3 && kick < 0.005) discard;
    float fade = 1.0 - smoothstep(0.93, 1.0, t);
    float crest = exp(-d * d);
    float trough = exp(-(d + 1.15) * (d + 1.15));
    float alpha = Strength * fade * min(1.0, crest + 0.78 * trough + 0.62 * kick);
    if (alpha < 0.008) discard;

    // Opposite compression on the two sides of the front, then a clean return to the scene.
    vec2 direction = p / max(r, 0.025) * aspect;
    vec2 recoil = vec2(cos(28.6 * t), -0.56 * cos(35.5 * t)) * (0.0085 * kick) * aspect;
    vec2 delta = (direction * (0.027 * crest - 0.019 * trough) + recoil) * fade * Strength;
    vec2 center = uv + delta;
    float blur = min(1.0, crest + 0.65 * trough + 0.22 * kick);
    vec2 ray = direction * (0.008 + 0.024 * blur) * Strength;
    vec3 base = scene(center);
    vec3 ahead = scene(center + ray * 0.24);
    vec3 behind = scene(center - ray * 0.30);
    vec3 taps = base * 0.24 + ahead * 0.18 + behind * 0.25
              + scene(center - ray * 0.63) * 0.21 + scene(center - ray) * 0.12;
    vec3 warped = mix(base, taps, blur);

    // A narrow highlight keeps the wave readable even against open sky.
    float rim = exp(-d * d * 19.0);
    // Modulate exposure identically in all channels. No tint or spectral separation.
    warped *= 1.0 - trough * 0.20 + crest * 0.06 + rim * 0.24;
    fragColor = vec4(warped, alpha);
}
