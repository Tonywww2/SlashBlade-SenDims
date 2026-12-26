package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import dev.latvian.mods.kubejs.stages.Stages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class WorldAccess {
    // Existing saves use the presence of this stage to mean that access is granted.
    public static final String STAGE = "sdbf.world_lock";
    public static final int BARRIER_Y = 280;
    /** Legacy return-portal altitude. Personal respawns use their actual coordinates. */
    public static final int SPAWN_Y = 310;

    private static final ResourceLocation SHARD = ResourceLocation.fromNamespaceAndPath("kubejs", "anchor_shard");
    private static final ResourceLocation GAIA_INGOT = ResourceLocation.fromNamespaceAndPath("botania", "gaia_ingot");

    private WorldAccess() {}

    @SubscribeEvent
    public static void checkAltitude(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 3 != 0 || player.getY() >= BARRIER_Y
                || player.level().dimension() != Level.OVERWORLD || !player.isAlive()
                || player instanceof FakePlayer || Stages.get(player).has(STAGE)
                || player.getTags().contains("teleport_cooldown")) return;

        OverworldReturn.sendHome(player);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100));
        player.sendSystemMessage(Component.translatable("info.kubejs.overworld_disallowed")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }

    @SubscribeEvent
    public static void useShard(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        ItemStack stack = event.getItemStack();
        if (!matches(stack, SHARD) || player.getCooldowns().isOnCooldown(stack.getItem())) return;

        Stages stages = Stages.get(player);
        if (player.getOffhandItem().is(Items.QUARTZ)) {
            stages.remove(STAGE);
            player.sendSystemMessage(Component.literal("???").withStyle(ChatFormatting.OBFUSCATED));
        } else {
            if (!stages.add(STAGE)) return;
            player.getCooldowns().addCooldown(stack.getItem(), 20);
            stack.shrink(1);
            player.sendSystemMessage(Component.translatable("info.kubejs.overworld_allowed")
                    .withStyle(ChatFormatting.AQUA));
            AchievementObservations.anchorUnlocked(player);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void checkGaiaRitual(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !matches(event.getItemStack(), GAIA_INGOT)
                || !event.getLevel().getBlockState(event.getPos()).is(Blocks.BEACON)) return;
        if (event.getLevel().dimension() == Level.OVERWORLD && Stages.get(player).has(STAGE)) return;

        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
        player.sendSystemMessage(Component.translatable("info.kubejs.gaia_ritual_disallowed"));
    }

    private static boolean matches(ItemStack stack, ResourceLocation id) {
        return !stack.isEmpty() && stack.getItemHolder().is(id);
    }
}
