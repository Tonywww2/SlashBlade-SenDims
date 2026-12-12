package com.tonywww.slashblade_sendims.mixin.confluence;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.confluence.BladeBeamGlow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Confluence 剑形射弹按物品外观绘制时，画的是拔刀剑（汇流系列的剑形光束）就交给 BladeBeamGlow 画成发光的；
 * 其他物品照原样画。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.client.renderer.entity.projectile.sword.SwordProjectileRenderer", remap = false)
public abstract class SwordProjectileGlowMixin {
    @Redirect(
            method = "renderItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;m_269128_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"),
            remap = false
    )
    private void sendims$glowingBlade(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context, int light, int overlay,
                                      PoseStack pose, MultiBufferSource buffers, Level level, int seed) {
        if (!BladeBeamGlow.render(renderer, stack, context, overlay, pose, buffers, level, seed)) {
            renderer.renderStatic(stack, context, light, overlay, pose, buffers, level, seed);
        }
    }
}
