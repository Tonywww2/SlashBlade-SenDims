package com.tonywww.slashblade_sendims.mixin.shadow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.performance.DistantShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "de.maxhenkel.easyvillagers.blocks.tileentity.render.TraderRenderer", remap = false)
abstract class TraderShadowMixin {
    // The renderer has already checked occupancy and applied the facing and 0.45 scale.
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = "renderTraderBase", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/renderer/entity/VillagerRenderer;render(Lnet/minecraft/world/entity/Mob;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private static void sdbf$villager(VillagerRenderer renderer, Mob villager, float yaw, float tick,
                                      PoseStack pose, MultiBufferSource buffers, int light,
                                      VillagerRenderer caller, @Coerce BlockEntity trader, float frame,
                                      PoseStack outerPose, MultiBufferSource outerBuffers, int outerLight, int overlay) {
        if (DistantShadow.use(trader) && !villager.isBaby() && !villager.isInvisible()) {
            DistantShadow.trader(pose, buffers, light);
        } else {
            ((MobRenderer) renderer).render(villager, yaw, tick, pose, buffers, light);
        }
    }
}
