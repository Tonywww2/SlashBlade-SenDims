package com.tonywww.slashblade_sendims.api.achievement;

import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

public final class AchievementObservations {
    private static final String BUILDER = "sdbf_achievement_builder";
    private static final String STARTED = "sdbf_achievement_started";

    private AchievementObservations() {}

    public static void recordBuilder(BlockEntity machine, ServerPlayer player) {
        if (machine.getLevel() instanceof ServerLevel && !(player instanceof FakePlayer)) {
            CompoundTag data = machine.getPersistentData();
            data.putUUID(BUILDER, player.getUUID());
            data.remove(STARTED);
            machine.setChanged();
        }
    }

    public static boolean isMachinePending(BlockEntity machine) {
        if (!(machine.getLevel() instanceof ServerLevel)) {
            return false;
        }
        CompoundTag data = machine.getPersistentData();
        return data.hasUUID(BUILDER) && !data.getBoolean(STARTED);
    }

    public static void machineStarted(BlockEntity machine, String signal) {
        if (!(machine.getLevel() instanceof ServerLevel level) || !isMachinePending(machine)) {
            return;
        }
        CompoundTag data = machine.getPersistentData();
        MinecraftForge.EVENT_BUS.post(new AchievementObservationEvent(
                level.getServer(), signal, data.getUUID(BUILDER), null, List.of()));
        data.putBoolean(STARTED, true);
        machine.setChanged();
    }

    public static void bossDefeated(LivingEntity boss, @Nullable DamageSource source, List<UUID> participants) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }
        Entity attacker = source == null ? null : source.getEntity();
        if (!(attacker instanceof ServerPlayer)) {
            attacker = boss.getKillCredit();
        }
        UUID finisher = attacker instanceof ServerPlayer && !(attacker instanceof FakePlayer) ? attacker.getUUID() : null;
        MinecraftForge.EVENT_BUS.post(new AchievementObservationEvent(
                level.getServer(), "boss_victory", finisher, boss, participants));
    }

    public static void queenPrize(ServerPlayer player) {
        playerSignal(player, "queen_prize");
    }

    public static void anchorUnlocked(ServerPlayer player) {
        playerSignal(player, "anchor_unlocked");
    }

    public static void convergenceCleared(ServerLevel level, UUID playerId, boolean perfect) {
        MinecraftForge.EVENT_BUS.post(new AchievementObservationEvent(
                level.getServer(), perfect ? "perfect_convergence" : "convergence_cleared", playerId, null, List.of()));
    }

    public static boolean awardConvergence(ServerPlayer player) {
        var advancement = player.server.getAdvancements().getAdvancement(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sdbf", "challenges/convergence"));
        if (advancement == null) return false;
        player.getAdvancements().award(advancement, "clear");
        return true;
    }

    private static void playerSignal(ServerPlayer player, String signal) {
        if (!(player instanceof FakePlayer)) {
            MinecraftForge.EVENT_BUS.post(new AchievementObservationEvent(
                    player.server, signal, player.getUUID(), null, List.of()));
        }
    }
}
