package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.SeedRules;
import com.tonywww.slashblade_sendims.seed.SeedTraps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.block.functional.InstantExplosionBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SculkSensorBlock.class)
public abstract class SensorSeedMixin {
    // The generator stacks a sensor on Confluence's instant charge, then ordinary TNT.
    // Remove only the instant charge before redstone propagation. Placed vanilla TNT is untouched.
    @Inject(method = "activate", at = @At("HEAD"))
    private void sendims$triggeringPlayer(Entity cause, Level level, BlockPos pos, BlockState state,
                                          int power, int frequency, CallbackInfo ci) {
        if (!(level instanceof ServerLevel server) || !SeedRules.traps(server)) return;
        BlockPos charge = pos.below();
        if (!(level.getBlockState(charge).getBlock() instanceof InstantExplosionBlock)) return;
        if (cause instanceof Projectile projectile) cause = projectile.getOwner();
        level.removeBlock(charge, false);
        SeedTraps.blast(server, Vec3.atCenterOf(charge), 2.5F,
                cause instanceof ServerPlayer player ? player : null, "sculk", .10F);
    }
}
