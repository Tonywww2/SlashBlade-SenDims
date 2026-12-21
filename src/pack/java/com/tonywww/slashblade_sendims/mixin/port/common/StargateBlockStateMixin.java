package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;

@Pseudo
@Mixin(targets = {"net.povstalec.sgjourney.common.blockstates.StargateBlockState"}, remap = false, priority = 1000)
public abstract class StargateBlockStateMixin extends BlockState {
    protected StargateBlockStateMixin(Block block, ImmutableMap<Property<?>, Comparable<?>> properties, MapCodec<BlockState> codec) {
        super(block, properties, codec);
    }

    @Inject(method = "m_60800_", at = @At("HEAD"), cancellable = true)
    private void sdbf$virtualBlockHardness(BlockGetter reader, BlockPos pos, CallbackInfoReturnable<Float> ci) {
        if (reader != null && pos != null && reader.m_8055_(pos).m_60734_() != m_60734_())
            ci.setReturnValue(super.m_60800_(reader, pos));
    }
}
