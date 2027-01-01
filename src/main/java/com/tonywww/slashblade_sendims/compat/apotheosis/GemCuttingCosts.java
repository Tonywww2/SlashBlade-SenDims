package com.tonywww.slashblade_sendims.compat.apotheosis;

import com.tonywww.slashblade_sendims.SBSDValues;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.GemInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The material belongs to the output tier. Never cache a rarity across datapack reloads. */
public final class GemCuttingCosts {
    private GemCuttingCosts() {}

    private static Item requiredItem(LootRarity input) {
        return input.next().getMaterial();
    }

    public static ItemStack material(LootRarity input) {
        return new ItemStack(requiredItem(input), SBSDValues.GEM_UPGRADE_COST);
    }

    public static boolean accepts(GemInstance input, ItemStack material) {
        return input.isValidUnsocketed() && !input.isMaxRarity()
                && material.is(requiredItem(input.rarity().get()));
    }
}
