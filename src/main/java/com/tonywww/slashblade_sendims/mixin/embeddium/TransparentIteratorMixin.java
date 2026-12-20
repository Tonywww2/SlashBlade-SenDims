package com.tonywww.slashblade_sendims.mixin.embeddium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tonywww.slashblade_sendims.client.performance.TransparentPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collections;
import java.util.Iterator;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class TransparentIteratorMixin {
    // Leave the second loop (global block entities) and its normal checks intact.
    @ModifyExpressionValue(method = "blockEntityIterator", require = 0,
            at = @At(value = "INVOKE", target = "Lme/jellysquid/mods/sodium/client/render/chunk/lists/SortedRenderLists;iterator()Ljava/util/Iterator;"))
    private Iterator<?> sdbf$skipLocalLists(Iterator<?> original) {
        return TransparentPass.onlyGlobal ? Collections.emptyIterator() : original;
    }
}
