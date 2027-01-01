package com.tonywww.slashblade_sendims.mixin.flywheelvanilla;

import com.tonywww.slashblade_sendims.client.flywheel.vanilla.BookMotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "party.lemons.biomemakeover.block.blockentity.AltarBlockEntity", remap = false)
abstract class AltarMotionMixin implements BookMotion {
    @Shadow public int ticks;
    @Shadow public float lastAngle;
    @Shadow public float currentAngle;
    @Shadow public float pageAngle;
    @Shadow public float nextPageAngle;
    @Shadow public float pageTurningSpeed;
    @Shadow public float nextPageTurningSpeed;

    @Override
    public void sdbf$bookMotion(Frame frame, float tick) {
        frame.sample(tick, ticks, lastAngle, currentAngle, pageAngle, nextPageAngle,
                pageTurningSpeed, nextPageTurningSpeed);
    }
}
