package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.mixin.mega.MegaSupplyAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Unlit cargo seals are ordinary stone. Only a completed encounter creates its containers. */
final class ExpanseFittings {
    private static final Block[] BANDS = {Blocks.WHITE_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA,
            Blocks.GREEN_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.YELLOW_TERRACOTTA,
            Blocks.PURPLE_TERRACOTTA, Blocks.PINK_TERRACOTTA, Blocks.LIME_TERRACOTTA};
    private static final Block SEAL = Blocks.CHISELED_POLISHED_BLACKSTONE;
    private static final Block SEAL_KIT = Blocks.CHISELED_DEEPSLATE;
    private static final Direction[] DIRS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private ExpanseFittings() {}

    // Overlays placed after the base template. A terrain repair must leave the
    // zone bands, floor controls, route lights and sealed supplies in place.
    static boolean overlay(Block block) {
        if (block == SEAL || block == SEAL_KIT || block == Blocks.WHITE_CONCRETE
                || block == Blocks.OCHRE_FROGLIGHT || block == Blocks.SEA_LANTERN
                || block == Blocks.RED_GLAZED_TERRACOTTA || block == Blocks.AMETHYST_BLOCK) return true;
        for (var band : BANDS) if (block == band) return true;
        return false;
    }

    private static void put(WorldGenLevel w, BoundingBox clip, BlockPos p, Block block) {
        if (!clip.isInside(p)) return;
        var old = w.getBlockState(p);
        if (!old.is(Blocks.BEDROCK) && !old.hasBlockEntity()) w.setBlock(p, block.defaultBlockState(), 18);
    }

    private static ResourceLocation table(MegaRoom room, String path) {
        return new ResourceLocation("sdbf", "chests/mega/" + room.site() + "/district/" + path);
    }

    private static long seed(long seed, MegaRoom room, BlockPos p) {
        return seed ^ room.id() ^ p.asLong() ^ (room.slot() * 0x5DEECE66DL);
    }

    static void place(WorldGenLevel world, BoundingBox clip, MegaRoom room, MegaBlocks blocks) {
        if (room.role().equals("passage")) return;
        int zone = room.zone();
        for (int i = 0; i < 4; i++) {
            if ((room.ports() & (1 << i)) == 0) continue;
            var dir = DIRS[i];
            var point = room.center().relative(dir, 19);
            for (int side : new int[]{-1, 1}) {
                put(world, clip, point.relative(dir.getClockWise(), 2 * side), BANDS[zone]);
                put(world, clip, point.relative(dir.getClockWise(), side),
                        (room.ports() & (16 << i)) == 0 ? BANDS[zone] : Blocks.WHITE_CONCRETE);
            }
            // Three studs in the threshold trace a chevron along the shortest path to the vault.
            if ((room.trail() & (16 << i)) != 0) {
                put(world, clip, point.relative(dir), Blocks.OCHRE_FROGLIGHT);
                put(world, clip, point.relative(dir.getClockWise()), Blocks.OCHRE_FROGLIGHT);
                put(world, clip, point.relative(dir.getCounterClockWise()), Blocks.OCHRE_FROGLIGHT);
            }
            if (room.hub() && dir == room.facing().getOpposite())
                for (int j = 15; j <= 20; j += 2)
                    put(world, clip, room.center().relative(dir, j), Blocks.SEA_LANTERN);
        }
        if (room.battle()) {
            put(world, clip, room.center(), switch (room.role()) {
                case "vault" -> Blocks.AMETHYST_BLOCK;
                case "elite" -> Blocks.RED_GLAZED_TERRACOTTA;
                default -> Blocks.RED_TERRACOTTA;
            });
            for (int sign : new int[]{-1, 1}) {
                put(world, clip, room.local(sign, 0, 0), room.role().equals("vault") ? SEAL : BANDS[zone]);
                put(world, clip, room.local(0, 0, sign), BANDS[zone]);
            }
        }
        int[] cargo = ExpanseTemplates.points(blocks, "Cargo");
        for (int i = 0; i < count(room); i++) {
            var p = cargo(room, cargo, i);
            if (!clip.isInside(p)) continue;
            if (room.battle()) {
                put(world, clip, p, i == 0 ? SEAL : SEAL_KIT);
                continue;
            }
            var state = world.getBlockState(p);
            if (state.hasBlockEntity() || state.is(Blocks.BEDROCK)) continue;
            world.setBlock(p, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), 18);
            if (world.getBlockEntity(p) instanceof RandomizableContainerBlockEntity crate) {
                crate.setLootTable(table(room, room.role().equals("cache") ? "reserve" : "field"),
                        seed(world.getSeed(), room, p));
            }
        }
    }

    private static BlockPos cargo(MegaRoom room, int[] coords, int i) {
        int idx = (Math.floorMod(room.slot(), coords.length / 3) + i) % (coords.length / 3) * 3;
        return room.local(coords[idx], coords[idx + 1] + 1, coords[idx + 2]);
    }

    private static int count(MegaRoom room) {
        return room.role().equals("vault") || room.role().equals("elite") ? 2 : 1;
    }

    private static String treasure(MegaRoom room, MegaRun run, int i) {
        if (room.role().equals("vault")) {
            if (i == 1) return "kit_" + room.zone();
            return switch (run.number("rank" + room.zone())) {
                case 1 -> "debut";
                case 3 -> "breakthrough";
                default -> "vault";
            };
        }
        if (room.role().equals("elite")) return i == 0 ? "elite" : "reserve";
        return room.role();
    }

    static void reveal(ServerLevel level, MegaRoom room, MegaRun run) {
        String key = "cargo" + room.slot();
        int paid = run.number(key);
        if (paid == (1 << count(room)) - 1) return;
        int[] markers = ExpanseTemplates.points(ExpanseTemplates.get(level, room), "Cargo");
        for (int i = 0; i < count(room); i++) {
            if ((paid & 1 << i) != 0) continue;
            var p = cargo(room, markers, i);
            if (!MegaFittings.loaded(level, p)) continue;
            var state = level.getBlockState(p);
            // Do not overwrite a player replacement.
            if (!state.is(i == 0 ? SEAL : SEAL_KIT) && !state.isAir()) continue;
            if (!level.setBlock(p,
                    Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), 2)) continue;
            if (!(level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity crate)) continue;
            crate.setLootTable(table(room, treasure(room, run, i)), seed(level.getSeed(), room, p));
            crate.setChanged();
            paid |= 1 << i;
            run.set(key, paid);
            level.sendParticles(i == 0 ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON,
                    p.getX() + .5, p.getY() + 1.1, p.getZ() + .5, 24, .45, .55, .45, .06);
            level.playSound(null, p, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.BLOCKS, 1.5F, i == 0 ? .8F : 1.2F);
        }
    }

    static void pulse(ServerPlayer player, MegaRoom room, MegaRun run) {
        ServerLevel level = player.serverLevel();
        int matches = run.number("wins" + room.zone());
        if (room.role().equals("vault")) {
            for (int i = 0; i < 2; i++) {
                var pos = room.local(i == 0 ? -1 : 1, 0, 0);
                if (matches > i && MegaFittings.loaded(level, pos) && level.getBlockState(pos).is(SEAL))
                    level.setBlock(pos, Blocks.OCHRE_FROGLIGHT.defaultBlockState(), 2);
            }
        }
        boolean done = MegaCombat.done(run, room.slot());
        if (done) {
            reveal(level, room, run);
            int[] cargo = ExpanseTemplates.points(ExpanseTemplates.get(level, room), "Cargo");
            for (int i = 0; i < count(room); i++) {
                var p = cargo(room, cargo, i);
                if (!MegaFittings.loaded(level, p) || !(level.getBlockEntity(p) instanceof MegaSupplyAccessor supply)) continue;
                ResourceLocation loot = supply.sendims$lootTable();
                if (loot == null || !loot.getNamespace().equals("sdbf") || !loot.getPath().startsWith("chests/mega/")) continue;
                level.sendParticles(player, ParticleTypes.END_ROD, false, p.getX() + .5,
                        p.getY() + 1.35, p.getZ() + .5, 4, .15, .2, .15, .01);
            }
        } else if (room.role().equals("vault") && matches < 2) {
            for (int i = 0; i < 2 - matches; i++) {
                var p = room.local(i == 0 ? 1 : -1, 0, 0);
                level.sendParticles(player, ParticleTypes.ELECTRIC_SPARK, false, p.getX() + .5,
                        p.getY() + 1.1, p.getZ() + .5, 4, .13, .1, .13, .03);
            }
        }
    }
}
