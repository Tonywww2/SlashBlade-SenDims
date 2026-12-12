package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 普通斩击消失时的附魔闪光粒子：新特效刀不再发。 */
@Pseudo
@Mixin(targets = "mods.flammpfeil.slashblade.util.AttackManager$1", remap = false)
public abstract class BladeVfxSlashDespawnMixin {
    @Redirect(method = "tryDespawn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I", remap = true),
            require = 0)
    private int sendims$bladeVfxDespawn(ServerLevel level, ParticleOptions type, double x, double y, double z,
            int count, double dx, double dy, double dz, double speed) {
        if (BladeVfxTable.isStyled(((EntitySlashEffect) (Object) this).getShooter())) return 0;
        return level.sendParticles(type, x, y, z, count, dx, dy, dz, speed);
    }
}
