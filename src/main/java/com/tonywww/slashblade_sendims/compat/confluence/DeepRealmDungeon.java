package com.tonywww.slashblade_sendims.compat.confluence;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * 深境一层的 Confluence 地牢（结构 sdbf:deep_realm_1/dungeon）。生成器和主世界的 confluence:dungeon 相同，
 * 由 DungeonStructureMixin 在深境一层改三处：门楼放在洞穴地面、取消离原点 2400 格的限制、整座地牢抬高。
 * 是否在深境一层按区块生成器的噪声设置判断，查找地牢时按维度判断。
 * Confluence 的地牢守卫、老人、地牢罐子、地牢之魂和骷髅类怪的楼层判断都通过 DungeonStructure.iterateDungeon 查找地牢，
 * 那个方法只认 confluence:dungeon；在深境一层改用 {@link #STRUCTURE} 查这里的结构。
 */
public final class DeepRealmDungeon {
    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("sdbf", "deep_realm_level_1"));
    private static final ResourceKey<NoiseGeneratorSettings> NOISE_SETTINGS =
            ResourceKey.create(Registries.NOISE_SETTINGS, new ResourceLocation("sdbf", "deep_realm_level_1"));
    public static final ResourceKey<Structure> STRUCTURE =
            ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("sdbf", "deep_realm_1/dungeon"));

    /**
     * 大厅中心高度的随机范围（原版 -15～-10）。地牢最低处是中心以下 41 格的地下层模板，最高处是中心以上 55 格的屋顶，
     * 所以整座地牢在 y 4～105，地下层底部高于 y 0～1 的基岩；大厅在 y 45～95，骷髅类怪只在 y 90 以下刷新。
     */
    public static final int HALL_CENTER_MIN_Y = 45;
    public static final int HALL_CENTER_MAX_Y = 50;
    // Match the 8-block vertical noise cells. Deep One has a constant preliminary density of 0.
    private static final LevelHeightAccessor GATE_BAND = LevelHeightAccessor.create(96, 128);
    private static final int LOW = 120, HIGH = 170;

    /** 区块生成在多个线程上进行，所以生成上下文按线程记录。 */
    private static final ThreadLocal<Structure.GenerationContext> CONTEXT = new ThreadLocal<>();

    private DeepRealmDungeon() {
    }

    /** 地牢生成方法开头调用：在深境一层时记录生成上下文，否则清空。 */
    public static void enter(Structure.GenerationContext context) {
        CONTEXT.set(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator && isDeepRealm1(generator)
                ? context : null);
    }

    public static void exit() {
        CONTEXT.remove();
    }

    /** 当前线程正在深境一层生成地牢时返回生成上下文，否则返回 null。 */
    public static Structure.GenerationContext current() {
        return CONTEXT.get();
    }

    static boolean isDeepRealm1(NoiseBasedChunkGenerator generator) {
        return generator.generatorSettings().is(NOISE_SETTINGS);
    }

    /** Score the entire gatehouse and its approaches, without loading chunks or advancing the structure RNG. */
    public static int findGateHeight(Structure.GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        var generator = (NoiseBasedChunkGenerator) context.chunkGenerator();
        int[] scores = new int[HIGH - LOW + 1];
        for (int radius : new int[]{0, 18, 44, 68}) {
            int samples = radius == 0 ? 1 : radius == 18 ? 8 : 16;
            for (int i = 0; i < samples; i++) {
                double angle = i * (Math.PI * 2 / samples);
                var column = sample(generator, context.randomState(), chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(),
                        angle, radius);
                // Clearance above each possible floor, up to the top of the 27-block template.
                int clear = 0;
                for (int y = HIGH + 23; y >= LOW; y--) {
                    clear = column.getBlock(y).isAir() ? clear + 1 : 0;
                    if (y > HIGH) continue;
                    var below = column.getBlock(y - 1);
                    boolean ledge = !below.isAir() && below.getFluidState().isEmpty();
                    int score = radius < 20 ? Math.min(clear, 24) : 2 * Math.min(clear, 7);
                    if (ledge && clear >= 5) score += radius < 20 ? 20 : 36;
                    scores[y - LOW] += score;
                }
            }
        }
        int best = 140;
        for (int y = LOW; y <= HIGH; y++) {
            if (scores[y - LOW] > scores[best - LOW]) best = y;
        }
        return best;
    }

    static NoiseColumn sample(NoiseBasedChunkGenerator generator, RandomState random, int x, int z,
                              double angle, int radius) {
        return generator.getBaseColumn(x + (int) Math.round(radius * Math.cos(angle)),
                z + (int) Math.round(radius * Math.sin(angle)), GATE_BAND, random);
    }
}
