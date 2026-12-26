package com.tonywww.slashblade_sendims.mixin.mega;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.unusual.block_factorys_bosses.capability.entity.PlayerVariablesCap;
import net.unusual.block_factorys_bosses.entity.boss.knight.UnderworldKnightEntity;
import net.unusual.block_factorys_bosses.procedures.NoHitBossBattleTriggerProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(value = NoHitBossBattleTriggerProcedure.class, remap = false)
public abstract class MegaBossKnightNoHitMixin {
    // Skip only the no-hit write for this damage source. The later shield logic must still run.
    @ModifyExpressionValue(method = "execute", remap = false, require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/unusual/block_factorys_bosses/capability/entity/PlayerVariablesCap;fromPlayer(Lnet/minecraft/world/entity/player/Player;)Ljava/util/Optional;"))
    private static Optional<PlayerVariablesCap> sdbf$protectNoHit(Optional<PlayerVariablesCap> variables, LevelAccessor level,
            double x, double y, double z, Entity victim, Entity direct, Entity source) {
        return source instanceof UnderworldKnightEntity && MegaCombat.marked(source) ? Optional.empty() : variables;
    }
}
