package com.tonywww.slashblade_sendims.client.flywheel.vanilla;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class VanillaVisuals {
    public enum Kind { BOOK, LECTERN, BANNER, TAPESTRY, CONDUIT }

    private VanillaVisuals() {}

    public static void register(boolean enabled) {
        AnimatedVisual.register(enabled);
    }

    public static boolean replaces(BlockEntity entity, Kind kind, int light, int overlay) {
        return entity != null && overlay == OverlayTexture.NO_OVERLAY && RenderSystem.isOnRenderThread()
                && entity.getLevel() != null && entity.getLevel() == Minecraft.getInstance().level
                && SdbfVisuals.draws(entity) && AnimatedVisual.prepare(entity, kind, light);
    }
}
