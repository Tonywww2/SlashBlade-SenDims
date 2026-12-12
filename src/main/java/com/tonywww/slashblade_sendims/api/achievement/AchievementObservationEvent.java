package com.tonywww.slashblade_sendims.api.achievement;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/** Server-side observations for scripts that decide which achievements to award. */
public final class AchievementObservationEvent extends Event {
    private final MinecraftServer server;
    private final String signal;
    private final UUID playerId;
    private final LivingEntity boss;
    private final List<UUID> participants;

    AchievementObservationEvent(MinecraftServer server, String signal, @Nullable UUID playerId,
                                @Nullable LivingEntity boss, List<UUID> participants) {
        this.server = server;
        this.signal = signal;
        this.playerId = playerId;
        this.boss = boss;
        this.participants = List.copyOf(participants);
    }

    public MinecraftServer getServer() { return server; }
    public String getSignal() { return signal; }
    @Nullable public UUID getPlayerId() { return playerId; }
    @Nullable public LivingEntity getBoss() { return boss; }
    public List<UUID> getParticipants() { return participants; }
}
