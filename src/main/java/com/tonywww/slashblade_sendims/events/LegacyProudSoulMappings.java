package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;

import java.util.Set;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class LegacyProudSoulMappings {
    private static final String LEGACY_NAMESPACE = "slashblade_useful_addon";
    private static final Set<String> MOVED_BLOCKS = Set.of(
            "proud_soul_log", "proud_soul_leaves", "proud_soul_sampling", "proud_soul_ore", "deep_proud_soul_ore"
    );

    private LegacyProudSoulMappings() {}

    @SubscribeEvent
    public static void remapBlocksAndItems(MissingMappingsEvent event) {
        remap(event, Registries.BLOCK, ForgeRegistries.BLOCKS);
        remap(event, Registries.ITEM, ForgeRegistries.ITEMS);
    }

    private static <T> void remap(MissingMappingsEvent event, ResourceKey<Registry<T>> key, IForgeRegistry<T> registry) {
        for (var mapping : event.getMappings(key, LEGACY_NAMESPACE)) {
            String path = mapping.getKey().getPath();
            if (MOVED_BLOCKS.contains(path)) {
                mapping.remap(registry.getValue(SenDims.prefix(path)));
            }
        }
    }
}
