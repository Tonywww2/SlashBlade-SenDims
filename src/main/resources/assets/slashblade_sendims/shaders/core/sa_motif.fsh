#version 150

// 早期刀新剑技的图案画布：每个编号画一格（见 ArtCanvas）。
// 实物（花瓣、叶、羽、颚）按方块贴图的像素密度画，硬边、色阶有限，放进场景里和方块是同一种质感；
// 光和火保持柔和。半透明格输出直通颜色，发光格输出预乘颜色，alpha 都是遮盖度。
uniform float Cell;
uniform float Time;

in vec2 texCoord;
out vec4 fragColor;

const float PI = 3.14159265;

vec2 UV;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

/** x 方向以 period 为周期，条带首尾相接用。 */
float tnoise(vec2 p, float period) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float x0 = mod(i.x, period), x1 = mod(i.x + 1.0, period);
    return mix(mix(hash(vec2(x0, i.y)), hash(vec2(x1, i.y)), f.x),
            mix(hash(vec2(x0, i.y + 1.0)), hash(vec2(x1, i.y + 1.0)), f.x), f.y);
}

float fbm(vec2 p) {
    float s = 0.0, a = 0.5;
    for (int i = 0; i < 4; i++) {
        s += a * noise(p);
        p = p * 2.03 + 17.1;
        a *= 0.5;
    }
    return s;
}

float tfbm(vec2 p, float period) {
    return 0.55 * tnoise(p, period) + 0.3 * tnoise(p * 2.0 + vec2(0, 7.3), period * 2.0)
            + 0.15 * tnoise(p * 4.0 + vec2(0, 3.1), period * 4.0);
}

mat2 rot(float a) {
    float c = cos(a), s = sin(a);
    return mat2(c, -s, s, c);
}

float line(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a, ba = b - a;
    return length(pa - ba * clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0));
}

float fill(float d, float soft) {
    return 1.0 - smoothstep(-soft, soft, d);
}

float glow(float d, float w) {
    return exp(-d * d / (w * w));
}

vec4 straight(vec3 rgb, float a) {
    return vec4(rgb, clamp(a, 0.0, 1.0));
}

/** 有限色阶，像手绘的方块贴图；空白处颜色也清零，加色叠一层时不会露出方框。 */
vec4 tone(vec3 rgb, float a) {
    return straight(floor(clamp(rgb, 0.0, 1.0) * 16.0 + 0.5) / 16.0 * step(0.004, a), a);
}

/** 实物：硬边。 */
vec4 matter(vec3 rgb, float a) {
    return tone(rgb, step(0.5, a));
}

vec4 light(vec3 rgb) {
    vec2 e = abs(UV * 2.0 - 1.0);
    rgb *= smoothstep(1.0, 0.94, max(e.x, e.y));
    return vec4(rgb, clamp(max(rgb.r, max(rgb.g, rgb.b)), 0.0, 1.0));
}

// ---------------------------------------------------------------- 五瓣梅

vec4 plumPetal(vec2 p) {
    // 花瓣：底边收尖，上半圆润，瓣缘有缺刻
    float y = p.y * 0.5 + 0.5;
    float w = 0.92 * pow(clamp(y * 1.12, 0.0, 1.0), 0.72) * sqrt(clamp(1.0 - pow(max(y - 0.50, 0.0) / 0.48, 2.2), 0.0, 1.0));
    float d = abs(p.x) - w, vein = 0.0;
    for (int i = -2; i <= 2; i++) vein += exp(-abs(p.x - float(i) * 0.34 * pow(y, 0.8)) * 18.0) * smoothstep(0.0, 0.25, y) * smoothstep(0.85, 0.45, y);
    vec3 c = mix(vec3(0.50, 0.33, 0.56), vec3(0.68, 0.76, 0.90), smoothstep(0.02, 0.40, y));
    c = mix(c, vec3(0.92, 0.94, 0.97), smoothstep(0.35, 0.95, y) * 0.9);
    c -= vein * vec3(0.10, 0.09, 0.05);
    c *= 1.0 - 0.16 * smoothstep(-0.16, 0.0, d) - 0.10 * step(0.0, p.x);
    c += 0.06 * (hash(floor(p * 12.0) + 3.0) - 0.5);
    return matter(c, fill(d, 0.02) * step(0.05, y));
}

vec4 stamen(vec2 p) {
    float k = 0.0, dots = 0.0;
    for (int i = 0; i < 18; i++) {
        float a = (float(i) + 0.35 * hash(vec2(i, 3))) * PI * 2.0 / 18.0;
        float len = 0.52 + 0.34 * hash(vec2(i, 7));
        vec2 e = vec2(cos(a), sin(a)) * len;
        k += exp(-line(p, vec2(0), e) * 70.0) * 0.8;
        dots += glow(length(p - e), 0.055) * 1.3;
    }
    vec3 c = vec3(1.0, 0.86, 0.62) * k + vec3(1.0, 0.72, 0.2) * dots + vec3(1.0, 0.95, 0.8) * glow(length(p), 0.2);
    return matter(c, k + dots > 0.45 ? 1.0 : 0.0);
}

// ---------------------------------------------------------------- 月

vec4 moon(vec2 p, bool full) {
    float r = length(p);
    float maria = smoothstep(0.40, 0.62, fbm(p * 2.4 + 4.0)) * 0.8 + 0.3 * (fbm(p * 7.0) - 0.4);
    vec3 c = mix(vec3(0.86, 0.85, 0.80), vec3(0.58, 0.58, 0.63), clamp(maria, 0.0, 1.0)) * (0.80 + 0.20 * smoothstep(0.92, 0.3, r));
    return matter(c, step(r, 0.92) * (full ? 1.0 : step(0.90, length(p - vec2(0.42, 0.16)))));
}

// ---------------------------------------------------------------- 墨

vec4 inkStroke(vec2 uv) {
    // u 沿笔画，v 横跨笔画；起笔饱满，收笔飞白
    float u = uv.x, v = uv.y * 2.0 - 1.0;
    float w = 0.86 * smoothstep(0.0, 0.10, u) * (1.0 - 0.45 * smoothstep(0.55, 1.0, u));
    w += 0.10 * (noise(vec2(u * 14.0, 1.0)) - 0.5) + 0.05 * (noise(vec2(u * 60.0, 5.0)) - 0.5);
    float body = smoothstep(0.05, -0.05, abs(v + 0.05 * sin(u * 5.0)) - w);
    float bristle = noise(vec2(u * 5.0, v * 26.0)) * 0.6 + noise(vec2(u * 16.0, v * 60.0)) * 0.4;
    float dry = smoothstep(0.25, 1.0, u) * 0.95 + 0.10;
    float a = body * smoothstep(dry - 0.35, dry + 0.05, bristle + 0.42 * (1.0 - u) + 0.15);
    a *= smoothstep(1.0, 0.93, u);
    float wash = 0.07 * fbm(vec2(u * 9.0, v * 3.0)) + 0.04 * bristle;
    return straight(vec3(0.02, 0.02, 0.03) + wash * vec3(0.8, 0.85, 1.0), a);
}

vec4 inkSplash(vec2 p) {
    float a = atan(p.y, p.x), r = length(p);
    float edge = 0.36 + 0.16 * noise(vec2(a * 3.0 + 9.0, 2.0)) + 0.10 * noise(vec2(a * 11.0, 7.0));
    float k = smoothstep(0.03, -0.05, r - edge);
    for (int i = 0; i < 22; i++) {
        float b = hash(vec2(i, 1)) * PI * 2.0, d = 0.45 + 0.45 * hash(vec2(i, 2));
        k = max(k, fill(length(p - vec2(cos(b), sin(b)) * d) - 0.012 - 0.045 * hash(vec2(i, 3)) * (1.1 - d), 0.012));
    }
    return straight(vec3(0.03, 0.03, 0.045) + 0.10 * fbm(p * 4.0), k);
}

// ---------------------------------------------------------------- 银杏

vec4 ginkgo(vec2 p) {
    // 扇形叶：叶柄在下，扇面朝上，中间一道浅裂
    vec2 q = p - vec2(0.0, -0.42);
    float a = atan(q.x, q.y), r = length(q);
    float R = 1.20 + 0.05 * sin(a * 9.0) + 0.03 * sin(a * 23.0 + 1.0);
    R -= 0.42 * exp(-a * a / 0.004) + 0.10 * exp(-pow(abs(a) - 0.5, 2.0) / 0.003);
    float side = abs(a) - 1.02;
    float d = max(r - R, side * r);
    d = max(d, -(r - 0.02));
    float leaf = fill(d, 0.02);
    float stem = fill(line(p, vec2(0.10, -0.98), vec2(0.02, -0.38)) - 0.055, 0.012);
    float vein = pow(0.5 + 0.5 * cos(a * 58.0), 8.0) * smoothstep(0.1, 0.5, r) * 0.22;
    vec3 c = mix(vec3(0.84, 0.60, 0.13), vec3(0.94, 0.80, 0.30), smoothstep(0.1, 1.1, r));
    c = mix(c, vec3(0.70, 0.42, 0.10), smoothstep(-0.12, 0.0, d) * 0.55);
    c -= vein * vec3(0.35, 0.40, 0.2);
    c += 0.10 * (fbm(p * 5.0) - 0.4);
    return matter(mix(vec3(0.52, 0.42, 0.14), c, leaf), max(leaf, stem));
}

// ---------------------------------------------------------------- 颚

vec4 fang(vec2 p) {
    // 牙根在上、牙尖在下，向一侧微弯
    float y = 0.5 - p.y * 0.5;
    float cx = 0.30 * y * y - 0.06;
    float w = 0.36 * pow(clamp(1.0 - y, 0.0, 1.0), 0.72);
    float d = abs(p.x - cx) - w;
    float t = (p.x - cx) / max(w, 0.01);
    vec3 c = mix(vec3(0.90, 0.86, 0.74), vec3(0.60, 0.50, 0.40), smoothstep(-0.4, 1.0, t) * 0.75);
    c = mix(c, vec3(0.36, 0.08, 0.10), smoothstep(0.42, 0.02, y));
    c += vec3(0.22) * exp(-pow((t + 0.38) * 5.0, 2.0)) * smoothstep(0.15, 0.4, y);
    c -= 0.10 * noise(vec2(p.x * 12.0, p.y * 3.0));
    return matter(c, fill(d, 0.03) * smoothstep(1.0, 0.985, y));
}

vec4 jaw(vec2 uv) {
    // 颚：下缘贴着牙根，上面是鳞片，往上淡出；横向循环
    float u = uv.x * 8.0, v = uv.y;
    float row = floor(v * 5.0), fy = fract(v * 5.0);
    vec2 g = vec2(fract(u + 0.5 * mod(row, 2.0)) - 0.5, fy);
    float scale = length(vec2(g.x * 1.1, g.y - 0.05));
    float edge = smoothstep(0.50, 0.62, scale);
    vec3 c = mix(vec3(0.34, 0.09, 0.11), vec3(0.11, 0.03, 0.05), clamp(scale * 1.5, 0.0, 1.0));
    c += vec3(0.42, 0.10, 0.11) * smoothstep(0.24, 0.0, v) * 0.7;
    c += vec3(0.24, 0.09, 0.13) * exp(-pow((scale - 0.40) * 12.0, 2.0)) * 0.5;
    c = mix(c, vec3(0.10, 0.015, 0.05), edge * 0.8);
    float top = 0.72 + 0.20 * tnoise(vec2(u, 2.0), 8.0);
    return tone(c, smoothstep(top, top - 0.42, v) * smoothstep(0.0, 0.05, v));
}

vec4 eye(vec2 p) {
    float lid = abs(p.y) - 0.46 * (1.0 - pow(abs(p.x) / 0.92, 1.7)) * step(abs(p.x), 0.92);
    float in_ = fill(lid, 0.03) * step(abs(p.x), 0.92);
    float r = length(p * vec2(1.0, 0.95));
    float iris = fill(r - 0.42, 0.05);
    float streak = 0.6 + 0.4 * noise(vec2(atan(p.y, p.x) * 9.0, r * 3.0));
    float slit = fill(abs(p.x) - 0.075 * (1.0 - pow(min(abs(p.y) / 0.44, 1.0), 2.0)), 0.02);
    vec3 c = vec3(0.45, 0.03, 0.05) * in_ * 0.7;
    c += mix(vec3(1.0, 0.62, 0.12), vec3(0.95, 0.10, 0.08), smoothstep(0.1, 0.42, r)) * iris * in_ * streak * 1.2;
    c *= 1.0 - slit * iris;
    c += vec3(1.0, 0.18, 0.12) * glow(lid, 0.05) * step(abs(p.x), 0.97) * 0.8;
    c += vec3(0.7, 0.05, 0.08) * exp(-r * r * 3.0) * 0.35;
    return light(c * 0.9);
}

// ---------------------------------------------------------------- 羽

vec4 feather(vec2 p) {
    // 羽轴竖直，尖端朝上
    float y = p.y * 0.5 + 0.5;
    float bend = 0.10 * sin(y * 2.6);
    float x = p.x - bend + 0.10;
    float w = (x < 0.0 ? 0.26 : 0.36) * pow(clamp(sin(PI * clamp((y - 0.14) / 0.88, 0.0, 1.0)), 0.0, 1.0), 0.55);
    float barb = noise(vec2(y * 46.0 - abs(x) * 34.0, x < 0.0 ? 3.0 : 9.0));
    float split = smoothstep(0.80, 0.95, noise(vec2(y * 9.0 - abs(x) * 7.0, x < 0.0 ? 31.0 : 57.0)));
    float d = abs(x) - w * (0.90 + 0.12 * barb);
    float vane = fill(d, 0.02) * (1.0 - split * smoothstep(0.05, 0.25, abs(x)));
    float shaft = fill(abs(x) - 0.045 * (1.15 - y), 0.010) * step(0.0, y) * smoothstep(0.99, 0.9, y);
    vec3 c = vec3(0.050, 0.047, 0.062) + vec3(0.055, 0.052, 0.075) * barb;
    c += vec3(0.045, 0.040, 0.085) * exp(-pow((abs(x) - w * 0.55) * 7.0, 2.0)) * smoothstep(0.15, 0.7, y);
    c += vec3(0.02, 0.04, 0.06) * smoothstep(0.5, 1.0, y) * 0.7;
    c = mix(c, vec3(0.20, 0.19, 0.23), shaft);
    return matter(c, max(vane, shaft));
}

vec4 crow(vec2 p) {
    // 展翅的乌鸦剪影
    vec2 q = vec2(abs(p.x), p.y);
    float body = length((p - vec2(0.0, 0.02)) * vec2(3.6, 1.7)) - 0.62;
    float head = length(p - vec2(0.0, 0.42)) - 0.12;
    float beak = max(abs(p.x) - 0.05 * (0.66 - p.y) / 0.14, abs(p.y - 0.59) - 0.07);
    float up = 0.30 + 0.34 * sin(q.x * 2.6) - 0.10 * q.x;
    float fingers = 0.07 * abs(sin(q.x * 19.0)) * smoothstep(0.3, 0.9, q.x);
    float low = up - 0.42 * pow(clamp(1.0 - q.x / 0.98, 0.0, 1.0), 0.45) - fingers;
    float wing = max(max(p.y - up, low - p.y), q.x - 0.97);
    float tail = max(abs(p.x) - 0.06 - 0.30 * clamp(-p.y - 0.25, 0.0, 1.0), abs(p.y + 0.52) - 0.26);
    float d = min(min(body, head), min(min(beak, wing), tail));
    vec3 c = vec3(0.055, 0.05, 0.075) + vec3(0.07, 0.06, 0.12) * smoothstep(-0.14, -0.02, d);
    return matter(c, fill(d, 0.02));
}

// ---------------------------------------------------------------- 水

vec4 rainBlade(vec2 p) {
    // 剑尖朝下的水剑，颜色取自水面
    float y = 0.5 - p.y * 0.5;
    float blade = max(abs(p.x) - 0.105 * (1.0 - smoothstep(0.80, 1.0, y)), 0.20 - y);
    float guard = max(abs(p.x) - 0.20, abs(y - 0.190) - 0.022);
    float grip = max(abs(p.x) - 0.050, abs(y - 0.095) - 0.085);
    float d = min(blade, min(guard, grip));
    float flow = noise(vec2(p.x * 12.0, y * 9.0));
    vec3 c = mix(vec3(0.18, 0.36, 0.66), vec3(0.42, 0.64, 0.90), flow);
    c = mix(c, vec3(0.82, 0.92, 1.0), step(abs(p.x + 0.035), 0.035) * step(0.22, y) * 0.8);
    return tone(c, step(d, 0.0) * (0.72 + 0.2 * flow));
}

vec4 ripple(vec2 p) {
    float r = length(p), k = 0.0;
    for (int i = 0; i < 4; i++) {
        float R = 0.30 + 0.20 * float(i);
        k += glow(r - R - 0.012 * sin(atan(p.y, p.x) * 5.0 + float(i)), 0.022) * (0.35 + 0.18 * float(i));
    }
    return light(vec3(0.62, 0.88, 1.0) * k * smoothstep(1.0, 0.92, r));
}

vec4 echoRing(vec2 p) {
    // 声波：一圈不匀的薄环
    float a = atan(p.y, p.x), r = length(p);
    float n = tnoise(vec2((a / (2.0 * PI) + 0.5) * 24.0, 3.0), 24.0);
    float k = glow(r - 0.80 - 0.05 * (n - 0.5), 0.030) * (0.35 + 0.65 * n) + 0.25 * glow(r - 0.72, 0.09);
    return light(vec3(0.35, 0.80, 0.78) * k);
}

// ---------------------------------------------------------------- 灵

vec4 foxSpirit(vec2 p) {
    vec2 q = vec2(abs(p.x), p.y);
    // 脸：上宽下尖；耳朵在上
    float face = max(q.x * 0.86 + (-p.y - 0.10) * 0.62 - 0.40, max(p.y - 0.34 - 0.10 * q.x, q.x - 0.60));
    float ear = max(max(-(q.x - 0.13) * 1.0 + (p.y - 0.30) * 0.34 - 0.02, (q.x - 0.62) + (p.y - 0.30) * 0.22), 0.20 - p.y);
    ear = max(ear, p.y - 0.95 + abs(q.x - 0.46) * 1.9);
    float d = min(face, ear);
    float inEar = glow(max(ear + 0.10, 0.0), 0.03) * step(0.38, p.y) * step(ear, -0.06);
    // 眼：斜挑的弧
    vec2 e = (q - vec2(0.28, 0.02)) * rot(0.42);
    float eye_ = glow(e.y - 0.9 * e.x * e.x + 0.02, 0.020) * smoothstep(0.17, 0.13, abs(e.x));
    float lash = fill(max(abs(e.y - 0.05 + 0.4 * e.x * e.x) - 0.028, abs(e.x) - 0.15), 0.015);
    float nose = fill(length((p - vec2(0.0, -0.50)) * vec2(1.0, 1.5)) - 0.045, 0.012);
    float brow = glow(length((p - vec2(0.0, 0.20)) * vec2(2.2, 1.0)) - 0.09, 0.016);
    float cheek = 0.0;
    for (int i = 0; i < 3; i++) cheek += exp(-line(q, vec2(0.30, -0.20 - 0.075 * float(i)), vec2(0.47 - 0.05 * float(i), -0.14 - 0.095 * float(i))) * 75.0);
    // 狐火聚成的脸：没有实底，描纹和轮廓淡淡地透出来
    float in_ = fill(d, 0.03), smoke = 0.35 + 0.65 * fbm(p * 3.2 + 7.0);
    vec3 c = vec3(0.42, 0.62, 0.92) * in_ * smoke * 0.55 + vec3(0.62, 0.82, 1.0) * glow(d, 0.08) * 0.7;
    c += vec3(0.85, 0.92, 1.0) * (eye_ * 1.2 + (lash + brow + cheek + nose) * 0.35);
    return light(c * smoothstep(-0.95, -0.35, p.y));
}

vec4 ghostFace(vec2 p) {
    // 哭脸：上圆下散，空洞的眼和嘴
    float y = p.y;
    float w = 0.52 * sqrt(clamp(1.0 - pow(max(y - 0.05, 0.0) / 0.80, 2.0), 0.0, 1.0));
    w -= 0.16 * smoothstep(0.0, -0.8, y) + 0.07 * sin(y * 13.0) * smoothstep(-0.1, -0.7, y);
    float d = abs(p.x + 0.05 * sin(y * 6.0) * smoothstep(0.0, -0.8, y)) - w;
    float body = fill(d, 0.06) * smoothstep(-0.98, -0.25, y);
    vec2 q = vec2(abs(p.x), y);
    float eyes = fill(length((q - vec2(0.20, 0.26)) * rot(-0.35) * vec2(1.0, 0.68)) - 0.105, 0.03);
    float mouth = fill(length((p - vec2(0.02 * sin(y * 9.0), -0.22)) * vec2(1.5, 0.56)) - 0.17, 0.03);
    float tear = fill(abs(q.x - 0.22 - 0.02 * sin(y * 14.0)) - 0.026, 0.02) * smoothstep(-0.42, -0.10, y) * smoothstep(0.20, 0.10, y);
    float hole = max(max(eyes, mouth), tear * 0.8);
    vec3 c = mix(vec3(0.16, 0.62, 0.56), vec3(0.80, 1.0, 0.94), smoothstep(-0.5, 0.75, y)) * body * (0.55 + 0.30 * fbm(p * 3.0));
    c *= 1.0 - 0.95 * hole;
    c += vec3(0.35, 1.0, 0.85) * glow(d, 0.06) * smoothstep(-0.9, -0.2, y) * smoothstep(0.98, 0.80, y) * 0.55;
    return light(c);
}

// ---------------------------------------------------------------- 光

vec4 slashStrip(vec2 uv) {
    // 斩击弧光：外缘细亮，往内拖出条纹，沿弧头亮尾暗
    float u = uv.x, v = uv.y;
    float taper = pow(clamp(sin(PI * clamp(u * 0.92 + 0.04, 0.0, 1.0)), 0.0, 1.0), 0.7);
    float edge = 0.90 - 0.10 * (1.0 - taper);
    float body = smoothstep(edge - 0.80 * taper, edge, v) * smoothstep(edge + 0.03, edge, v);
    float streak = 0.50 + 0.50 * noise(vec2(u * 3.0, v * 34.0));
    float k = body * streak * 0.80 + glow(v - edge, 0.030) * 1.1 + glow(v - edge, 0.12) * 0.40;
    return light(vec3(k * taper * (0.35 + 0.65 * u)));
}

vec4 shockRing(vec2 p) {
    float r = length(p), streak = tnoise(vec2((atan(p.y, p.x) / (2.0 * PI) + 0.5) * 60.0, r * 5.0), 60.0);
    float k = glow(r - 0.88, 0.016) + 0.35 * glow(r - 0.88, 0.05) + 0.42 * exp(-max(0.88 - r, 0.0) * 8.0) * step(r, 0.88) * (0.35 + 0.65 * streak);
    return light(vec3(k));
}

vec4 pool(vec2 p) {
    // 落在地上的一团光（或影子）
    return light(vec3(pow(max(1.0 - length(p), 0.0), 1.7)));
}

// ---------------------------------------------------------------- 逐帧动画

vec4 scar(vec2 uv) {
    // 幽匿刀痕：中间是裂开的暗缝，两侧毛边发青光，随心跳起伏
    float u = uv.x, v = uv.y * 2.0 - 1.0;
    float beat = pow(0.5 + 0.5 * sin(Time * 6.0), 6.0);
    float ragged = 0.22 * (noise(vec2(u * 22.0, Time * 1.3)) - 0.5) + 0.06 * (noise(vec2(u * 60.0, Time * 2.6)) - 0.5);
    float w = (0.36 + 0.06 * beat) * pow(clamp(sin(PI * u), 0.0, 1.0), 0.6);
    float d = abs(v + 0.10 * sin(u * 9.0)) - w - ragged * step(0.01, w);
    float dark = fill(d, 0.05);
    float vein = smoothstep(0.60, 0.72, noise(vec2(u * 26.0 - Time * 1.2, v * 4.0)));
    float speck = step(0.93, hash(floor(vec2(u * 88.0, v * 9.0)))) * (0.5 + 0.5 * sin(Time * 4.0 + u * 90.0));
    // 幽匿方块的配色：近黑的底，青色只在脉络和边缘透出一点
    vec3 c = vec3(0.020, 0.055, 0.075) + 0.05 * noise(vec2(u * 60.0, v * 8.0));
    c = mix(c, vec3(0.03, 0.32, 0.36), vein * 0.8);
    c = mix(c, vec3(0.10, 0.62, 0.64) * (0.7 + 0.5 * beat), smoothstep(-0.20, -0.02, d) * 0.7);
    c = mix(c, vec3(0.36, 0.92, 0.88), speck);
    return tone(c, dark * smoothstep(0.0, 0.05, u) * smoothstep(1.0, 0.95, u));
}

vec4 stormCloud(vec2 p) {
    // 向心旋转的乌云盘
    float r = length(p);
    vec2 q = p * rot(-Time * 0.35 - 2.6 * exp(-r * 1.6));
    float n = fbm(q * 2.6 + 5.0), m = fbm(q * 6.0 - vec2(Time * 0.15, 0.0));
    float arm = 0.5 + 0.5 * sin(atan(q.y, q.x) * 3.0 + r * 5.0);
    float dens = smoothstep(0.02, 0.48, n * 0.85 + m * 0.35 + arm * 0.16 + 0.12 - r * 0.46);
    dens *= smoothstep(1.0, 0.62, r);
    float shade = clamp(0.30 + 1.1 * (n - 0.42) + 0.35 * (m - 0.4), 0.0, 1.0);
    vec3 c = mix(vec3(0.075, 0.085, 0.13), vec3(0.50, 0.56, 0.68), shade);
    return straight(c, dens * 0.95);
}

vec4 cloudLight(vec2 p) {
    // 云里的电光：几道细枝，一闪一闪
    float beat = floor(Time * 9.0), k = 0.0;
    for (int i = 0; i < 3; i++) {
        float s = beat + float(i) * 13.0;
        if (hash(vec2(s, 2.0)) < 0.45) continue;
        float a = hash(vec2(s, 5.0)) * PI * 2.0;
        vec2 q = p * rot(a);
        float wob = 0.30 * (noise(vec2(q.x * 5.0, s)) - 0.5) + 0.12 * (noise(vec2(q.x * 17.0, s + 3.0)) - 0.5);
        k += (glow(q.y - wob, 0.018) + 0.35 * glow(q.y - wob, 0.09)) * smoothstep(0.78, 0.2, abs(q.x - 0.1));
    }
    return light(vec3(0.72, 0.82, 1.0) * k * smoothstep(0.95, 0.4, length(p)));
}

vec4 foxFlame(vec2 p) {
    // 狐火：水滴形火苗，外缘带紫，尾巴甩动
    float y = p.y * 0.5 + 0.5;
    float sway = 0.20 * y * y * sin(Time * 7.0 + y * 4.0) + 0.09 * (noise(vec2(y * 4.0 - Time * 3.0, 1.0)) - 0.5) * y * 2.0;
    float x = p.x - sway;
    // 底部是半圆，往上收成火尖
    float w = y < 0.32 ? 0.52 * sqrt(max(1.0 - pow(1.0 - (y - 0.03) / 0.29, 2.0), 0.0)) : 0.52 * pow(max(1.0 - (y - 0.32) / 0.66, 0.0), 1.15);
    float lick = 0.13 * (noise(vec2(x * 5.0, y * 5.0 - Time * 4.2)) - 0.4) * smoothstep(0.05, 0.4, y);
    float d = abs(x) - w - lick;
    float body = fill(d, 0.07) * smoothstep(0.02, 0.07, y);
    float core = fill(length(vec2(x * 1.6, (y - 0.27) * 1.9)) - 0.24 - lick, 0.16);
    vec3 c = mix(vec3(0.30, 0.26, 0.78), vec3(0.28, 0.58, 0.95), smoothstep(0.02, -0.16, d));
    c = mix(c, vec3(0.88, 0.97, 1.0), core);
    return vec4(c * body, body * 0.95);
}

void main() {
    int c = int(Cell + 0.5);
    // 每块图案横竖各画多少个像素；0 表示不分像素
    vec2 grid = vec2(0.0);
    if (c == 0 || c == 1) grid = vec2(24.0);
    else if (c == 2) grid = vec2(96.0, 22.0);
    else if (c == 3 || c == 4) grid = vec2(20.0);
    else if (c == 5) grid = vec2(14.0, 18.0);
    else if (c == 6) grid = vec2(48.0, 16.0);
    else if (c == 7) grid = vec2(28.0, 22.0);
    else if (c == 8) grid = vec2(30.0);
    else if (c == 9) grid = vec2(22.0);
    else if (c == 18 || c == 19) grid = vec2(40.0);
    else if (c == 10 || c == 13) grid = vec2(36.0);
    else if (c == 11) grid = vec2(48.0);
    else if (c == 12) grid = vec2(56.0);
    else if (c == 14) grid = vec2(22.0);
    else if (c == 32) grid = vec2(88.0, 18.0);
    else if (c == 33) grid = vec2(96.0);
    else if (c == 34) grid = vec2(112.0);
    else if (c == 35) grid = vec2(18.0, 22.0);
    UV = grid.x > 0.0 ? (floor(texCoord * grid) + 0.5) / grid : texCoord;
    vec2 uv = UV, p = uv * 2.0 - 1.0;
    if (c == 0) fragColor = plumPetal(p);
    else if (c == 1) fragColor = stamen(p);
    else if (c == 2) fragColor = inkStroke(uv);
    else if (c == 3) fragColor = inkSplash(p);
    else if (c == 4) fragColor = ginkgo(p);
    else if (c == 5) fragColor = fang(p);
    else if (c == 6) fragColor = jaw(uv);
    else if (c == 7) fragColor = eye(p);
    else if (c == 8) fragColor = feather(p);
    else if (c == 9) fragColor = crow(p);
    else if (c == 10) fragColor = rainBlade(p);
    else if (c == 11) fragColor = ripple(p);
    else if (c == 12) fragColor = echoRing(p);
    else if (c == 13) fragColor = foxSpirit(p);
    else if (c == 14) fragColor = ghostFace(p);
    else if (c == 15) fragColor = slashStrip(uv);
    else if (c == 16) fragColor = shockRing(p);
    else if (c == 17) fragColor = pool(p);
    else if (c == 18) fragColor = moon(p, true);
    else if (c == 19) fragColor = moon(p, false);
    else if (c == 32) fragColor = scar(uv);
    else if (c == 33) fragColor = stormCloud(p);
    else if (c == 34) fragColor = cloudLight(p);
    else if (c == 35) fragColor = foxFlame(p);
    else fragColor = vec4(0.0);
}
