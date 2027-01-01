package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.BoulderRules;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.worldgen.secret_seed.BoulderWorld", remap = false)
public abstract class DigBoulderMixin {
    // Tag only the stone that made it past Confluence's own chance and collision checks.
    @ModifyArg(method = "createBoulderWhenBlockDestroy", index = 0, require = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"))
    private static Entity sendims$mined(Entity stone) {
        stone.getPersistentData().putBoolean(BoulderRules.MINED, true);
        return stone;
    }
}
