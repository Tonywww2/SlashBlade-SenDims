package com.tonywww.slashblade_sendims.compat.thermal;

import com.tonywww.slashblade_sendims.registeries.SBSDItems;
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
        if (MACHINE.equals(id)) {
            event.getToolTip().add(Component.translatable("tooltip.slashblade_sendims.comb_processing",
                    SBSDItems.HEATED_COMB_AUGMENT.get().getDescription()).withStyle(ChatFormatting.GOLD));
        } else if (event.getItemStack().is(SBSDItems.HEATED_COMB_AUGMENT.get())) {
            event.getToolTip().add(Component.translatable("tooltip.slashblade_sendims.heated_comb_augment",
                    Component.translatable("block.thermal.machine_centrifuge")).withStyle(ChatFormatting.GOLD));
        } else if (SIEVE.equals(id)) {
            event.getToolTip().add(Component.translatable("tooltip.slashblade_sendims.comb_sieve",
                    SBSDItems.HEATED_COMB_AUGMENT.get().getDescription()).withStyle(ChatFormatting.GRAY));
        }
    }
}
