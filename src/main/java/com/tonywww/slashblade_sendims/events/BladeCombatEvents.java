package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.utils.SummonedSwordCombat;
import mods.flammpfeil.slashblade.entity.EntityAbstractSummonedSword;
import mods.flammpfeil.slashblade.entity.EntityDrive;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.registry.SpecialEffectsRegistry;
import mods.flammpfeil.slashblade.registry.specialeffects.SpecialEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class BladeCombatEvents {
    private static final String SUMMONED_SWORD_DAMAGE_APPLIED = "sbsd.summoned_sword_damage_applied";

    private BladeCombatEvents() {}

    @SubscribeEvent
    public static void addSummonedSwordDamage(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()
                || !(event.getEntity() instanceof EntityAbstractSummonedSword sword)
                || sword instanceof EntityDrive
                || event.loadedFromDisk()
                || SummonedSwordCombat.usesStandardDamage(sword)
                || sword.getPersistentData().getBoolean(SUMMONED_SWORD_DAMAGE_APPLIED)
                || !(sword.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        owner.getMainHandItem().getCapability(ItemSlashBlade.BLADESTATE).ifPresent(blade -> {
            double bonus = blade.getRefine() * 0.05D + blade.getBaseAttackModifier() * 0.15D;
            sword.setDamage(sword.getDamage() + bonus);
            sword.getPersistentData().putBoolean(SUMMONED_SWORD_DAMAGE_APPLIED, true);
        });
    }

    @SubscribeEvent
    public static void applyWitherEdge(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        var witherEdge = SpecialEffectsRegistry.WITHER_EDGE;
        if (player.getMainHandItem().getCapability(ItemSlashBlade.BLADESTATE)
                .map(blade -> blade.hasSpecialEffect(witherEdge.getId())).orElse(false)
                && SpecialEffect.isEffective(witherEdge.get(), player.experienceLevel)) {
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
        }
    }
}
