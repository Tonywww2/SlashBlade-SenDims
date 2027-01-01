package com.tonywww.slashblade_sendims.mixin.tetra;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.tetra.RackVisual;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.blocks.rack.RackTESR;
import se.mickelus.tetra.blocks.rack.RackTile;

@Mixin(value = RackTESR.class, remap = false)
abstract class RackTESRMixin {
    @Inject(method = "render(Lse/mickelus/tetra/blocks/rack/RackTile;F"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sdbf$skipInstancedRack(RackTile rack, float tick, PoseStack pose, MultiBufferSource buffers,
                                        int light, int overlay, CallbackInfo ci) {
        if (RenderSystem.isOnRenderThread() && rack.hasLevel() && SdbfVisuals.draws(rack)
                && RackVisual.showsAll(rack, overlay)) {
            ci.cancel();
        }
    }

    // Only change the renderer's local result. Tetra keeps the physical slot index and the entire
    // renderItemStack path for the other slot, even if both stacks have identical contents.
    @Redirect(method = "lambda$render$0(Lse/mickelus/tetra/blocks/rack/RackTile;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "IILnet/minecraftforge/items/IItemHandler;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/items/IItemHandler;getStackInSlot(I)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack sdbf$rackSlot(IItemHandler handler, int index, RackTile rack, PoseStack pose,
                                    MultiBufferSource buffers, int light, int overlay, IItemHandler inventory) {
        var stack = handler.getStackInSlot(index);
        if (RenderSystem.isOnRenderThread() && rack.hasLevel() && SdbfVisuals.draws(rack)
                && RackVisual.shows(rack, handler, index, stack)) {
            return ItemStack.EMPTY;
        }
        return stack;
    }
}
