package com.tonywww.slashblade_sendims.compat.thermal;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = "slashblade_sendims", value = Dist.CLIENT)
public final class CombTooltips {
    private static final ResourceLocation SIEVE = ResourceLocation.fromNamespaceAndPath("thermal", "machine_output_augment");
    private static final ResourceLocation MACHINE = ResourceLocation.fromNamespaceAndPath("thermal", "machine_centrifuge");

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (SIEVE.equals(id) || MACHINE.equals(id)) {
            event.getToolTip().add(Component.translatable("tooltip.slashblade_sendims.comb_sieve",
                    Component.translatable("block.thermal.machine_centrifuge"),
                    Component.translatable("item.thermal.machine_output_augment")).withStyle(ChatFormatting.GOLD));
        }
    }
}
