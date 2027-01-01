package com.tonywww.slashblade_sendims.mixin.flywheelrotors;

import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorMotion;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "earth.terrarium.adastra.common.blockentities.SlidingDoorBlockEntity", remap = false)
abstract class SlidingDoorMotionMixin implements RotorMotion {
    @Shadow public abstract int lastSlideTicks();
    @Shadow public abstract int slideTicks();

    @Override
    public float sdbf$rotorMotion(float tick) {
        return Mth.lerp(tick, lastSlideTicks(), slideTicks()) / 81F;
    }
}
