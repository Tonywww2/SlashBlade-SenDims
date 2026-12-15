package com.tonywww.slashblade_sendims.compat.sgjourney;

import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.povstalec.sgjourney.common.block_entities.dhd.AbstractDHDEntity;
import net.povstalec.sgjourney.common.block_entities.stargate.AbstractStargateEntity;

/**
 * Finds a site in a dimension and places one Stargate pedestal from a template pool.
 *
 * Sites lie on rings around the dimension origin. Terrain is first predicted from the
 * chunk generator's base columns (no chunk generation), then the best candidates are
 * loaded and checked against the real blocks. The template contains its own air, so it
 * clears the space above its floor; gaps below the floor are filled down to the ground.
 */
final class StargatePlacer {
    private static final int DEFAULT_MIN_RADIUS = 48;
    private static final int DEFAULT_MAX_RADIUS = 256;
    private static final int RING_STEP = 16;
    private static final int ARC_STEP = 32;
    private static final int MAX_PREDICTED = 640;
    private static final int MAX_VERIFIED = 6;
    private static final int STRICT_SPREAD = 3;
    private static final int RELAXED_SPREAD = 8;
    private static final int MAX_FOUNDATION = 10;

    private StargatePlacer() {}

    /** @return the position of the registered Stargate block entity, or null if none was placed */
    static BlockPos place(ServerLevel level, Holder<StructureTemplatePool> pool) {
        long seed = level.getSeed() ^ ((long) level.dimension().location().hashCode() * 0x9E3779B97F4A7C15L);
        RandomSource random = RandomSource.create(seed);
        StructureTemplateManager templates = level.getStructureManager();
        StructurePoolElement element = pool.value().getRandomTemplate(random);
        Rotation rotation = Rotation.getRandom(random);
        BoundingBox shape = element.getBoundingBox(templates, BlockPos.ZERO, rotation);

        Site site = findSite(level, shape, random);
        int originX = site.x - (shape.minX() + shape.getXSpan() / 2);
        int originZ = site.z - (shape.minZ() + shape.getZSpan() / 2);
        BlockPos origin = new BlockPos(originX, site.floorY - shape.minY(), originZ);
        BoundingBox box = shape.moved(origin.getX(), origin.getY(), origin.getZ());

        loadChunks(level, box);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        element.place(templates, level, level.structureManager(), generator, origin, origin, rotation, box, random, false);
        buildFoundation(level, box);
        sealFluids(level, box);
        return finishBlockEntities(level, box, random);
    }

    // ---------------------------------------------------------------- site search

    private record Site(int x, int z, int floorY) {}

    private record Prediction(int x, int z, int floorY, int spread) {}

    private static Site findSite(ServerLevel level, BoundingBox shape, RandomSource random) {
        int[] ring = searchRing(level);
        int halfX = shape.getXSpan() / 2 + 1;
        int halfZ = shape.getZSpan() / 2 + 1;
        int height = shape.getYSpan();
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState randomState = level.getChunkSource().randomState();
        boolean ceiling = level.dimensionType().hasCeiling();

        List<Prediction> strict = new ArrayList<>();
        Prediction relaxed = null;
        int[] first = null;
        int predicted = 0;
        double startAngle = random.nextDouble() * Math.PI * 2.0;

        search:
        for (int radius = ring[0]; radius <= ring[1]; radius += RING_STEP) {
            int steps = Math.max(8, (int) Math.ceil(Math.PI * 2.0 * radius / ARC_STEP));
            for (int i = 0; i < steps; i++) {
                double angle = startAngle + Math.PI * 2.0 * i / steps;
                int x = Mth.floor(Math.cos(angle) * radius);
                int z = Mth.floor(Math.sin(angle) * radius);
                if (first == null) {
                    first = new int[]{x, z};
                }
                if (++predicted > MAX_PREDICTED) {
                    break search;
                }
                int center = predictGround(generator, randomState, level, x, z, height, ceiling, Integer.MIN_VALUE);
                if (center == Integer.MIN_VALUE) {
                    continue;
                }
                int[] corners = {
                        predictGround(generator, randomState, level, x - halfX, z - halfZ, height, ceiling, center),
                        predictGround(generator, randomState, level, x + halfX, z - halfZ, height, ceiling, center),
                        predictGround(generator, randomState, level, x - halfX, z + halfZ, height, ceiling, center),
                        predictGround(generator, randomState, level, x + halfX, z + halfZ, height, ceiling, center)
                };
                int found = 0;
                int min = center;
                int max = center;
                for (int y : corners) {
                    if (y != Integer.MIN_VALUE) {
                        found++;
                        min = Math.min(min, y);
                        max = Math.max(max, y);
                    }
                }
                Prediction prediction = new Prediction(x, z, center, max - min);
                if (found == 4 && max - min <= STRICT_SPREAD) {
                    strict.add(prediction);
                    if (strict.size() >= MAX_VERIFIED) {
                        break search;
                    }
                } else if (found >= 2 && max - min <= RELAXED_SPREAD
                        && (relaxed == null || prediction.spread < relaxed.spread)) {
                    relaxed = prediction;
                }
            }
        }

        for (Prediction prediction : strict) {
            Site site = verify(level, prediction, halfX, halfZ, height, ceiling);
            if (site != null) {
                return site;
            }
        }
        if (relaxed != null) {
            return new Site(relaxed.x, relaxed.z, relaxed.floorY);
        }
        if (!strict.isEmpty()) {
            Prediction prediction = strict.get(0);
            return new Site(prediction.x, prediction.z, prediction.floorY);
        }
        // Nothing to stand on (void or ocean): a floating pedestal near the inner ring.
        int[] at = first != null ? first : new int[]{ring[0], 0};
        int minY = level.getMinBuildHeight() + 4;
        int maxY = level.getMinBuildHeight() + level.dimensionType().logicalHeight() - height - 4;
        int y = Mth.clamp(Math.max(generator.getSeaLevel(), level.getMinBuildHeight() + level.dimensionType().logicalHeight() / 2), minY, maxY);
        return new Site(at[0], at[1], y);
    }

    /** Ground Y predicted from the generator's base column, or MIN_VALUE when there is no dry ground. */
    private static int predictGround(ChunkGenerator generator, RandomState randomState, ServerLevel level,
                                     int x, int z, int height, boolean ceiling, int near) {
        NoiseColumn column = generator.getBaseColumn(x, z, level, randomState);
        int bottom = level.getMinBuildHeight();
        int top = bottom + level.dimensionType().logicalHeight() - 1;
        int best = Integer.MIN_VALUE;
        int clear = 0;
        for (int y = top; y > bottom; y--) {
            BlockState state = column.getBlock(y);
            if (state.isAir()) {
                clear++;
                continue;
            }
            if (!state.getFluidState().isEmpty()) {
                if (!ceiling) {
                    return Integer.MIN_VALUE;
                }
                clear = 0;
                continue;
            }
            if (!ceiling || clear >= height + 1) {
                if (near == Integer.MIN_VALUE) {
                    return y;
                }
                if (best == Integer.MIN_VALUE || Math.abs(y - near) < Math.abs(best - near)) {
                    best = y;
                }
                if (!ceiling) {
                    return best;
                }
            }
            clear = 0;
        }
        return best;
    }

    /** Loads the candidate's chunks and checks the real ground, fluids and structures. */
    private static Site verify(ServerLevel level, Prediction prediction, int halfX, int halfZ, int height, boolean ceiling) {
        int minX = prediction.x - halfX;
        int maxX = prediction.x + halfX;
        int minZ = prediction.z - halfZ;
        int maxZ = prediction.z + halfZ;
        loadChunks(level, new BoundingBox(minX, 0, minZ, maxX, 0, maxZ));

        int[] samples = new int[9];
        int n = 0;
        for (int sx = 0; sx <= 2; sx++) {
            for (int sz = 0; sz <= 2; sz++) {
                int x = minX + (maxX - minX) * sx / 2;
                int z = minZ + (maxZ - minZ) * sz / 2;
                if (level.structureManager().hasAnyStructureAt(new BlockPos(x, prediction.floorY, z))) {
                    return null;
                }
                int y = realGround(level, x, z, prediction.floorY, height, ceiling);
                if (y == Integer.MIN_VALUE) {
                    return null;
                }
                samples[n++] = y;
            }
        }
        Arrays.sort(samples);
        if (samples[8] - samples[0] > STRICT_SPREAD + 1) {
            return null;
        }
        int floorY = samples[4];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int z = minZ - 1; z <= maxZ + 1; z++) {
                for (int y = floorY - 1; y <= floorY + height + 1; y++) {
                    if (!level.getFluidState(pos.set(x, y, z)).isEmpty()) {
                        return null;
                    }
                }
            }
        }
        return new Site(prediction.x, prediction.z, floorY);
    }

    private static int realGround(ServerLevel level, int x, int z, int near, int height, boolean ceiling) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int start = ceiling ? near + height : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        int stop = Math.max(level.getMinBuildHeight(), near - 12);
        for (int y = start; y >= stop; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (!state.getFluidState().isEmpty()) {
                return Integer.MIN_VALUE;
            }
            if (state.isAir() || state.canBeReplaced() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
                continue;
            }
            if (state.isFaceSturdy(level, pos, Direction.UP)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static int[] searchRing(ServerLevel level) {
        String id = level.dimension().location().toString();
        for (String entry : SenDimsConfig.STARGATE_AUTOGEN_RINGS.get()) {
            int split = entry.indexOf('=');
            int dash = entry.indexOf('-', split + 1);
            if (split > 0 && dash > split && entry.substring(0, split).equals(id)) {
                try {
                    int min = Integer.parseInt(entry.substring(split + 1, dash).trim());
                    int max = Integer.parseInt(entry.substring(dash + 1).trim());
                    return new int[]{Math.max(0, min), Math.max(min, max)};
                } catch (NumberFormatException ignored) {
                    // validated by the config spec
                }
            }
        }
        return new int[]{DEFAULT_MIN_RADIUS, DEFAULT_MAX_RADIUS};
    }

    // ---------------------------------------------------------------- placement

    private static void loadChunks(ServerLevel level, BoundingBox box) {
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
    }

    /** Fills air and fluid under the pedestal floor down to the ground, when the ground is close. */
    private static void buildFoundation(ServerLevel level, BoundingBox box) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int floor = box.minY();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                BlockState base = level.getBlockState(pos.set(x, floor, z));
                if (base.isAir() || !base.isCollisionShapeFullBlock(level, pos)) {
                    continue;
                }
                int ground = Integer.MIN_VALUE;
                for (int y = floor - 1; y >= Math.max(level.getMinBuildHeight(), floor - MAX_FOUNDATION); y--) {
                    BlockState below = level.getBlockState(pos.set(x, y, z));
                    if (!below.isAir() && !below.canBeReplaced() && below.getFluidState().isEmpty()) {
                        ground = y;
                        break;
                    }
                }
                if (ground == Integer.MIN_VALUE) {
                    continue;
                }
                for (int y = floor - 1; y > ground; y--) {
                    level.setBlock(pos.set(x, y, z), base, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Replaces fluids touching the pedestal box so nothing flows into the arrival area. */
    private static void sealFluids(ServerLevel level, BoundingBox box) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState seal = level.getBlockState(pos.set(box.minX() + box.getXSpan() / 2, box.minY(), box.minZ() + box.getZSpan() / 2));
        if (seal.isAir() || !seal.isCollisionShapeFullBlock(level, pos)) {
            seal = Blocks.STONE.defaultBlockState();
        }
        for (int x = box.minX() - 1; x <= box.maxX() + 1; x++) {
            for (int z = box.minZ() - 1; z <= box.maxZ() + 1; z++) {
                for (int y = box.minY() - 1; y <= box.maxY() + 1; y++) {
                    boolean shell = x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ()
                            || y < box.minY() || y > box.maxY();
                    if (shell && !level.getFluidState(pos.set(x, y, z)).isEmpty()) {
                        level.setBlock(pos, seal, Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    /**
     * Mirrors what a Stargate Journey structure does after placement (generateInStructure plus the
     * structure's Stargate/DHD modifiers), then loads the block entities so the Stargate joins the
     * network immediately, as StargateNetwork.findStargatesInLevel does for natural gates.
     */
    private static BlockPos finishBlockEntities(ServerLevel level, BoundingBox box, RandomSource random) {
        List<AbstractStargateEntity<?>> stargates = new ArrayList<>();
        List<AbstractDHDEntity<?>> dhds = new ArrayList<>();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!box.isInside(blockEntity.getBlockPos())) {
                        continue;
                    }
                    if (blockEntity instanceof AbstractStargateEntity<?> stargate) {
                        stargates.add(stargate);
                    } else if (blockEntity instanceof AbstractDHDEntity<?> dhd) {
                        dhds.add(dhd);
                    }
                }
            }
        }
        BlockPos gate = null;
        for (AbstractStargateEntity<?> stargate : stargates) {
            stargate.generateInStructure(level, random);
            stargate.localPointOfOrigin();
            stargate.setPrimary();
            stargate.setProtected(true);
            stargate.onLoad();
            stargate.setChanged();
            gate = stargate.getBlockPos();
        }
        for (AbstractDHDEntity<?> dhd : dhds) {
            dhd.generateInStructure(level, random);
            dhd.setProtected(true);
            dhd.onLoad();
            dhd.setChanged();
        }
        return gate;
    }
}
