package com.tonywww.slashblade_sendims.client;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.utils.MiningLevels;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.tetra.TetraToolActions;
import se.mickelus.tetra.items.modular.ItemModularHandheld;
import se.mickelus.tetra.util.TierHelper;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class MiningLevelTooltip {
    // These tools override the harvest check instead of using their construction tier.
    private static final Set<ResourceLocation> STACK_TOOLS = Set.of(
            new ResourceLocation("nuclearcraft", "qnp"),
            new ResourceLocation("draconicevolution", "draconic_staff"),
            new ResourceLocation("draconicevolution", "chaotic_staff"),
            new ResourceLocation("pneumaticcraft", "jackhammer"),
            new ResourceLocation("twilightforest", "block_and_chain"));

    private MiningLevelTooltip() {
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        if (stack.getItem() instanceof ItemModularHandheld tool) {
            addModularLevels(stack, tool, event.getToolTip());
            return;
        }
        Component line = stack.getItem() instanceof BlockItem block
                ? MiningLevels.describe(block.getBlock().defaultBlockState())
                : MiningLevels.describe(toolTier(stack));
        if (line != null) event.getToolTip().add(line);
    }

    @Nullable
    private static Tier toolTier(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id != null && STACK_TOOLS.contains(id)) return probePickaxe(stack);
        if (stack.getItem() instanceof DiggerItem tool) return MiningLevels.toolTier(tool.getTier());

        boolean pickaxe = stack.canPerformAction(ToolActions.PICKAXE_DIG) || stack.is(ItemTags.PICKAXES);
        if (stack.getItem() instanceof TieredItem tool && (pickaxe || stack.canPerformAction(ToolActions.AXE_DIG)
                || stack.canPerformAction(ToolActions.SHOVEL_DIG) || stack.canPerformAction(ToolActions.HOE_DIG))) {
            return MiningLevels.toolTier(tool.getTier());
        }
        return pickaxe ? probePickaxe(stack) : null;
    }

    /** Check the installed bit / active tool against actual tagged blocks, never the item's mining speed. */
    @Nullable
    private static Tier probePickaxe(ItemStack stack) {
        List<Tier> sorted = TierSortingRegistry.getSortedTiers();
        for (int i = sorted.size() - 1; i >= 0; i--) {
            Tier tier = sorted.get(i);
            if (tier.getTag() == null) continue;
            var blocks = ForgeRegistries.BLOCKS.tags().getTag(tier.getTag());
            for (var block : blocks) {
                var state = block.defaultBlockState();
                if (!state.requiresCorrectToolForDrops() || !state.is(BlockTags.MINEABLE_WITH_PICKAXE)) continue;
                if (MiningLevels.requiredTier(state) != tier) continue;
                if (stack.isCorrectToolForDrops(state)) return MiningLevels.toolTier(tier);
                break;
            }
        }
        return stack.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()) ? Tiers.WOOD : null;
    }

    private static void addModularLevels(ItemStack stack, ItemModularHandheld tool, List<Component> lines) {
        if (TierHelper.tiers.isEmpty()) return;
        // Same effective action and tier conversion as ItemModularHandheld.isCorrectToolForDrops.
        var levels = new LinkedHashMap<ToolAction, Tier>();
        for (ToolAction action : tool.getToolActions(stack)) {
            if (action != ToolActions.PICKAXE_DIG && action != ToolActions.AXE_DIG
                    && action != ToolActions.SHOVEL_DIG && action != ToolActions.HOE_DIG
                    && action != TetraToolActions.hammer) continue;
            Tier tier = TierHelper.getTier(tool.getHarvestTier(stack, action));
            if (tier != null) levels.put(action, MiningLevels.toolTier(tier));
        }
        if (levels.isEmpty()) return;
        Tier first = levels.values().iterator().next();
        if (levels.values().stream().allMatch(first::equals)) {
            lines.add(MiningLevels.describe(first));
            return;
        }
        // Do not let a high axe or hammer head advertise a lower pickaxe head as the same tier.
        levels.forEach((action, tier) -> lines.add(Component.translatable("tetra.tool." + action.name())
                .withStyle(ChatFormatting.GRAY).append(" · ").append(MiningLevels.describe(tier))));
    }
}
