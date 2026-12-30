package com.tonywww.slashblade_sendims.client.astralgem;

import com.mojang.datafixers.util.Either;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.slashblade_sendims.astralgem.AstralGems;
import com.tonywww.slashblade_sendims.astralgem.GemData;
import com.tonywww.slashblade_sendims.astralgem.GemInteractions;
import com.tonywww.slashblade_sendims.astralgem.GemInteractions.Action;
import com.tonywww.slashblade_sendims.astralgem.GemInteractions.Plan;
import com.tonywww.slashblade_sendims.astralgem.GemProcessing;
import com.tonywww.slashblade_sendims.astralgem.GemRule;
import com.tonywww.slashblade_sendims.astralgem.GemRules;
import com.tonywww.slashblade_sendims.client.astralgem.GemDraw.Seg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 星界宝石的客户端入口：物品贴图、提示框、容器高亮与光标提示。 */
public final class GemClient {
    private GemClient() {}

    public static void init(IEventBus bus) {
        bus.addListener(GemClient::onFactories);
        bus.addListener(GemClient::onSetup);
        MinecraftForge.EVENT_BUS.register(GemClient.class);
    }

    private static void onFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(GemTooltip.class, card -> card);
    }

    private static void onSetup(FMLClientSetupEvent event) {
        ResourceLocation property = new ResourceLocation("sdbf_astral", "prototype");
        event.enqueueWork(() -> ItemProperties.register(AstralGems.filler(), property,
                (stack, level, entity, seed) -> prototype(stack)));
    }

    /** 填充物按宝石编号换贴图。 */
    private static float prototype(ItemStack stack) {
        CompoundTag tag = GemData.tag(stack);
        List<GemRule> rules = tag == null ? null : GemRules.BY_ITEM.get(tag.getString("source_item"));
        return rules == null ? 0 : rules.get(0).number / 100F;
    }

    @SubscribeEvent
    public static void onTooltip(RenderTooltipEvent.GatherComponents event) {
        if (event.getItemStack().isEmpty() || event.getTooltipElements().isEmpty()) return;
        GemTooltip card = GemCards.of(event.getItemStack());
        if (card != null) event.getTooltipElements().add(1, Either.right(card));
    }

    @SubscribeEvent
    public static void onBackground(ContainerScreenEvent.Render.Background event) {
        GemLive.tint(event.getGuiGraphics(), event.getContainerScreen());
    }

    @SubscribeEvent
    public static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        GemLive.outline(event.getGuiGraphics(), event.getContainerScreen());
    }

    /** 拿着东西指向另一样时，在光标旁写出右键会发生什么。 */
    @SubscribeEvent
    public static void onScreen(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        ItemStack held = screen.getMenu().getCarried();
        Slot slot = screen.getSlotUnderMouse();
        Plan plan = held.isEmpty() || slot == null ? null
                : GemInteractions.plan(held, slot, Minecraft.getInstance().player);
        if (plan == null) return;
        boolean ready = plan.error() == null;
        List<List<Seg>> lines = ready ? hint(plan) : List.of(List.of(new Seg(plan.error().getString(), GemDraw.BAD)));
        GemDraw draw = new GemDraw(event.getGuiGraphics(), RenderType.gui());
        float width = 0, x = event.getMouseX() + 18, y = event.getMouseY() - 5;
        for (List<Seg> line : lines) width = Math.max(width, GemDraw.width(line));
        float right = x + width + 4, bottom = y + lines.size() * 10 + 2;
        draw.g.pose().pushPose();
        draw.g.pose().translate(0, 0, 400);
        draw.box(x - 4, y - 4, right, bottom, 0x08080A, 0.94F);
        draw.frame(x - 4, y - 4, right, bottom, ready ? GemDraw.GOOD : GemDraw.BAD, 1);
        for (int i = 0; i < lines.size(); i++) draw.text(lines.get(i), x, y + i * 10);
        draw.g.flush();
        draw.g.pose().popPose();
    }

    private static List<List<Seg>> hint(Plan plan) {
        List<Seg> first = new ArrayList<>(List.of(new Seg(GemText.get("hint", "click") + "　", GemDraw.GOOD)));
        if (plan.action() != Action.ENHANCE) {
            first.add(new Seg(GemText.get("hint", plan.action().name().toLowerCase(Locale.ROOT)), GemDraw.TEXT));
            return List.of(first);
        }
        GemData gem = GemData.read(plan.gem());
        GemProcessing.Enhancer enhancer = GemProcessing.ENHANCERS.get(AstralGems.id(plan.tool()));
        Stat stat = enhancer.stat();
        String effect = stat == null ? GemText.get("hint", "cleanse")
                : GemText.name(stat) + " " + GemText.stat(gem.effective(stat)) + " → "
                + GemText.stat(GemProcessing.enhance(gem, enhancer).effective(stat));
        first.addAll(GemText.say(effect));
        return List.of(first, GemText.say(GemText.card("enhanced") + " " + GemRow.enhanced(gem) + " → "
                + (gem.enhanced + 1) + "/" + GemProcessing.maxEnhancements));
    }
}
