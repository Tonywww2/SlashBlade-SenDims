package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"net.tracen.umapyoi.UmapyoiConfig"}, remap = false, priority = 1000)
public abstract class UmapyoiConfigMixin {
    @ModifyConstant(method = "<clinit>", constant = @Constant(stringValue = "damage_motivation_effect"))
    private static String sdbf$percentKey(String old) { return "damage_motivation_health_percent"; }

    @ModifyConstant(method = "<clinit>", constant = @Constant(stringValue = "Determining the damage that will effect motivation."))
    private static String sdbf$percentComment(String old) { return "Minimum damage as a percentage of current maximum health (30 = 30%)."; }

    @ModifyConstant(method = "<clinit>", constant = @Constant(doubleValue = 4.0, ordinal = 1))
    private static double sdbf$defaultPercent(double old) { return 30.0; }

    @ModifyConstant(method = "<clinit>", constant = @Constant(doubleValue = Double.MAX_VALUE, ordinal = 5))
    private static double sdbf$maximumPercent(double old) { return 100.0; }
}
