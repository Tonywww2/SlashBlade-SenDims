package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.mod.common.data.map.GamePhase2AttributeModifiers;
import org.confluence.mod.common.entity.boss.QueenBee;
import org.confluence.mod.common.entity.monster.LittleHornet;
import org.confluence.mod.common.entity.monster.MonsterAttributeScaling;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the pack's destination stage (MobScaling) and skip Confluence's separate world progression. */
@Mixin(value = {CreatureDifficultyScaling.class, MonsterAttributeScaling.class, GamePhase2AttributeModifiers.class}, remap = false)
public abstract class MegaBossScalingMixin {
    @Inject(method = {"apply(Lnet/minecraft/world/entity/LivingEntity;Z)V",
            "applyModifiers(Lnet/minecraft/world/entity/LivingEntity;Z)V"}, at = @At("HEAD"), cancellable = true)
    private static void sdbf$localStage(LivingEntity entity, boolean fresh, CallbackInfo ci) {
        if ((entity instanceof QueenBee || entity instanceof LittleHornet) && MegaCombat.marked(entity)) ci.cancel();
    }
}
