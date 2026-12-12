package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.registry.SpecialEffectsRegistry;
import mods.flammpfeil.slashblade.registry.specialeffects.SpecialEffect;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class HeldBladeHealing {
    private static final ResourceLocation FOR_LIFE = new ResourceLocation("sjap_adder", "for_life");
    private static final ResourceLocation FOR_LIFE_DRIVE = new ResourceLocation("sjap_adder", "for_life_drive");
    private static final ResourceLocation FOX_BLESSING = new ResourceLocation("foxextra", "foxbling");
    private static final ResourceLocation FATE_BOND = new ResourceLocation("sjap_adder", "fate_bond");

    private HeldBladeHealing() {}

    @SubscribeEvent
    public static void healWhileHeld(LivingEvent.LivingTickEvent event) {
        LivingEntity holder = event.getEntity();
        if (holder.level().isClientSide() || holder.tickCount % 200 != 25
                || !holder.isAlive() || holder.getHealth() >= holder.getMaxHealth()) {
            return;
        }
        holder.getMainHandItem().getCapability(ItemSlashBlade.BLADESTATE).ifPresent(blade -> {
            ResourceLocation art = blade.getSlashArtsKey();
            if (FOR_LIFE.equals(art) || FOR_LIFE_DRIVE.equals(art)
                    || hasActiveEffect(blade, holder, FOX_BLESSING) || hasActiveEffect(blade, holder, FATE_BOND)) {
                holder.heal(2.0F + holder.getMaxHealth() * 0.02F);
            }
        });
    }

    private static boolean hasActiveEffect(ISlashBladeState blade, LivingEntity holder, ResourceLocation id) {
        if (!blade.hasSpecialEffect(id)) {
            return false;
        }
        SpecialEffect effect = SpecialEffectsRegistry.REGISTRY.get().getValue(id);
        return effect != null && (!(holder instanceof Player player) || SpecialEffect.isEffective(effect, player.experienceLevel));
    }
}
