package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.tonywww.slashblade_sendims.worldgen.mega.MegaCombatWaves.*;

/** No chunk scans and no timers outside a player visit. Wave number, formation, two local
 * victories and the order of vault clears all belong to the same persistent instance. */
final class ExpanseCombat {
    private record Unit(String close, String ranged, String flanker, String captain) {}
    private static final Map<String, Unit> TEAMS = Map.of(
            "well", new Unit("confluence:undead_miner", "minecraft:skeleton", "confluence:goblin_peon", "confluence:goblin_warrior"),
            "tide", new Unit("minecraft:drowned", "minecraft:pillager", "minecraft:vindicator", "cataclysm:deepling_brute"),
            "rain", new Unit("undergarden:rotwalker", "minecraft:skeleton", "undergarden:rotling", "undergarden:brute"),
            "wax", new Unit("the_bumblezone:honey_slime", "the_bumblezone:rootmin", "the_bumblezone:honey_slime", "the_bumblezone:rootmin"),
            "ring", new Unit(CRAWLER, "minecraft:pillager", CRAWLER, LUNAR),
            "dock", new Unit("cataclysm:draugr", "cataclysm:elite_draugr", "minecraft:stray", "cataclysm:royal_draugr")
    );

    private ExpanseCombat() {}

    static boolean ready(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (room.role().equals("vault") && run.number("wins" + room.zone()) < 2) return false;
        if (player.serverLevel().getGameTime() < run.data().getLong("rally" + room.slot())) return false;
        double distance = player.position().distanceToSqr(Vec3.atCenterOf(room.center().above()));
        int trigger = switch (room.role()) {
            case "ambush" -> 9;
            case "hold", "vault" -> 12;
            case "crossfire" -> 18;
            default -> 16;
        };
        return distance <= trigger * trigger && player.serverLevel().isPositionEntityTicking(room.center());
    }

    static Map<String,String> plan(MegaRoom room, MegaRun run, boolean party) {
        Unit u = TEAMS.get(room.site());
        var squad = new LinkedHashMap<String,String>();
        int phase = run.number("wave" + room.slot());
        switch (room.role()) {
            case "skirmish" -> add(squad, u.close, u.flanker, u.close);
            case "crossfire" -> add(squad, u.ranged, u.ranged, u.close);
            case "ambush" -> add(squad, u.flanker, u.flanker, u.close, u.flanker);
            case "hold" -> {
                if (phase == 0) add(squad, u.close, u.close, u.ranged);
                else add(squad, u.flanker, u.ranged, u.flanker, u.close);
            }
            case "elite" -> leader(squad, u.captain, u.ranged, u.close);
            case "vault" -> {
                if (phase == 0) {
                    if ((room.zone() & 1) == 0) add(squad, u.ranged, u.ranged, u.flanker, u.flanker);
                    else add(squad, u.close, u.flanker, u.close, u.ranged);
                } else if (room.site().equals("well")) {
                    add(squad, APOTH, u.flanker, u.close);
                } else {
                    leader(squad, u.captain, u.flanker, u.ranged, u.close);
                }
            }
            default -> throw new IllegalArgumentException("Not a district fight: " + room.role());
        }
        if (party) add(squad, u.flanker, u.close);
        return squad;
    }

    /** The marked lanes, high platforms and blind corners are authored per room. In the
     * first pass select a valid post by role; leave the ordinary ground fallback intact. */
    static boolean position(ServerLevel level, MegaRoom room, Mob mob, String unit, ServerPlayer player) {
        int[] posts = ExpanseTemplates.points(ExpanseTemplates.get(level, room), "Posts");
        int count = posts.length / 3;
        var run = MegaRun.of(level, room.id());
        int phase = run.number("wave" + room.slot());
        boolean captain = unit.equals("Leader");
        int rank = captain ? 0 : Integer.parseInt(unit);
        int offset = (rank + phase * (count / 2)) % count;
        boolean fire = room.role().equals("crossfire") && rank < 2;
        double best = -Double.MAX_VALUE;
        BlockPos landing = null;
        for (int k = 0; k < count; k++) {
            int i = (offset + k) % count * 3;
            var p = room.local(posts[i], posts[i + 1] + 1, posts[i + 2]);
            double distance = player.distanceToSqr(Vec3.atBottomCenterOf(p));
            if (distance < 16 || !level.isPositionEntityTicking(p)) continue;
            double score = -k;
            if (fire) score += 15 * posts[i + 1] + Math.min(distance, 600) * .025;
            if (room.role().equals("ambush")) {
                Vec3 delta = Vec3.atCenterOf(p).subtract(player.position()).normalize();
                score -= 10 * player.getLookAngle().dot(delta) + distance * .012;
            }
            if (room.role().equals("hold")) score += 10 * Integer.signum(posts[i + 2]) * (phase == 0 ? 1 : -1);
            if (score <= best || !MegaBoss.fits(level, room, mob, p)) continue;
            best = score;
            landing = p;
        }
        if (landing == null) return false;
        float yaw = (float)Math.toDegrees(Math.atan2(player.getZ() - landing.getZ() - .5,
                player.getX() - landing.getX() - .5)) - 90;
        mob.moveTo(landing.getX() + .5, landing.getY(), landing.getZ() + .5, yaw, 0);
        mob.setYHeadRot(yaw);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0;
        return true;
    }

    static boolean rally(ServerLevel level, MegaRoom room, MegaRun run) {
        if ((!room.role().equals("hold") && !room.role().equals("vault"))
                || level.getDifficulty() == Difficulty.PEACEFUL || run.number("wave" + room.slot()) != 0)
            return false;
        run.set("wave" + room.slot(), 1);
        run.data().putLong("rally" + room.slot(), level.getGameTime() + 40);
        run.data().getCompound("Combat").remove(Integer.toString(room.slot()));
        run.dirty();
        var p = room.center();
        if (MegaProtectionSafety.loaded(level, p)) {
            level.playSound(null, p, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, .75F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + .5, p.getY() + 1.2,
                    p.getZ() + .5, 28, 2.2, .3, 2.2, .03);
        }
        return true;
    }

    static void victory(ServerLevel level, MegaRoom room, MegaRun run) {
        if (room.role().equals("vault")) {
            int victories = run.number("districts") + 1;
            run.set("districts", victories);
            run.set("rank" + room.zone(), victories);
        } else {
            String count = "wins" + room.zone();
            if (run.number(count) < 2) run.set(count, run.number(count) + 1);
        }
        var p = room.center();
        if (MegaProtectionSafety.loaded(level, p)) {
            var current = level.getBlockState(p);
            if (current.is(Blocks.RED_TERRACOTTA) || current.is(Blocks.RED_GLAZED_TERRACOTTA) || current.is(Blocks.AMETHYST_BLOCK))
                MegaFittings.lit(level, room);
            level.playSound(null, p, room.role().equals("vault") ? SoundEvents.BEACON_ACTIVATE : SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS, .9F, 1.2F);
        }
        ExpanseFittings.reveal(level, room, run);
    }
}
