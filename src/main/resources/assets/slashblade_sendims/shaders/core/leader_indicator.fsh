#version 150

uniform sampler2D GlyphSampler;
uniform int Shape;
uniform float Progress;
uniform float Blue;
uniform float ImpactAge;

in vec2 markerUV;
in vec3 shardCorner;
out vec4 fragColor;

float releaseFlash(float progress) {
    float distanceToFlash = (progress - 0.92) / 0.080;
    return exp(-distanceToFlash * distanceToFlash);
}

float edgeFade(vec2 p) {
    return 1.0 - smoothstep(0.82, 1.0, max(abs(p.x), abs(p.y)));
}

vec4 dangerGlyph(vec2 p, float progress, vec3 bright, vec3 dark) {
    // Alpha is the ink. RGB stores successively broader filtered versions of the same mask.
    vec4 glyph = texture(GlyphSampler, p * 0.5 + 0.5);
    float flash = releaseFlash(progress);
    float nearGlow = glyph.r;
    float midGlow = glyph.g;
    float farGlow = glyph.b;
    float aura = (nearGlow * 0.46 + midGlow * 0.82 + farGlow * 0.91)
               * (0.74 + progress * 0.25 + flash * 0.48);
    vec3 ink = mix(vec3(1.0, 0.985, 0.96), dark, progress);
    vec3 halo = mix(bright, bright * 0.62, smoothstep(0.03, 0.22, farGlow - midGlow));
    vec3 color = mix(halo, ink, glyph.a * 0.93);
    // Keep the selected color at the edge and a hotter core near the release.
    color = mix(color, mix(bright, vec3(1.0, 0.96, 0.92), 0.55), flash * glyph.a * 0.63);
    float opacity = min(0.88, glyph.a * 0.83 + aura * (1.0 - glyph.a * 0.63));
    return vec4(color, opacity * edgeFade(p));
}

vec4 bodyFlash(vec2 p, float progress, vec3 bright, vec3 dark) {
    float flash = releaseFlash(progress);
    float radius = 0.19 + progress * 0.09 + flash * 0.12;
    float distanceSquared = dot(p, p);
    float core = exp(-distanceSquared / (radius * radius));
    float halo = exp(-distanceSquared * mix(10.0, 5.0, flash)) * (0.28 + 0.43 * flash);
    float ambient = exp(-distanceSquared * 3.35) * (0.10 + 0.14 * flash);
    vec2 q = abs(p);
    float horizontal = exp(-q.y * 24.0) * (1.0 - smoothstep(0.015, 0.96, q.x));
    float vertical = exp(-q.x * 27.0) * (1.0 - smoothstep(0.04, 0.78, q.y));
    float flare = (horizontal + vertical * 0.55) * (0.15 + flash * 0.62);
    vec3 charge = mix(vec3(1.0), dark, progress);
    vec3 color = mix(bright, charge, core * 0.72);
    color = mix(color, vec3(1.0, 0.99, 0.95), flash * clamp(core + flare * 0.65, 0.0, 0.98));
    float opacity = min(0.89, core * 0.73 + halo + ambient + flare);
    return vec4(color, opacity * edgeFade(p));
}

vec4 parryFlash(vec2 p, float age) {
    float burst = 1.0 - smoothstep(0.0, 8.0, age);
    float radius = mix(0.32, 0.61, 1.0 - exp(-age * 0.45));
    vec2 q = abs(p);
    float diamond = abs(q.x + q.y - radius);
    float split = smoothstep(0.039, 0.079, q.x);
    float mark = (1.0 - smoothstep(0.012, 0.047, diamond)) * split;
    float glow = (1.0 - smoothstep(0.02, 0.16, diamond)) * 0.36 * split;
    float spark = exp(-q.y * 35.0) * smoothstep(radius * 0.55, radius, q.x)
                * (1.0 - smoothstep(radius, 0.96, q.x));
    float tail = 0.67 + 0.16 * sin(age * 0.44);
    vec3 gold = mix(vec3(1.0, 0.55, 0.12), vec3(1.0, 0.96, 0.79), clamp(mark + burst * 0.6, 0.0, 1.0));
    float atmosphere = exp(-dot(p, p) * 4.0) * (0.10 + 0.26 * burst);
    float opacity = min(0.87, (mark + glow) * tail + burst * (spark + glow) + atmosphere)
                  * smoothstep(1.45, 3.9, age);
    return vec4(gold, opacity * edgeFade(p));
}

void main() {
    vec2 p = markerUV * 2.0 - 1.0;
    vec3 bright = mix(vec3(1.0, 0.09, 0.17), vec3(0.03, 0.62, 1.0), Blue);
    vec3 dark = mix(vec3(0.30, 0.10, 0.10), vec3(0.06, 0.23, 0.54), Blue);
    if (Shape == 0 || Shape == 3) {
        fragColor = dangerGlyph(p, Progress, bright, dark);
    } else if (Shape == 1 || Shape == 4) {
        fragColor = bodyFlash(p, Progress, bright, dark);
    } else {
        fragColor = parryFlash(p, Progress);
    }
    if (Shape == 3 || Shape == 4) {
        float seam = min(shardCorner.x, min(shardCorner.y, shardCorner.z));
        float ridge = 1.0 - smoothstep(0.0, max(fwidth(seam) * 1.7, 0.005), seam);
        float fracture = (1.0 - smoothstep(0.0, 3.6, ImpactAge)) * ridge;
        float decay = 1.0 - smoothstep(3.9, 9.5, ImpactAge);
        fragColor.rgb = mix(fragColor.rgb, vec3(1.0, 0.86, 0.73), fracture * 0.82);
        fragColor.a *= decay;
    }
    if (fragColor.a < 0.004) discard;
}
