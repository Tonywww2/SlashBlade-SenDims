package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.platform.NativeImage;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

/**
 * 刀特效用的贴图：五种轨迹纹理（各一张主体、一张高光）和一张 8×4 格的粒子图集，进入世界时在后台线程生成，
 * 渲染线程只负责上传。
 * <p>
 * 材质全部用原版的：亮的部分走 {@link RenderType#eyes}（加色），深色主体与花瓣、烟、血滴走
 * {@link RenderType#entityTranslucentEmissive}（半透明、全亮）。开光影时由 Oculus 接管，跟仪式、次元斩一样。
 */
public final class BladeVfxTextures {
    public static final int FLASH = 0, STAR = 1, SPARK = 2, DOT = 3, RING = 4, PETAL = 5, SHARD = 6, SMOKE = 7,
            GLINT = 8, WISP = 9, LEAF = 10, DROPLET = 11, SHOCK = 12, BEAM = 13, STREAK = 14, FLARE = 15,
            SPIKE = 16, DISC = 17, RUNE_RING = 18, DUST = 19;
    private static final int COLS = 8, ROWS = 4, CELL = 64;

    private static final Map<BladeVfxStyle.Texture, RenderType> TRAIL_BODY = new EnumMap<>(BladeVfxStyle.Texture.class);
    private static final Map<BladeVfxStyle.Texture, RenderType> TRAIL_CORE = new EnumMap<>(BladeVfxStyle.Texture.class);
    /** 开光影时暗色主体用的普通半透明版本（见 {@link VfxShaders}）。 */
    private static final Map<BladeVfxStyle.Texture, RenderType> TRAIL_BODY_LIT = new EnumMap<>(BladeVfxStyle.Texture.class);
    private static RenderType atlasAdd;
    private static RenderType atlasAlpha;
    private static RenderType atlasAlphaLit;
    private static boolean ready;
    private static boolean failed;

    private BladeVfxTextures() {
    }

    /** 后台线程生成好的共用贴图（还没上传）。 */
    private static java.util.concurrent.CompletableFuture<NativeImage[]> pending;

    /**
     * 共用贴图是否可用。第一次调用时把生成交给后台线程（噪声计算约几十毫秒，放在渲染线程会掉一帧），
     * 生成好后在渲染线程上传；没好之前返回 false，特效这几帧不画。
     */
    public static boolean ensure() {
        if (ready) return true;
        if (failed) return false;
        if (pending == null) {
            prepare();
            return false;
        }
        if (!pending.isDone()) return false;
        try {
            NativeImage[] images = pending.join();
            int i = 0;
            for (BladeVfxStyle.Texture kind : BladeVfxStyle.Texture.values()) {
                String name = kind.name().toLowerCase(java.util.Locale.ROOT);
                ResourceLocation body = register("blade_vfx/trail_" + name + "_body", images[i++]);
                ResourceLocation core = register("blade_vfx/trail_" + name + "_core", images[i++]);
                TRAIL_BODY.put(kind, RenderType.entityTranslucentEmissive(body));
                TRAIL_BODY_LIT.put(kind, VfxShaders.litTranslucent("trail_" + name, body));
                TRAIL_CORE.put(kind, RenderType.eyes(core));
            }
            atlasAdd = RenderType.eyes(register("blade_vfx/atlas_add", images[i++]));
            ResourceLocation alphaTex = register("blade_vfx/atlas_alpha", images[i]);
            atlasAlpha = RenderType.entityTranslucentEmissive(alphaTex);
            atlasAlphaLit = VfxShaders.litTranslucent("atlas", alphaTex);
            ready = true;
        } catch (RuntimeException error) {
            failed = true;
            SenDims.LOGGER.warn("Blade VFX textures failed; new blade effects are disabled for this session", error);
        }
        return ready;
    }

    /** 提前开始在后台生成共用贴图（进入世界时调用）。 */
    public static void prepare() {
        if (pending != null || ready || failed) return;
        pending = java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            BladeVfxStyle.Texture[] kinds = BladeVfxStyle.Texture.values();
            NativeImage[] images = new NativeImage[kinds.length * 2 + 2];
            int i = 0;
            for (BladeVfxStyle.Texture kind : kinds) {
                images[i++] = trail(kind, false, 0);
                images[i++] = trail(kind, true, 0);
            }
            images[i++] = atlas(true);
            images[i] = atlas(false);
            return images;
        }, net.minecraft.Util.backgroundExecutor());
    }

    public static RenderType trailBody(BladeVfxStyle.Texture kind) {
        return TRAIL_BODY.get(kind);
    }

    public static RenderType trailCore(BladeVfxStyle.Texture kind) {
        return TRAIL_CORE.get(kind);
    }

    /**
     * 这把刀自己的轨迹贴图（以刀的种子生成，最多缓存 {@link #BLADE_CACHE} 把）；还没生成好或生成失败时用风格共用的。
     * 开光影时暗色风格的主体换成普通半透明（加色发光层压不暗画面）。
     */
    public static RenderType trailBody(BladeVfxStyle.Palette pal) {
        boolean lit = pal.style().darkBody && VfxShaders.packInUse();
        RenderType[] types = bladeTypes(pal);
        if (types != null) return lit ? types[2] : types[0];
        return (lit ? TRAIL_BODY_LIT : TRAIL_BODY).get(pal.style().texture);
    }

    public static RenderType trailCore(BladeVfxStyle.Palette pal) {
        RenderType[] types = bladeTypes(pal);
        return types != null ? types[1] : TRAIL_CORE.get(pal.style().texture);
    }

    private static final int BLADE_CACHE = 64;
    private static final java.util.LinkedHashMap<String, RenderType[]> PER_BLADE = new java.util.LinkedHashMap<>(16, 0.75F, true);
    private static final Map<String, java.util.concurrent.CompletableFuture<NativeImage[]>> PER_BLADE_PENDING = new java.util.HashMap<>();
    private static boolean perBladeFailed;

    /** 每把刀的贴图同样在后台生成，生成好之前先用风格共用的。 */
    private static RenderType[] bladeTypes(BladeVfxStyle.Palette pal) {
        if (perBladeFailed) return null;
        String id = pal.bladeId();
        RenderType[] types = PER_BLADE.get(id);
        if (types != null) return types;
        java.util.concurrent.CompletableFuture<NativeImage[]> job = PER_BLADE_PENDING.get(id);
        if (job == null) {
            BladeVfxStyle.Texture kind = pal.style().texture;
            int seed = pal.var().seed();
            PER_BLADE_PENDING.put(id, java.util.concurrent.CompletableFuture.supplyAsync(
                    () -> new NativeImage[]{trail(kind, false, seed), trail(kind, true, seed)},
                    net.minecraft.Util.backgroundExecutor()));
            return null;
        }
        if (!job.isDone()) return null;
        PER_BLADE_PENDING.remove(id);
        try {
            NativeImage[] images = job.join();
            String key = id.replace(':', '/');
            ResourceLocation body = register("blade_vfx/blade/" + key + "_body", images[0]);
            ResourceLocation core = register("blade_vfx/blade/" + key + "_core", images[1]);
            types = new RenderType[]{RenderType.entityTranslucentEmissive(body), RenderType.eyes(core),
                    VfxShaders.litTranslucent("blade_" + key.replace('/', '_'), body)};
            PER_BLADE.put(id, types);
            if (PER_BLADE.size() > BLADE_CACHE) {
                String eldest = PER_BLADE.keySet().iterator().next();
                PER_BLADE.remove(eldest);
                String old = eldest.replace(':', '/');
                Minecraft.getInstance().getTextureManager().release(SenDims.prefix("blade_vfx/blade/" + old + "_body"));
                Minecraft.getInstance().getTextureManager().release(SenDims.prefix("blade_vfx/blade/" + old + "_core"));
            }
            return types;
        } catch (RuntimeException error) {
            perBladeFailed = true;
            SenDims.LOGGER.warn("Per-blade trail textures failed; using shared style textures", error);
            return null;
        }
    }

    public static RenderType atlasAdd() {
        return atlasAdd;
    }

    /** 半透明粒子（烟、花瓣、水滴、虚空球）；开光影时用普通半透明，免得在加色发光层里变成发光或看不见。 */
    public static RenderType atlasAlpha() {
        return VfxShaders.packInUse() ? atlasAlphaLit : atlasAlpha;
    }

    private static java.util.List<RenderType> allTypes;

    /** 共用的材质，按提交顺序：半透明在前，加色在后（{@link #ensure()} 成功后才有）。 */
    public static Iterable<RenderType> allTypes() {
        if (allTypes == null) {
            if (!ready) return java.util.List.of();
            java.util.List<RenderType> list = new java.util.ArrayList<>(TRAIL_BODY.values());
            list.addAll(TRAIL_BODY_LIT.values());
            list.add(atlasAlpha);
            list.add(atlasAlphaLit);
            list.addAll(TRAIL_CORE.values());
            list.add(atlasAdd);
            allTypes = java.util.List.copyOf(list);
        }
        return allTypes;
    }

    public static float u0(int cell) {
        return (cell % COLS) / (float) COLS + 0.5F / (COLS * CELL);
    }

    public static float v0(int cell) {
        return (cell / COLS) / (float) ROWS + 0.5F / (ROWS * CELL);
    }

    public static float u1(int cell) {
        return (cell % COLS + 1) / (float) COLS - 0.5F / (COLS * CELL);
    }

    public static float v1(int cell) {
        return (cell / COLS + 1) / (float) ROWS - 0.5F / (ROWS * CELL);
    }

    private static ResourceLocation register(String path, NativeImage image) {
        ResourceLocation id = SenDims.prefix(path);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        return id;
    }

    // ------------------------------------------------------------------ 轨迹

    /**
     * 轨迹贴图 256×64：u 沿轨迹（循环），v 横跨丝带。横向的颜色层次由顶点色给，这里只给细节：
     * 主体是 alpha 遮罩（RGB 为白），高光是预乘过的亮度（加色用）。
     */
    private static NativeImage trail(BladeVfxStyle.Texture kind, boolean core, int bladeSeed) {
        int w = 256, h = 64;
        NativeImage image = new NativeImage(w, h, false);
        // 主体与白芯用同一个种子，条纹位置对得上
        int seed = kind.ordinal() * 7919 + bladeSeed;
        for (int x = 0; x < w; x++) {
            double u = x / (double) w;
            for (int y = 0; y < h; y++) {
                double v = (y + 0.5) / h;
                double k = switch (kind) {
                    case SMOOTH -> smoothDetail(u, v, seed, core);
                    case STREAK -> streakDetail(u, v, seed, core);
                    case FLAME -> flameDetail(u, v, seed, core);
                    case ELECTRIC -> electricDetail(u, v, seed, core);
                    case MIST -> mistDetail(u, v, seed, core);
                };
                k = Mth.clamp(k, 0.0, 1.0);
                if (core) {
                    int c = (int) Math.round(k * 255);
                    image.setPixelRGBA(x, y, 0xFF000000 | c << 16 | c << 8 | c);
                } else {
                    int a = (int) Math.round(k * 255);
                    image.setPixelRGBA(x, y, a << 24 | 0xFFFFFF);
                }
            }
        }
        return image;
    }

    private static double smoothDetail(double u, double v, int seed, boolean core) {
        double n = fbm(u * 6, v * 3, seed, 3);
        return core ? 0.75 + 0.25 * n : 0.82 + 0.18 * n;
    }

    /** 沿轨迹的细亮线，像参考里丝带上的光泽条纹。 */
    private static double streakDetail(double u, double v, int seed, boolean core) {
        double lines = 0;
        int count = 4 + (int) (hash(0, 1, seed) * 6);
        for (int i = 0; i < count; i++) {
            double center = hash(i, 3, seed);
            double width = 0.012 + 0.03 * hash(i, 5, seed);
            double strength = 0.35 + 0.65 * hash(i, 7, seed);
            double along = 0.55 + 0.45 * Math.sin((u * (1 + i % 3) + hash(i, 9, seed)) * Math.PI * 2);
            double d = (v - center) / width;
            lines += strength * along * Math.exp(-d * d);
        }
        double base = core ? 0.55 : 0.7;
        return base + (core ? 0.6 : 0.3) * lines + 0.1 * fbm(u * 8, v * 4, seed, 2);
    }

    private static double flameDetail(double u, double v, int seed, boolean core) {
        double n = fbm(u * (8 + 6 * hash(0, 3, seed)) + v * 2, v * 5, seed, 4);
        double tongue = Mth.clamp((n - (1.0 - v) * 0.55) * 2.2, 0, 1);
        return core ? 0.35 + 0.85 * tongue : 0.45 + 0.6 * tongue;
    }

    private static double electricDetail(double u, double v, int seed, boolean core) {
        double glow = 0;
        int count = 2 + (int) (hash(0, 2, seed) * 3);
        for (int i = 0; i < count; i++) {
            double path = 0.25 + 0.5 * hash(i, 11, seed)
                    + 0.18 * (fbm(u * 12 + i * 3.1, i, seed + i, 3) - 0.5);
            double d = (v - path) / (core ? 0.018 : 0.04);
            glow += Math.exp(-d * d);
        }
        return core ? 0.35 + 1.1 * glow : 0.6 + 0.4 * Math.min(1, glow);
    }

    private static double mistDetail(double u, double v, int seed, boolean core) {
        double n = fbm(u * (4 + 3 * hash(0, 4, seed)), v * (2 + hash(0, 5, seed)), seed, 5);
        return core ? 0.4 + 0.75 * n : 0.45 + 0.6 * n;
    }

    // ------------------------------------------------------------------ 图集

    private static NativeImage atlas(boolean additive) {
        NativeImage image = new NativeImage(COLS * CELL, ROWS * CELL, false);
        for (int cell = 0; cell < COLS * ROWS; cell++) {
            int ox = (cell % COLS) * CELL;
            int oy = (cell / COLS) * CELL;
            for (int py = 0; py < CELL; py++) {
                for (int px = 0; px < CELL; px++) {
                    double x = (px + 0.5) / CELL * 2 - 1;
                    double y = (py + 0.5) / CELL * 2 - 1;
                    double a = Mth.clamp(shape(cell, x, y), 0, 1);
                    int v = (int) Math.round(a * 255);
                    int rgb = additive ? (v << 16 | v << 8 | v) : 0xFFFFFF;
                    image.setPixelRGBA(ox + px, oy + py, v << 24 | rgb);
                }
            }
        }
        return image;
    }

    /** 每格的形状，x、y 取 -1–1，返回强度 0–1。 */
    private static double shape(int cell, double x, double y) {
        double r = Math.sqrt(x * x + y * y);
        return switch (cell) {
            case FLASH -> Math.exp(-r * r * 4.5) * 0.85 + Math.exp(-r * r * 40) * 0.6;
            case STAR -> {
                double cross = Math.exp(-Math.abs(x) * 26) * Math.exp(-y * y * 2.2)
                        + Math.exp(-Math.abs(y) * 26) * Math.exp(-x * x * 2.2);
                yield cross * edge(r) + Math.exp(-r * r * 30) * 0.8;
            }
            case SPARK -> Math.exp(-y * y * 60) * Math.exp(-x * x * 1.8) * edge(r);
            case DOT -> Math.exp(-r * r * 9);
            case RING -> Math.exp(-Math.pow((r - 0.8) / 0.06, 2)) * edge(r);
            case PETAL -> {
                // 樱花瓣：上宽下尖的椭圆，顶端有缺口
                double py = y * 1.15;
                double body = 1 - (x * x / 0.33 + Math.pow(py - 0.1, 2) / 0.75);
                double notch = Math.exp(-(x * x) / 0.004) * Math.exp(-Math.pow(py + 0.72, 2) / 0.02);
                double shade = 0.75 + 0.25 * (1 - Math.abs(x) * 1.4);
                yield Mth.clamp(body * 6, 0, 1) * shade - notch;
            }
            case SHARD -> {
                double d = Math.abs(x) / 0.28 + Math.abs(y) / 0.95;
                yield Mth.clamp((1 - d) * 5, 0, 1) * (0.7 + 0.3 * (1 - Math.abs(x) / 0.28));
            }
            case SMOKE -> Mth.clamp((1 - r) * 1.6, 0, 1) * (0.55 + 0.45 * fbm(x * 2.5 + 3, y * 2.5 + 7, 77, 4));
            case GLINT -> {
                double cross = Math.exp(-Math.abs(x) * 40) * Math.exp(-Math.abs(y) * 2.2)
                        + Math.exp(-Math.abs(y) * 40) * Math.exp(-Math.abs(x) * 2.2);
                yield cross + Math.exp(-r * r * 60);
            }
            case WISP -> {
                // 狐火：下圆上尖的火舌
                double yy = -y;
                double width = 0.42 * Math.sqrt(Mth.clamp((1 - yy) / 1.6, 0, 1)) * (yy < -0.5 ? Math.sqrt(Mth.clamp((yy + 1) * 2, 0, 1)) : 1);
                double d = width <= 0 ? 1 : Math.abs(x) / width;
                yield Mth.clamp((1 - d) * 2.5, 0, 1) * Mth.clamp((1 - yy) * 1.2, 0, 1);
            }
            case LEAF -> {
                double body = 1 - (x * x / 0.2 + y * y / 0.85);
                double vein = Math.exp(-x * x / 0.0015) * 0.35;
                yield Mth.clamp(body * 6, 0, 1) * (0.8 - vein);
            }
            case DROPLET -> {
                double yy = y + 0.15;
                double w = yy < 0 ? 0.5 * (1 + yy / 0.9) : 0.5;
                double body = yy > 0 ? 1 - (x * x + yy * yy) / 0.25 : 1 - Math.abs(x) / Math.max(0.01, w);
                yield Mth.clamp(body * 5, 0, 1) * (yy > -0.85 ? 1 : 0);
            }
            case SHOCK -> {
                double ring = Math.exp(-Math.pow((r - 0.86) / 0.07, 2));
                double inner = Mth.clamp((r - 0.35) / 0.5, 0, 1) * Mth.clamp((0.9 - r) * 8, 0, 1) * 0.35;
                yield (ring + inner) * edge(r);
            }
            case BEAM -> Math.exp(-x * x * 7) * (0.85 + 0.15 * fbm(x * 3, y * 6, 31, 3));
            case STREAK -> Math.exp(-y * y * 90) * Mth.clamp((1 - Math.abs(x)) * 2, 0, 1) * (0.6 + 0.4 * (x + 1) / 2);
            case FLARE -> {
                double ray = 0;
                for (int i = 0; i < 6; i++) {
                    double ang = i * Math.PI / 6 + hash(i, 13, 5) * 0.3;
                    double dx = Math.cos(ang), dy = Math.sin(ang);
                    double perp = Math.abs(-dy * x + dx * y);
                    double len = 0.55 + 0.45 * hash(i, 17, 5);
                    ray += Math.exp(-perp * (60 + 40 * hash(i, 19, 5))) * Mth.clamp(1 - r / len, 0, 1);
                }
                yield ray * 0.9 + Math.exp(-r * r * 12) * 0.9;
            }
            case SPIKE -> {
                // 锯齿状的能量刃：根部在格子下沿（v1），尖刺往上（v0）收细
                double yy = (1 - y) / 2;
                double spikes = 0;
                for (int i = 0; i < 13; i++) {
                    double cx = (hash(i, 23, 9) - 0.5) * 1.7 * (1 - yy * 0.85);
                    double len = 0.3 + 0.7 * hash(i, 29, 9);
                    double wd = 0.05 + 0.09 * hash(i, 31, 9);
                    double t = Mth.clamp(1 - yy / len, 0, 1);
                    spikes += Math.exp(-Math.pow((x - cx) / (wd * (0.15 + t)), 2)) * t;
                }
                double body = Math.exp(-x * x * 5) * Mth.clamp(1 - yy * 1.1, 0, 1) * 0.6;
                yield Mth.clamp(spikes * 0.8 + body, 0, 1.2) * Mth.clamp((1 - y) * 12, 0, 1);
            }
            case DISC -> Mth.clamp((1 - r) * 3, 0, 1) * (0.35 + 0.65 * Math.exp(-Math.pow((r - 0.9) / 0.08, 2)))
                    + Math.exp(-r * r * 3) * 0.25;
            case RUNE_RING -> {
                double ring = Math.exp(-Math.pow((r - 0.88) / 0.025, 2)) + Math.exp(-Math.pow((r - 0.72) / 0.015, 2)) * 0.7;
                double ang = Math.atan2(y, x);
                double ticks = Math.pow(Math.max(0, Math.cos(ang * 24)), 18) * (r > 0.74 && r < 0.86 ? 1 : 0);
                yield (ring + ticks) * edge(r);
            }
            case DUST -> Mth.clamp((1 - r) * 1.2, 0, 1) * fbm(x * 4 + 11, y * 4 + 5, 91, 4);
            default -> 0;
        };
    }

    private static double edge(double r) {
        return Mth.clamp((1 - r) * 6, 0, 1);
    }

    // ------------------------------------------------------------------ 噪声

    static double hash(int a, int b, int seed) {
        int h = a * 374761393 + b * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    /** 值噪声分形，x 方向以 1 为周期之外的部分不保证连续；轨迹贴图的 u 用整数频率保证循环。 */
    static double fbm(double x, double y, int seed, int octaves) {
        double sum = 0, amp = 0.5, norm = 0;
        for (int o = 0; o < octaves; o++) {
            sum += amp * valueNoise(x, y, seed + o * 31);
            norm += amp;
            x *= 2;
            y *= 2;
            amp *= 0.5;
        }
        return sum / norm;
    }

    private static double valueNoise(double x, double y, int seed) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi;
        double sx = fx * fx * (3 - 2 * fx), sy = fy * fy * (3 - 2 * fy);
        double a = hash(xi, yi, seed), b = hash(xi + 1, yi, seed);
        double c = hash(xi, yi + 1, seed), d = hash(xi + 1, yi + 1, seed);
        return Mth.lerp(sy, Mth.lerp(sx, a, b), Mth.lerp(sx, c, d));
    }
}
