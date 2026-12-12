package com.tonywww.slashblade_sendims.client.confluence;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 不画 Confluence 的魔力条（界面层 mana_hud）。主包移除了魔力武器和魔力水晶，魔力条没有用处；
 * Confluence 的配置里没有关闭它的选项。按名称判断，不依赖 Confluence。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class ConfluenceHudFilter {
    private ConfluenceHudFilter() {
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        ResourceLocation id = event.getOverlay().id();
        if (!"mana_hud".equals(id.getPath())) return;
        String namespace = id.getNamespace();
        if ("confluence".equals(namespace) || "portlib".equals(namespace)) {
            event.setCanceled(true);
        }
    }
}
