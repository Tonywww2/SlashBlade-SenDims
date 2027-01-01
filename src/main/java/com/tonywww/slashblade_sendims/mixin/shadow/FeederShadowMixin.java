package com.tonywww.slashblade_sendims.mixin.shadow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.productivebees.BeeVisual;
import com.tonywww.slashblade_sendims.client.performance.DistantShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "cy.jdkdigital.productivebees.client.render.block.FeederBlockEntityRenderer", remap = false)
public abstract class FeederShadowMixin {
    @Inject(method = "render(Lcy/jdkdigital/productivebees/common/block/entity/FeederBlockEntity;F"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sendims$drawFeeder(@Coerce BlockEntity tile, float partialTick, PoseStack pose,
                                    MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (SdbfVisuals.draws(tile) && BeeVisual.replaces(tile)) ci.cancel();
    }

    // Keep the slab, its coverings and all item transforms. Only the expensive DE crystal gets a proxy.
    @Redirect(method = "lambda$render$0", require = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderStatic(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"))
    private static void sdbf$crystal(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context,
                                     int light, int overlay, PoseStack pose, MultiBufferSource buffers, Level level, int seed,
                                     PoseStack outerPose, SlabType slab, int outerLight, int outerOverlay,
                                     MultiBufferSource outerBuffers, @Coerce BlockEntity tile, IItemHandler inventory) {
        if (DistantShadow.use(tile)) {
            var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key != null && key.getNamespace().equals("draconicevolution") && switch (key.getPath()) {
                case "chaos_shard", "large_chaos_frag", "medium_chaos_frag", "small_chaos_frag" -> true;
                default -> false;
            }) {
                DistantShadow.shard(pose, buffers, light);
                return;
            }
        }
        renderer.renderStatic(stack, context, light, overlay, pose, buffers, level, seed);
    }
}
