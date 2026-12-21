package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.naterbobber.darkerdepths.entities.VoidSoulKnightEntity;
import com.naterbobber.darkerdepths.entities.VoidSoulEntity;

@Pseudo
@Mixin(targets = {"com.naterbobber.darkerdepths.entities.VoidSoulEntity"}, remap = false, priority = 1000)
public abstract class VoidSoulEntityMixin {
    @ModifyConstant(method = "<clinit>", constant = @Constant(classValue = VoidSoulKnightEntity.class))
    private static Class<?> sdbf$ownSyncedData(Class<?> ignored) {
        return VoidSoulEntity.class;
    }
}
