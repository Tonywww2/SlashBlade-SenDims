package com.tonywww.slashblade_sendims.mixin.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.ZeroBitStorage;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Run before Radium's histogram. Keep the exact consumer supplied by the caller,
// including the counter wrapper Radium installs for Confluence's section recount.
@Mixin(value = PalettedContainer.class, priority = 900)
abstract class SingleStateCountMixin<T> {
    @Shadow private volatile PalettedContainer.Data<T> data;

    @Inject(method = "count", at = @At("HEAD"), cancellable = true)
    private void sdbf$countUniform(PalettedContainer.CountConsumer<T> consumer, CallbackInfo ci) {
        var snapshot = data;
        if (!(snapshot.storage() instanceof ZeroBitStorage storage) || snapshot.palette().getSize() != 1
                || !RenderSystem.isOnRenderThread()) return;

        T value = snapshot.palette().valueFor(0);
        if (value == null) return;
        consumer.accept(value, storage.getSize());
        ci.cancel();
    }
}
