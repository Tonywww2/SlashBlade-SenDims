package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.util.RandomSource;

@Pseudo
@Mixin(targets = {"com.ninni.species.server.entity.mob.update_4.Flaminco"}, remap = false, priority = 1000)
public abstract class FlamincoMixin {
    @Redirect(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/Level;f_46441_:Lnet/minecraft/util/RandomSource;"))
    private RandomSource sdbf$entityLocalRandom(Level level) {
        return ((LivingEntity)(Object)this).m_217043_();
    }
}
