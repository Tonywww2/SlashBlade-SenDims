package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.seed.BoulderRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.common.entity.projectile.boulder.BoulderEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.worldgen.secret_seed.ForTheWorthy", remap = false)
public abstract class SplitBoulderMixin {
    @WrapOperation(method = "splitNormalBoulder", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean sendims$rainFragments(ServerLevel level, Entity fragment, Operation<Boolean> original,
                                                BoulderEntity parent, ServerLevel sourceLevel) {
        // Rain fragments are still rain. A fragment of a mined boulder is no longer the mined boulder itself.
        if (parent.getPersistentData().getBoolean(BoulderRules.RAIN)) {
            fragment.getPersistentData().putBoolean(BoulderRules.RAIN, true);
        }
        return original.call(level, fragment);
    }
}
