package com.tonywww.slashblade_sendims.mixin.flywheelrotors;

import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorMotion;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "earth.terrarium.adastra.common.blockentities.machines.GravityNormalizerBlockEntity", remap = false)
abstract class GravityNormalizerMotionMixin implements RotorMotion {
    @Shadow public abstract float lastAnimation();
    @Shadow public abstract float animation();

    @Override
    public float sdbf$rotorMotion(float tick) {
        return Mth.lerp(tick, lastAnimation(), animation());
    }
}
