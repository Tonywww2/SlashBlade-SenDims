package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

import java.util.UUID;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.data.spawner.NPCSpawner", remap = false)
public abstract class OldManRespawnTimeMixin {
    // 汇流在召唤时就安排老人次日返回。记录当前门楼的首领，避免取消等待后战斗中又刷出老人。
    @ModifyExpressionValue(method = "tickDungeonResidents", require = 1, allow = 1,
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
                    target = "Lorg/confluence/mod/common/data/spawner/NPCSpawner$DungeonResident;skeletron:Ljava/util/UUID;"))
    private UUID sendims$rememberSkeletron(UUID id, @Share("gateBoss") LocalRef<UUID> boss) {
        boss.set(id);
        return id;
    }

    // 只改自动重生开关之后的时间比较，保留存档中的原始重生时间。
    @ModifyExpressionValue(method = "tickDungeonResidents", require = 1, allow = 1,
            slice = @Slice(from = @At(value = "FIELD",
                    target = "Lorg/confluence/mod/common/ModCommonConfigs;NPC_AUTO_RESPAWN:Lnet/minecraftforge/common/ForgeConfigSpec$BooleanValue;")),
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
                    target = "Lorg/confluence/mod/common/data/spawner/NPCSpawner$DungeonResident;respawnAfter:J"))
    private long sendims$skipNextMorning(long scheduled, ServerLevel level) {
        return ConfluenceBossTime.isTimeless(level) ? level.getDayTime() : scheduled;
    }

    @WrapOperation(method = "tickDungeonResidents", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = ConfluenceBossTime.IS_DAY))
    private boolean sendims$allowOldManReturn(LevelAccessor level, Operation<Boolean> original,
                                               @Share("gateBoss") LocalRef<UUID> boss) {
        if (!ConfluenceBossTime.isTimeless(level)) return original.call(level);
        UUID id = boss.get();
        Entity skeletron = id == null ? null : ((ServerLevel) level).getEntity(id);
        return skeletron == null || !skeletron.isAlive();
    }
}
