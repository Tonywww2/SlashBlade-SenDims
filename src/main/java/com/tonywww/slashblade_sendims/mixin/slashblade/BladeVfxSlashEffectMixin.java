package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 斩击飞行时的暴击粒子：新特效刀改由新月刀光表现，不再发。 */
@Mixin(EntitySlashEffect.class)
public abstract class BladeVfxSlashEffectMixin {
    @Redirect(method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),
            require = 0)
    private void sendims$bladeVfxTrailParticles(Level level, ParticleOptions type, double x, double y, double z,
            double dx, double dy, double dz) {
        if (BladeVfxTable.isStyled(((EntitySlashEffect) (Object) this).getShooter())) return;
        level.addParticle(type, x, y, z, dx, dy, dz);
    }
}
