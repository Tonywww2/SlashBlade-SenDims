package com.tonywww.slashblade_sendims.mixin.damagestats;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** 伤害统计 1.3.1 把存档里的全部伤害记录常驻内存，200 万条约占 1.7 GB。内存只留最近的，磁盘文件不动。 */
@Pseudo
@Mixin(targets = "io.zershyan.damagestats.stats.save.DamageEventJournal", remap = false)
public abstract class DamageEventJournalMixin {
    @Unique
    private static final int sendims$KEEP = 200_000;
    /** 每个分段文件 512 条。 */
    @Unique
    private static final int sendims$KEEP_SEGMENTS = sendims$KEEP / 512;

    @Shadow @Final private List<?> sealedSegments;
    @Shadow @Final private List<Object> queryEntries;
    @Shadow @Final private Map<?, List<Object>> sourceIdIndex;
    @Shadow @Final private Map<?, List<Object>> sourceTypeIndex;
    @Shadow @Final private Map<?, List<Object>> targetIdIndex;
    @Shadow @Final private Map<?, List<Object>> targetTypeIndex;
    @Shadow @Final private Map<?, List<Object>> directSourceIdIndex;
    @Shadow @Final private Map<?, List<Object>> directSourceTypeIndex;
    @Shadow @Final private Map<?, List<Object>> damageTypeIndex;
    @Shadow @Final private Map<?, List<Object>> damageCategoryIndex;
    @Unique
    private boolean sendims$loadAll;

    @Shadow
    private synchronized void rebuildQueryIndex() {
    }

    @ModifyExpressionValue(method = "rebuildQueryIndex",
            at = @At(value = "INVOKE", target = "Ljava/util/List;stream()Ljava/util/stream/Stream;"))
    private Stream<?> sendims$readRecentSegments(Stream<?> segments) {
        return sendims$loadAll ? segments : segments.skip(Math.max(0, sealedSegments.size() - sendims$KEEP_SEGMENTS));
    }

    // stats.json 损坏时要用完整历史重算总数，算完再丢掉旧的。
    @Inject(method = "rebuildTracker", at = @At("HEAD"))
    private void sendims$readAll(long gameTime, CallbackInfoReturnable<?> cir) {
        sendims$loadAll = true;
        rebuildQueryIndex();
        sendims$loadAll = false;
    }

    @Inject(method = "rebuildTracker", at = @At("RETURN"))
    private void sendims$dropOld(long gameTime, CallbackInfoReturnable<?> cir) {
        rebuildQueryIndex();
    }

    // 超出四分之一再一次清掉，平摊到每条记录几乎没有开销。
    @Inject(method = "append", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lio/zershyan/damagestats/stats/save/DamageEventJournal;indexEntry(Lio/zershyan/damagestats/stats/save/DamageEventJournal$JournalEntry;)V"))
    private void sendims$trim(CallbackInfo ci) {
        if (queryEntries.size() < sendims$KEEP + sendims$KEEP / 4) return;
        List<Object> old = queryEntries.subList(0, queryEntries.size() - sendims$KEEP);
        Set<Object> gone = Collections.newSetFromMap(new IdentityHashMap<>(old.size()));
        gone.addAll(old);
        old.clear();
        for (Map<?, List<Object>> index : List.of(sourceIdIndex, sourceTypeIndex, targetIdIndex, targetTypeIndex,
                directSourceIdIndex, directSourceTypeIndex, damageTypeIndex, damageCategoryIndex)) {
            index.values().removeIf(entries -> {
                entries.removeIf(gone::contains);
                return entries.isEmpty();
            });
        }
    }
}
