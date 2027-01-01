package com.tonywww.slashblade_sendims.mixin.empty;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import vazkii.botania.client.render.block_entity.RedStringBlockEntityRenderer;

@Mixin(value = RedStringBlockEntityRenderer.class, remap = false)
public interface RedStringRendererAccessor {
    @Accessor("transparency")
    static int sdbf$transparency() {
        return 1; // Keep the fade visible if this accessor is unavailable.
    }
}
