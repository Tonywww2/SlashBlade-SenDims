package com.tonywww.slashblade_sendims.compat.confluence;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RemovedHealingPotions {
    private RemovedHealingPotions() {}

    // Eggnog and restoration potions also inherit HealingPotionItem.
    public static boolean matches(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals("confluence") && switch (id.getPath()) {
            case "lesser_healing_potion", "healing_potion", "greater_healing_potion", "super_healing_potion" -> true;
            default -> false;
        };
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hide(BuildCreativeModeTabContentsEvent event) {
        var entries = event.getEntries().iterator();
        while (entries.hasNext()) {
            if (matches(entries.next().getKey())) entries.remove();
        }
    }
}
