package com.tonywww.slashblade_sendims.mixin.mega;

import com.github.L_Ender.cataclysm.entity.projectile.Death_Laser_Beam_Entity;
import com.github.L_Ender.cataclysm.entity.projectile.Laser_Beam_Entity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = {Death_Laser_Beam_Entity.class, Laser_Beam_Entity.class}, remap = false)
public abstract class MegaBossLaserMixin {
    @WrapOperation(method = {"m_8119_()V", "m_8060_(Lnet/minecraft/world/phys/BlockHitResult;)V"},
            remap = false, require = 1, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/Level;m_46597_(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean sdbf$noFireOrEmp(Level level, BlockPos pos, BlockState state, Operation<Boolean> original) {
        return !MegaCombat.marked((Entity) (Object) this) && original.call(level, pos, state);
    }
}
