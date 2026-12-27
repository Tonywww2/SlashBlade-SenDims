package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Immutable shell, active doorways, structural backing and walkable routes only. */
@Mod.EventBusSubscriber(modid = "slashblade_sendims")
public final class MegaProtectionBlocks {
    private MegaProtectionBlocks() {}

    public interface Supply {
        boolean sendims$unopenedMegaSupply();
    }

    private static boolean lane(int mask, int x, int z) {
        if (Math.abs(x) <= 1 && Math.abs(z) <= 1) return true;
        return Math.abs(x) <= 1 && (mask & (z < 0 ? 1 : 4)) != 0
                || Math.abs(z) <= 1 && (mask & (x < 0 ? 8 : 2)) != 0;
    }

    private static boolean reserved(ServerLevel level, MegaRoom room, BlockPos pos) {
        var box = room.box();
        int dx = pos.getX() - room.center().getX(), dz = pos.getZ() - room.center().getZ();
        int y = pos.getY() - room.center().getY();
        Direction d = room.facing();
        int x = dx * d.getStepZ() - dz * d.getStepX(), z = dx * d.getStepX() + dz * d.getStepZ();
        if (room.district()) return ExpanseTerrain.inside(level, room, pos, false);
        if (room.kind().equals("causeway")) return true;
        if (room.role().equals("porch")) {
            // links.landing: deck and backing, both pairs of posts, top ties and the
            // five-wide lane. Keep the two side strips available for a grave.
            return y <= 0 || z == -3 || Math.abs(x) <= 2 && y <= 5
                    || Math.abs(x) == 4 && (y == 1 || y == 6 || z == 3)
                    || Math.abs(x) == 3 && z == 3 && y == 6;
        }
        if (pos.getX() == box.minX() || pos.getX() == box.maxX() || pos.getZ() == box.minZ()
                || pos.getZ() == box.maxZ() || pos.getY() == box.minY() || pos.getY() == box.maxY()
                || MegaProtection.chamfer(room) == Math.abs(dx) + Math.abs(dz)) return true;
        if (room.role().equals("link") || room.role().equals("return")) {
            if (y == 0 || y >= 6 || room.role().equals("return") && !MegaRun.of(level, room.id()).shortcut())
                return true;
            if (room.kind().startsWith("elbow")) {
                // Offset arena coupler. The two mouths are fifteen blocks apart.
                int u = room.kind().endsWith("_1") ? x : -x;
                return Math.abs(z - 4) <= 1 && u >= -1 && u <= 16
                        || Math.abs(u) <= 1 && z <= 4 || Math.abs(u - 15) <= 1 && z >= 4;
            }
            return Math.abs(x) <= 1;
        }
        if (y >= 0 && y <= 4 && lane(room.ports(), dx, dz)) return true;
        if (y == 0) {
            if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && MegaFittings.panel(room.role())) return true;
            // MegaEvents handles both halves of the side-room cache. Scene writes
            // can still switch its lamp after the first successful interaction.
            if (room.role().equals("side") && z == 2 && (x == -2 || x == -3)) return true;
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) return true;
            // The supply sits flush on the protected minY plate. Opening it removes
            // the loot table, so check the block at the fitting, never the table.
            if (x == -2 && z == 2 && room.role().equals("hall")
                    && chunk.getBlockState(pos).is(Blocks.BARREL)) return true;
            // Sparse keels leave some deck cells as the only floor over open air.
            BlockPos below = pos.below();
            if (!chunk.getBlockState(below).isFaceSturdy(chunk, below, Direction.UP)) return true;
        }
        if (room.role().equals("entry") || room.role().equals("gate")) {
            if (z >= 9 && Math.abs(x) <= 2 && y >= 0 && y <= 5) return true;
        }
        if (!room.role().equals("stair")) return false;
        if (y >= 15 && y <= 20 && lane(room.ports() >> 4, dx, dz)) return true;
        // links.stair builds a mirrored pair of four-wide runs and a common landing.
        if (z >= 4 && z <= 7 && Math.abs(x) <= 8 && (y <= 4 || y >= 15 && y <= 20)) return true;
        if (z >= -8 && z <= -5 && Math.abs(x) <= 8 && y >= 7 && y <= 12) return true;
        if (z == -4 && Math.abs(x) <= 2 && y >= 7 && y <= 10) return true;
        int side = room.kind().endsWith("_1") ? -x : x;
        if (side >= 2 && side <= 7 && z >= -8 && z <= 3 && y >= 15 && y <= 20) return true;
        if (Math.abs(x) < 2 || Math.abs(x) > 7 || z < -4 || z > 3) return false;
        int tread = side < 0 ? 4 - z : 13 + z;
        return y >= tread - 1 && y <= tread + 4;
    }

    public static boolean protectedCell(ServerLevel level, BlockPos pos) {
        MegaRoom room = MegaProtection.protectedRoom(level, pos);
        return room != null && reserved(level, room, pos);
    }

    // A remote release may have happened while this exit was unloaded. Players arriving
    // from the porch cannot trigger the interior visit callback through a row of bars.
    static void approach(ServerLevel level, MegaRoom porch) {
        MegaRoom gate = MegaProtectionSafety.doorAt(level, porch);
        if (gate == null || !gate.role().equals("gate")) return;
        MegaRun run = MegaRun.of(level, gate.id());
        if (!run.shortcut() || run.has("release"+gate.slot())) return;
        BlockPos middle = gate.local(0, 1, 11);
        var chunk = level.getChunkSource().getChunkNow(middle.getX() >> 4, middle.getZ() >> 4);
        if (chunk == null || !chunk.getBlockState(middle).is(Blocks.IRON_BARS)) return;
        for (int x = -2; x <= 2; x++) {
            BlockPos pos = gate.local(x, 1, 11);
            if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) return;
        }
        MegaFittings.unseal(level, gate);
        run.flag("release"+gate.slot());
    }

    private static boolean grave(BlockState state) {
        return state.hasBlockEntity() && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("gravestone");
    }

    /** A scene update authorizes exactly one call, including its state. Neighbor updates
     * and mod callbacks during the write do not inherit this permission. */
    private record Edit(ServerLevel level, BlockPos pos, BlockState state) {}
    private static final ThreadLocal<Edit> SCENE = new ThreadLocal<>();

    public static boolean setSceneBlock(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        if (!level.getServer().isSameThread() || level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null)
            return false;
        SCENE.set(new Edit(level, pos.immutable(), state));
        try {
            return level.setBlock(pos, state, flags);
        } finally {
            SCENE.remove();
        }
    }

    /** Level#setBlock alone doesn't fire Forge's player placement or mining events. */
    public static boolean preventWrite(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.restoringBlockSnapshots || !level.getServer().isSameThread() || !protectedCell(level, pos)) return false;
        Edit edit = SCENE.get();
        if (edit != null && edit.level == level && edit.state == state && edit.pos.equals(pos)) {
            SCENE.remove();
            return false;
        }
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return true;
        BlockState old = chunk.getBlockState(pos);
        if (grave(old) && state.isAir()) return false;
        // The death handler writes directly. Its last-resort grave must never destroy
        // a support; ordinary grave items still go through the placement event.
        if (old.isAir() && grave(state)) return false;
        // Preserve shape/light/redstone updates without allowing waterlogging.
        return !old.is(state.getBlock()) || old.getFluidState() != state.getFluidState();
    }

    public static boolean preventDestroy(ServerLevel level, BlockPos pos, Entity breaker) {
        if (level.restoringBlockSnapshots || !level.getServer().isSameThread()) return false;
        MegaRoom room = MegaProtection.protectedRoom(level, pos);
        if (room == null) return false;
        if (breaker instanceof ServerPlayer player && !MegaProtection.admitted(player, room)) return true;
        if (!reserved(level, room, pos)) return false;
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk == null || !grave(chunk.getBlockState(pos));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void mine(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && preventDestroy(level, event.getPos(), event.getPlayer()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void leftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && preventDestroy(level, event.getPos(), event.getEntity()))
            event.setCanceled(true);
    }

    private static boolean denyPlace(ServerLevel level, BlockPos pos, Entity entity) {
        MegaRoom room = MegaProtection.protectedRoom(level, pos);
        return room != null && (reserved(level, room, pos)
                || entity instanceof ServerPlayer player && !MegaProtection.admitted(player, room));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void place(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (var snapshot : multi.getReplacedBlockSnapshots()) {
                if (denyPlace(level, snapshot.getPos(), event.getEntity())) {
                    event.setCanceled(true);
                    return;
                }
            }
        } else if (denyPlace(level, event.getPos(), event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void tool(BlockEvent.BlockToolModificationEvent event) {
        if (event.getLevel() instanceof ServerLevel level && denyPlace(level, event.getPos(), event.getPlayer()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void mobBreak(LivingDestroyBlockEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level && protectedCell(level, event.getPos()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void explosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity owner = event.getExplosion().getIndirectSourceEntity();
        event.getAffectedBlocks().removeIf(pos -> denyPlace(level, pos, owner));
    }

    @SubscribeEvent
    public static void bucket(FillBucketEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getTarget() instanceof BlockHitResult hit)) return;
        BlockPos pos = hit.getBlockPos();
        if (denyPlace(level, pos, event.getEntity()) || denyPlace(level, pos.relative(hit.getDirection()), event.getEntity()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void fluid(BlockEvent.FluidPlaceBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level && protectedCell(level, event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void piston(PistonEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level && (protectedCell(level, event.getPos())
                || protectedCell(level, event.getFaceOffsetPos()))) event.setCanceled(true);
    }

    /** GraveStone's own permission checks still run. Move a grave off the required path
     * before placement, never by copying an already populated block entity. */
    public static BlockPos graveSite(ServerLevel level, BlockPos suggested) {
        if (suggested == null || !protectedCell(level, suggested)) return suggested;
        MegaRoom here = MegaProtection.protectedRoom(level, suggested);
        if (here == null) return suggested;
        BlockPos free = null;
        for (BlockPos p : BlockPos.withinManhattan(suggested, 8, 4, 8)) {
            MegaRoom room = MegaProtection.protectedRoom(level, p);
            if (room == null || room.id() != here.id()
                    || here.role().equals("porch") && !room.role().equals("porch")) continue;
            if (room.district() && !room.role().equals("passage")) {
                // The immutable rooms still need a grave location off the door axes.
                int dx = Math.abs(p.getX() - room.center().getX());
                int dz = Math.abs(p.getZ() - room.center().getZ());
                if (Math.min(dx, dz) < 3 || Math.max(dx, dz) > 17 || p.getY() <= room.center().getY()) continue;
            } else if (reserved(level, room, p)) continue;
            var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            if (chunk == null || !chunk.getBlockState(p).isAir()) continue;
            if (MegaProtectionSafety.safe(level, p, null)) return p.immutable();
            if (free == null) free = p.immutable();
        }
        // Prefer an off-lane air cell over the fallback landing. Preserve GraveStone's
        // original allocation as a last resort if all nearby chunks are unavailable.
        return free != null ? free : suggested;
    }
}
