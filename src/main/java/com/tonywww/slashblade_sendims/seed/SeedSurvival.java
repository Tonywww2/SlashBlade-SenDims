package com.tonywww.slashblade_sendims.seed;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.registeries.SBSDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModTags;
import org.confluence.terra_curio.common.init.TCItems;
import org.confluence.terra_curio.util.TCUtils;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class SeedSurvival {
    private SeedSurvival() {}

    private static final UUID SMALL_REACH = UUID.fromString("b571ec5e-fd23-4fcd-b8bc-382884a67d7c");
    private static final String DARK = "sdbf.seed.dark";
    private static final String LIGHT = "sdbf.seed.light";
    private static final String EMPTY = "sdbf.seed.empty";
    private static final String REST_DAY = "sdbf.seed.rest_day";
    private static final String REST_CREDIT = "sdbf.seed.rest_credit";
    private static final Map<ServerPlayer, Rest> RESTING = new WeakHashMap<>();

    private record Rest(BlockPos bed, Vec3 start, long night, long end) {}

    // Apply only once. SlashBlade already reads ENTITY_REACH, independently of block reach.
    private static void applyReach(Player player) {
        if (!(player instanceof ServerPlayer server)) return;
        var reach = server.getAttribute(ForgeMod.ENTITY_REACH.get());
        if (reach == null) return;
        if (reach.getModifier(SMALL_REACH) != null) reach.removeModifier(SMALL_REACH);
        if (SeedRules.small(server.level())) {
            reach.addTransientModifier(new AttributeModifier(SMALL_REACH, "sdbf.secret.really_small",
                    -0.15, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        applyReach(event.getEntity());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        applyReach(event.getEntity());
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        CompoundTag tag = event.getEntity().getPersistentData();
        if (old.contains(REST_DAY)) tag.putLong(REST_DAY, old.getLong(REST_DAY));
        if (!event.isWasDeath() && old.contains(REST_CREDIT)) tag.putInt(REST_CREDIT, old.getInt(REST_CREDIT));
    }

    // Let machines bring on dusk but do not allow them to skip an intervening night.
    public static boolean skipsNight(Level level, long target, int period) {
        if (!(level instanceof ServerLevel) || period <= 0 || !SeedRules.sleepless(level)) return false;
        long now = level.getDayTime();
        return Math.floorDiv(target, period) != Math.floorDiv(now, period)
                || Math.floorMod(now, period) > period * 13L / 24
                || Math.floorMod(target, period) > period * 13L / 24;
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) RESTING.remove(player);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) RESTING.remove(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void vanillaStarvation(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().is(DamageTypes.STARVE)
                && SeedRules.constant(player.level())) event.setCanceled(true);
    }

    // Called from the existing Confluence server player tick, in place of its fixed darkness damage.
    public static void constantTick(ServerPlayer player, ServerLevel level) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) return;
        CompoundTag tag = player.getPersistentData();
        int hunger = tag.getInt(EMPTY);
        if (player.getFoodData().getFoodLevel() > 0) {
            if (hunger > 0) tag.remove(EMPTY);
            hunger = 0;
        } else {
            hunger++;
            tag.putInt(EMPTY, hunger == 20 ? 0 : hunger);
        }
        boolean starve = hunger == 20;
        boolean dark = false;
        // Confluence samples light once per second. Keep the timer through relogs.
        if (player.tickCount % 20 == 0) {
            int seconds = tag.getInt(DARK);
            if (illuminated(player, level)) {
                if (seconds > 0) {
                    if (tag.contains(LIGHT)) {
                        tag.remove(DARK);
                        tag.remove(LIGHT);
                    } else tag.putBoolean(LIGHT, true);
                }
            } else {
                tag.remove(LIGHT);
                int threshold = player.hasEffect(MobEffects.NIGHT_VISION) ? 16 : 8;
                seconds = Math.min(16, seconds + 1);
                tag.putInt(DARK, seconds);
                if (seconds == 3) {
                    player.displayClientMessage(Component.translatable("sdbf.seed.action.dark", threshold - seconds), true);
                }
                dark = seconds >= threshold;
            }
        }
        if (dark || starve) {
            // One hit if both land on the same tick, so vanilla i-frames cannot swallow either share.
            SeedRules.hurt(player, dark ? "darkness" : "hunger", player.getMaxHealth() * (dark && starve ? .4F : .2F));
        }
    }

    private static boolean illuminated(ServerPlayer player, ServerLevel level) {
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        int brightness = level.isThundering() ? level.getMaxLocalRawBrightness(eyes, 10)
                : level.getMaxLocalRawBrightness(eyes);
        return brightness > 5 || player.hasEffect(ModEffects.SHINE.get()) || player.hasEffect(MobEffects.GLOWING)
                || player.getMainHandItem().is(ModTags.Items.PROVIDE_LIGHT)
                || player.getOffhandItem().is(ModTags.Items.PROVIDE_LIGHT)
                || TCUtils.getValue(player, TCItems.LUMINANCE) > 0
                || CuriosApi.getCuriosInventory(player)
                .map(handler -> handler.findFirstCurio(SBSDItems.TOFU_MINER_LANTERN.get()).isPresent()).orElse(false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void bed(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        if (!level.dimensionType().bedWorks() || !SeedRules.sleepless(level)) return;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (state.getValue(BedBlock.PART) == BedPart.FOOT) pos = pos.relative(state.getValue(BedBlock.FACING));
        if (!level.getBlockState(pos).is(state.getBlock()) || !level.mayInteract(player, pos)) return;
        player.setRespawnPosition(level.dimension(), pos, player.getYRot(), false, true);
        if (!player.isShiftKeyDown()) {
            player.displayClientMessage(Component.translatable("sdbf.seed.action.sleep"), true);
            return;
        }
        long night = level.getDayTime() / 24000L;
        CompoundTag tag = player.getPersistentData();
        if (!level.isNight() || level.dimensionType().hasFixedTime()) {
            player.displayClientMessage(Component.translatable("sdbf.seed.action.day"), true);
        } else if (tag.contains(REST_DAY) && tag.getLong(REST_DAY) == night) {
            player.displayClientMessage(Component.translatable("sdbf.seed.action.spent"), true);
        } else if (!RESTING.containsKey(player)) {
            RESTING.put(player, new Rest(pos.immutable(), player.position(), night, level.getGameTime() + 100));
            player.displayClientMessage(Component.translatable("sdbf.seed.action.still"), true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void preventSleep(PlayerSleepInBedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SeedRules.sleepless(player.level())) {
            event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void preventTimeSkip(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && SeedRules.sleepless(level)) {
            event.setTimeAddition(level.getDayTime());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void interrupt(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0 && RESTING.remove(player) != null) {
            player.displayClientMessage(Component.translatable("sdbf.seed.action.interrupt"), true);
        }
    }

    @SubscribeEvent
    public static void rest(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Rest rest = RESTING.get(player);
        if (rest == null) return;
        Level level = player.level();
        if (!player.isAlive() || player.position().distanceToSqr(rest.start) > .0025
                || !level.isNight() || level.getDayTime() / 24000L != rest.night
                || !(level.getBlockState(rest.bed).getBlock() instanceof BedBlock)) {
            RESTING.remove(player);
            player.displayClientMessage(Component.translatable("sdbf.seed.action.cancel"), true);
            return;
        }
        if (level.getGameTime() < rest.end) return;
        RESTING.remove(player);
        CompoundTag tag = player.getPersistentData();
        tag.putLong(REST_DAY, rest.night);
        int elapsed = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        int credit = (int) Math.min(Math.max(0L, (long) elapsed - 72000), tag.getInt(REST_CREDIT) + 72000L);
        tag.putInt(REST_CREDIT, credit);
        // Never reset the vanilla insomnia statistic or change phantom spawning.
        int bonus = (int) Math.round(Math.min(90, Math.max(0, (elapsed - credit) / 24000.0 - 3) * 15));
        player.displayClientMessage(Component.translatable("sdbf.seed.action.bonus", bonus), true);
    }

    /** Called by nightmare.js only when scaling a newly targeted nightmare. */
    public static int nightmareTicks(ServerPlayer player, int ticks) {
        if (!SeedRules.sleepless(player.level())) return ticks;
        return ticks - Math.min(Math.max(0, ticks - 72000), player.getPersistentData().getInt(REST_CREDIT));
    }
}
