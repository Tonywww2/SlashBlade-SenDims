package com.tonywww.slashblade_sendims.mixin.cataclysm;

import com.tonywww.slashblade_sendims.kubejs.MobScaling;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ender_Guardian_Entity", remap = false)
public abstract class EnderGuardianArmorMixin implements MobScaling.PhasedArmor {
    @Unique private static final String SENDIMS_INTACT_ARMOR = "sdbf_guardian_intact_armor";

    @Shadow public abstract boolean getIsHelmetless();

    @Override
    public void sendims$onArmorScaled() {
        LivingEntity guardian = (LivingEntity) (Object) this;
        var armor = guardian.getAttribute(Attributes.ARMOR);
        if (armor == null) return;
        // MobScaling writes the intact base on spawn and on first-player correction.
        guardian.getPersistentData().putDouble(SENDIMS_INTACT_ARMOR, armor.getBaseValue());
        if (getIsHelmetless()) sendims$applyArmorPhase(true);
    }

    // Cataclysm also calls this setter on NBT load. Always derive from the saved intact
    // base so repeated loads cannot apply another 25% reduction. Keep its speed changes.
    @Inject(method = "setIsHelmetless(Z)V", at = @At("RETURN"), require = 1)
    private void sendims$restoreScaledArmor(boolean helmetless, CallbackInfo ci) {
        sendims$applyArmorPhase(helmetless);
    }

    @Unique
    private void sendims$applyArmorPhase(boolean helmetless) {
        LivingEntity guardian = (LivingEntity) (Object) this;
        var data = guardian.getPersistentData();
        if (!data.contains(SENDIMS_INTACT_ARMOR, Tag.TAG_DOUBLE)) return;
        var armor = guardian.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.setBaseValue(data.getDouble(SENDIMS_INTACT_ARMOR) * (helmetless ? 0.75D : 1.0D));
        }
    }
}
