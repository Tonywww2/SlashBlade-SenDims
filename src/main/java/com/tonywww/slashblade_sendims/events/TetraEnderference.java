package com.tonywww.slashblade_sendims.events;

import cofh.core.init.CoreMobEffects;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import se.mickelus.tetra.effect.ApplyHitTargetEffectsEvent;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class TetraEnderference {
    private static final ItemEffect ENDERFERENCE = ItemEffect.get("sdbf_enderference");
    private static final int DURATION = 5 * 20;

    private TetraEnderference() {}

    // Shulkers can teleport inside hurt(), before Tetra receives its hit callback.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMeleeDamage(LivingDamageEvent event) {
        DamageSource source = event.getSource();
        if (event.getAmount() <= 0 || !(source.getEntity() instanceof LivingEntity attacker)
                || source.getDirectEntity() != attacker
                || !(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO))) {
            return;
        }
        apply(attacker.getMainHandItem(), attacker, event.getEntity());
    }

    // Tetra also reports hits with the actual weapon for thrown and special attacks.
    @SubscribeEvent
    public static void onTetraHit(ApplyHitTargetEffectsEvent event) {
        apply(event.getUsedItemStack(), event.getAttacker(), event.getTarget());
    }

    private static void apply(ItemStack weapon, LivingEntity attacker, LivingEntity target) {
        if (target.level().isClientSide || target == attacker || !target.isAlive()
                || !(weapon.getItem() instanceof IModularItem modular)
                || modular.getEffectLevel(weapon, ENDERFERENCE) <= 0) {
            return;
        }

        MobEffect effect = CoreMobEffects.ENDERFERENCE.get();
        MobEffectInstance active = target.getEffect(effect);
        if (active == null || (!active.isInfiniteDuration() && active.getDuration() < DURATION)) {
            target.addEffect(new MobEffectInstance(effect, DURATION), attacker);
        }
    }
}
