package com.tonywww.slashblade_sendims.astralgem;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.ItemStackedOnOtherEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** 背包里拿着一样东西右键另一样：加工、强化、制成填充物、镶嵌、拆下。 */
public final class GemInteractions {

    public enum Action { PROCESS, ENHANCE, FILLER, EMBED, EXTRACT }

    /** 这次右键会做什么。error 不为 null 时不能做，内容是原因；reversed 表示宝石在光标上。 */
    public record Plan(Action action, ItemStack tool, ItemStack gem, boolean reversed, Component error) {}

    private GemInteractions() {}

    /** 点击与光标提示共用的判断；与本系统无关时为 null，交给原版处理。 */
    public static Plan plan(ItemStack held, Slot slot, Player player) {
        ItemStack target = slot.getItem();
        if (held.isEmpty() || !slot.isActive()) return null;
        if (target.isEmpty()) {
            GemData gem = held.is(AstralGems.badge()) ? GemData.read(held) : null;
            if (gem == null || !slot.mayPlace(new ItemStack(AstralGems.item(gem.rule.item)))) return null;
            return new Plan(Action.EXTRACT, held, held, false, null);
        }
        if (!slot.allowModification(player)) return null;
        Plan plan = use(held, target, false);
        return plan == null ? use(target, held, true) : plan;
    }

    private static Plan use(ItemStack tool, ItemStack gem, boolean reversed) {
        GemProcessing.Agent agent = GemProcessing.AGENTS.get(AstralGems.id(tool));
        GemProcessing.Enhancer enhancer = GemProcessing.ENHANCERS.get(AstralGems.id(tool));
        boolean processed = GemData.tag(gem) != null, loose = GemRules.BY_ITEM.containsKey(AstralGems.id(gem));
        GemData data = GemData.read(gem);
        Action action;
        Component error = processed && data == null ? error("invalid") : null;
        if (agent != null && loose) {
            int tier = GemRules.BY_ITEM.get(AstralGems.id(gem)).get(0).tier;
            action = Action.PROCESS;
            if (processed) error = error("processed");
            else if (agent.rank() < tier) error = error("tier." + AstralGems.TIERS.get(tier - 1));
        } else if (!processed) {
            return null;
        } else if (enhancer != null) {
            action = Action.ENHANCE;
            if (data == null) return new Plan(action, tool, gem, reversed, error);
            int most = GemProcessing.maxEnhancements;
            if (data.enhanced >= most) error = Component.translatable("hint.sdbf_astral.error.enhanced", most, most);
            else if (enhancer.stat() == null && data.negativeAffixes() == 0) error = error("clean");
        } else if (reversed || !loose) {
            return null;
        } else if (tool.is(Items.PAPER)) {
            action = Action.FILLER;
        } else if (tool.is(AstralGems.badge())) {
            action = Action.EMBED;
            if (GemData.tag(tool) != null) error = error("occupied");
        } else {
            return null;
        }
        return new Plan(action, tool, gem, reversed, error);
    }

    private static Component error(String key) {
        return Component.translatable("hint.sdbf_astral.error." + key);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStacked(ItemStackedOnOtherEvent event) {
        Player player = event.getPlayer();
        SlotAccess cursor = event.getCarriedSlotAccess();
        if (event.getClickAction() != ClickAction.SECONDARY) return;
        Plan plan = plan(cursor.get(), event.getSlot(), player);
        if (plan == null) return;
        event.setCanceled(true);
        boolean client = player.level().isClientSide;
        if (client && plan.error == null) player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.2F);
        else if (client) player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F, 0.7F);
        // 创造模式物品栏只在客户端处理点击，再把改动的格子发给服务端；其余界面由服务端处理。
        boolean creative = player.containerMenu != player.inventoryMenu && player.containerMenu.containerId == 0;
        if (plan.error == null && (!client || creative)) apply(plan, cursor, event.getSlot(), player);
    }

    private static void apply(Plan plan, SlotAccess cursor, Slot slot, Player player) {
        ItemStack tool = plan.tool, gem = plan.gem;
        if (plan.action == Action.EXTRACT) {
            GemData data = GemData.read(tool);
            cursor.set(GemProcessing.emptied(tool));
            slot.setByPlayer(GemProcessing.write(new ItemStack(AstralGems.item(data.rule.item)), data.payload));
            return;
        }
        GemData data = GemData.read(gem);
        String id = AstralGems.id(tool);
        ItemStack output = switch (plan.action) {
            case PROCESS -> GemProcessing.process(gem, GemProcessing.AGENTS.get(id), player.getLuck(),
                    player.getRandom());
            case ENHANCE -> GemProcessing.write(gem, GemProcessing.enhance(data, GemProcessing.ENHANCERS.get(id)));
            case FILLER -> GemProcessing.write(new ItemStack(AstralGems.filler()), data.payload);
            default -> GemProcessing.write(tool, data.payload);
        };
        ItemStack restTool = tool.copyWithCount(tool.getCount() - 1), restGem = gem.copyWithCount(gem.getCount() - 1);
        boolean embedded = plan.action == Action.EMBED;
        boolean inPlace = !embedded && restGem.isEmpty() && (plan.reversed || slot.mayPlace(output));
        if (embedded) restTool = output;
        if (inPlace) restGem = output;
        cursor.set(plan.reversed ? restGem : restTool);
        slot.setByPlayer(plan.reversed ? restTool : restGem);
        if (!embedded && !inPlace) player.getInventory().placeItemBackInInventory(output);
    }
}
