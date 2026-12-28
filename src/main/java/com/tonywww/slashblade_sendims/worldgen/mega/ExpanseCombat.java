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

import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Pillager;

/** Floor encounters use authored posts and export-time walking lanes. No world scans. */
final class ExpanseCombat {
    private ExpanseCombat() {}

    static boolean ready(ServerLevel level, MegaRoom room, MegaRun run) {
        // Even a locked vault has an outer guard. The second rank and prize still need both victories.
        if (room.role().equals("vault") && run.number("wins" + room.zone()) < 2
                && (level.getDifficulty() == Difficulty.PEACEFUL || run.number("wave" + room.slot()) > 0))
            return false;
        return level.getGameTime() >= run.data().getLong("rally" + room.slot());
    }

    static boolean position(ServerLevel level, MegaRoom room, Mob mob, String unit, ServerPlayer player) {
        MegaBlocks template = ExpanseTemplates.get(level, room);
        int[] posts = ExpanseTemplates.points(template, "Posts");
        int[] patrol = ExpanseTemplates.points(template, "Patrol");
        int fixed = posts.length / 3, count = fixed + patrol.length / 3;
        if (count == 0) return false;
        int rank = MegaCombatWaves.rank(unit);
        int phase = room.battle() ? MegaRun.of(level, room.id()).number("wave" + room.slot()) : 0;
        int start = (rank * 7 + phase * (count / 2)) % count;
        boolean fire = mob instanceof AbstractSkeleton || mob instanceof Pillager;
        boolean ambush = room.role().equals("ambush");
        boolean hold = room.role().equals("hold");
        Vec3 look = player.getLookAngle();
        double best = -Double.MAX_VALUE;
        BlockPos landing = null;
        for (int k = 0; k < count; k++) {
            int n = (start + k) % count;
            int[] row = n < fixed ? posts : patrol;
            int i = (n < fixed ? n : n - fixed) * 3;
            BlockPos p = room.local(row[i], row[i + 1] + 1, row[i + 2]);
            double distance = player.distanceToSqr(p.getX()+.5, p.getY(), p.getZ()+.5);
            if (distance < 16) continue;
            // A player following the far wall should meet a front rank on that side,
            // while marksmen occupy the original ledges overlooking the fight.
            double score = (n < fixed ? 5.0 : 0.0) - k * .55;
            if (fire) score += 8 * row[i+1] - Math.abs(distance - 210) * .030;
            else {
                score -= Math.abs(distance - (rank % 3 == 0 ? 48 : 104)) * .051 + row[i+1] * 2.5;
                if (ambush) {
                    Vec3 delta = Vec3.atCenterOf(p).subtract(player.position()).normalize();
                    score -= 12 * look.dot(delta);
                }
            }
            if (hold) score += 9 * Integer.signum(row[i+2]) * (phase == 0 ? 1 : -1);
            if (score > best && MegaBoss.fits(level, room, mob, p)) {
                best = score;
                landing = p;
            }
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
                || run.number("wave" + room.slot()) != 0
                || level.getDifficulty() == Difficulty.PEACEFUL
                && (!room.role().equals("vault") || run.number("wins" + room.zone()) >= 2))
            return false;
        run.set("wave" + room.slot(), 1);
        run.data().putLong("rally" + room.slot(), level.getGameTime() + 24);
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
