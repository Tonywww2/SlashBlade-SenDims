package com.tonywww.slashblade_sendims.se;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.registeries.SBSDSpecialEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 无限：只阻隔来自远处的投射物伤害。冷却跟随持刀者，切刀不能刷新。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class Infinity {
    private static final String LAST_GUARD = "sbsd.limitless.last_guard";
    private static final int COOLDOWN = 80;

    private Infinity() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void guard(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        var source = event.getSource();
        if (!source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.BYPASSES_ARMOR)
                || source.is(DamageTypeTags.BYPASSES_SHIELD) || !(source.getDirectEntity() instanceof Projectile)
                || !(source.getEntity() instanceof LivingEntity shooter) || shooter.level() != player.level()
                || player.distanceToSqr(shooter) <= 9.0D) return;

        var state = NamelessSeries.getBladeState(player);
        if (state == null || state.isBroken() || state.isSealed()
                || !SEEventHandlers.isSEActive(state, player.experienceLevel, SBSDSpecialEffects.INFINITY)) return;
        long now = player.server.overworld().getGameTime();
        var data = player.getPersistentData();
        if (data.contains(LAST_GUARD) && now - data.getLong(LAST_GUARD) < COOLDOWN) return;

        data.putLong(LAST_GUARD, now);
        event.setCanceled(true);
        Vec3 origin = player.getBoundingBox().getCenter();
        Vec3 impact = origin.add(shooter.getEyePosition().subtract(origin).normalize().scale(0.9D));
        player.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL,
                impact.x, impact.y, impact.z, 16, 0.2D, 0.32D, 0.2D, 0.06D);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.85F, 1.6F);
    }
}
