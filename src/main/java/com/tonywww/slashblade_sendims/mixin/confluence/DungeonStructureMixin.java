package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.DeepRealmDungeon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.resources.ResourceKey;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Confluence 地牢在深境一层的生成和查找，主世界的地牢不受影响。见 {@link DeepRealmDungeon}。
 * 生成分两步：findGenerationPoint 决定位置和门楼高度，之后结构生成时才执行其中的匿名函数摆放各个部分，两步都在开头判断是否在深境一层。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.worldgen.structure.DungeonStructure", remap = false)
public abstract class DungeonStructureMixin {
    /** 覆盖原版 Structure.findGenerationPoint，发布版里是 SRG 名。 */
    private static final String FIND_GENERATION_POINT = "m_214086_";
    private static final String FIND_GENERATION_POINT_DEV = "findGenerationPoint";
    private static final String BUILD_PIECES =
            "lambda$findGenerationPoint$0(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;"
                    + "Lnet/minecraft/world/level/ChunkPos;ILnet/minecraft/world/level/levelgen/structure/pieces/StructurePiecesBuilder;)V";
    private static final String ITERATE_DUNGEON =
            "iterateDungeon(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ChunkPos;ZLjava/util/function/Predicate;)Z";

    @Inject(method = {FIND_GENERATION_POINT, FIND_GENERATION_POINT_DEV}, at = @At("HEAD"), remap = false)
    private void sendims$enterFindGenerationPoint(Structure.GenerationContext context,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        DeepRealmDungeon.enter(context);
    }

    @Inject(method = {FIND_GENERATION_POINT, FIND_GENERATION_POINT_DEV}, at = @At("RETURN"), remap = false)
    private void sendims$exitFindGenerationPoint(Structure.GenerationContext context,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        DeepRealmDungeon.exit();
    }

    /** 门楼高度（局部变量 lowestY）：原版取地表高度，深境一层取洞穴地面。 */
    @ModifyVariable(method = {FIND_GENERATION_POINT, FIND_GENERATION_POINT_DEV}, at = @At("STORE"), name = "lowestY", remap = false)
    private int sendims$gateOnCaveFloor(int lowestY) {
        Structure.GenerationContext context = DeepRealmDungeon.current();
        return context != null ? DeepRealmDungeon.findGateHeight(context) : lowestY;
    }

    /** 离原点至少 2400 格（距离平方 5760000）的限制：深境一层取消。 */
    @ModifyConstant(method = {FIND_GENERATION_POINT, FIND_GENERATION_POINT_DEV}, constant = @Constant(intValue = 5760000), remap = false)
    private int sendims$noMinimumDistance(int original) {
        return DeepRealmDungeon.current() != null ? -1 : original;
    }

    @Inject(method = BUILD_PIECES, at = @At("HEAD"), remap = false)
    private static void sendims$enterBuildPieces(Structure.GenerationContext context, ChunkPos startChunk, int lowestY,
            StructurePiecesBuilder builder, CallbackInfo ci) {
        DeepRealmDungeon.enter(context);
    }

    @Inject(method = BUILD_PIECES, at = @At("RETURN"), remap = false)
    private static void sendims$exitBuildPieces(Structure.GenerationContext context, ChunkPos startChunk, int lowestY,
            StructurePiecesBuilder builder, CallbackInfo ci) {
        DeepRealmDungeon.exit();
    }

    /** 大厅中心高度 random.nextIntBetweenInclusive(-15, -10) 的下限。两个常数在这个方法里都是第一次出现。 */
    @ModifyConstant(method = BUILD_PIECES, constant = @Constant(intValue = -15, ordinal = 0), remap = false)
    private static int sendims$hallCenterMin(int original) {
        return DeepRealmDungeon.current() != null ? DeepRealmDungeon.HALL_CENTER_MIN_Y : original;
    }

    /** 大厅中心高度的上限。 */
    @ModifyConstant(method = BUILD_PIECES, constant = @Constant(intValue = -10, ordinal = 0), remap = false)
    private static int sendims$hallCenterMax(int original) {
        return DeepRealmDungeon.current() != null ? DeepRealmDungeon.HALL_CENTER_MAX_Y : original;
    }

    /** 普通查询和 NPC 住房共用此入口。只换结构键，保留上游 loadedOnly 的区块加载限制。 */
    @ModifyExpressionValue(method = ITERATE_DUNGEON, require = 1, allow = 1, at = @At(value = "FIELD",
            target = "Lorg/confluence/mod/common/init/ModStructures$Keys;DUNGEON:Lnet/minecraft/resources/ResourceKey;"))
    private static ResourceKey<Structure> sendims$dungeonKey(ResourceKey<Structure> original, ServerLevel level) {
        return DeepRealmDungeon.DIMENSION.equals(level.dimension()) ? DeepRealmDungeon.STRUCTURE : original;
    }
}
