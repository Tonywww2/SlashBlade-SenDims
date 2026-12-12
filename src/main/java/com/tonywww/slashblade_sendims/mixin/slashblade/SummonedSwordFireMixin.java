package com.tonywww.slashblade_sendims.mixin.slashblade;

import mods.flammpfeil.slashblade.entity.EntityAbstractSummonedSword;
import mods.flammpfeil.slashblade.entity.Projectile;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityAbstractSummonedSword.class)
public abstract class SummonedSwordFireMixin extends Projectile {
    protected SummonedSwordFireMixin(EntityType<? extends net.minecraft.world.entity.projectile.Projectile> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean isOnFire() {
        return false;
    }
}
