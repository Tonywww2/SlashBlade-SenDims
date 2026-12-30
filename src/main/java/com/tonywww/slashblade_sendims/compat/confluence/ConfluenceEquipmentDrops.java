package com.tonywww.slashblade_sendims.compat.confluence;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class ConfluenceEquipmentDrops {
    private static final TagKey<Item> REMOVED = ItemTags.create(new ResourceLocation("sdbf", "disabled_confluence_drops"));

    private ConfluenceEquipmentDrops() {}

    // 女皇的白天奖励由实体直接生成。万圣节武器则在汇流的 LOW 监听器中追加，均绕过战利品表。
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void filter(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player || event.getDrops().isEmpty()) return;
        event.getDrops().removeIf(drop -> drop.getItem().is(REMOVED));
    }
}
