package com.tonywww.slashblade_sendims.mixin.classicbar;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import tfar.classicbar.impl.overlays.templates.FoodLikeBarOverlay;

/** Use the settings of the live overlay, including changes made by /classicbar reload. */
@Mixin(value = FoodLikeBarOverlay.class, remap = false)
public interface FoodSettingsAccessor {
    @Accessor("showSaturation") boolean sendims$showSaturation();
    @Accessor("showExhaustion") boolean sendims$showExhaustion();
    @Accessor("showPredictedHealing") boolean sendims$showPredictedHealing();
}
