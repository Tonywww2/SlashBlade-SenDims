package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/** A pass belongs to one continuous visit, never to a party or a saved instance. */
@Mod.EventBusSubscriber(modid = "slashblade_sendims")
public final class MegaProtection {
    private static final String VISIT = "sdbfMegaVisit", DEATH = "sdbfMegaDeath";
    // Values must not reference players, levels, chunks or a server.
    private static final Map<ServerPlayer, Track> PLAYERS = new WeakHashMap<>();

    private MegaProtection() {}

    private static final class Track {
        ResourceKey<Level> dimension;
        Vec3 last;
        BlockPos outside, checkedOutside, landing;
        CompoundTag pass;
        MegaRoom denied;
        int retry, grace;
        boolean correcting, resume, checkBody;

        boolean owns(MegaRoom room) {
            return pass != null && room != null && pass.getLong("Id") == room.id();
        }

        void leave(ServerPlayer player) {
            if (pass != null) player.getPersistentData().remove(VISIT);
            pass = null;
            resume = false;
        }

        void enter(ServerPlayer player, MegaRoom room) {
            pass = new CompoundTag();
            pass.putLong("Id", room.id());
            pass.putString("Dim", dimension.location().toString());
            player.getPersistentData().put(VISIT, pass);
            denied = null;
            landing = null;
            retry = 0;
        }
    }

    // Only trim footprints shared by all variants of the indicated size.
    // ring._shell, ring._hold_hull and well._recovery_shell use |x| + |z|.
    static int chamfer(MegaRoom room) {
        var box = room.box();
        if (box.getXSpan() == 23 && box.getZSpan() == 23 && box.getYSpan() == 14
                && room.site().equals("ring")) return 20;
        if (room.role().equals("arena") && box.getXSpan() == 49 && box.getZSpan() == 49) {
            if (room.site().equals("ring")) return 41;
            if (room.site().equals("well")) return 39;
        }
        return Integer.MAX_VALUE;
    }

    static int roofY(MegaRoom room, BlockPos pos) {
        // links.corridor shares the tide bounding box, even for flat roofs.
        if ((room.role().equals("link") || room.role().equals("return")) && room.kind().startsWith("link_")
                && room.box().getYSpan() == 11) {
            int dx = pos.getX() - room.center().getX(), dz = pos.getZ() - room.center().getZ();
            int cross = Math.abs(dx * room.facing().getStepZ() - dz * room.facing().getStepX());
            int roof = room.site().equals("tide") ? 7 + (4 - cross) / 2 : 6;
            return room.center().getY() + roof;
        }
        return room.box().maxY();
    }

    private static boolean contains(ServerLevel level, MegaRoom room, BlockPos pos) {
        if (!room.box().isInside(pos)) return false;
        if (room.approach() != null) return room.approach().contains(room.site(), pos);
        if (room.district()) return ExpanseTerrain.inside(level, room, pos, true);
        int dx = pos.getX() - room.center().getX(), dz = pos.getZ() - room.center().getZ();
        return Math.abs(dx) + Math.abs(dz) <= chamfer(room) && pos.getY() <= roofY(room, pos);
    }

    // The porch is protected against edits but is outside the admission boundary.
    static MegaRoom protectedRoom(ServerLevel level, BlockPos pos) {
        MegaRoom room = MegaIndex.at(level, pos);
        return room == null || !contains(level, room, pos) || room.role().equals("scenery")
                || MegaRun.isClear(level, room.id()) ? null : room;
    }

    static MegaRoom guarded(ServerLevel level, BlockPos pos) {
        MegaRoom room = protectedRoom(level, pos);
        return room != null && room.role().equals("porch") ? null : room;
    }

    private static MegaRoom active(ServerLevel level, MegaRoom room) {
        return room == null || room.role().equals("scenery") || room.role().equals("porch")
                || MegaRun.isClear(level, room.id()) ? null : room;
    }

    public static boolean admitted(ServerPlayer player, MegaRoom room) {
        if (room == null) return false;
        ServerLevel level = player.serverLevel();
        if (active(level, room) == null) return true;
        if (player instanceof FakePlayer || player.isSpectator() || !player.isAlive()) return false;
        Track t = PLAYERS.get(player);
        if (t == null || t.correcting || t.resume || !t.owns(room)) return false;
        observe(player, t, false);
        return t.owns(room) && t.denied == null;
    }

    public static boolean authorized(ServerPlayer player, BlockPos pos) {
        MegaRoom room = guarded(player.serverLevel(), pos);
        return room == null || admitted(player, room);
    }

    public static boolean mayRoll(ServerLevel level, BlockPos pos, Player player) {
        if (!level.getServer().isSameThread()) return false;
        MegaRoom room = guarded(level, pos);
        return room == null || player instanceof ServerPlayer real && real.serverLevel() == level && admitted(real, room);
    }

    /** Call before inspecting or clearing the head cell in QuillMapTeleport. A different
     * result is final (including null, which means no safe landing and no item charge). */
    public static BlockPos quillDestination(ServerLevel level, BlockPos feet, Entity breaker) {
        MegaRoom room = protectedRoom(level, feet);
        if (room == null) room = protectedRoom(level, feet.above());
        if (room == null || room.role().equals("porch") && MegaProtectionSafety.outside(level, feet, breaker))
            return feet;
        return MegaProtectionSafety.entrance(level, room, breaker);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && !authorized(player, event.getPos()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interactEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player && !authorized(player, event.getTarget().blockPosition()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interactPart(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getEntity() instanceof ServerPlayer player && !authorized(player, event.getTarget().blockPosition()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void pickup(EntityItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !authorized(player, event.getItem().blockPosition()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !authorized(player, event.getTarget().blockPosition()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void damage(LivingAttackEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        var source = event.getSource();
        if (event.getEntity() instanceof ServerPlayer player && (source.is(DamageTypes.FALL)
                || source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypes.IN_WALL))) {
            Track t = PLAYERS.get(player);
            // A legal short-range teleport can also land in an indestructible shell.
            // Rescue on the player tick, outside the entity's hurt/teleport stack.
            if (t != null && !player.isSpectator() && source.is(DamageTypes.IN_WALL)
                    && MegaProtectionSafety.embedded(player) != null) {
                t.checkBody = true;
                event.setCanceled(true);
                return;
            }
            if (t != null && (t.correcting || t.grace > 0 || t.denied != null || t.retry > 0)) {
                event.setCanceled(true);
                return;
            }
        }
        Entity attacker = source.getEntity();
        if (attacker == null) attacker = source.getDirectEntity();
        if (attacker instanceof TraceableEntity projectile) attacker = projectile.getOwner();
        if (attacker instanceof OwnableEntity pet) attacker = pet.getOwner();
        if (attacker instanceof ServerPlayer player) {
            MegaRoom room = guarded(level, event.getEntity().blockPosition());
            if (room != null && (player.serverLevel() != level || !admitted(player, room))) event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void target(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof ServerPlayer player && !authorized(player, event.getEntity().blockPosition()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pearl(EntityTeleportEvent.EnderPearl event) {
        ServerPlayer player = event.getPlayer();
        ServerLevel level = player.serverLevel();
        BlockPos feet = BlockPos.containing(event.getTarget());
        MegaRoom room = guarded(level, feet);
        if (room == null) room = guarded(level, feet.above());
        if (room == null || admitted(player, room)) return;
        BlockPos pad = MegaProtectionSafety.entrance(level, room, player);
        if (pad == null) {
            event.setCanceled(true);
            return;
        }
        event.setTargetX(pad.getX() + .5);
        event.setTargetY(pad.getY());
        event.setTargetZ(pad.getZ() + .5);
        event.setAttackDamage(0);
        MegaProtectionSafety.release(player);
    }

    /** Called either side of actual physical displacement, including each rider separately. */
    public static void motion(ServerPlayer player, boolean moved) {
        if (!player.serverLevel().getServer().isSameThread() || player.isSpectator()) return;
        Track t = PLAYERS.get(player);
        if (t != null && !t.correcting && !t.resume) observe(player, t, moved);
    }

    /** The connection has applied absolute coordinates, including relative and mod teleports. */
    public static void landed(ServerPlayer player) {
        if (!player.serverLevel().getServer().isSameThread() || player.isSpectator()) return;
        Track t = PLAYERS.get(player);
        if (t == null || t.correcting || t.resume) return;
        observe(player, t, false);
        t.checkBody = true;
        t.landing = t.denied != null ? player.blockPosition().immutable() : null;
    }

    private static void observe(ServerPlayer player, Track t, boolean moved) {
        ServerLevel level = player.serverLevel();
        Vec3 now = player.position(), from = t.last;
        if (t.dimension != level.dimension()) {
            t.leave(player);
            t.dimension = level.dimension();
            t.outside = null;
            t.checkedOutside = null;
            t.landing = null;
            t.denied = null;
            t.retry = 0;
            from = null;
        }
        if (from != null && from.equals(now)) return;
        t.last = now;
        BlockPos pos = player.blockPosition();
        if (from != null && pos.getX() == Mth.floor(from.x) && pos.getY() == Mth.floor(from.y)
                && pos.getZ() == Mth.floor(from.z)) return;

        MegaRoom end = guarded(level, pos);
        if (!moved || from == null) {
            // A teleport only tests its destination. It can never create a new pass.
            t.checkBody = true;
            if (!t.owns(end)) t.leave(player);
            t.denied = t.owns(end) ? null : end;
        } else if (!(from.distanceToSqr(now) <= 384 * 384)) {
            // Bound a single malformed physical move without carrying a pass over the gap.
            t.leave(player);
            t.denied = end;
        } else {
            boolean inside = t.owns(end) && contains(level, end, BlockPos.containing(from));
            boolean empty = end == null && t.pass == null && t.denied == null
                    && (Mth.floor(from.x) >> 4) == (pos.getX() >> 4) && (Mth.floor(from.z) >> 4) == (pos.getZ() >> 4)
                    && MegaIndex.near(level, pos).isEmpty();
            if (!inside && !empty) traverse(player, t, from, now, end);
        }
        if (t.pass != null) t.pass.putLong("Here", pos.asLong());
        t.landing = null;
    }

    // Walk the exact sequence of occupied voxels, coalescing tied axes at edges/corners.
    // Only an actual door crossing checks blocks, and only in already loaded chunks.
    private static void traverse(ServerPlayer player, Track t, Vec3 from, Vec3 to, MegaRoom end) {
        ServerLevel level = player.serverLevel();
        BlockPos target = player.blockPosition();
        var cell = new BlockPos.MutableBlockPos(Mth.floor(from.x), Mth.floor(from.y), Mth.floor(from.z));
        int sx = Integer.compare(target.getX(), cell.getX()), sy = Integer.compare(target.getY(), cell.getY());
        int sz = Integer.compare(target.getZ(), cell.getZ());
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        MegaRoom previous = guarded(level, cell), crossed = null;
        boolean beganOutside = previous == null;
        if (!t.owns(previous)) t.leave(player);
        while (!cell.equals(target)) {
            double x = boundary(cell.getX(), target.getX(), from.x, dx);
            double y = boundary(cell.getY(), target.getY(), from.y, dy);
            double z = boundary(cell.getZ(), target.getZ(), from.z, dz);
            double time = Math.min(x, Math.min(y, z));
            if (!Double.isFinite(time)) {
                t.leave(player);
                t.denied = end;
                return;
            }
            cell.move(x == time ? sx : 0, y == time ? sy : 0, z == time ? sz : 0);
            if (previous != null && contains(level, previous, cell)) continue;
            MegaRoom next = cell.equals(target) ? end : guarded(level, cell);
            if (previous == null ? next != null : next == null || next.id() != previous.id()) {
                t.leave(player);
                if (next != null) {
                    if (door(player, next, from, to, time)) t.enter(player, next);
                    else crossed = next;
                }
            }
            previous = next;
        }
        // Exiting is always possible, including from a failed recovery. A complete
        // outside-to-outside tunnel in one displacement is still a breach.
        t.denied = t.owns(end) ? null : end != null ? end : beganOutside ? crossed : null;
    }

    private static double boundary(int cell, int target, double start, double delta) {
        return cell == target ? Double.POSITIVE_INFINITY : (cell + (target > cell ? 1 : 0) - start) / delta;
    }

    private static boolean door(ServerPlayer player, MegaRoom room, Vec3 from, Vec3 to, double time) {
        ServerLevel level = player.serverLevel();
        if (!room.role().equals("entry") && !room.hub() && !(room.role().equals("gate") && MegaRun.of(level, room.id()).shortcut()))
            return false;
        Direction d = room.hub() ? room.facing().getOpposite() : room.facing();
        int depth = room.hub() ? 20 : 11;
        int nx = d.getStepX(), nz = d.getStepZ();
        if ((to.x - from.x) * nx + (to.z - from.z) * nz >= 0) return false;
        Vec3 hit = from.lerp(to, time);
        double x = hit.x - room.center().getX() - .5, z = hit.z - room.center().getZ() - .5;
        double y = hit.y - room.center().getY();
        // Use the vehicle floor for a low seat. Keep each passenger's own lateral
        // crossing and direction, including the rear passenger of a two-seat boat.
        Entity vehicle = player.getVehicle();
        if (vehicle != null) y += Math.max(0, vehicle.getY() - to.y);
        double side = x * nz - z * nx;
        if (Math.abs(x * nx + z * nz - depth - .5) >= 1E-6 || Math.abs(side) >= 2.5
                || y < 1 - 1E-6 || y >= 6) return false;
        int sign = room.hub() ? -1 : 1;
        BlockPos mouth = room.local(sign * Mth.floor(side + .5), Math.max(1, Mth.floor(y)), sign * depth);
        var chunk = level.getChunkSource().getChunkNow(mouth.getX() >> 4, mouth.getZ() >> 4);
        if (chunk == null || !chunk.getBlockState(mouth).getCollisionShape(chunk, mouth).isEmpty()) return false;
        BlockPos edge = mouth.relative(d);
        MegaRoom porch = MegaIndex.at(level, edge);
        if (porch == null || porch.id() != room.id() || !porch.role().equals("porch")
                || porch.facing() != d || !room.linked(nx, nz) || !porch.linked(-nx, -nz)) return false;
        var outer = level.getChunkSource().getChunkNow(edge.getX() >> 4, edge.getZ() >> 4);
        return outer != null && outer.getBlockState(edge).getCollisionShape(outer, edge).isEmpty();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        if (player.isSpectator()) {
            player.getPersistentData().remove(VISIT);
            return;
        }
        Track t = new Track();
        PLAYERS.put(player, t);
        t.dimension = player.serverLevel().dimension();
        t.last = player.position();
        t.checkBody = true;
        CompoundTag saved = player.getPersistentData().getCompound(VISIT);
        if (!saved.isEmpty() && resumePosition(player, saved)) {
            t.pass = saved;
            t.resume = true;
        } else player.getPersistentData().remove(VISIT);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void changeMode(PlayerEvent.PlayerChangeGameModeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
                || event.getNewGameMode() == event.getCurrentGameMode()
                || event.getNewGameMode() != GameType.SPECTATOR && event.getCurrentGameMode() != GameType.SPECTATOR)
            return;
        // Camera movement never grants a visit. Recheck the real position on return.
        PLAYERS.remove(player);
        player.getPersistentData().remove(VISIT);
    }

    private static boolean matches(ServerPlayer player, CompoundTag tag) {
        return tag.getString("Dim").equals(player.serverLevel().dimension().location().toString())
                && tag.getLong("Here") == player.blockPosition().asLong();
    }

    private static boolean resumePosition(ServerPlayer player, CompoundTag tag) {
        return matches(player, tag) || tag.contains("Ride") && tag.getLong("Ride") == player.blockPosition().asLong()
                && tag.getString("Dim").equals(player.serverLevel().dimension().location().toString());
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Track t = PLAYERS.remove(player);
            if (t == null || t.pass == null) return;
            if (player.isSpectator() || !resumePosition(player, t.pass)) {
                t.leave(player);
                return;
            }
            // Entity.saveWithoutId writes the vehicle X/Z and rider Y. A shared
            // vehicle is not restored with its passengers. Accept exactly that cell.
            Entity vehicle = player.getVehicle();
            if (vehicle != null) {
                BlockPos saved = BlockPos.containing(vehicle.getX(), player.getY(), vehicle.getZ());
                if (t.owns(guarded(player.serverLevel(), saved))) t.pass.putLong("Ride", saved.asLong());
            }
        }
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        PLAYERS.remove(event.getOriginal());
        player.getPersistentData().remove(VISIT);
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(DEATH)) player.getPersistentData().put(DEATH, old.getCompound(DEATH).copy());
        PLAYERS.put(player, new Track());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || player.isSpectator()) return;
        player.getPersistentData().remove(DEATH);
        Track t = PLAYERS.get(player);
        if (t == null || t.resume || t.correcting) return;
        observe(player, t, false);
        if (t.owns(guarded(player.serverLevel(), player.blockPosition()))) {
            player.getPersistentData().put(DEATH, t.pass.copy());
        }
        t.leave(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof FakePlayer || player.isSpectator() || !player.isAlive() || player.connection == null) return;
        Track t = PLAYERS.computeIfAbsent(player, key -> new Track());
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        if (t.correcting) return;
        if (t.grace > 0) {
            t.grace--;
            player.resetFallDistance();
        }
        MegaRoom part = MegaIndex.at(level, pos);
        if (part != null && part.role().equals("porch") && player.tickCount % 5 == 0)
            MegaProtectionBlocks.approach(level, part);
        MegaRoom room = part != null && contains(level, part, pos) ? active(level, part) : null;
        if ((room != null || t.resume || t.checkBody) && !MegaProtectionSafety.loaded(level, pos)) return;
        if (t.denied != null && MegaRun.isClear(level, t.denied.id())) t.denied = null;
        if (t.resume) {
            t.resume = false;
            if (t.owns(room) && resumePosition(player, t.pass)) {
                boolean riding = t.pass.contains("Ride");
                t.pass.remove("Ride");
                t.pass.putLong("Here", pos.asLong());
                t.last = player.position();
                t.checkBody = false;
                if (MegaProtectionSafety.safeHere(player)) return;
                // A boat's saved Y can be inside the floor after a shared ride.
                BlockPos deck = pos.above();
                if (riding && t.owns(guarded(level, deck)) && MegaProtectionSafety.safe(level, deck, player)) {
                    correct(player, t, deck);
                    return;
                }
                if (recover(player, t, room, t.pass)) return;
            }
            t.leave(player);
        }
        observe(player, t, false);
        MegaRoom embedded = t.checkBody ? MegaProtectionSafety.embedded(player) : null;
        t.checkBody = embedded != null;
        if (t.owns(room)) {
            if (embedded == null) {
                if (player.onGround()) MegaProtectionSafety.visit(player, room, t.pass);
                return;
            }
            if (recover(player, t, room, t.pass)) return;
        }
        t.leave(player);
        if (room == null && t.denied == null && embedded == null) {
            if (player.onGround() && !player.isPassenger() && !pos.equals(t.checkedOutside)
                    && !player.isInWater() && !player.isInLava()) {
                t.checkedOutside = pos.immutable();
                if (MegaProtectionSafety.outside(level, pos, player)) t.outside = t.checkedOutside;
            }
            t.retry = 0;
            return;
        }
        if (t.retry > 0) {
            t.retry--;
            return;
        }
        MegaRoom intruded = room != null ? room : embedded != null ? embedded : t.denied;
        if (pos.equals(t.landing) && room != null) {
            t.landing = null;
            CompoundTag record = player.getPersistentData().getCompound(DEATH);
            if (record.getLong("Id") == room.id() && matches(player, record)
                    && player.getLastDeathLocation().filter(p -> p.dimension() == level.dimension()
                    && p.pos().equals(pos)).isPresent()) {
                if (recover(player, t, room, record)) {
                    player.getPersistentData().remove(DEATH);
                    return;
                }
            }
        }
        t.denied = null;
        BlockPos safe = MegaProtectionSafety.entrance(level, intruded, player);
        if (safe == null && MegaProtectionSafety.outside(level, t.outside, player)) safe = t.outside;
        if (safe == null) safe = MegaProtectionSafety.escape(level, intruded, player);
        if (safe != null) correct(player, t, safe);
        else {
            // No valid destination. Do not grant a pass or pin the player to the bad location.
            t.retry = 20;
            player.resetFallDistance();
        }
    }

    private static boolean recover(ServerPlayer player, Track t, MegaRoom room, CompoundTag record) {
        BlockPos pad = MegaProtectionSafety.nearest(player, room, record);
        if (pad == null) return false;
        t.pass = record;
        player.getPersistentData().put(VISIT, record);
        correct(player, t, pad);
        return true;
    }

    private static void correct(ServerPlayer player, Track t, BlockPos feet) {
        t.correcting = true;
        try {
            MegaProtectionSafety.send(player, feet);
            t.last = player.position();
            t.denied = null;
            t.landing = null;
            t.checkBody = false;
            t.grace = 5;
            t.retry = 0;
            if (t.pass != null) t.pass.putLong("Here", player.blockPosition().asLong());
            else t.outside = feet;
        } finally {
            t.correcting = false;
        }
    }
}
