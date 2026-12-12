package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import mods.flammpfeil.slashblade.util.AttackHelper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 新特效刀命中时去掉原版的暴击粒子和伤害指示爱心，改由命中反馈表现。 */
@Mixin(value = AttackHelper.class, remap = false)
public abstract class BladeVfxAttackHelperMixin {
    @Redirect(method = "playAttackEffects",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;crit(Lnet/minecraft/world/entity/Entity;)V", remap = true),
            require = 0)
    private static void sendims$bladeVfxCrit(Player player, Entity target) {
        if (!BladeVfxTable.isStyled(player)) player.crit(target);
    }

    @Redirect(method = "handlePostAttackEffects",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I", remap = true),
            require = 0)
    private static int sendims$bladeVfxHearts(ServerLevel level, ParticleOptions type, double x, double y, double z,
            int count, double dx, double dy, double dz, double speed,
            LivingEntity attacker, Entity target, AttackHelper.FireAspectResult fire) {
        if (BladeVfxTable.isStyled(attacker)) return 0;
        return level.sendParticles(type, x, y, z, count, dx, dy, dz, speed);
    }
}
