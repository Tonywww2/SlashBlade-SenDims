package com.tonywww.slashblade_sendims.mixin.draconicevolution;

import codechicken.lib.render.CCRenderState;
import codechicken.lib.vec.Matrix4;
import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyCore;
import com.brandon3055.draconicevolution.client.render.tile.RenderTileEnergyCore;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flywheel draws the inner core. The shader shell, beams and build guide stay with the renderer. */
@Mixin(value = RenderTileEnergyCore.class, remap = false)
public abstract class EnergyCoreInnerMixin {
    @Inject(method = "renderInnerCore", at = @At("HEAD"), cancellable = true)
    private void sdbf$leaveToFlywheel(TileEnergyCore core, CCRenderState state, Matrix4 matrix, MultiBufferSource buffers,
                                      float partialTick, float rotation, double scale, CallbackInfo ci) {
        if (SdbfVisuals.draws(core)) ci.cancel();
    }
}
