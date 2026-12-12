package com.tonywww.slashblade_sendims.compat.lsp;

import mods.flammpfeil.slashblade.SlashBlade;
import mods.flammpfeil.slashblade.ability.StunManager;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import mods.flammpfeil.slashblade.util.AttackManager;
import mods.flammpfeil.slashblade.util.KnockBacks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * 坠地米字斩（LSP 的 ground_pound，毁灭刃的 SA）。LSP 的起手只把下落速度设成 -5.8，站在地上用不会跳起；
 * 落地只在下一段的第一刻判定一次，在高处用会在落地前就结束、放不出剑气。这里改成两段：
 * 起跳段在地面上先跃起（已在空中则直接下冲），下冲段每刻向下冲，落地那一刻放出米字形剑气。
 * 落地的范围攻击、8 道剑气、击飞和 20 刻硬直沿用 LSP 原值。全程不受摔落伤害。
 */
public final class GroundPound {
    private static final ResourceLocation DIVE = SlashBlade.prefix("ground_pound_impact");
    private static final ResourceLocation RECOVERY = SlashBlade.prefix("ground_pound_recovery");
    /** 起跳速度，起跳段结束时约 3.4 格高。 */
    private static final double JUMP_SPEED = 0.8D;
    /** 下冲速度，每刻格数。 */
    private static final double DIVE_SPEED = -3.0D;

    private GroundPound() {
    }

    /** 起跳段：动作帧 1000–1005 再加 220 毫秒，约 6 刻，结束后进入下冲段。 */
    public static ComboState start() {
        return ComboState.Builder.newInstance().startAndEnd(1000, 1005).priority(60).aerial()
                .timeout(220)
                .nextOfTimeout(entity -> DIVE)
                .addTickAction(GroundPound::noFallDamage)
                .addTickAction(ComboState.TimeLineTickAction.getBuilder()
                        .put(0, GroundPound::jump)
                        .build())
                .build();
    }

    /** 下冲段：落地即放剑气并转入收招；2 秒内没落地（例如掉进虚空）就直接收招。 */
    public static ComboState dive() {
        return ComboState.Builder.newInstance().startAndEnd(1006, 1010).priority(70).aerial()
                .timeout(2000)
                .next(entity -> RECOVERY)
                .nextOfTimeout(entity -> RECOVERY)
                .addTickAction(GroundPound::fall)
                .addHitEffect((target, user) -> StunManager.setStun(target, 20L))
                .build();
    }

    private static void noFallDamage(LivingEntity entity) {
        entity.fallDistance = 0.0F;
    }

    private static void jump(LivingEntity entity) {
        if (!entity.onGround()) {
            setCombo(entity, DIVE);
            return;
        }
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x * 0.2D, JUMP_SPEED, motion.z * 0.2D);
        entity.setOnGround(false);
        entity.hasImpulse = true;
        playSound(entity, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F, 1.2F);
    }

    private static void fall(LivingEntity entity) {
        entity.fallDistance = 0.0F;
        if (ComboState.getElapsed(entity) == 0) {
            playSound(entity, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F, 0.8F);
        }
        if (!entity.onGround()) {
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x, DIVE_SPEED, motion.z);
            return;
        }
        impact(entity);
        setCombo(entity, RECOVERY);
    }

    /** 落地：LSP 原版的 2.5 倍范围击飞和 8 个方向的剑气。 */
    private static void impact(LivingEntity entity) {
        AttackManager.areaAttack(entity, KnockBacks.toss.action, 2.5F, true, true, true);
        int color = entity.getMainHandItem().getCapability(ItemSlashBlade.BLADESTATE)
                .map(ISlashBladeState::getColorCode).orElse(0xFFFFFF);
        for (float angle = 0.0F; angle < 360.0F; angle += 45.0F) {
            AttackManager.doSlash(entity, angle, color, Vec3.ZERO, false, false, -2.147483647E9D, KnockBacks.toss);
        }
        entity.level().addParticle(ParticleTypes.EXPLOSION, entity.getX(), entity.getY(), entity.getZ(), 5.0D, 0.5D, 0.1D);
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void setCombo(LivingEntity entity, ResourceLocation combo) {
        entity.getMainHandItem().getCapability(ItemSlashBlade.BLADESTATE)
                .ifPresent(state -> state.updateComboSeq(entity, combo));
    }

    private static void playSound(LivingEntity entity, SoundEvent sound, float volume, float pitch) {
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
