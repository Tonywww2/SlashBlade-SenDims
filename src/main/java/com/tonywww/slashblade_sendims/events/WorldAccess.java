package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import dev.latvian.mods.kubejs.stages.Stages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class WorldAccess {
    public static final String STAGE = "sdbf.world_lock";
    public static final int SPAWN_Y = 310;

    private WorldAccess() {}

    @SubscribeEvent
    public static void checkAltitude(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof FakePlayer || player.tickCount % 3 != 0 || player.getBlockY() >= 280
                || player.level().dimension() != Level.OVERWORLD || Stages.get(player).has(STAGE)
                || player.getTags().contains("teleport_cooldown")) return;

        var spawn = player.serverLevel().getSharedSpawnPos();
        player.teleportTo(player.serverLevel(), spawn.getX() + 0.5, SPAWN_Y, spawn.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100));
        player.sendSystemMessage(Component.translatable("info.kubejs.overworld_disallowed")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
