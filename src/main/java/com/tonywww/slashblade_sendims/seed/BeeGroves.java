package com.tonywww.slashblade_sendims.seed;

import com.tonywww.slashblade_sendims.SenDims;
import de.melanx.skyblockbuilder.data.SkyblockSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.function.Predicate;

/** Honey groves decorate the actual surface after terrain and structures, without changing biome IDs. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class BeeGroves {
    private static final String BONUS = "sdbf_grove_bonus";
    private static final String PLACED = "sdbf_nest_relocated";
    private static final String NEXT = "sdbf_grove_next";
    private static final ResourceLocation HORNET = new ResourceLocation("confluence", "hornet");
    private static final TagKey<Biome> HALLOW = biome("the_hallow");
    private static final TagKey<Biome> EVIL = biome("the_corruption");
    private static final TagKey<Biome> CRIMSON = biome("the_crimson");
    private static final Block[] FLOWERS = { Blocks.DANDELION, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER };
    private static final Direction[] SIDES = { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST };

    private BeeGroves() {}

    private static TagKey<Biome> biome(String path) {
        return TagKey.create(Registries.BIOME, new ResourceLocation("confluence", path));
    }

    // A deterministic grove per 246x246 cell. E[pi*r*r] / 246^2 is about 35%.
    // Warp both axes to break up round edges. All RNG is independent of the next chunk's vanilla decoration.
    private static boolean inGrove(long seed, int x, int z) {
        x += (int) (7 * Math.sin(z * .061 + (seed & 255)));
        z += (int) (7 * Math.cos(x * .073 + ((seed >>> 8) & 255)));
        var area = RandomSource.create(seed ^ Mth.getSeed(Math.floorDiv(x, 246), 4711, Math.floorDiv(z, 246)));
        int dx = Math.floorMod(x, 246) - 113 - area.nextInt(21);
        int dz = Math.floorMod(z, 246) - 113 - area.nextInt(21);
        int radius = 48 + area.nextInt(65);
        return dx * dx + dz * dz <= radius * radius;
    }

    private static boolean eligible(WorldGenLevel region, BlockPos p) {
        var biome = region.getBiome(p);
        return (biome.is(BiomeTags.IS_FOREST) || biome.is(Tags.Biomes.IS_PLAINS))
                && biome.value().getBaseTemperature() >= 0.5f && !biome.is(Tags.Biomes.IS_COLD)
                && !biome.is(Tags.Biomes.IS_DESERT) && !biome.is(BiomeTags.IS_OCEAN)
                && !biome.is(BiomeTags.IS_RIVER) && !biome.is(HALLOW) && !biome.is(EVIL) && !biome.is(CRIMSON);
    }

    public static void decorate(WorldGenLevel region, ChunkAccess chunk, StructureManager structures) {
        var level = region.getLevel();
        if (level.dimension() != Level.OVERWORLD || !SeedRules.bees(level)) return;
        var cp = chunk.getPos();
        if (!inGrove(region.getSeed(), cp.getMiddleBlockX(), cp.getMiddleBlockZ())) return;
        var random = RandomSource.create(region.getSeed() ^ Mth.getSeed(cp.x, 243, cp.z));
        List<StructureStart> starts = null;
        int nests = 0;
        for (int i = 0; i < 30; i++) {
            // Stay inside the decorating chunk even at maximum leaf spread.
            boolean tree = nests < 2 && i < 9;
            int x = cp.getMinBlockX() + (tree ? 4 + random.nextInt(8) : random.nextInt(16));
            int z = cp.getMinBlockZ() + (tree ? 4 + random.nextInt(8) : random.nextInt(16));
            int y = region.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y < region.getSeaLevel() || y > 268) continue;
            var p = new BlockPos(x, y, z);
            // In forests, the heightmap may point to a log top. Reuse a trunk rather than force another tree.
            if (tree) {
                for (int j = 0; j < 10 && trunk(region.getBlockState(p.below())); j++) p = p.below();
            }
            var ground = region.getBlockState(p.below());
            if ((!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT) && !ground.is(Blocks.PODZOL))
                    || !eligible(region, p)) continue;
            if (starts == null) starts = structures.startsForStructure(cp, s -> true);
            var bounds = new BoundingBox(x - 4, p.getY() - 3, z - 4, x + 4, p.getY() + 10, z + 4);
            if (starts.stream().anyMatch(start -> start.getBoundingBox().intersects(bounds))) continue;

            if (!tree) {
                if (region.isEmptyBlock(p)) {
                    var flower = FLOWERS[random.nextInt(FLOWERS.length)].defaultBlockState();
                    if (flower.canSurvive(region, p)) region.setBlock(p, flower, Block.UPDATE_CLIENTS);
                }
                continue;
            }
            if (!trunk(region.getBlockState(p))) {
                if (nests > 0 && random.nextBoolean() || !region.isEmptyBlock(p)) continue;
                var key = random.nextInt(3) == 0 ? TreeFeatures.BIRCH : TreeFeatures.OAK;
                var feature = region.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(key);
                if (feature == null || !feature.place(region, level.getChunkSource().getGenerator(), random, p)) continue;
            }
            if (!nest(region, p, random, true)) continue;
            nests++;
            for (Direction side : SIDES) {
                var vine = p.above(2).relative(side);
                if (!region.isEmptyBlock(vine) || !random.nextBoolean()) continue;
                var state = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side.getOpposite()), true);
                if (state.canSurvive(region, vine)) region.setBlock(vine, state, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static boolean trunk(BlockState state) {
        return state.is(Blocks.OAK_LOG) || state.is(Blocks.BIRCH_LOG);
    }

    private static boolean nest(ServerLevelAccessor level, BlockPos root, RandomSource random, boolean mainland) {
        int offset = random.nextInt(4);
        for (int y = 2; y >= 1; --y) {
            if (!trunk(level.getBlockState(root.above(y)))) continue;
            for (int step = 0; step < 4; ++step) {
                Direction side = SIDES[(offset + step) & 3];
                var p = root.above(y).relative(side);
                if (!level.isEmptyBlock(p) || !level.isEmptyBlock(p.relative(side))) continue;
                if (!level.setBlock(p, Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.FACING, side),
                        Block.UPDATE_CLIENTS)) continue;
                if (level.getBlockEntity(p) instanceof BeehiveBlockEntity hive) {
                    for (int i = 0; i < 2; ++i) {
                        var bee = new CompoundTag();
                        bee.putString("id", "minecraft:bee");
                        hive.storeBee(bee, random.nextInt(599), false);
                    }
                    if (mainland) hive.getPersistentData().putBoolean(BONUS, true);
                    hive.setChanged();
                }
                return true;
            }
        }
        return false;
    }

    // All lookup paths run on the server thread. Do not generate neighbouring chunks to inspect a nest.
    private static boolean nearby(ServerLevel level, BlockPos origin, Predicate<BeehiveBlockEntity> predicate) {
        for (int x = (origin.getX() - 24) >> 4; x <= (origin.getX() + 24) >> 4; ++x) {
            for (int z = (origin.getZ() - 24) >> 4; z <= (origin.getZ() + 24) >> 4; ++z) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var pos : chunk.getBlockEntitiesPos()) {
                    if (origin.distSqr(pos) <= 24 * 24 && chunk.getBlockState(pos).is(Blocks.BEE_NEST)
                            && chunk.getBlockEntity(pos) instanceof BeehiveBlockEntity hive && predicate.test(hive))
                        return true;
                }
            }
        }
        return false;
    }

    static boolean nearIsland(ServerLevel level, BlockPos pos, int radius) {
        if (pos.distSqr(level.getSharedSpawnPos()) <= radius * radius) return true;
        for (var team : SkyblockSavedData.get(level).getTeams()) {
            var island = team.getIsland();
            if (island == null || island.getCenter() == null) continue;
            var center = island.getCenter();
            double dx = pos.getX() - center.getX(), dz = pos.getZ() - center.getZ();
            if (dx * dx + dz * dz <= radius * radius) return true;
        }
        return false;
    }

    public static void islandTree(ServerLevel level, BlockPos root, BlockState sapling, RandomSource random) {
        if (root.getY() < 280 || level.dimension() != Level.OVERWORLD
                || !(sapling.is(Blocks.OAK_SAPLING) || sapling.is(Blocks.BIRCH_SAPLING)) || !SeedRules.bees(level)
                || random.nextInt(10) != 0 || !nearIsland(level, root, 64)) return;
        if (!nearby(level, root, hive -> true)) nest(level, root, random, false);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.getPlacedBlock().is(Blocks.BEE_NEST)
                || !SeedRules.bees(level)) return;
        if (level.getBlockEntity(event.getPos()) instanceof BeehiveBlockEntity hive) {
            hive.getPersistentData().putBoolean(PLACED, true);
            hive.getPersistentData().remove(BONUS);
            hive.setChanged();
        }
    }

    public static void harvest(ServerPlayer player, BlockPos pos, BlockState before) {
        ServerLevel level = player.serverLevel();
        if (player instanceof FakePlayer || !before.is(Blocks.BEE_NEST) || before.getValue(BeehiveBlock.HONEY_LEVEL) < 5
                || level.dimension() != Level.OVERWORLD || !SeedRules.bees(level)
                || !(level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive)
                || hive.getBlockState().getValue(BeehiveBlock.HONEY_LEVEL) != 0) return;
        var data = hive.getPersistentData();
        if (data.getBoolean(PLACED)) return;
        if (CampfireBlock.isSmokeyPos(level, pos)) {
            if (data.getBoolean(BONUS)) {
                data.remove(BONUS);
                hive.setChanged();
                Block.popResource(level, pos, new ItemStack(Items.HONEYCOMB, 1 + level.random.nextInt(2)));
            }
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL || level.random.nextInt(4) != 0) return;
        long now = level.getGameTime();
        if (nearby(level, pos, other -> other.getPersistentData().getLong(NEXT) > now)) return;
        var type = ForgeRegistries.ENTITY_TYPES.getValue(HORNET);
        if (type == null) return;
        int count = 1 + level.random.nextInt(2);
        for (int i = 0; i < 10 && count > 0; i++) {
            var at = pos.offset(level.random.nextInt(7) - 3, level.random.nextInt(3), level.random.nextInt(7) - 3);
            if (!level.hasChunkAt(at) || !level.isEmptyBlock(at) || !(type.create(level) instanceof Mob mob)) continue;
            mob.moveTo(at, level.random.nextFloat() * 360, 0);
            if (!level.noCollision(mob)) continue;
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.TRIGGERED, null, null);
            mob.setTarget(player);
            if (level.addFreshEntity(mob)) {
                data.putLong(NEXT, now + 600);
                hive.setChanged();
                count--;
            }
        }
    }
}
