package com.tonywww.slashblade_sendims.mixin.radium;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修 Radium 0.12.4 的区块调色板复制错误。
 * LithiumHashPalette.copy() 用 new Reference2IntOpenHashMap(table) 复制查找表，fastutil 的这个构造不带「查不到时返回 -1」的设置，
 * 复制出来的调色板对自己没有的方块返回 0。往复制过的区块段放一种这一层还没有的方块时，写进去的就成了第 0 号方块
 * （天上多是空气，地下是这一层的某种地形方块），放置随即判定失败。区块段在 PalettedContainer.copy() 时会复制调色板，
 * 例如 Emberbium 的单人共享区块数据。这里在复制用的构造结束时把返回值设回 -1。Radium 不在时不加载（按目标类是否存在判断）。
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.lithium.common.world.chunk.LithiumHashPalette", remap = false)
public abstract class LithiumHashPaletteCopyMixin {
    @Unique
    private static final Logger SENDIMS$LOGGER = LogUtils.getLogger();
    @Unique
    private static volatile boolean sendims$reported;

    @Shadow
    @Final
    private Reference2IntMap<Object> table;

    @Inject(method = "<init>(Lnet/minecraft/core/IdMap;Lnet/minecraft/world/level/chunk/PaletteResize;I[Ljava/lang/Object;Lit/unimi/dsi/fastutil/objects/Reference2IntMap;I)V",
            at = @At("RETURN"), require = 0)
    private void sendims$keepAbsentValue(CallbackInfo ci) {
        if (this.table.defaultReturnValue() == -1) return;
        this.table.defaultReturnValue(-1);
        if (!sendims$reported) {
            sendims$reported = true;
            SENDIMS$LOGGER.info("[SDBF] Fixed a copied Radium palette that answered 0 for absent block states (further fixes are silent)");
        }
    }
}
