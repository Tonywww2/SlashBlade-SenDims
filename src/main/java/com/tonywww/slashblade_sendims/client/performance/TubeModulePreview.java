package com.tonywww.slashblade_sendims.client.performance;

import com.tonywww.slashblade_sendims.mixin.minecraft.BlockEntityRenderDispatcherAccessor;
import me.desht.pneumaticcraft.common.block.entity.PressureTubeBlockEntity;
import me.desht.pneumaticcraft.common.item.TubeModuleItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/**
 * PneumaticCraft previews a held tube module from the renderer of the tube the player looks at. An empty tube no
 * longer reaches that renderer by itself, so this calls it for that one tube.
 */
final class TubeModulePreview {
    private TubeModulePreview() {}

    @SuppressWarnings("unchecked")
    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || !player.isHolding(stack -> stack.getItem() instanceof TubeModuleItem)) return;
        if (!(minecraft.hitResult instanceof BlockHitResult hit)
                || !(player.level().getBlockEntity(hit.getBlockPos()) instanceof PressureTubeBlockEntity tube)) return;

        var renderers = ((BlockEntityRenderDispatcherAccessor) minecraft.getBlockEntityRenderDispatcher()).sdbf$renderers();
        var renderer = LazyRenderers.unwrap((BlockEntityRenderer<PressureTubeBlockEntity>) renderers.get(tube.getType()));
        if (!EmptyRenderers.drawsNothing(renderer, tube)) return;

        var camera = event.getCamera().getPosition();
        var pos = tube.getBlockPos();
        var pose = event.getPoseStack();
        var buffers = minecraft.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
        renderer.render(tube, event.getPartialTick(), pose, buffers, LevelRenderer.getLightColor(player.level(), pos), OverlayTexture.NO_OVERLAY);
        pose.popPose();
        buffers.endBatch();
    }
}
