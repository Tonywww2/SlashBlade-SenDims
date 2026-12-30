package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.mojang.datafixers.util.Either;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.utils.SlashBladeUtil;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 接管拔刀剑的提示框：刀名下面换成卡片，不认得的行留在卡片下面。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BladeTooltips {
    /** 同一把刀隔多少毫秒重新排版一次。 */
    private static final long FRESH = 250;

    /** 上一次的结果；elements 为空表示保留原来的提示框。 */
    private record Result(ItemStack stack, int size, boolean detail, long time,
                          @Nullable List<Either<FormattedText, TooltipComponent>> elements) {}

    private static final Set<String> FAILED = new HashSet<>();
    @Nullable private static Result last;

    private BladeTooltips() {}

    @SubscribeEvent
    public static void onFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(BladeCard.class, card -> card);
    }

    /** 汇流在最低优先级给名字加词缀；等模组都加载完再注册，才能排在它后面。 */
    @SubscribeEvent
    public static void onLoaded(FMLLoadCompleteEvent event) {
        event.enqueueWork(() -> MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false,
                RenderTooltipEvent.GatherComponents.class, BladeTooltips::onGather));
    }

    private static void onGather(RenderTooltipEvent.GatherComponents event) {
        ItemStack stack = event.getItemStack();
        List<Either<FormattedText, TooltipComponent>> elements = event.getTooltipElements();
        if (elements.isEmpty() || !(stack.getItem() instanceof ItemSlashBlade)) return;
        boolean detail = Screen.hasShiftDown();
        long now = Util.getMillis();
        if (last == null || last.stack != stack || last.size != elements.size() || last.detail != detail
                || now - last.time > FRESH) {
            last = new Result(stack, elements.size(), detail, now,
                    build(stack, elements, detail, event.getScreenWidth()));
        }
        if (last.elements == null) return;
        elements.clear();
        elements.addAll(last.elements);
    }

    @Nullable
    private static List<Either<FormattedText, TooltipComponent>> build(ItemStack stack,
            List<Either<FormattedText, TooltipComponent>> elements, boolean detail, int screen) {
        try {
            TooltipFlag flag = Minecraft.getInstance().options.advancedItemTooltips
                    ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL;
            ISlashBladeState state = SlashBladeUtil.getState(stack);
            BladeLines lines = new BladeLines(stack, id(state), flag, elements);
            if (lines.isEmpty()) return null;
            BladeInfo info = new BladeInfo(stack, state, lines, flag);
            Either<FormattedText, TooltipComponent> title = title(info, elements.get(0));
            float least = title.map(Draw::width, component -> 0F);
            for (Either<FormattedText, TooltipComponent> line : lines.rest) {
                least = Math.max(least, Math.min(300, line.map(Draw::width, component -> 0F)));
            }
            List<Either<FormattedText, TooltipComponent>> result = new ArrayList<>(List.of(title,
                    Either.right(detail ? BladeCard.detail(info, least, screen - 24) : BladeCard.brief(info, least))));
            result.addAll(lines.rest);
            return result;
        } catch (RuntimeException exception) {
            if (FAILED.add(stack.getDescriptionId())) {
                SenDims.LOGGER.error("拔刀剑提示框排版失败，保留原来的写法：{}", stack.getDescriptionId(), exception);
            }
            return null;
        }
    }

    /** 整合包脚本在末尾写的编号。 */
    private static String id(ISlashBladeState state) {
        String key = state.getTranslationKey();
        return key.startsWith("item.") ? key.substring(5).replaceFirst("\\.", ":") : "";
    }

    /** 刀名按妖、印、封或稀有度上色，前面的汇流词缀按好坏上色；别的模组改写过的名字不动。 */
    private static Either<FormattedText, TooltipComponent> title(BladeInfo info,
                                                                 Either<FormattedText, TooltipComponent> first) {
        ItemStack stack = info.stack;
        String shown = first.map(FormattedText::getString, component -> ""), name = stack.getHoverName().getString();
        MutableComponent title = Component.empty().append(stack.getHoverName()).withStyle(style ->
                style.withColor(info.nameColor()).withItalic(stack.hasCustomHoverName()));
        if (shown.equals(name)) return Either.left(title);
        if (info.prefix == null) return first;
        Component prefix = Component.empty()
                .append(Text.colored(info.prefix.name(), info.prefix.good() ? Draw.GOOD : Draw.BAD))
                .append(Component.translatable("confluence.prefix_separator"));
        return shown.equals(prefix.getString() + name)
                ? Either.left(Component.empty().append(prefix).append(title)) : first;
    }
}
