package com.tonywww.slashblade_sendims.mixin.bumblezone;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.mesdag.portlib.diff.IPortLivingEntity;
import org.mesdag.portlib.wrapper.common.damagesource.PortDamageContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.telepathicgrunt.the_bumblezone.entities.living.CosmicCrystalEntity", remap = false)
public abstract class CosmicCrystalDamageMixin extends LivingEntity {
    protected CosmicCrystalDamageMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        // The crystal applies its own damage cap and skips LivingEntity.hurt,
        // where PortLib normally opens the frame used by its reduction hooks.
        var containers = IPortLivingEntity.of(this).portlib$getDamageContainers();
        containers.push(new PortDamageContainer(source, amount));
        try {
            super.actuallyHurt(source, amount);
        } finally {
            containers.pop();
        }
    }
}
