package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 原版把积压的任务（赶路时主要是区块包）放在同一帧做完。改为每帧约 2 ms，顺序不变，积压越久给的时间越多。 */
@Mixin(Minecraft.class)
public abstract class MinecraftTaskBudgetMixin {
    @Unique
    private static final long sendims$FRAME_NANOS = 2_000_000L;
    /** 从哪一刻起有任务没做完，0 表示没有积压。 */
    @Unique
    private long sendims$backlogSince;

    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runAllTasks()V"))
    private void sendims$spreadTasks(Minecraft client) {
        long start = System.nanoTime();
        long budget = client.player == null || client.getOverlay() != null || client.screen instanceof ReceivingLevelScreen
                ? Long.MAX_VALUE
                : sendims$backlogSince == 0 ? sendims$FRAME_NANOS : Math.max(sendims$FRAME_NANOS, (start - sendims$backlogSince) / 8);
        while (client.pollTask()) {
            if (System.nanoTime() - start < budget) continue;
            if (client.getPendingTasksCount() == 0) break;
            if (sendims$backlogSince == 0) sendims$backlogSince = start;
            return;
        }
        sendims$backlogSince = 0;
    }
}
