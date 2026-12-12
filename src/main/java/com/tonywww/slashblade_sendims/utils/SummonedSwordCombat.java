package com.tonywww.slashblade_sendims.utils;

import mods.flammpfeil.slashblade.SlashBladeConfig;
import mods.flammpfeil.slashblade.entity.EntityAbstractSummonedSword;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.util.AttackManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

public final class SummonedSwordCombat {
    private static final String STANDARD_DAMAGE = "sbsd.standard_summoned_sword_damage";
    private static final String FOX_ARROW = "sbsd.fox_arrow";

    private SummonedSwordCombat() {}

    public static void useStandardDamage(EntityAbstractSummonedSword sword) {
        if (sword.level().isClientSide() || !(sword.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        var weapon = owner.getMainHandItem();
        weapon.getCapability(ItemSlashBlade.BLADESTATE).ifPresent(blade -> {
            int power = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, weapon);
            sword.setDamage(blade.getBaseAttackModifier() * 0.15D + power + blade.getRefine() * 0.5D
                    + owner.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.15D);
            sword.getPersistentData().putBoolean(STANDARD_DAMAGE, true);
        });
    }

    public static boolean usesStandardDamage(EntityAbstractSummonedSword sword) {
        return sword.getPersistentData().getBoolean(STANDARD_DAMAGE);
    }

    public static float scaleStandardDamage(EntityAbstractSummonedSword sword, float original) {
        if (usesStandardDamage(sword) && sword.getShooter() instanceof LivingEntity owner) {
            double damage = sword.getDamage() * AttackManager.getSlashBladeDamageScale(owner)
                    * SlashBladeConfig.SLASHBLADE_DAMAGE_MULTIPLIER.get();
            return (float) (isFoxArrow(sword) ? damage * 0.5D : damage);
        }
        return original;
    }

    public static void markFoxArrow(EntityAbstractSummonedSword sword) {
        useStandardDamage(sword);
        sword.getPersistentData().putBoolean(FOX_ARROW, true);
        sword.getPersistentData().remove("CustomPotionEffects");
    }

    public static boolean isFoxArrow(EntityAbstractSummonedSword sword) {
        return sword.getPersistentData().getBoolean(FOX_ARROW);
    }
}
