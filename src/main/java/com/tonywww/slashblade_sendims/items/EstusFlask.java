package com.tonywww.slashblade_sendims.items;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class EstusFlask extends Item {
    public static final ArrayList<EstusFlask> ALL_ESTUS_FLASKS = new ArrayList<>(16);

    public final int CONST_AMOUNT;
    public final float PERCENTAGE_AMOUNT;
    public final int CD;

    public EstusFlask(Properties pProperties, int constAmount, float percentageAmount, int cd) {
        super(pProperties);
        CONST_AMOUNT = constAmount;
        PERCENTAGE_AMOUNT = percentageAmount;
        CD = cd;
        ALL_ESTUS_FLASKS.add(this);
    }

    /** Hotkey and tutorial share the same search. Never use a slot or a tier supplied by a client. */
    @Nullable
    public static EstusFlask bestCarriedBy(Player player) {
        EstusFlask best = player.getOffhandItem().getItem() instanceof EstusFlask flask ? flask : null;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof EstusFlask flask && (best == null || flask.CONST_AMOUNT > best.CONST_AMOUNT)) {
                best = flask;
            }
        }
        return best;
    }

    public static void useCarried(Player player) {
        if (!player.isAlive() || player.isSpectator() || player.getHealth() >= player.getMaxHealth()) return;
        EstusFlask flask = bestCarriedBy(player);
        if (flask != null) flask.drink(player);
    }

    private boolean drink(Player player) {
        if (!player.isAlive() || player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return false;
        float missing = player.getMaxHealth() - player.getHealth();
        if (missing <= 0) return false;
        if (!player.level().isClientSide()) {
            for (EstusFlask flask : ALL_ESTUS_FLASKS) player.getCooldowns().addCooldown(flask, CD);
            player.heal(Math.min(missing, CONST_AMOUNT + missing * PERCENTAGE_AMOUNT));
            player.level().playSound(null, player.blockPosition(), SoundEvents.HONEY_DRINK, player.getSoundSource(), 1.0f, 0.75f);
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return drink(player) ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide()) : InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltips, TooltipFlag advanced) {
        tooltips.add(Component.translatable("ui.slashblade_sendims.estus_flask.base").append(String.valueOf(CONST_AMOUNT)));
        tooltips.add(Component.translatable("ui.slashblade_sendims.estus_flask.percentage").append(String.valueOf((int) (PERCENTAGE_AMOUNT * 100f)) + '%'));

        tooltips.add(Component.translatable("ui.slashblade_sendims.estus_flask.shortcut",
                Component.keybind("key.slashblade_sendims.estus_flask"), CD / 20));
        super.appendHoverText(stack, level, tooltips, advanced);
    }
}
