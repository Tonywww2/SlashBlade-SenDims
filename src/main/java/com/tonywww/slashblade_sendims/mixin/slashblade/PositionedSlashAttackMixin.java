package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.utils.PositionedSlashes;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import mods.flammpfeil.slashblade.util.AttackManager;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Consumer;

@Mixin(value = AttackManager.class, remap = false)
public abstract class PositionedSlashAttackMixin {
    @Group(name = "positionedSlashDamage", min = 1)
    @Inject(
            method = "areaAttack(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Consumer;DZZLjava/util/List;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true, require = 0, expect = 0
    )
    private static void sendims$areaAttack(
            Entity entity, Consumer<LivingEntity> beforeHit, double reach, boolean forceHit,
            boolean resetHit, List<Entity> excluded, CallbackInfoReturnable<List<Entity>> cir
    ) {
        sendims$applyPositionedDamage(entity, beforeHit, forceHit, resetHit, excluded, cir);
    }

    // Resharped 1.9.67 passes the slash's damage source to this overload.
    @Group(name = "positionedSlashDamage", min = 1)
    @Inject(
            method = "areaAttack(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Consumer;DZZLjava/util/List;Lnet/minecraft/world/damagesource/DamageSource;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true, require = 0, expect = 0
    )
    private static void sendims$areaAttackWithSource(
            Entity entity, Consumer<LivingEntity> beforeHit, double reach, boolean forceHit, boolean resetHit,
            List<Entity> excluded, DamageSource source, CallbackInfoReturnable<List<Entity>> cir
    ) {
        sendims$applyPositionedDamage(entity, beforeHit, forceHit, resetHit, excluded, cir);
    }

    @Unique
    private static void sendims$applyPositionedDamage(
            Entity entity, Consumer<LivingEntity> beforeHit, boolean forceHit,
            boolean resetHit, List<Entity> excluded, CallbackInfoReturnable<List<Entity>> cir
    ) {
        if (entity instanceof EntitySlashEffect slash && PositionedSlashes.isPositioned(slash)) {
            cir.setReturnValue(PositionedSlashes.damage(slash, beforeHit, forceHit, resetHit, excluded));
        }
    }
}
