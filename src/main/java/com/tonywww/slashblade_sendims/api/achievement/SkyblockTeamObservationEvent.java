package com.tonywww.slashblade_sendims.api.achievement;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Only successful changes on the server are reported. Keep the optional SkyblockBuilder
 * objects opaque here so KubeJS can read their public API without a hard mod dependency.
 */
public final class SkyblockTeamObservationEvent extends Event {
    private final MinecraftServer server;
    private final Object team;
    private final Object template;
    private final UUID playerId;

    private SkyblockTeamObservationEvent(ServerLevel level, Object team, @Nullable Object template,
                                         @Nullable UUID playerId) {
        this.server = level.getServer();
        this.team = team;
        this.template = template;
        this.playerId = playerId;
    }

    public static void created(ServerLevel level, Object team, Object template) {
        MinecraftForge.EVENT_BUS.post(new SkyblockTeamObservationEvent(level, team, template, null));
    }

    public static void joined(ServerLevel level, Object team, UUID playerId) {
        MinecraftForge.EVENT_BUS.post(new SkyblockTeamObservationEvent(level, team, null, playerId));
    }

    public MinecraftServer getServer() { return server; }
    public Object getTeam() { return team; }
    @Nullable public Object getTemplate() { return template; }
    @Nullable public UUID getPlayerId() { return playerId; }
}
