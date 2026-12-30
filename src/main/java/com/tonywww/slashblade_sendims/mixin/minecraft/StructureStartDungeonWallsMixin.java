package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.compat.confluence.DeepRealmDungeonWalls;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Share the immutable cave survey across the chunks of one start, never between worlds. */
@Mixin(StructureStart.class)
public abstract class StructureStartDungeonWallsMixin implements DeepRealmDungeonWalls.Cache {
    @Unique private volatile DeepRealmDungeonWalls.Layout sendims$layout;

    @Override
    public DeepRealmDungeonWalls.Layout sendims$dungeonLayout(NoiseBasedChunkGenerator generator, RandomState random) {
        var layout = sendims$layout;
        if (layout != null) return layout;
        synchronized (this) {
            if (sendims$layout == null) {
                sendims$layout = DeepRealmDungeonWalls.layout((StructureStart) (Object) this, generator, random);
            }
            return sendims$layout;
        }
    }
}
