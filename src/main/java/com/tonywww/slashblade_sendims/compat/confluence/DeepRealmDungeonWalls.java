package com.tonywww.slashblade_sendims.compat.confluence;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;

import java.util.List;

/**
 * 深境一层地牢的包裹岩体。地牢本体（y 4～105）立在硫酸海所在的大洞穴里，四面裸露；地形适应 bury 只在每个部分底面附近 6 格内加密度，包不住。
 * 这里在地牢放置之前，把地牢外框（向外最多 MARGIN 格）里从海底到门楼地面之间的空气、液体和发光地衣之类的空心方块填成深板岩，
 * 形成一整块从海底连到门楼所在洞穴地面的岩体；随后地牢的各个部分照常放置，房间和通道由地牢自己的方块挖空。
 * 外框以外的一圈边缘和顶面用二维噪声做出起伏，外框以内顶面与门楼地面齐平。只影响之后才装饰的区块。
 */
public final class DeepRealmDungeonWalls {
    private static final ResourceLocation STRUCTURE_ID = new ResourceLocation("sdbf", "deep_realm_1/dungeon");
    /** 岩体最远超出地牢外框的格数。 */
    public static final int MARGIN = 20;
    /** 外框以外的边缘随噪声向内收的最大格数：岩体至少超出外框 MARGIN - EDGE_VARIATION 格。 */
    private static final int EDGE_VARIATION = 12;
    /** 外框以外的顶面随噪声最多比门楼地面低的格数。 */
    private static final int TOP_VARIATION = 10;
    /** Confluence 放门楼时向下埋 3 格。 */
    private static final int GATE_SINK = 3;
    /** 噪声格子边长。 */
    private static final int NOISE_CELL = 24;
    private static final BlockState FILL = Blocks.DEEPSLATE.defaultBlockState();

    private DeepRealmDungeonWalls() {
    }

    public static boolean isDungeon(RegistryAccess access, StructureStart start) {
        if (start.getStructure().terrainAdaptation() != TerrainAdjustment.BURY) return false;
        return STRUCTURE_ID.equals(access.registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure()));
    }

    /** 建立区块引用时用的外框：向外扩 MARGIN 格，让岩体覆盖到的区块也会调用地牢的放置。 */
    public static BoundingBox referenceBox(BoundingBox box) {
        return new BoundingBox(box.minX() - MARGIN, box.minY(), box.minZ() - MARGIN,
                box.maxX() + MARGIN, box.maxY(), box.maxZ() + MARGIN);
    }

    /** 在地牢放置之前调用，只改 chunkBox 以内的方块。 */
    public static void fill(WorldGenLevel level, StructureStart start, BoundingBox chunkBox) {
        List<StructurePiece> pieces = start.getPieces();
        if (pieces.isEmpty()) return;
        BoundingBox box = start.getBoundingBox();
        // 门楼是位置最高的部分；它的底面往上 GATE_SINK 格是门楼所在的洞穴地面。
        BoundingBox gate = pieces.get(0).getBoundingBox();
        for (StructurePiece piece : pieces) {
            if (piece.getBoundingBox().minY() > gate.minY()) gate = piece.getBoundingBox();
        }
        int top = gate.minY() + GATE_SINK - 1;
        int bottom = level.getMinBuildHeight();
        if (top < bottom) return;
        long seed = ((long) box.minX() << 32) ^ (box.minZ() & 0xFFFFFFFFL);

        int minX = Math.max(chunkBox.minX(), box.minX() - MARGIN);
        int maxX = Math.min(chunkBox.maxX(), box.maxX() + MARGIN);
        int minZ = Math.max(chunkBox.minZ(), box.minZ() - MARGIN);
        int maxZ = Math.min(chunkBox.maxZ(), box.maxZ() + MARGIN);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int dx = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
                int dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
                int columnTop = top;
                if (dx > 0 || dz > 0) {
                    double reach = MARGIN - EDGE_VARIATION * noise(seed, x, z);
                    if (dx * dx + dz * dz > reach * reach) continue;
                    columnTop = top - (int) Math.round(TOP_VARIATION * noise(~seed, x, z));
                }
                for (int y = bottom; y <= columnTop; y++) {
                    pos.set(x, y, z);
                    if (isHollow(level, pos, level.getBlockState(pos))) {
                        level.setBlock(pos, FILL, 2);
                    }
                }
            }
        }
    }

    /**
     * 要填掉的方块：空气、液体，以及没有碰撞箱、不带方块实体的方块（发光地衣、藤蔓、草、孢子花等）。
     * 后者留在岩体里会各自形成一个空腔。带方块实体的（箱子、刷怪笼等）和实心方块（矿石、岩石）不动。
     */
    private static boolean isHollow(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getBlock() instanceof LiquidBlock) return true;
        return !state.hasBlockEntity() && state.getCollisionShape(level, pos).isEmpty();
    }

    /** 0～1 的二维值噪声，角点值由坐标散列得到，平滑插值。 */
    private static double noise(long seed, int x, int z) {
        int cx = Math.floorDiv(x, NOISE_CELL);
        int cz = Math.floorDiv(z, NOISE_CELL);
        double fx = smooth((x - cx * NOISE_CELL) / (double) NOISE_CELL);
        double fz = smooth((z - cz * NOISE_CELL) / (double) NOISE_CELL);
        double a = hash(seed, cx, cz);
        double b = hash(seed, cx + 1, cz);
        double c = hash(seed, cx, cz + 1);
        double d = hash(seed, cx + 1, cz + 1);
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    private static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double hash(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
