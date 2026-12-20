package com.tonywww.slashblade_sendims.client.guide;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.guide.GuideNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * 客户端判断的触发器（现在只有 screen_open）：服务端把这个玩家还能触发的教程发过来，
 * 打开对应界面时请服务端开始。只在打开界面时检查一次，平时没有开销。
 * <pre>
 * "trigger": {"type": "screen_open", "screen": "tetra:workbench", "has_item": "#slashbladetetra:replacement"}
 * </pre>
 * 可选 has_item（背包里有）或 holding（主手或副手拿着）。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class GuideTriggers {
    private GuideTriggers() {
    }

    private record Trigger(ResourceLocation id, String screen, Predicate<ItemStack> hasItem, Predicate<ItemStack> holding) {
    }

    private static final List<Trigger> TRIGGERS = new ArrayList<>();

    public static void onSync(List<ResourceLocation> ids, List<String> triggers) {
        TRIGGERS.clear();
        for (int i = 0; i < ids.size(); i++) {
            try {
                JsonObject o = JsonParser.parseString(triggers.get(i)).getAsJsonObject();
                String has = GsonHelper.getAsString(o, "has_item", ""), hold = GsonHelper.getAsString(o, "holding", "");
                TRIGGERS.add(new Trigger(ids.get(i), GsonHelper.getAsString(o, "screen", "*"),
                        has.isEmpty() ? null : GuideConditions.item(has), hold.isEmpty() ? null : GuideConditions.item(hold)));
            } catch (RuntimeException e) {
                SenDims.LOGGER.warn("[sdbf guide] bad trigger for {}: {}", ids.get(i), e.getMessage());
            }
        }
    }

    static void clear() {
        TRIGGERS.clear();
    }

    @SubscribeEvent
    public static void screenOpened(ScreenEvent.Init.Post event) {
        if (TRIGGERS.isEmpty() || GuideRuntime.active() || com.tonywww.slashblade_sendims.tutorial.AutoClient.isDebugPaused()) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        for (int i = 0; i < TRIGGERS.size(); i++) {
            Trigger t = TRIGGERS.get(i);
            if (!GuideConditions.screenMatches(event.getScreen(), t.screen)) continue;
            if (t.holding != null && !t.holding.test(player.getMainHandItem()) && !t.holding.test(player.getOffhandItem())) continue;
            if (t.hasItem != null && !hasItem(player.getInventory(), t.hasItem)) continue;
            // 请求一次就从本地列表拿掉；服务端开始后会重新同步列表
            TRIGGERS.remove(i);
            GuideNetwork.sendToServer(new GuideNetwork.Request(t.id));
            return;
        }
    }

    private static boolean hasItem(net.minecraft.world.entity.player.Inventory inv, Predicate<ItemStack> test) {
        for (int i = 0; i < inv.getContainerSize(); i++) if (test.test(inv.getItem(i))) return true;
        return false;
    }
}
