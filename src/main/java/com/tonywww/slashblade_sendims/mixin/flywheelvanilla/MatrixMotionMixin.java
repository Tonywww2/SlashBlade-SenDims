package com.tonywww.slashblade_sendims.mixin.flywheelvanilla;

import com.tonywww.slashblade_sendims.client.flywheel.vanilla.BookMotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "org.violetmoon.quark.addons.oddities.block.be.AbstractEnchantingTableBlockEntity", remap = false)
abstract class MatrixMotionMixin implements BookMotion {
    @Shadow public int tickCount;
    @Shadow public float bookRotationPrev;
    @Shadow public float bookRotation;
    @Shadow public float pageFlipPrev;
    @Shadow public float pageFlip;
    @Shadow public float bookSpreadPrev;
    @Shadow public float bookSpread;

    @Override
    public void sdbf$bookMotion(Frame frame, float tick) {
        frame.sample(tick, tickCount, bookRotationPrev, bookRotation, pageFlipPrev, pageFlip,
                bookSpreadPrev, bookSpread);
    }
}
