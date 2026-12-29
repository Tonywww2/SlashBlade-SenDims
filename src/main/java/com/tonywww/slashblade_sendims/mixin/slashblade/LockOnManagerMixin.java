package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.events.BladeLockOn;
import mods.flammpfeil.slashblade.ability.LockOnManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Predicate;

@Mixin(value = LockOnManager.class, remap = false)
public abstract class LockOnManagerMixin {
    // Filter before the nearest intersection is chosen so a teammate cannot block the aim ray.
    @ModifyArg(method = "onInputChange", index = 6, require = 1,
            at = @At(value = "INVOKE", target = "Lmods/flammpfeil/slashblade/util/RayTraceHelper;rayTrace(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;DDLjava/util/function/Predicate;)Ljava/util/Optional;"))
    private Predicate<Entity> sendims$filterLockRay(Level level, Entity source, Vec3 origin, Vec3 direction,
                                                    double reach, double range, Predicate<Entity> original) {
        if (!(source instanceof ServerPlayer player)) return original;
        return original.and(candidate -> BladeLockOn.allows(player, candidate));
    }
}
