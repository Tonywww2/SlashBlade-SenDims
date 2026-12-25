package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.utils.TetraUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.tracen.umapyoi.api.UmapyoiAPI;
import net.tracen.umapyoi.utils.UmaSoulUtils;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;

import java.util.UUID;

/**
 * 彩蛋材料的 Tetra 特性，只看主手武器，等级即使用该材料的部件数。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class TetraEasterEggs {
    private static final ItemEffect LOAN = ItemEffect.get("sdbf_loan");
    private static final ItemEffect UMA_POWER = ItemEffect.get("sdbf_uma_power");

    // 贷款：每个部件的魔法伤害加成，附近没有其他玩家时用 ALONE。
    private static final float LOAN_BONUS = 0.10f;
    private static final float LOAN_BONUS_ALONE = 0.20f;
    private static final double LOAN_ALONE_RANGE = 32.0d;
    private static final int LOAN_REPAY_TICKS = 5 * 20;
    private static final float LOAN_REPAY_RATIO = 0.10f;
    private static final float LOAN_REPAY_MAX_HEALTH = 0.10f;
    private static final String LOAN_DEBT_PATH = "sbsd.tetra.loan_debt";

    // 凹分：每个部件、每点马娘之魂属性增加的攻击力。
    private static final double UMA_ATTACK_PER_POINT = 0.35d;
    private static final int UMA_REFRESH_TICKS = 10;
    private static final UUID UMA_ATTACK_UUID = UUID.fromString("6f0a2c1e-6d0b-4b52-9a0e-3c1d5b7e2f94");

    private TetraEasterEggs() {}

    // LOW：在魔法抗性与魔法穿透结算之后，欠款按实际多出的伤害计。
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMagicDamage(LivingHurtEvent event) {
        if (event.getAmount() <= 0 || !event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)
                || !(event.getSource().getEntity() instanceof Player player)
                || player.level().isClientSide || player == event.getEntity()) {
            return;
        }
        int parts = getMainHandLevel(player, LOAN);
        if (parts <= 0) return;

        float extra = event.getAmount() * parts * (isAlone(player) ? LOAN_BONUS_ALONE : LOAN_BONUS);
        event.setAmount(event.getAmount() + extra);

        CompoundTag data = player.getPersistentData();
        data.putFloat(LOAN_DEBT_PATH, data.getFloat(LOAN_DEBT_PATH) + extra);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        if (player.tickCount % UMA_REFRESH_TICKS == 0) refreshUmaPower(player);
        if (player.tickCount % LOAN_REPAY_TICKS == 0) repayLoan(player);
    }

    private static void repayLoan(Player player) {
        CompoundTag data = player.getPersistentData();
        float debt = data.getFloat(LOAN_DEBT_PATH);
        if (debt <= 0) return;
        data.remove(LOAN_DEBT_PATH);
        if (!player.isAlive() || player.getAbilities().invulnerable) return;

        float health = player.getHealth();
        float cost = Math.min(debt * LOAN_REPAY_RATIO, player.getMaxHealth() * LOAN_REPAY_MAX_HEALTH);
        // 还款不会致死，至少留 1 点生命。
        if (health > 1.0f) player.setHealth(Math.max(1.0f, health - cost));
    }

    private static void refreshUmaPower(Player player) {
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) return;

        double bonus = 0;
        int parts = getMainHandLevel(player, UMA_POWER);
        if (parts > 0) {
            ItemStack soul = UmapyoiAPI.getUmaSoul(player);
            if (soul != null && !soul.isEmpty()) {
                int total = 0;
                for (int value : UmaSoulUtils.getProperty(soul)) total += value;
                bonus = parts * total * UMA_ATTACK_PER_POINT;
            }
        }

        AttributeModifier current = attack.getModifier(UMA_ATTACK_UUID);
        if (current == null ? bonus <= 0 : current.getAmount() == bonus) return;
        if (current != null) attack.removeModifier(UMA_ATTACK_UUID);
        if (bonus > 0) {
            attack.addTransientModifier(new AttributeModifier(UMA_ATTACK_UUID, "SDBF uma power", bonus,
                    AttributeModifier.Operation.ADDITION));
        }
    }

    private static int getMainHandLevel(Player player, ItemEffect effect) {
        ItemStack stack = player.getMainHandItem();
        return stack.getItem() instanceof IModularItem modular ? TetraUtils.getEffectLvl(stack, modular, effect) : 0;
    }

    private static boolean isAlone(Player player) {
        for (Player other : player.level().players()) {
            if (other != player && !other.isSpectator()
                    && other.distanceToSqr(player) <= LOAN_ALONE_RANGE * LOAN_ALONE_RANGE) {
                return false;
            }
        }
        return true;
    }
}
