package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.server.level.progress.ProcessorChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 单人游戏进存档时的加载进度监听器，在出生区块准备完成（stop）之后仍然挂在服务端的区块管理器上：
 * 整局游戏里每个区块每次状态变化都会生成一个任务，排进客户端主线程的队列，执行时再被已经停止的进度条丢弃。
 * Xaero 世界地图每帧把这个队列取出、清空、重新排一遍，和服务端线程的入队不同步；一旦吞掉一次唤醒，
 * 监听器的邮箱就再也不会被执行，之后的任务只进不出，占用随游玩时间一直增长。
 * <p>
 * stop 之后的状态变化本来就没有接收者，这里直接在入口丢弃，不再生成任务；再次 start 时恢复转发。
 */
@Mixin(ProcessorChunkProgressListener.class)
public abstract class ProcessorChunkProgressListenerMixin {
    @Unique
    private volatile boolean sdbf$stopped;

    @Inject(method = "start", at = @At("HEAD"))
    private void sdbf$resumeForwarding(CallbackInfo ci) {
        this.sdbf$stopped = false;
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void sdbf$stopForwarding(CallbackInfo ci) {
        this.sdbf$stopped = true;
    }

    @Inject(method = "onStatusChange", at = @At("HEAD"), cancellable = true)
    private void sdbf$dropAfterStop(ChunkPos pos, ChunkStatus status, CallbackInfo ci) {
        if (this.sdbf$stopped) ci.cancel();
    }
}
