package com.tonywww.slashblade_sendims.mixin.deepfeatures;

import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.StateTestingPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(StateTestingPredicate.class)
public interface StateTestingPredicateAccessor {
    @Accessor("offset")
    Vec3i sdbf$offset();

    @Invoker("test")
    boolean sdbf$testState(BlockState state);
}
