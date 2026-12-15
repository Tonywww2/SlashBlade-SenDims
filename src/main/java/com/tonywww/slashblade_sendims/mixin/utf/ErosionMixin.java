package com.tonywww.slashblade_sendims.mixin.utf;

import com.pandaismyname1.ultraterraforged.world.worldgen.cell.Cell;
import com.pandaismyname1.ultraterraforged.world.worldgen.tile.Tile;
import com.pandaismyname1.ultraterraforged.world.worldgen.tile.filter.Modifier;
import com.tonywww.slashblade_sendims.performance.UtfErosionScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.pandaismyname1.ultraterraforged.world.worldgen.tile.filter.Erosion", remap = false)
abstract class ErosionMixin {
    @Unique private static final Modifier sendims$unitHeight = height -> 1.0f;

    // The terrain and river inputs stay constant during this pass. Recompute on every pool reuse.
    @Inject(method = "apply", at = @At("HEAD"), require = 1)
    private void sendims$prepareScales(Tile tile, int x, int z, int iterations, CallbackInfo ci) {
        if (iterations <= 0) return;
        for (Cell cell : tile.getBacking()) {
            if (!cell.erosionMask) {
                ((UtfErosionScale) cell).sendims$setErosionScale(sendims$unitHeight.modify(cell, 1.0f));
            }
        }
    }

    // Height changes on every hit. Keep the original float multiplication order.
    @Redirect(method = {"erode", "deposit"}, at = @At(value = "INVOKE",
            target = "Lcom/pandaismyname1/ultraterraforged/world/worldgen/tile/filter/Modifier;modify("
                    + "Lcom/pandaismyname1/ultraterraforged/world/worldgen/cell/Cell;F)F"), require = 2, allow = 2)
    private float sendims$scaledAmount(Modifier modifier, Cell cell, float amount) {
        return modifier.getValueModifier(cell.height) * ((UtfErosionScale) cell).sendims$erosionScale() * amount;
    }
}
