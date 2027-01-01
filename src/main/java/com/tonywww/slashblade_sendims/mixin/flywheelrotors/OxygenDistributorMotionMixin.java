package com.tonywww.slashblade_sendims.mixin.flywheelrotors;

import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorMotion;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "earth.terrarium.adastra.common.blockentities.machines.OxygenDistributorBlockEntity", remap = false)
abstract class OxygenDistributorMotionMixin implements RotorMotion {
    @Shadow public abstract float lastYRot();
    @Shadow public abstract float yRot();

    @Override
    public float sdbf$rotorMotion(float tick) {
        return Mth.lerp(tick, lastYRot(), yRot());
    }
}
