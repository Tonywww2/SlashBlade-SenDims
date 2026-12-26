package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.unusual.block_factorys_bosses.entity.boss.knight.UnderworldKnightEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = UnderworldKnightEntity.class, remap = false)
public abstract class MegaBossKnightMixin {
    @Redirect(method = "m_8119_()V", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/Level;m_7731_(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean sdbf$keepFloor(Level level, BlockPos pos, BlockState state, int flags) {
        return !MegaCombat.marked((Entity) (Object) this) && level.setBlock(pos, state, flags);
    }

    @Inject(method = "cleanNearbyPests", at = @At("HEAD"), cancellable = true, remap = false)
    private void sdbf$leaveOtherSkeletons(CallbackInfo ci) {
        if (MegaCombat.marked((Entity) (Object) this)) ci.cancel();
    }
}
