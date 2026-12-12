package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.YakumanVisualClient;
import com.tonywww.slashblade_sendims.yakuman.YakumanArts;
import mods.flammpfeil.slashblade.client.renderer.entity.SlashEffectRenderer;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Scope opacity around the renderer, including the render consumer used by newer Resharped versions. */
@Mixin(value=SlashEffectRenderer.class,remap=false)
public abstract class YakumanSlashRendererMixin {
    @Redirect(
            method = {
                    "m_7392_(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
                    "render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
            },
            at = @At(value = "INVOKE",
                    target = "Lmods/flammpfeil/slashblade/client/renderer/entity/SlashEffectRenderer;render(Lmods/flammpfeil/slashblade/entity/EntitySlashEffect;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"),
            remap = false
    )
    private void sendims$renderWithOpacity(SlashEffectRenderer<EntitySlashEffect> renderer, EntitySlashEffect entity,
            float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean yakuman = (entity.getColor() & 0xff000000) == YakumanArts.NATIVE_COLOR_MARKER;
        YakumanVisualClient.withNativeSlashOpacity(yakuman,
                () -> renderer.render(entity, yaw, partialTick, pose, buffers, light));
    }
}
