package com.tonywww.slashblade_sendims.compat.confluence;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.function.Predicate;

/**
 * 深境一层的 Confluence 地牢（结构 sdbf:deep_realm_1/dungeon）。生成器和主世界的 confluence:dungeon 相同，
 * 由 DungeonStructureMixin 在深境一层改三处：门楼放在洞穴地面、取消离原点 2400 格的限制、整座地牢抬高。
 * 是否在深境一层按区块生成器的噪声设置判断，查找地牢时按维度判断。
 * Confluence 的地牢守卫、老人、地牢罐子、地牢之魂和骷髅类怪的楼层判断都通过 DungeonStructure.iterateDungeon 查找地牢，
 * 那个方法只认 confluence:dungeon；在深境一层改用 {@link #iterate} 查这里的结构。
 */
public final class DeepRealmDungeon {
    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("sdbf", "deep_realm_level_1"));
    private static final ResourceKey<NoiseGeneratorSettings> NOISE_SETTINGS =
            ResourceKey.create(Registries.NOISE_SETTINGS, new ResourceLocation("sdbf", "deep_realm_level_1"));
    private static final ResourceKey<Structure> STRUCTURE =
            ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("sdbf", "deep_realm_1/dungeon"));

    /**
     * 大厅中心高度的随机范围（原版 -15～-10）。地牢最低处是中心以下 41 格的地下层模板，最高处是中心以上 55 格的屋顶，
     * 所以整座地牢在 y 4～105，地下层底部高于 y 0～1 的基岩；大厅在 y 45～95，骷髅类怪只在 y 90 以下刷新。
     */
    public static final int HALL_CENTER_MIN_Y = 45;
    public static final int HALL_CENTER_MAX_Y = 50;
    /** 门楼所在洞穴地面的查找范围，从上往下找；下限加上门楼埋进地面的 3 格仍高于大厅屋顶。 */
    private static final int GATE_SCAN_TOP = 170;
    private static final int GATE_SCAN_BOTTOM = 112;
    /** 范围内找不到洞穴地面时门楼的高度，通往大厅的竖井照常生成。 */
    private static final int GATE_FALLBACK_Y = 140;
    /** 地面以上至少要有几格空气。 */
    private static final int GATE_CLEARANCE = 4;

    /** 区块生成在多个线程上进行，所以生成上下文按线程记录。 */
    private static final ThreadLocal<Structure.GenerationContext> CONTEXT = new ThreadLocal<>();

    private DeepRealmDungeon() {
    }

    /** 地牢生成方法开头调用：在深境一层时记录生成上下文，否则清空。 */
    public static void enter(Structure.GenerationContext context) {
        CONTEXT.set(isDeepRealm1(context) ? context : null);
    }

    public static void exit() {
        CONTEXT.remove();
    }

    /** 当前线程正在深境一层生成地牢时返回生成上下文，否则返回 null。 */
    public static Structure.GenerationContext current() {
        return CONTEXT.get();
    }

    private static boolean isDeepRealm1(Structure.GenerationContext context) {
        return context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator
                && generator.generatorSettings().is(NOISE_SETTINGS);
    }

    /**
     * 门楼高度：在区块中心这一列从上往下找第一个洞穴地面（脚下是非液体方块、上方至少 4 格空气），返回地面以上第一格的 y。
     * 用的是地形噪声的结果，不含雕刻器和地表规则。
     */
    public static int findGateHeight(Structure.GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        NoiseColumn column = context.chunkGenerator().getBaseColumn(chunkPos.getMiddleBlockX(), chunkPos.getMiddleBlockZ(),
                context.heightAccessor(), context.randomState());
        int air = 0;
        for (int y = GATE_SCAN_TOP + GATE_CLEARANCE - 1; y >= GATE_SCAN_BOTTOM - 1; y--) {
            BlockState state = column.getBlock(y);
            if (state.isAir()) {
                air++;
                continue;
            }
            if (air >= GATE_CLEARANCE && state.getFluidState().isEmpty()) {
                return y + 1;
            }
            air = 0;
        }
        return GATE_FALLBACK_Y;
    }

    /** 与 Confluence 的 DungeonStructure.iterateDungeon 相同，只是查的是深境一层的地牢结构。 */
    public static boolean iterate(ServerLevel level, ChunkPos chunkPos, Predicate<StructureStart> predicate) {
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(STRUCTURE);
        if (structure == null) {
            return false;
        }
        LongSet references = level.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.STRUCTURE_REFERENCES)
                .getReferencesForStructure(structure);
        LongIterator iterator = references.iterator();
        while (iterator.hasNext()) {
            long packed = iterator.nextLong();
            SectionPos sectionPos = SectionPos.of(ChunkPos.getX(packed), level.getMinSection(), ChunkPos.getZ(packed));
            StructureStart start = level.structureManager().getStartForStructure(sectionPos, structure,
                    level.getChunk(sectionPos.x(), sectionPos.z(), ChunkStatus.STRUCTURE_STARTS));
            if (start != null && start.isValid() && predicate.test(start)) {
                return true;
            }
        }
        return false;
    }
}
