package com.tonywww.slashblade_sendims.mixin.flywheelrotors;

import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorMotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "igentuman.nc.block.turbine.entity.TurbineRotorBE", remap = false)
abstract class TurbineRotorMotionMixin implements RotorMotion {
    @Shadow public abstract float getRotationSpeed();
    @Shadow public abstract boolean isFormed();
    @Shadow public abstract int getAttachedBlades();
    @Shadow public abstract float getScaling();

    @Override
    public float sdbf$bladeScale() {
        return isFormed() ? (getAttachedBlades() + 1) / 2F * getScaling() : -1;
    }

    @Override
    public float sdbf$rotorMotion(float tick) {
        return getRotationSpeed() * 5F;
    }
}
