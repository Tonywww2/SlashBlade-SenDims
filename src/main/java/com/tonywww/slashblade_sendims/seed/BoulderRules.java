package com.tonywww.slashblade_sendims.seed;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.entity.projectile.boulder.BoulderEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** Keep motion samples off the equipped stack. Only a change in stacks needs a Curios sync. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class BoulderRules {
    public static final String MINED = "sendims:dug_boulder";
    public static final String RAIN = "sendims:boulder_rain";
    private static final Map<ServerPlayer, Motion> MOTION = new WeakHashMap<>();

    private BoulderRules() {}

    private static final class Motion {
        private ResourceKey<Level> dimension;
        private Vec3 position;
        private double horizontal;
        private double vertical;
        private long sampled = Long.MIN_VALUE;
        private long combatUntil = Long.MIN_VALUE;
        private long ignoreUntil = Long.MIN_VALUE;
        private long nextDrop;
        private int still;
        private boolean dropped;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void combat(LivingDamageEvent event) {
        if (event.getAmount() <= 0) return;
        ServerPlayer player;
        if (event.getEntity() instanceof ServerPlayer victim && event.getSource().getEntity() instanceof Mob) {
            player = victim;
        } else if (event.getEntity() instanceof Mob && event.getSource().getEntity() instanceof ServerPlayer attacker) {
            player = attacker;
        } else {
            return;
        }
        if (SeedRules.boulders(player.level())) {
            MOTION.computeIfAbsent(player, p -> new Motion()).combatUntil = player.level().getGameTime() + 200;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void knockback(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Motion motion = MOTION.get(player);
            if (motion != null) motion.ignoreUntil = player.level().getGameTime() + 10;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void teleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Motion motion = MOTION.get(player);
            if (motion != null) motion.position = null;
        }
    }

    public static void tick(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Motion motion = MOTION.computeIfAbsent(player, p -> new Motion());
        if (motion.sampled == now) return;
        Vec3 pos = player.position();
        Vec3 prev = motion.position;
        boolean reset = motion.dimension != level.dimension() || motion.sampled != now - 1 || prev == null;
        motion.dimension = level.dimension();
        motion.sampled = now;
        motion.position = pos;
        if (reset || player.isPassenger() || now <= motion.ignoreUntil || pos.distanceToSqr(prev) > 64.0) {
            motion.still = 0;
            return;
        }

        CompoundTag tag = LibUtils.getItemStackNbtNoCopy(stack);
        int layers = Math.max(0, Math.min(8, tag.getByte("count")));
        Vec3 delta = pos.subtract(prev);
        if (delta.lengthSqr() > 1.0E-10) {
            motion.still = 0;
            motion.dropped = false;
            motion.horizontal += delta.horizontalDistance();
            motion.vertical += Math.abs(delta.y);
            if (motion.horizontal >= 6.0 || motion.vertical >= 5.0) {
                if (layers < 8) setLayers(stack, layers + 1);
                motion.horizontal = 0;
                motion.vertical = 0;
            }
            return;
        }

        if (++motion.still % 20 == 0 && layers > 0) setLayers(stack, --layers);
        if (layers > 0 || motion.still < 20 || motion.dropped || now < motion.nextDrop
                || now >= motion.combatUntil || player.isCreative() || player.isSpectator()) return;

        motion.dropped = true;
        motion.nextDrop = now + 20;
        BlockPos.MutableBlockPos at = player.blockPosition().mutable();
        int height = 0;
        while (height < 16 && level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
            height++;
            at.move(0, 1, 0);
        }
        BlockState state = level.getBlockState(player.blockPosition().below());
        if (state.isAir()) state = Blocks.STONE.defaultBlockState();
        level.addFreshEntity(new BoulderEntity(level, pos.add(0, Math.max(0, height - 1), 0), state));
    }

    private static void setLayers(ItemStack stack, int count) {
        LibUtils.updateItemStackNbt(stack, tag -> tag.putByte("count", (byte) count));
    }
}
