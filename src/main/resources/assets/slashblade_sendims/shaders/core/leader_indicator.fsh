#version 150

uniform sampler2D GlyphSampler;
uniform sampler2D SceneSampler;
uniform vec4 SceneInfo;
uniform float Optics;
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

// Inward points on a parry window, outward points on an unblockable wind-up.
vec4 warningTips(vec2 p, float progress, vec3 bright, vec4 base) {
    vec2 q = abs(p);
    float center = mix(0.81 - 0.38 * progress, 0.52 + 0.22 * progress, Blue);
    float d = abs(q.x - center - (1.0 - 2.0 * Blue) * q.y * 0.64);
    float aa = max(0.006, fwidth(d) * 0.65);
    float taper = 1.0 - smoothstep(0.03, 0.20, q.y);
    float ink = (1.0 - smoothstep(0.005, 0.047 + aa, d)) * taper;
    float light = (1.0 - smoothstep(0.0, 0.019 + aa, d)) * taper;
    vec3 color = mix(base.rgb, bright * 0.24, ink);
    color = mix(color, mix(bright, vec3(1.0), 0.65), light);
    return vec4(color, max(base.a, min(1.0, ink * 1.6) * (0.70 + 0.28 * progress)));
}

vec4 parryFlash(vec2 p, float age) {
    vec2 q = abs(p);
    float aa = max(0.004, fwidth(p.x));
    float expand = 1.0 - exp(-age * 0.52);
    float radius = mix(0.34, 0.60, expand);
    float diamond = abs(q.x + q.y - radius);
    float split = smoothstep(0.035, 0.10, q.x);
    float mark = (1.0 - smoothstep(0.015, 0.030 + aa, diamond)) * split;
    float rim = (1.0 - smoothstep(0.030, 0.066 + aa, diamond)) * split;
    float tail = 0.76 + 0.10 * sin(age * 0.44);
    vec3 gold = vec3(1.0, 0.63, 0.105);
    vec3 white = vec3(1.0, 0.985, 0.83);
    vec3 color = mix(vec3(0.29, 0.11, 0.015), mix(gold, white, 0.58), mark);
    float opacity = rim * tail;
    if (age < 8.0) {
        // Full strength on the first frame. The two cuts peel away before the ring dissipates.
        float hit = 1.0 - smoothstep(0.7, 5.5, age);
        float wave = 1.0 - smoothstep(2.0, 8.0, age);
        float r = length(p);
        float cut = abs(q.x * 0.64 - q.y * 0.77);
        float blade = max(0.0, 1.0 - r * 0.89);
        float slash = (1.0 - smoothstep(0.008 * blade, 0.075 * blade + aa, cut)) * hit;
        float fire = exp(-cut * 14.0) * blade * hit;
        float bloom = exp(-r * r * 7.5) * hit;
        float point = exp(-q.y * 46.0) * (1.0 - smoothstep(0.32, 0.99, q.x)) * wave;
        float hot = max(slash, max(point, mark * wave));
        float aura = min(1.0, bloom + fire * 1.7);
        color = mix(color, gold, aura);
        color = mix(color, white, min(1.0, hot + hit * bloom * 0.83));
        opacity = max(opacity, min(1.0, hot + 0.76 * aura));
    }
    return vec4(color, opacity * edgeFade(p));
}

// The player's two sparks travel away from the reticle on a break, inward on absorption.
vec4 deflection(vec2 p, float t) {
    float s = 1.0 - (1.0 - t) * (1.0 - t);
    float x = abs(p.x);
    float front = mix(0.17 + 0.68 * s, 0.62 - 0.52 * s, Blue);
    float trail = (front - x) * (1.0 - 2.0 * Blue);
    float y = abs(p.y + sign(p.x) * (0.085 + 0.34 * x));
    float aa = max(0.004, fwidth(y));
    float taper = (1.0 - smoothstep(0.0, 0.43, trail)) * smoothstep(-0.027, 0.008, trail);
    float streak = (1.0 - smoothstep(0.0, 0.046 * taper + aa, y)) * taper;
    float star = abs(x - front) * 3.0 + y * 0.47;
    float point = 1.0 - smoothstep(0.0, 0.10, star);
    float hot = min(1.0, 1.5 * point + streak);
    float glow = exp(-star * 8.0) + exp(-y * 7.0) * taper * 0.48;
    vec3 tint = mix(vec3(1.0, 0.52, 0.022), vec3(0.37, 0.74, 1.0), Blue);
    float fade = (1.0 - smoothstep(0.32, 1.0, t)) * smoothstep(0.05, 0.14, x);
    return vec4(mix(tint, vec3(1.0, 1.0, 0.91), hot), min(1.0, hot + glow) * fade);
}

// Work in height-relative pixels so the blur length is independent of aspect ratio and GUI scale.
vec2 rayStep(vec2 uv) {
    vec2 ray = (uv - SceneInfo.zw) / SceneInfo.xy;
    return ray / max(length(ray), 1.0) * (SceneInfo.xy / SceneInfo.y);
}

vec3 sceneAt(vec2 uv) {
    return texture(SceneSampler, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
}

// A warm specular edge and a displaced view of the actual scene inside each facet.
vec3 glass(vec3 pigment, float rim, float face, float blend) {
    if (Optics <= 0.0 || blend <= 0.0) return pigment;
    vec2 uv = gl_FragCoord.xy * SceneInfo.xy;
    vec2 stepUV = rayStep(uv);
    vec2 bent = uv - stepUV * (0.011 + 0.018 * face) * Optics;
    vec3 through = sceneAt(bent) * 0.50 + sceneAt(bent - stepUV * 0.007) * 0.25
                 + sceneAt(bent + stepUV * 0.007) * 0.25;
    vec3 lit = through * vec3(0.91, 0.71, 0.50) + vec3(0.26, 0.09, 0.018) * (0.5 + face);
    return mix(pigment, lit, Optics * blend * (1.0 - rim));
}

vec4 shatterInk(vec2 p, float age) {
    vec4 mask = texture(GlyphSampler, p * 0.5 + 0.5);
    float ink = mask.a;
    float seam = min(shardCorner.x, min(shardCorner.y, shardCorner.z));
    float width = clamp(fwidth(seam), 0.008, 0.12);
    float ridge = 1.0 - smoothstep(width * 0.7, width * 2.3, seam);
    float border = 1.0 - smoothstep(width * 2.0, width * 4.0, seam);
    float flash = 1.0 - smoothstep(0.4, 3.2, age);
    float crack = 1.0 - smoothstep(2.0, 7.5, age);
    float core = smoothstep(0.6, 2.6, age);
    vec3 pigment = mix(vec3(0.72, 0.045, 0.009), vec3(1.0, 0.69, 0.12), core);
    vec3 color = mix(vec3(0.20, 0.035, 0.005), pigment, ink);
    color = mix(color, vec3(0.32, 0.075, 0.004), border * crack);
    color = mix(color, vec3(1.0, 0.99, 0.80), max(ridge * crack, ink * core * 0.52));
    float halo = mask.g * 0.66 + mask.b * 0.55;
    color = mix(color, vec3(1.0, 0.44, 0.02), (1.0 - ink) * (1.0 - ridge) * halo * flash);
    float face = smoothstep(-0.09, 0.09, shardCorner.x - shardCorner.y);
    float edge = max(ridge, 1.0 - smoothstep(0.1, 0.88, ink));
    color = glass(color, edge, face, core * 0.69);
    float shine = smoothstep(0.38, 0.42, shardCorner.z) * (1.0 - smoothstep(0.42, 0.56, shardCorner.z));
    color += vec3(0.16, 0.11, 0.055) * shine * core * ink;
    float alpha = min(1.0, ink + mask.r * 0.62 + halo * (0.21 + 0.36 * flash) + ridge * mask.g);
    return vec4(color, alpha * edgeFade(p) * (1.0 - smoothstep(4.8, 11.5, age)));
}

vec4 splinter() {
    float tip = shardCorner.x;
    float alpha = markerUV.y;
    vec3 amber = vec3(1.0, 0.45, 0.045);
    vec3 white = vec3(1.0, 1.0, 0.87);
    if (markerUV.x > 1.5) {
        // Soft wake behind this chip. Sampling only in its tapered footprint keeps gaps sharp.
        float flank = min(shardCorner.y, shardCorner.z) / max(0.001, 1.0 - tip);
        float mask = smoothstep(0.0, 0.48, flank) * smoothstep(0.0, 0.58, tip);
        float a = alpha * mask * Optics;
        if (a < 0.01) discard;
        vec2 uv = gl_FragCoord.xy * SceneInfo.xy;
        vec2 ray = rayStep(uv) * (0.008 + 0.019 * tip) * Optics;
        vec3 softened = sceneAt(uv + ray * 0.22) * 0.14 + sceneAt(uv) * 0.26
                      + sceneAt(uv - ray * 0.32) * 0.26 + sceneAt(uv - ray * 0.66) * 0.21
                      + sceneAt(uv - ray) * 0.13;
        vec3 bloom = vec3(1.0, 0.54, 0.13) * (0.12 + 0.33 * tip * tip);
        return vec4(softened + bloom * (1.0 - 0.58 * softened), a * 0.84);
    }
    if (markerUV.x < 0.5) {
        float line = smoothstep(0.0, 0.18, min(shardCorner.y, shardCorner.z) / max(0.001, 1.0 - tip));
        return vec4(mix(amber, white, tip * tip), alpha * tip * (0.28 + line * 0.48));
    }
    float seam = min(tip, min(shardCorner.y, shardCorner.z));
    float rim = 1.0 - smoothstep(0.0, max(0.012, fwidth(seam) * 1.4), seam);
    float face = smoothstep(-0.025, 0.025, shardCorner.y - shardCorner.z);
    vec3 gold = mix(amber, vec3(1.0, 0.85, 0.37), face);
    vec3 color = mix(gold, white, max(tip * tip, rim * 0.92));
    color = glass(color, rim, face, 0.64 * (1.0 - tip));
    return vec4(color, alpha * (0.53 + 0.47 * max(rim, face)));
}

// One displaced view of the scene for all movements. All three channels use the
// same coordinates and weights. The opposing slopes make a clear moving edge.
vec4 refractMotion(vec2 axis, float shift, float blur, float exposure, float coverage) {
    float alpha = clamp(coverage, 0.0, 1.0) * Optics;
    if (alpha < 0.009) discard;
    vec2 uv = gl_FragCoord.xy * SceneInfo.xy;
    vec2 stepUV = axis * vec2(SceneInfo.x / SceneInfo.y, 1.0) * Optics;
    vec2 bend = uv + stepUV * shift;
    vec2 span = stepUV * blur;
    vec3 view = sceneAt(bend) * 0.46 + sceneAt(bend - span * 0.53) * 0.31
              + sceneAt(bend + span * 0.74) * 0.23;
    return vec4(view * (1.0 + exposure), alpha);
}

// A narrow cut, expanding arc and fine spurs behind the actual ink fragments.
vec4 shatterLight(vec2 p, float age) {
    float r = length(p);
    float t = clamp((age - 0.45) / 6.5, 0.0, 1.0);
    float reach = 1.0 - (1.0 - t) * (1.0 - t);
    float front = 0.14 + 0.74 * reach;
    float flash = 1.0 - smoothstep(0.85, 4.0, age);
    float tail = 1.0 - smoothstep(2.0, 7.0, age);
    vec2 q = abs(vec2(dot(p, vec2(0.974, -0.225)), dot(p, vec2(0.225, 0.974))));
    float aa = max(fwidth(p.x), 0.002);
    float cut = max(0.0, 1.0 - q.x);
    float ray = (1.0 - smoothstep(0.0, 0.027 * cut + aa, q.y)) * flash;
    float crossRay = (1.0 - smoothstep(0.0, 0.012 + aa, q.x)) * flash * max(0.0, 1.0 - q.y * 1.62);
    float ring = abs(r - front);
    float arc = (1.0 - smoothstep(0.0, 0.018 + aa, ring)) * tail * smoothstep(0.04, 0.11, q.x);
    // Fold twice for tapered secondary rays without a particle pass.
    vec2 b = abs(vec2(q.x - q.y, q.x + q.y) * 0.7071);
    float spike = min(abs(q.y - 0.48 * q.x), min(abs(b.x - b.y * 0.19), abs(q.x - q.y * 0.32)));
    float streak = (1.0 - smoothstep(0.0, 0.010 + aa, spike)) * tail
                 * smoothstep(front * 0.57, front, r) * (1.0 - smoothstep(front, front + 0.21, r));
    float heat = exp(-q.y * 21.0) * cut * flash + exp(-ring * 19.0) * tail * 0.64
               + exp(-r * r * 16.0) * flash * 0.52;
    float white = min(1.0, ray + crossRay + arc + streak);
    vec2 axis = vec2(p.x, -p.y) / max(r, 0.025);
    return refractMotion(axis, 0.011 * (white - 0.45 * heat), 0.007,
                         0.40 * white - 0.11 * heat, (heat + white) * edgeFade(p));
}

// Two tapered creases converge or rise according to the input.
vec4 parryMotion(vec2 p, float t) {
    float rise = Blue;
    float x = abs(p.x);
    float s = 1.0 - (1.0 - t) * (1.0 - t);
    float life = (1.0 - smoothstep(0.42, 1.0, t)) * smoothstep(0.07, 0.26, x);
    float tipX = mix(0.87 - 0.64 * s, 0.74 - 0.37 * s, rise);
    float tipY = mix(0.08 - 0.14 * s, 0.74 - 1.31 * s, rise);
    float dx = x - tipX;
    float dy = p.y - tipY;
    float along = mix(dx, dy * 0.58, rise);
    float arc = mix(dy - dx * (0.25 + dx * 0.55), dx - dy * (0.52 - dy * 0.19), rise);
    float tail = smoothstep(-0.024, 0.016, along) * (1.0 - smoothstep(0.04, 0.72, along));
    float aa = max(0.003, fwidth(arc));
    float line = (1.0 - smoothstep(0.002, 0.013 * tail + aa, abs(arc))) * tail;
    float echo = (1.0 - smoothstep(0.0, 0.009 + aa, abs(arc + 0.032 + along * 0.084))) * tail;
    float glint = exp(-abs(dx) * 34.0 - abs(dy) * 18.0);
    float ray = exp(-abs(arc) * 100.0 - abs(along) * 10.0);
    float flare = exp(-abs(dx) * 195.0 - abs(dy) * 12.0);
    float hot = min(1.0, line + glint * 1.6 + ray + flare);
    float halo = exp(-abs(arc) * 19.0) * tail;
    float mask = life * (1.0 - smoothstep(0.79, 1.0, abs(p.y)));
    vec2 normal = mix(vec2(-sign(p.x) * (0.25 + dx * 1.10), -1.0),
                      vec2(sign(p.x), 0.52 - dy * 0.38), rise);
    float fold = (0.018 * hot + 0.010 * halo) - 0.017 * echo;
    return refractMotion(normalize(normal), fold, 0.010 * halo,
                         0.44 * hot - 0.28 * echo - 0.12 * halo,
                         mask * (hot + 0.74 * echo + 0.86 * halo));
}

// Side steps shear the edges. Forward and back reverse the radial flow.
vec4 dodgeMotion(vec2 p, float t, bool lateral) {
    float flip = 1.0 - 2.0 * Blue;
    float fade = 1.0 - smoothstep(0.34, 1.0, t);
    float x = lateral ? p.x * flip : abs(p.x);
    float y = p.y;
    float s = t * (1.74 - 0.74 * t);
    float lane = lateral ? (y + 0.18 * x) : y / max(0.25, x);
    float axis = lateral ? x : x * flip;
    float border = smoothstep(0.23, 0.98, max(abs(x), abs(y) * 0.77));
    float front = lateral ? (1.22 - 2.65 * s) : (0.30 - Blue + 0.90 * s);
    float distance = lateral ? axis - front : front - axis;
    float bands = lane * 11.0;
    float noise = fract(sin(floor(bands) * 31.14 + 0.25) * 123.32);
    float strand = abs(fract(bands) - 0.5);
    float ray = exp(-strand * (10.0 + 18.0 * noise));
    float streak = ray * exp(-abs(distance + noise * 0.55 - 0.24) * 3.1);
    float sweep = exp(-abs(distance) * 3.8);
    float rim = exp(-abs(lane - 0.54) * 52.0) + exp(-abs(lane + 0.49) * 58.0);
    float energy = min(1.0, streak * 1.35 + sweep * 0.38 + rim * sweep);
    vec2 flow = lateral ? vec2(-flip, -0.18) : vec2(p.x, -p.y) * flip;
    float mask = fade * border * (energy + sweep * 0.48);
    return refractMotion(flow / max(0.05, length(flow)), 0.019 * (sweep + 0.79 * streak),
                         0.027 * sweep, 0.36 * streak + 0.17 * rim * sweep - 0.115 * sweep, mask);
}

// The super art first pulls inward, then reverses into a broad outward pulse.
vec4 superMotion(vec2 p, float t) {
    float s = smoothstep(0.0, 0.32, t);
    float outT = clamp((t - 0.29) / 0.71, 0.0, 1.0);
    float burst = exp(-pow(abs(t - 0.32) * 10.0, 2.0));
    float fade = 1.0 - smoothstep(0.58, 1.0, t);
    vec2 q = vec2(p.x, p.y - 0.19 * p.x);
    float r = length(q);
    float radius = mix(0.91, 0.19, s) + 1.43 * outT * (1.82 - 0.82 * outT);
    float d = abs(r - radius);
    float arc = smoothstep(0.08, 0.60, abs(q.x) / max(0.05, r));
    float blade = exp(-d * 107.0) * arc;
    float rim = exp(-abs(r - radius * 1.12) * 175.0) * arc;
    float corona = exp(-d * 13.0) * (0.16 + 0.61 * arc);
    float line = exp(-abs(q.y) * 90.0) * burst * (1.0 - smoothstep(0.44, 1.0, abs(q.x)));
    float light = exp(-abs(q.y) * 12.0) * burst * 0.42;
    float hot = min(1.0, blade + 0.64 * rim + 1.5 * line);
    float reverse = smoothstep(0.25, 0.37, t) * 2.0 - 1.0;
    vec2 normal = vec2(q.x - 0.19 * q.y, -q.y) / max(0.055, r);
    float fold = reverse * (0.036 * corona - 0.021 * rim + 0.012 * blade) + 0.02 * line;
    float mask = fade * smoothstep(0.055, 0.17, r) * (hot + corona * 1.4 + light);
    return refractMotion(normal, fold, 0.018 * (corona + light),
                         0.54 * hot - 0.22 * corona - 0.16 * light, mask);
}

void main() {
    vec2 p = markerUV * 2.0 - 1.0;
    vec3 bright = mix(vec3(1.0, 0.09, 0.17), vec3(0.03, 0.62, 1.0), Blue);
    vec3 dark = mix(vec3(0.30, 0.10, 0.10), vec3(0.06, 0.23, 0.54), Blue);
    if (Shape == 11) {
        fragColor = superMotion(p, Progress);
    } else if (Shape == 9 || Shape == 10) {
        fragColor = dodgeMotion(p, Progress, Shape == 10);
    } else if (Shape == 8) {
        fragColor = parryMotion(p, Progress);
    } else if (Shape == 7) {
        fragColor = splinter();
    } else if (Shape == 6) {
        fragColor = shatterLight(p, Progress);
    } else if (Shape == 3) {
        fragColor = shatterInk(p, ImpactAge);
    } else if (Shape == 0) {
        fragColor = dangerGlyph(p, Progress, bright, dark);
    } else if (Shape == 1 || Shape == 4) {
        fragColor = bodyFlash(p, Progress, bright, dark);
        if (Shape == 1) fragColor = warningTips(p, Progress, bright, fragColor);
    } else if (Shape == 5) {
        fragColor = deflection(p, Progress);
    } else {
        fragColor = parryFlash(p, Progress);
    }
    if (Shape == 4) {
        float seam = min(shardCorner.x, min(shardCorner.y, shardCorner.z));
        float ridge = 1.0 - smoothstep(0.0, max(fwidth(seam) * 1.7, 0.005), seam);
        float fracture = (1.0 - smoothstep(0.5, 4.4, ImpactAge)) * ridge;
        float decay = 1.0 - smoothstep(2.8, 8.0, ImpactAge);
        vec3 ember = mix(vec3(1.0, 0.37, 0.025), vec3(1.0, 0.82, 0.34), decay * fragColor.a);
        fragColor.rgb = mix(ember, vec3(1.0, 1.0, 0.91), fracture);
        fragColor.a *= decay * 0.55;
    }
    if (fragColor.a < 0.004) discard;
}
