package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.tracen.umapyoi.UmapyoiConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

@Pseudo
@Mixin(targets = {"net.tracen.umapyoi.events.handler.CommonEvents"}, remap = false, priority = 1000)
public abstract class CommonEventsMixin {
    @Inject(method = {"onDamageDownMotivation", "onDamagePanicking"}, at = @At("HEAD"), cancellable = true, require = 2)
    private static void sdbf$disabled(CallbackInfo ci) {
        if (UmapyoiConfig.DAMAGE_MOTIVATION_EFFECT.get() <= 0) ci.cancel();
    }

    @Redirect(method = {"onDamageDownMotivation", "onDamagePanicking"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/common/ForgeConfigSpec$DoubleValue;get()Ljava/lang/Object;", ordinal = 0), require = 2)
    private static Object sdbf$relativeThreshold(ForgeConfigSpec.DoubleValue value, LivingDamageEvent event) {
        return value.get() * event.getEntity().m_21233_() / 100.0;
    }
}
