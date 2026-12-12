package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.utils.SummonedSwordCombat;
import mods.flammpfeil.slashblade.ability.SummonedSwordArts;
import mods.flammpfeil.slashblade.entity.EntityAbstractSummonedSword;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SummonedSwordArts.class, remap = false)
public abstract class SummonedSwordArtsMixin {
    @Redirect(method = {"lambda$onInputChange$7", "lambda$performHeavyRains$26"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true),
            require = 3)
    private boolean sendims$addStandardSword(Level level, Entity entity) {
        return sendims$spawn(level, (EntityAbstractSummonedSword) entity);
    }

    @Redirect(method = {"lambda$performSpiralSwords$17", "lambda$performStormSwords$20",
            "lambda$performBlisteringSwords$23"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true),
            require = 3)
    private static boolean sendims$addFormationSword(Level level, Entity entity) {
        return sendims$spawn(level, (EntityAbstractSummonedSword) entity);
    }

    @Unique
    private static boolean sendims$spawn(Level level, EntityAbstractSummonedSword sword) {
        SummonedSwordCombat.useStandardDamage(sword);
        return level.addFreshEntity(sword);
    }
}
