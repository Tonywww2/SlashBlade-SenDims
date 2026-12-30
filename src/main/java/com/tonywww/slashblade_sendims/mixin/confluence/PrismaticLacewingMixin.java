package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossDimensions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.confluence.mod.util.OverworldUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.animal.PrismaticLacewing", remap = false)
public abstract class PrismaticLacewingMixin {
    // 汇流先初始化战斗再加入世界。只拦截女皇的创建，不跳过草蛉死亡，不改变昼夜及脱战规则。
    @WrapOperation(method = "m_6667_", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityType;m_20615_(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/Entity;"))
    private Entity sendims$onlySummonInHallow(EntityType<?> type, Level level, Operation<Entity> original) {
        if (level.dimension() != Level.OVERWORLD
                || !OverworldUtils.isHallow(level.getBiome(((Entity) (Object) this).blockPosition()))) {
            return null;
        }
        Entity queen = original.call(type, level);
        if (queen != null) ConfluenceBossDimensions.markLacewingSummon(queen);
        return queen;
    }
}
