package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import dev.shadowsoffire.apotheosis.adventure.boss.BossRegistry;
import dev.shadowsoffire.placebo.reload.WeightedDynamicRegistry.IDimensional;
import dev.shadowsoffire.placebo.codec.CodecProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import java.util.function.Predicate;

@Pseudo
@Mixin(targets = {"dev.shadowsoffire.apotheosis.adventure.compat.GatewaysCompat$BossWaveEntity"}, remap = false, priority = 1000)
public abstract class GatewaysCompatBossWaveEntityMixin {
    @Redirect(method = "createEntity", at = @At(value = "INVOKE", target = "Ldev/shadowsoffire/apotheosis/adventure/boss/BossRegistry;getRandomItem(Lnet/minecraft/util/RandomSource;)Ldev/shadowsoffire/placebo/codec/CodecProvider;"))
    private CodecProvider sdbf$dimensionBoss(BossRegistry registry, RandomSource random, Level level) {
        return registry.getRandomItem(random, 0.0F, new Predicate[]{IDimensional.matches(level)});
    }
}
