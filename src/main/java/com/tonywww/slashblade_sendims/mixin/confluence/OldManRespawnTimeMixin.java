package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

import java.util.UUID;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.npc.OldManNPC$DungeonResident", remap = false)
public abstract class OldManRespawnTimeMixin {
    @Shadow private UUID skeletron;

    // 只改自动重生开关之后的时间比较，保留存档中的原始重生时间。
    @ModifyExpressionValue(method = "trySpawn", require = 1, allow = 1,
            slice = @Slice(from = @At(value = "FIELD",
                    target = "Lorg/confluence/mod/common/ModCommonConfigs;NPC_AUTO_RESPAWN:Lnet/minecraftforge/common/ForgeConfigSpec$BooleanValue;")),
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
                    target = "Lorg/confluence/mod/common/entity/npc/OldManNPC$DungeonResident;respawnAfter:J"))
    private long sendims$skipNextMorning(long scheduled, ServerLevel level) {
        return ConfluenceBossTime.isTimeless(level) ? level.getDayTime() : scheduled;
    }

    @WrapOperation(method = "trySpawn", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = ConfluenceBossTime.IS_DAY))
    private boolean sendims$allowOldManReturn(LevelAccessor level, Operation<Boolean> original) {
        if (!ConfluenceBossTime.isTimeless(level)) return original.call(level);
        UUID id = this.skeletron;
        Entity skeletron = id == null ? null : ((ServerLevel) level).getEntity(id);
        return skeletron == null || !skeletron.isAlive();
    }
}
