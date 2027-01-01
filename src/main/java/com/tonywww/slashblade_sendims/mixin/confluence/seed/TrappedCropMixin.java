package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.SeedRules;
import com.tonywww.slashblade_sendims.seed.SeedTraps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CropBlock.class)
public abstract class TrappedCropMixin {
    // Confluence injects its indiscriminate explosion at TAIL. Preserve entity contact as the trigger.
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void sendims$ripePotato(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!(level instanceof ServerLevel server) || !state.is(Blocks.POTATOES)
                || !((CropBlock)(Object)this).isMaxAge(state) || !SeedRules.traps(level)) return;
        SeedTraps.blast(server, Vec3.atCenterOf(pos), 2.5F,
                entity instanceof ServerPlayer player ? player : null, "potato", .06F);
        ci.cancel();
    }
}
