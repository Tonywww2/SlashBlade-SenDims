package com.tonywww.slashblade_sendims.client.confluence;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.SenDims;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import mods.flammpfeil.slashblade.event.client.RenderOverrideEvent;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 汇流系列的剑形光束发光（Confluence 的剑形射弹画的是拔刀剑时，由 SwordProjectileGlowMixin 调用）：
 * 本体按全亮画，不受环境光影响；再把同一把刀放大 12%，用拔刀剑刀身发光部件的加亮混合画一遍，形成光晕。
 * Confluence 自己的射弹画的不是拔刀剑，不受影响。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class BladeBeamGlow {
    private static final float HALO_SCALE = 1.12F;
    /** 正在画光晕那一遍（只在渲染线程上用）。 */
    private static boolean haloPass;

    private BladeBeamGlow() {
    }

    /** 画完返回 true；不是拔刀剑时返回 false，由调用方照原样画。 */
    public static boolean render(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context, int overlay,
                                 PoseStack pose, MultiBufferSource buffers, Level level, int seed) {
        if (!(stack.getItem() instanceof ItemSlashBlade)) return false;
        renderer.renderStatic(stack, context, LightTexture.FULL_BRIGHT, overlay, pose, buffers, level, seed);
        pose.pushPose();
        haloPass = true;
        try {
            pose.scale(HALO_SCALE, HALO_SCALE, HALO_SCALE);
            renderer.renderStatic(stack, context, LightTexture.FULL_BRIGHT, overlay, pose, buffers, level, seed);
        } finally {
            haloPass = false;
            pose.popPose();
        }
        return true;
    }

    @SubscribeEvent
    public static void onRenderOverride(RenderOverrideEvent event) {
        if (!haloPass) return;
        event.setGetRenderType(BladeRenderState::getSlashBladeBlendLuminous);
        event.setEnableEffect(false);
        event.setPackedLightIn(LightTexture.FULL_BRIGHT);
    }
}
