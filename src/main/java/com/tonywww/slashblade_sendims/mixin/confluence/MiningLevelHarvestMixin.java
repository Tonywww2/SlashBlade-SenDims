package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.utils.MiningLevels;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.TieredItem;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.event.game.entity.PlayerEvents", remap = false)
public abstract class MiningLevelHarvestMixin {
    // The stack has already been checked by Forge. Keep that result, including any denial,
    // instead of applying Confluence's unrelated digging-power scale to the same blocks.
    @Inject(method = "harvestCheck", at = @At("HEAD"), cancellable = true)
    private static void sendims$usePackTiers(PlayerEvent.HarvestCheck event, CallbackInfo ci) {
        var state = event.getTargetBlock();
        var stack = event.getEntity().getMainHandItem();
        if (!state.requiresCorrectToolForDrops() || !stack.is(ItemTags.PICKAXES)) return;

        // An unsorted tier can pass Forge's legacy test even above its displayed level.
        // Do not remove another restriction in that case.
        if (stack.getItem() instanceof TieredItem tool && !TierSortingRegistry.isTierSorted(tool.getTier())
                && !TierSortingRegistry.isCorrectTierForDrops(MiningLevels.toolTier(tool.getTier()), state)) return;
        ci.cancel();
    }
}
