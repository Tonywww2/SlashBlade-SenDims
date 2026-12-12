package com.tonywww.slashblade_sendims.client.bladevfx;

import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;

import java.util.HashMap;
import java.util.Map;

/**
 * 刀特效的风格：一套默认配色、轨迹贴图的纹理类型和命中时的点缀粒子。
 * 刀表里可以覆盖主色与副色，其余颜色由主色推出来（见 {@link Palette}）。
 */
public enum BladeVfxStyle {
    // 主色（丝带主体）、副色（内侧与刃线）、闪光、火花；纹理；点缀；深色主体
    STEEL("steel", 0x9FD8FF, 0x5A4BD6, 0xFFE08A, 0xFFC860, Texture.STREAK, Accent.EMBERS, false),
    MOON("moon", 0xA8F0FF, 0x3A7BD5, 0xD8F6FF, 0xBFEFFF, Texture.MIST, Accent.GLINTS, false),
    FROST("frost", 0xBFF3FF, 0x4FA8FF, 0xE8FBFF, 0xA8E8FF, Texture.STREAK, Accent.SHARDS, false),
    FLAME("flame", 0xFFB347, 0xE0301E, 0xFFD27A, 0xFF9A3C, Texture.FLAME, Accent.EMBERS, false),
    MADFLAME("madflame", 0xFFE066, 0xD96A00, 0xFFF2A0, 0xFFD24A, Texture.FLAME, Accent.EMBERS, false),
    THUNDER("thunder", 0xFFF27A, 0x8A5CFF, 0xFFFFFF, 0xE8E0FF, Texture.ELECTRIC, Accent.ARCS, false),
    SAKURA("sakura", 0xFFC4DC, 0xE0577F, 0xFFE8F0, 0xFFB0CC, Texture.SMOOTH, Accent.PETALS, false),
    BLOOD("blood", 0xFF3B3B, 0x6B0010, 0xFF9A8A, 0xFF4A3A, Texture.SMOOTH, Accent.DROPLETS, true),
    VOID("void", 0xB58CFF, 0x2A0A5E, 0xE8D8FF, 0xC8A8FF, Texture.MIST, Accent.RIPPLES, true),
    HOLY("holy", 0xFFE9A8, 0xE0A520, 0xFFFBE0, 0xFFE08A, Texture.STREAK, Accent.GLINTS, false),
    CURSED("cursed", 0xFF4060, 0x3A0018, 0xFF9AAA, 0xFF5070, Texture.FLAME, Accent.SMOKE, true),
    WIND("wind", 0xD8FFE8, 0x4FD18B, 0xF0FFF6, 0xC8FFE0, Texture.STREAK, Accent.STREAKS, false),
    WATER("water", 0x8FE3FF, 0x1F5BFF, 0xE0F8FF, 0xA0E8FF, Texture.SMOOTH, Accent.DROPLETS, false),
    LIFE("life", 0xB6FF9E, 0x1FAF4B, 0xF0FFE0, 0xC8FFB0, Texture.SMOOTH, Accent.LEAVES, false),
    SHADOW("shadow", 0xC8C8D8, 0x303040, 0xE8E8F0, 0xD0D0E0, Texture.MIST, Accent.SMOKE, true),
    TECH("tech", 0x7FFFF4, 0x0A6A8A, 0xE8FFFF, 0x9FFFF8, Texture.ELECTRIC, Accent.SPARKS, false),
    FOX("fox", 0xF7A8FF, 0x8A2BE2, 0xFFE0FF, 0xF0B0FF, Texture.MIST, Accent.WISPS, false),
    JADE("jade", 0xF3E9C6, 0x2FA36B, 0xFFF8E0, 0xE8DDB0, Texture.SMOOTH, Accent.GLINTS, false),
    PRISM("prism", 0xFFFFFF, 0x8080FF, 0xFFFFFF, 0xFFFFFF, Texture.STREAK, Accent.GLINTS, false);

    /** 轨迹与刀光贴图的纹理类型。 */
    public enum Texture { SMOOTH, STREAK, FLAME, ELECTRIC, MIST }

    /** 命中时在火花之外加的点缀。 */
    public enum Accent { SPARKS, EMBERS, PETALS, SHARDS, ARCS, DROPLETS, SMOKE, GLINTS, WISPS, STREAKS, RIPPLES, LEAVES }

    private static final Map<String, BladeVfxStyle> BY_ID = new HashMap<>();

    static {
        for (BladeVfxStyle style : values()) BY_ID.put(style.id, style);
    }

    public final String id;
    final int primary;
    final int secondary;
    final int flash;
    final int spark;
    public final Texture texture;
    public final Accent accent;
    /** 主体用深色半透明（血、虚空、咒、影），亮色只留在刃线上。 */
    public final boolean darkBody;

    BladeVfxStyle(String id, int primary, int secondary, int flash, int spark, Texture texture, Accent accent,
            boolean darkBody) {
        this.id = id;
        this.primary = primary;
        this.secondary = secondary;
        this.flash = flash;
        this.spark = spark;
        this.texture = texture;
        this.accent = accent;
        this.darkBody = darkBody;
    }

    public static BladeVfxStyle byId(String id) {
        return BY_ID.getOrDefault(id, STEEL);
    }

    /** 一把刀实际使用的颜色。全部为 0xRRGGBB。 */
    public record Palette(String bladeId, BladeVfxStyle style, BladeVfxVariation var, int primary, int secondary,
            int core, int flash, int spark, int ember) {
        private static final Map<BladeVfxTable.Entry, Palette> CACHE = new java.util.IdentityHashMap<>();

        public static Palette of(BladeVfxTable.Entry entry) {
            Palette cached = CACHE.get(entry);
            if (cached != null) return cached;
            BladeVfxStyle style = byId(entry.style());
            BladeVfxVariation var = BladeVfxVariation.of(entry.bladeId());
            boolean custom = entry.primary() >= 0;
            int primary = var.shift(custom ? entry.primary() : style.primary);
            int secondary = var.shift(entry.secondary() >= 0 ? entry.secondary()
                    : custom ? derivedSecondary(primary, style.secondary) : style.secondary);
            int core = mix(0xFFFFFF, primary, style.darkBody ? 0.35F : 0.22F);
            int flash = custom ? mix(style.flash, primary, 0.35F) : style.flash;
            int spark = custom ? mix(style.spark, primary, 0.5F) : style.spark;
            int ember = style == FLAME || style == MADFLAME || style == STEEL ? 0xFF8A2A : mix(spark, primary, 0.5F);
            Palette palette = new Palette(entry.bladeId(), style, var, primary, secondary, core, flash, spark, ember);
            CACHE.put(entry, palette);
            return palette;
        }

        /** 由主色推副色：压暗并往风格副色的色相偏一点。 */
        private static int derivedSecondary(int primary, int styleSecondary) {
            int dark = scale(primary, 0.38F);
            return mix(dark, styleSecondary, 0.35F);
        }
    }

    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    public static int scale(int c, float k) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * k));
        int g = Math.min(255, (int) (((c >> 8) & 255) * k));
        int b = Math.min(255, (int) ((c & 255) * k));
        return r << 16 | g << 8 | b;
    }

    /** 色相环上取色，给「虹」风格用。h 取 0–1。 */
    public static int hue(float h) {
        h = h - (float) Math.floor(h);
        float r = Math.abs(h * 6 - 3) - 1;
        float g = 2 - Math.abs(h * 6 - 2);
        float b = 2 - Math.abs(h * 6 - 4);
        r = Math.max(0, Math.min(1, r));
        g = Math.max(0, Math.min(1, g));
        b = Math.max(0, Math.min(1, b));
        // 提亮成粉彩
        r = 0.45F + 0.55F * r;
        g = 0.45F + 0.55F * g;
        b = 0.45F + 0.55F * b;
        return (int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255);
    }
}
