package com.tonywww.slashblade_sendims.events;

import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.registeries.SBSDAttributes;
import com.tonywww.slashblade_sendims.utils.SlashBladeUtil;
import com.tonywww.slashblade_sendims.yakuman.YakumanEffects;
import com.tonywww.slashblade_sendims.yakuman.YakumanSpec;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;
import net.tracen.umapyoi.api.UmapyoiAPI;
import net.tracen.umapyoi.utils.UmaSoulUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** One price table per server script generation. DLC overrides use this same table. */
public final class SlashArtCosts {
    private static final Set<String> NATIVE_SUPERS = Set.of(
            "slashblade_sendims:nameless_threefold", "slashblade_sendims:caliburn",
            "slashblade_sendims:excalibur", "slashblade_sendims:malevolent_shrine",
            "slashblade_sendims:unlimited_void",
            "sjap_adder:dead_ball", "sjap_adder:dead_ball_ex");
    private final Map<String, Price> prices = new HashMap<>();
    private final Price standard;
    private final Price superArt;

    public record Price(double fixed, double ratio) {}

    public SlashArtCosts(double base, double ratio, double superBase, double superRatio) {
        standard = new Price(base, ratio);
        superArt = new Price(superBase, superRatio);
        for (var art : YakumanSpec.values()) set(art.id.toString(), art.ap, art.apRatio);
    }

    public void set(String id, double fixed, double ratio) {
        if (!Double.isFinite(fixed) || !Double.isFinite(ratio)) throw new IllegalArgumentException(id);
        prices.put(id, new Price(fixed, ratio));
    }

    public Price price(String id) { return prices.get(id); }

    public void onArt(SlashBladeEvent.PerformSlashArtEvent event) {
        if (!(event.getEntityLiving() instanceof Player player)) return;
        String id = String.valueOf(event.getComboState());
        Price price = prices.get(id);
        if (price == null) {
            LogUtils.getLogger().warn("Unconfigured Slash Art cost: {}", id);
            player.sendSystemMessage(Component.literal("玩家 " + player.getGameProfile().getName() + " 正在释放的 SA [")
                    .append(Component.literal(id).withStyle(style -> style.withUnderlined(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, id))))
                    .append("] 没有被配置消耗！请向制作组反馈这个SA！"));
        }
        pay(player, event, price == null ? standard : price);
    }

    public void onSuper(SuperSlashArtsReleaseEvent event) {
        var player = event.getPlayer();
        var stack = player.getMainHandItem();
        var state = stack.getItem() instanceof ItemSlashBlade ? SlashBladeUtil.getState(stack) : null;
        String id = state == null ? "" : String.valueOf(state.getSlashArtsKey());
        var price = NATIVE_SUPERS.contains(id) || id.startsWith("slashblade_sendims:yakuman_")
                ? prices.getOrDefault(id, superArt) : superArt;
        pay(player, event, price);
    }

    private static void pay(Player player, Event event, Price price) {
        if (player.isCreative() || (price.fixed == 0 && price.ratio == 0)) return;
        var soul = UmapyoiAPI.getUmaSoul(player);
        if (soul != null && !soul.isEmpty()) {
            var reduction = player.getAttribute(SBSDAttributes.AP_REDUCE_AMOUNT.get());
            double fixed = reduction == null ? price.fixed : Math.max(0, price.fixed - reduction.getValue());
            double total = (fixed + UmaSoulUtils.getMaxActionPoint(soul) * price.ratio) * YakumanEffects.apMultiplier(player);
            if (total <= 0 || UmaSoulUtils.getActionPoint(soul) >= total) {
                UmaSoulUtils.addActionPoint(soul, (int) -total);
                return;
            }
            var held = player.getMainHandItem();
            if (!held.isEmpty()) player.getCooldowns().addCooldown(held.getItem(), 20);
        }
        player.sendSystemMessage(Component.translatable("text.slashblade_sendims.no_ap"));
        event.setCanceled(true);
    }
}
