package com.tonywww.slashblade_sendims.client.compat;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.yiran.extraholopage.api.MaterialManager;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/** 全息球材料页的「过滤」增加阶段一到阶段五。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MaterialStageFilters {
    private static final List<TagKey<Item>> STAGES = IntStream.rangeClosed(1, 5).mapToObj(stage ->
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("sdbf", "tetra_material/filter_stage_" + stage))).toList();

    private MaterialStageFilters() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("extraholopage")) event.enqueueWork(MaterialStageFilters::register);
    }

    private static void register() {
        for (int i = 0; i < STAGES.size(); i++) {
            int stage = i;
            MaterialManager.INSTANCE.registerFilter(
                    data -> earliest(data.material.getApplicableItemStacks()) == stage,
                    "info.kubejs.tetra_material.stage_" + (stage + 1), 1);
        }
    }

    /** 一种材料可以对应多种物品，例如橡木包含全部木板，按其中最早的阶段算。 */
    private static int earliest(ItemStack[] items) {
        for (int i = 0; i < STAGES.size(); i++) {
            var tag = STAGES.get(i);
            if (Arrays.stream(items).anyMatch(item -> item.is(tag))) return i;
        }
        return -1;
    }
}
