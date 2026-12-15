package com.tonywww.slashblade_sendims.mixin.utf;

import com.tonywww.slashblade_sendims.performance.UtfErosionScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "com.pandaismyname1.ultraterraforged.world.worldgen.cell.Cell", remap = false)
abstract class CellErosionMixin implements UtfErosionScale {
    @Unique private float sendims$scale;

    @Override
    public void sendims$setErosionScale(float scale) {
        sendims$scale = scale;
    }

    @Override
    public float sendims$erosionScale() {
        return sendims$scale;
    }
}
