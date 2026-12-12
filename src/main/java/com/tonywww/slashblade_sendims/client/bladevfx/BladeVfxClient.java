package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import com.tonywww.slashblade_sendims.client.bladevfx.sa.SlashArtVfxClient;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 刀特效的客户端入口：每 tick 更新粒子、轨迹、震屏和 SA 时间轴；世界绘制开始时记下镜头，
 * AFTER_PARTICLES 画第三人称轨迹、粒子和 SA 的世界层（光影的阴影阶段跳过）。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class BladeVfxClient {
    private BladeVfxClient() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (Minecraft.getInstance().level != null && BladeVfxTable.enabled()) BladeVfxTextures.prepare();
        VfxParticles.tick();
        BladeTrailClient.tick();
        BladeVfxShake.tick();
        SlashArtVfxClient.tick();
    }

    @SubscribeEvent
    public static void join(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) com.tonywww.slashblade_sendims.client.bladevfx.sa.SaEntityVisuals.onJoin(event.getEntity());
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        BladeVfxShake.apply(event);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY || stage == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            if (!IrisShadowPass.isActive()) BladeTrailClient.beginWorld(event.getPoseStack(), event.getCamera().getPosition());
            return;
        }
        if (stage == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            // 世界画完才收起：有的模组把人物放到粒子之后统一画
            if (!IrisShadowPass.isActive()) BladeTrailClient.endWorld();
            return;
        }
        if (stage != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (IrisShadowPass.isActive()) return;
        BladeVfxScreen.captureCamera(event.getProjectionMatrix(), event.getPoseStack().last().pose(),
                event.getCamera().getPosition());
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !BladeVfxTable.enabled()) return;
        // 没有任何特效时不建缓冲、不提交
        if (!SlashArtVfxClient.hasActive() && VfxParticles.count() == 0 && !BladeTrailClient.hasTrails()) return;
        if (!BladeVfxTextures.ensure()) return;
        PoseStack poses = event.getPoseStack();
        Matrix4f pose = poses.last().pose();
        Matrix3f normal = poses.last().normal();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = VfxDraw.worldBuffers();
        SlashArtVfxClient.renderWorld(pose, normal, event.getCamera(), event.getPartialTick(), buffers);
        BladeTrailClient.renderWorld(pose, normal, camera, buffers);
        VfxParticles.render(pose, normal, event.getCamera(), event.getPartialTick(), buffers);
        VfxDraw.flushWorld();
    }
}
