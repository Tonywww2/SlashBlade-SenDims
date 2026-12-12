package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 原版区块构建器在创建时按 CPU 线程数预分配缓冲组（24 线程就是 24 组），每组约 27 MB 堆外内存。
 * 装了 Embeddium 后区块网格由它自己的构建器生成，这些缓冲从不使用。Embeddium 本想把数量改成 0，
 * 但它改的是 Forge 给这个构造方法加参数之前的局部变量位置，在 Forge 上改到的是已经用完的线程数变量，不生效。
 * <p>
 * 这里让构造方法读到的线程数为 1，只留一组缓冲：万一有模组仍走原版构建器，照常工作，只是不并行。
 * 没装 Embeddium 时不介入。
 */
@Mixin(ChunkRenderDispatcher.class)
public abstract class ChunkRenderDispatcherBufferPoolMixin {
    @Unique
    private static int sdbf$embeddiumState;

    @Redirect(
            method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/renderer/LevelRenderer;Ljava/util/concurrent/Executor;ZLnet/minecraft/client/renderer/ChunkBufferBuilderPack;I)V",
            at = @At(value = "INVOKE", target = "Ljava/lang/Runtime;availableProcessors()I", remap = false))
    private int sdbf$singleBufferPackWithEmbeddium(Runtime runtime) {
        if (sdbf$embeddiumState == 0) sdbf$embeddiumState = ModList.get().isLoaded("embeddium") ? 1 : 2;
        return sdbf$embeddiumState == 1 ? 1 : runtime.availableProcessors();
    }
}
