package com.tonywww.slashblade_sendims.client.flywheel.rotors;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class RotorVisuals {
    public enum Kind {
        OXYGEN("ad_astra:oxygen_distributor"), GRAVITY("ad_astra:gravity_normalizer"),
        GLOBE("ad_astra:globe"), DOOR("ad_astra:sliding_door"),
        FUSION("nuclearcraft:fusion_core"), TURBINE("nuclearcraft:turbine_rotor_shaft");

        final String id;
        Kind(String id) { this.id = id; }
    }

    private RotorVisuals() {}

    public static void register(boolean enabled) {
        RotorVisual.register(enabled);
    }

    public static boolean replaces(BlockEntity entity, Kind kind, int light, int overlay, float angle) {
        return entity != null && RenderSystem.isOnRenderThread() && overlay == OverlayTexture.NO_OVERLAY
                && entity.getLevel() != null && entity.getLevel() == Minecraft.getInstance().level
                && SdbfVisuals.draws(entity) && RotorVisual.prepare(entity, kind, light, angle);
    }
}
