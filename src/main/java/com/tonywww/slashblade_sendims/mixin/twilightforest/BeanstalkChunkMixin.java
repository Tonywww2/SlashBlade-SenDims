package com.tonywww.slashblade_sendims.mixin.twilightforest;

import com.tonywww.slashblade_sendims.client.performance.BeanstalkPresence;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import twilightforest.block.entity.GrowingBeanstalkBlockEntity;

@Mixin(LevelChunk.class)
abstract class BeanstalkChunkMixin implements BeanstalkPresence {
    @Unique private boolean sdbf$possibleStalk;

    @Inject(method = "setBlockEntity", at = @At("HEAD"))
    private void sdbf$adding(BlockEntity entity, CallbackInfo ci) {
        if (entity instanceof GrowingBeanstalkBlockEntity) sdbf$possibleStalk = true;
    }

    @Inject(method = "clearAllBlockEntities", at = @At("HEAD"))
    private void sdbf$clear(CallbackInfo ci) {
        sdbf$possibleStalk = false;
    }

    @Override
    public boolean sdbf$mayHaveBeanstalk() {
        if (!sdbf$possibleStalk) return false;
        // Only a previously positive chunk needs checking after removal or replacement.
        for (var entity : ((LevelChunk)(Object)this).getBlockEntities().values()) {
            if (entity instanceof GrowingBeanstalkBlockEntity) return true;
        }
        sdbf$possibleStalk = false;
        return false;
    }
}
