package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.fml.ModList;

import java.util.Optional;

/** All landing candidates are rechecked in FULL chunks. Never excavate a safety pocket. */
final class MegaProtectionSafety {
    private MegaProtectionSafety() {}

    static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    // BlockCollisions also looks one cell beyond the box for overhanging shapes.
    // Do not enter a blocking chunk lookup at the edge of the loaded area.
    private static boolean ready(ServerLevel level, AABB box) {
        var border = level.getWorldBorder();
        if (box.minX < border.getMinX() || box.minZ < border.getMinZ()
                || box.maxX > border.getMaxX() || box.maxZ > border.getMaxZ()
                || box.minY < level.getMinBuildHeight() || box.maxY > level.getMaxBuildHeight()) return false;
        int x0 = (Mth.floor(box.minX - 1e-7) - 1) >> 4, x1 = (Mth.floor(box.maxX + 1e-7) + 1) >> 4;
        int z0 = (Mth.floor(box.minZ - 1e-7) - 1) >> 4, z1 = (Mth.floor(box.maxZ + 1e-7) + 1) >> 4;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
            if (level.getChunkSource().getChunkNow(x, z) == null) return false;
        return true;
    }

    // Rescue only. A head intersecting the underside of a floor never grants a visit.
    static MegaRoom embedded(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox().deflate(1e-6);
        // Vanilla seats (notably boats) can legitimately put the feet below deck.
        if (player.isPassenger()) box = AABB.ofSize(player.getEyePosition(),
                player.getBbWidth() * .8, 1e-6, player.getBbWidth() * .8);
        if ((Mth.floor(box.minX) >> 4) == (Mth.floor(box.maxX) >> 4)
                && (Mth.floor(box.minZ) >> 4) == (Mth.floor(box.maxZ) >> 4)
                && MegaIndex.near(level, player.blockPosition()).isEmpty()) return null;
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            MegaRoom room = MegaProtection.protectedRoom(level, p);
            if (room == null) continue;
            var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            if (chunk == null) continue;
            var state = chunk.getBlockState(p);
            if (state.isAir()) continue;
            var shape = state.getCollisionShape(chunk, p, CollisionContext.of(player));
            if (!shape.isEmpty() && Shapes.joinIsNotEmpty(shape.move(p.getX(), p.getY(), p.getZ()),
                    Shapes.create(box), BooleanOp.AND)) return room;
        }
        return null;
    }

    static boolean safeHere(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        var chunk = level.getChunkSource().getChunkNow(feet.getX() >> 4, feet.getZ() >> 4);
        if (chunk == null || dangerous(chunk.getBlockState(feet.below())) || dangerous(chunk.getBlockState(feet))
                || dangerous(chunk.getBlockState(feet.above()))) return false;
        AABB box = player.getBoundingBox();
        if (!ready(level, box)) return false;
        Entity vehicle = player.getVehicle();
        if (vehicle != null) return ready(level, vehicle.getBoundingBox())
                && level.noCollision(vehicle, vehicle.getBoundingBox()) && embedded(player) == null;
        // On stairs or slabs the true supporting face can be inside the feet voxel.
        return level.noCollision(player, box)
                && (player.getAbilities().flying || !level.noCollision(player, box.move(0, -.08, 0)));
    }

    static boolean safe(ServerLevel level, BlockPos feet, Entity entity) {
        if (feet == null || feet.getY() <= level.getMinBuildHeight() || feet.getY() + 1 >= level.getMaxBuildHeight()
                || !level.getWorldBorder().isWithinBounds(feet)) return false;
        var chunk = level.getChunkSource().getChunkNow(feet.getX() >> 4, feet.getZ() >> 4);
        if (chunk == null) return false;
        BlockPos below = feet.below();
        BlockState base = chunk.getBlockState(below);
        if (!base.isFaceSturdy(chunk, below, Direction.UP) || dangerous(base)
                || dangerous(chunk.getBlockState(feet)) || dangerous(chunk.getBlockState(feet.above()))) return false;
        double half = entity == null ? .3 : Math.max(.3, entity.getBbWidth() * .5);
        double height = entity == null ? 1.8 : Math.max(1.8, entity.getBbHeight());
        double x = feet.getX() + .5, z = feet.getZ() + .5;
        AABB box = new AABB(x - half, feet.getY(), z - half, x + half, feet.getY() + height, z + half);
        return ready(level, box) && level.noCollision(entity, box);
    }

    private static boolean dangerous(BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(BlockTags.PORTALS)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.COBWEB) || state.is(Blocks.POINTED_DRIPSTONE);
    }

    static boolean outside(ServerLevel level, BlockPos pos, Entity entity) {
        return safe(level, pos, entity) && MegaProtection.guarded(level, pos) == null
                && MegaProtection.guarded(level, pos.above()) == null;
    }

    static BlockPos entrance(ServerLevel level, MegaRoom room, Entity entity) {
        BlockPos pad = platform(level, room, room.entry(), room.district() ? "hub" : "entry", entity);
        if (pad == null) {
            // Both public ends of the approach have a real threshold. Only try an
            // alternative if its landing is already in a FULL chunk.
            for (MegaRoom other : MegaIndex.in(level, room.id())) {
                if (!other.hub() && !other.role().equals("entry")) continue;
                if (!loaded(level, other.entry())) continue;
                pad = platform(level, room, other.entry(), other.role(), entity);
                if (pad != null) break;
            }
        }
        if (pad != null) return pad;
        if (!MegaRun.of(level, room.id()).shortcut()) return null;
        // Exceptional fallback only. Check compact metadata, never load the gate chunk.
        for (MegaRoom other : MegaIndex.in(level, room.id())) {
            if (!other.role().equals("gate")) continue;
            pad = platform(level, room, other.local(0, 1, 16), "gate", entity);
            if (pad != null) return pad;
        }
        return null;
    }

    static MegaRoom doorAt(ServerLevel level, MegaRoom porch) {
        if (porch == null || !porch.role().equals("porch")) return null;
        MegaRoom door = MegaIndex.at(level, porch.local(0, 1, -4));
        Direction d = porch.facing();
        if (door != null && door.hub() && door.id() == porch.id() && d == door.facing().getOpposite()
                && door.local(0, 0, -24).equals(porch.center())) return door;
        return door != null && door.id() == porch.id() && door.facing() == porch.facing()
                && (door.role().equals("entry") || door.role().equals("gate"))
                && door.linked(d.getStepX(), d.getStepZ()) && porch.linked(-d.getStepX(), -d.getStepZ())
                && door.local(0, 0, 15).equals(porch.center()) ? door : null;
    }

    // The middle of the porch can be in a different chunk from the door. Follow
    // a supported lane from just inside the actual mouth to a point outside it.
    private static BlockPos platform(ServerLevel level, MegaRoom room, BlockPos center,
                                     String role, Entity entity) {
        MegaRoom porch = MegaIndex.at(level, center);
        MegaRoom door = doorAt(level, porch);
        if (door == null || door.id() != room.id() || !door.role().equals(role)
                || !door.local(0, 1, door.hub() ? -25 : 16).equals(center)) return null;
        int sign = door.hub() ? -1 : 1;
        int start = door.hub() ? 19 : 10;
        for (int i = 0; i < 3; i++) {
            int side = i == 0 ? 0 : i == 1 ? -1 : 1;
            BlockPos pad = null;
            for (int z = start; z <= start + 6; z++) {
                BlockPos step = door.local(side, 1, sign * z);
                if (!safe(level, step, entity)) break;
                if (z >= start + 4 && porch.box().isInside(step)) pad = step;
            }
            if (pad != null) return pad;
        }
        return null;
    }

    static BlockPos escape(ServerLevel level, MegaRoom room, ServerPlayer player) {
        // Last resort for a missing platform and no valid return point (e.g. cross-dimension arrival).
        BlockPos here = player.blockPosition();
        for (BlockPos column : BlockPos.withinManhattan(here, 2, 0, 2)) {
            BlockPos candidate = column.atY(MegaProtection.roofY(room, column) + 1);
            if (outside(level, candidate, player)) return candidate;
        }
        for (Direction face : Direction.Plane.HORIZONTAL) {
            int x = switch (face) {
                case WEST -> room.box().minX() - 1;
                case EAST -> room.box().maxX() + 1;
                default -> here.getX();
            };
            int z = switch (face) {
                case NORTH -> room.box().minZ() - 1;
                case SOUTH -> room.box().maxZ() + 1;
                default -> here.getZ();
            };
            for (int y = 1; y >= -3; --y) {
                BlockPos p = new BlockPos(x, room.center().getY() + y, z);
                if (outside(level, p, player)) return p;
            }
        }
        return null;
    }

    /** Only record landings that the player actually stood on. Keep the list bounded per visit. */
    static void visit(ServerPlayer player, MegaRoom room, CompoundTag pass) {
        if (room.role().equals("link") || room.role().equals("return")) return;
        BlockPos pos = player.blockPosition(), center = room.center();
        int y = pos.getY() - center.getY();
        if ((y != 1 && !(y == 17 && room.role().equals("stair"))) || Math.abs(pos.getX() - center.getX()) > 1
                || Math.abs(pos.getZ() - center.getZ()) > 1) return;
        BlockPos pad = center.above(y);
        long key = pad.asLong();
        if (pass.contains("Last") && key == pass.getLong("Last")) return;
        var pads = pass.getList("Pads", Tag.TAG_LONG);
        LongTag entry = LongTag.valueOf(key);
        if (!pads.contains(entry)) {
            if (!safe(player.serverLevel(), pad, player)) return;
            if (pads.size() >= 48) pads.remove(0);
            pads.add(entry);
            pass.put("Pads", pads);
        }
        pass.putLong("Last", key);
    }

    static BlockPos nearest(ServerPlayer player, MegaRoom room, CompoundTag pass) {
        BlockPos best = null;
        double distance = Double.POSITIVE_INFINITY;
        ServerLevel level = player.serverLevel();
        for (Tag tag : pass.getList("Pads", Tag.TAG_LONG)) {
            BlockPos p = BlockPos.of(((LongTag) tag).getAsLong());
            double d = p.distSqr(player.blockPosition());
            if (d >= distance || !safe(level, p, player)) continue;
            MegaRoom other = MegaProtection.guarded(level, p);
            if (other != null && other.id() == room.id()) {
                best = p;
                distance = d;
            }
        }
        return best;
    }

    static void send(ServerPlayer player, BlockPos feet) {
        release(player);
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        player.teleportTo(player.serverLevel(), feet.getX() + .5, feet.getY(), feet.getZ() + .5,
                player.getYRot(), player.getXRot());
        // PlayerTick.END runs inside connection.tick(), before its final absMoveTo(firstGood).
        player.connection.resetPosition();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        // A short, private, non-textual outline. Keep the landing itself clear.
        for (Direction face : Direction.Plane.HORIZONTAL) {
            BlockPos edge = feet.relative(face, 2);
            player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, false,
                    edge.getX() + .5, feet.getY() + .12, edge.getZ() + .5, 7,
                    Math.abs(face.getStepZ()) * .9, .06, Math.abs(face.getStepX()) * .9, .012);
        }
    }

    static void release(ServerPlayer player) {
        if (player.isPassenger()) player.stopRiding();
        if (player.isFallFlying()) player.stopFallFlying();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        if (!ModList.get().isLoaded("rehooked")) return;
        // Rehooked isn't a compile dependency. Its server handler has separate server and
        // client resets. Do not call onUnequip, which also mutates the equipped hook state.
        try {
            Class<?> helper = Class.forName("com.oe.rehooked.utils.HandlerHelper");
            Optional<?> handler = (Optional<?>) helper.getMethod("getHookHandler", Player.class).invoke(null, player);
            if (handler.isPresent()) {
                Object hooks = handler.get();
                hooks.getClass().getMethod("removeAllHooks").invoke(hooks);
                hooks.getClass().getMethod("removeAllClientHooks").invoke(hooks);
                hooks.getClass().getMethod("setMomentum", Vec3.class).invoke(hooks, Vec3.ZERO);
                hooks.getClass().getMethod("setDeltaVThisTick", Vec3.class).invoke(hooks, Vec3.ZERO);
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // A missing optional bridge must not prevent the actual correction.
        }
    }
}
