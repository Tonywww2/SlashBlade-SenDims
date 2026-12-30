package com.tonywww.slashblade_sendims.utils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.TierSortingRegistry;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * 工具和方块共用的挖掘等级，用于物品说明和 Jade。
 * 按 Forge 的等级排序表判定：从高到低找第一个标签里有这个方块的档；都没有时，排序表里最低一档（木）就够。
 * 档名和数字见《挖掘等级重设计》第 2 节；表里没有的档（其他模组注册、标签里没有方块的）显示注册名。
 */
public final class MiningLevels {
    private record Level(String key, int number, ChatFormatting color) {
    }

    private static final Map<ResourceLocation, Level> LEVELS = Map.of(
            new ResourceLocation("minecraft", "wood"), new Level("wood", 1, ChatFormatting.GOLD),
            new ResourceLocation("minecraft", "gold"), new Level("gold", 2, ChatFormatting.YELLOW),
            new ResourceLocation("minecraft", "stone"), new Level("stone", 3, ChatFormatting.GRAY),
            new ResourceLocation("minecraft", "iron"), new Level("iron", 4, ChatFormatting.WHITE),
            new ResourceLocation("minecraft", "diamond"), new Level("diamond", 5, ChatFormatting.AQUA),
            new ResourceLocation("minecraft", "netherite"), new Level("netherite", 6, ChatFormatting.DARK_PURPLE),
            new ResourceLocation("tetra", "maxed_forge_hammer"), new Level("maxed_forge_hammer", 7, ChatFormatting.LIGHT_PURPLE),
            new ResourceLocation("sdbf", "chlorophyte"), new Level("chlorophyte", 8, ChatFormatting.GREEN),
            new ResourceLocation("sdbf", "jungle"), new Level("jungle", 9, ChatFormatting.DARK_GREEN),
            new ResourceLocation("sdbf", "luminite"), new Level("luminite", 10, ChatFormatting.DARK_AQUA));

    private MiningLevels() {
    }

    /** 「挖掘等级：钻石（5）」；不需要正确工具的方块返回 null。 */
    @Nullable
    public static Component describe(BlockState state) {
        if (!state.requiresCorrectToolForDrops()) return null;
        return describe(requiredTier(state));
    }

    /** Modded tiers can sit between two of the pack's named levels. Never round up. */
    public static Tier toolTier(Tier tier) {
        ResourceLocation name = TierSortingRegistry.getName(tier);
        if (name == null) {
            // Forge's unregistered tier fallback checks only the three vanilla harvest tags.
            int level = tier.getLevel();
            return level >= 3 ? Tiers.DIAMOND : level == 2 ? Tiers.IRON : level == 1 ? Tiers.STONE : Tiers.WOOD;
        }
        if (LEVELS.containsKey(name)) return tier;
        List<Tier> sorted = TierSortingRegistry.getSortedTiers();
        for (int i = sorted.indexOf(tier) - 1; i >= 0; i--) {
            Tier candidate = sorted.get(i);
            ResourceLocation id = TierSortingRegistry.getName(candidate);
            if (id != null && LEVELS.containsKey(id)) return candidate;
        }
        return tier;
    }

    @Nullable
    public static Component describe(@Nullable Tier tier) {
        if (tier == null) return null;
        ResourceLocation name = TierSortingRegistry.getName(tier);
        Level level = name == null ? null : LEVELS.get(name);
        Component value;
        if (level != null) {
            value = Component.translatable("tooltip.slashblade_sendims.mining_level.value",
                    Component.translatable("tier.slashblade_sendims." + level.key()), level.number()).withStyle(level.color());
        } else {
            value = Component.literal(name == null ? String.valueOf(tier) : name.toString()).withStyle(ChatFormatting.WHITE);
        }
        return Component.translatable("tooltip.slashblade_sendims.mining_level", value).withStyle(ChatFormatting.GRAY);
    }

    @Nullable
    public static Tier requiredTier(BlockState state) {
        List<Tier> sorted = TierSortingRegistry.getSortedTiers();
        for (int i = sorted.size() - 1; i >= 0; i--) {
            TagKey<Block> tag = sorted.get(i).getTag();
            if (tag != null && state.is(tag)) return sorted.get(i);
        }
        return sorted.isEmpty() ? null : sorted.get(0);
    }
}
