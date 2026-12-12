package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.registry.SlashBladeItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class BladeCraftingEvents {
    private static final String CRAFTER = "Crafter";

    private BladeCraftingEvents() {}

    @SubscribeEvent
    public static void onCraftBlade(PlayerEvent.ItemCraftedEvent event) {
        ItemStack blade = event.getCrafting();
        if (!(event.getEntity() instanceof ServerPlayer player) || !(blade.getItem() instanceof ItemSlashBlade)) {
            return;
        }
        blade.getOrCreateTag().putString(CRAFTER, player.getName().getString());
        if (!blade.is(SlashBladeItems.SLASHBLADE_WHITE.get())) {
            return;
        }

        var ingredients = event.getInventory();
        boolean usesIron = false;
        boolean usesProudSoul = false;
        for (int slot = 0; slot < ingredients.getContainerSize(); slot++) {
            ItemStack material = ingredients.getItem(slot);
            usesIron |= material.is(Tags.Items.INGOTS_IRON);
            usesProudSoul |= material.is(SlashBladeItems.PROUDSOUL_INGOT.get());
        }
        if (usesProudSoul) {
            var enchantments = EnchantmentHelper.getEnchantments(blade);
            enchantments.merge(Enchantments.UNBREAKING, 3, Math::max);
            EnchantmentHelper.setEnchantments(enchantments, blade);
        }
        if (usesIron) {
            blade.hurt((int) (blade.getMaxDamage() * 0.33F), player.getRandom(), player);
        }
    }

    @SubscribeEvent
    public static void addCrafterTooltip(ItemTooltipEvent event) {
        ItemStack blade = event.getItemStack();
        if (blade.getItem() instanceof ItemSlashBlade && blade.getTag() != null) {
            String crafter = blade.getTag().getString(CRAFTER);
            if (!crafter.isEmpty()) {
                event.getToolTip().add(Component.translatable("tooltip.slashblade_sendims.crafter", crafter)
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
