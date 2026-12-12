package com.tonywww.slashblade_sendims.client.bladevfx;

/**
 * 每把刀自己的细微差异：以刀 ID 的哈希为种子，生成一组小幅偏移。同一风格的两把刀主调相同，
 * 但轨迹贴图的条纹、丝带各层的位置与留存、白芯亮度、刀光弧长和命中火花都略有不同。
 * 丝带覆盖刀身的哪一段按刀的外形定，见 {@link BladeShape}。
 */
public record BladeVfxVariation(int seed, float hueShift, float life, float uScale,
        float coreBoost, float rimWidth, float bodyAlpha, float wobbleAmp, float wobbleFreq, float wobblePhase,
        float edgeShift, float crescentSpan, float crescentHead, float sparkBias, float sparkSpread) {

    public static BladeVfxVariation of(String bladeId) {
        int seed = mix(bladeId.hashCode());
        return new BladeVfxVariation(seed,
                range(seed, 1, -0.025F, 0.025F),
                range(seed, 3, 3.0F, 3.9F),
                range(seed, 4, 0.7F, 1.3F),
                range(seed, 5, 0.85F, 1.2F),
                range(seed, 6, 0.015F, 0.04F),
                range(seed, 7, 0.85F, 1.15F),
                range(seed, 8, 0.0F, 0.06F),
                range(seed, 9, 4.0F, 12.0F),
                range(seed, 10, 0.0F, (float) (Math.PI * 2)),
                range(seed, 11, -0.04F, 0.04F),
                range(seed, 12, 140.0F, 185.0F),
                range(seed, 13, -60.0F, -40.0F),
                range(seed, 14, 0.8F, 1.25F),
                range(seed, 15, 0.6F, 1.0F));
    }

    private static int mix(int h) {
        h ^= h >>> 16;
        h *= 0x7feb352d;
        h ^= h >>> 15;
        h *= 0x846ca68b;
        h ^= h >>> 16;
        return h;
    }

    private static float range(int seed, int salt, float min, float max) {
        int h = mix(seed + salt * 0x9E3779B9);
        float t = (h & 0xFFFFFF) / (float) 0x1000000;
        return min + (max - min) * t;
    }

    /** 主色在色相上做小幅偏移。 */
    public int shift(int rgb) {
        if (hueShift == 0) return rgb;
        float r = ((rgb >> 16) & 255) / 255F, g = ((rgb >> 8) & 255) / 255F, b = (rgb & 255) / 255F;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float d = max - min;
        if (d < 1.0E-4F) return rgb;
        float h;
        if (max == r) h = ((g - b) / d) / 6F;
        else if (max == g) h = ((b - r) / d + 2) / 6F;
        else h = ((r - g) / d + 4) / 6F;
        h += hueShift;
        h -= (float) Math.floor(h);
        float s = d / max, v = max;
        float h6 = h * 6;
        int i = (int) Math.floor(h6) % 6;
        float f = h6 - (float) Math.floor(h6);
        float p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
        float nr, ng, nb;
        switch (i) {
            case 0 -> { nr = v; ng = t; nb = p; }
            case 1 -> { nr = q; ng = v; nb = p; }
            case 2 -> { nr = p; ng = v; nb = t; }
            case 3 -> { nr = p; ng = q; nb = v; }
            case 4 -> { nr = t; ng = p; nb = v; }
            default -> { nr = v; ng = p; nb = q; }
        }
        return Math.round(nr * 255) << 16 | Math.round(ng * 255) << 8 | Math.round(nb * 255);
    }
}
