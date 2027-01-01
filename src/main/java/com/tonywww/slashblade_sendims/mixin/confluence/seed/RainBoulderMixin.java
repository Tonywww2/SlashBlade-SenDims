package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.BoulderRules;
import com.tonywww.slashblade_sendims.seed.SeedRules;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.gameevent.BoulderRainGameEvent", remap = false)
public abstract class RainBoulderMixin {
    @ModifyArg(method = "tick", index = 0, require = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity sendims$rain(Entity stone) {
        if (SeedRules.zenith(stone.level())) stone.getPersistentData().putBoolean(BoulderRules.RAIN, true);
        return stone;
    }
}
