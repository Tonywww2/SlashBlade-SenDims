package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.registeries.SBSDAttributes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber
public class AttributeEventListener {
    private static final TagKey<DamageType> MAGIC = tag("magic_damage");
    private static final TagKey<DamageType> ELEMENTAL = tag("elemental_damage");
    private static final TagKey<DamageType> TRUE_DAMAGE = tag("true_damage");

    private static TagKey<DamageType> tag(String path) {
        return TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("sdbf", path));
    }

    // Preserve native bypass tags (including true damage) and the entire player damage path.
    public static boolean bypassMobArmor(LivingEntity target, DamageSource source) {
        return target instanceof Mob && !source.is(DamageTypeTags.BYPASSES_ARMOR)
                && (source.is(MAGIC) || source.is(ELEMENTAL)) && !source.is(TRUE_DAMAGE);
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        boolean mob = target instanceof Mob;
        if (event.getAmount() <= 0 || (mob && source.is(TRUE_DAMAGE))) return;
        boolean elemental = mob && source.is(ELEMENTAL);
        // Retain the legacy treatment of thorns/sonic boom and player targets. A source such
        // as polar_mark can match two tags but must pass through resistance exactly once.
        if (!elemental && !(mob && source.is(MAGIC)) && !source.is(DamageTypeTags.WITCH_RESISTANT_TO)) return;

        var resistance = target.getAttribute(SBSDAttributes.MAGIC_RESISTANCE.get());
        if (resistance == null) return;
        double effective = resistance.getValue();
        if (source.getEntity() instanceof LivingEntity attacker) {
            var penetration = attacker.getAttribute(SBSDAttributes.MAGIC_PENETRATION.get());
            if (penetration != null) effective -= penetration.getValue();
        }
        // Signed resistance preserves vulnerability and overpenetration. Damage bonuses
        // from the originating spell or projectile have already been applied.
        if (effective != 0.0) {
            double multiplier = Math.max(0.0, 1.0 - effective / (elemental ? 200.0 : 100.0));
            event.setAmount((float) (event.getAmount() * multiplier));
        }
    }
}
