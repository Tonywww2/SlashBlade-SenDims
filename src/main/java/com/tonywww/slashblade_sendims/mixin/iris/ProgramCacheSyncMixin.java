package com.tonywww.slashblade_sendims.mixin.iris;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Emberlens 在 GlStateManager._glUseProgram 上记录当前着色器程序，重复绑定直接跳过。
 * SketchRender 绑定自己的程序时绕过了 GlStateManager，记录停在旧值：
 * 之后画生物的绑定被当成重复跳过，不透明生物整只不显示；uniform 也会写进别的程序。
 * 这里先经过 GlStateManager 再调用原来的 GL，让记录与实际绑定一致。
 * Carbon 有过同样的问题，1.20.1.13 已自行修复。
 */
@Pseudo
@Mixin(targets = {
        "rogo.sketch.render.state.gl.ShaderState",
        "rogo.sketch.compat.sodium.IndirectDrawChunkRenderer"
}, remap = false)
public abstract class ProgramCacheSyncMixin {
    @WrapOperation(method = {"apply", "preRender"}, at = {
            @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL43;glUseProgram(I)V"),
            @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL20;glUseProgram(I)V")
    }, require = 0)
    private void sendims$syncProgramCache(int program, Operation<Void> original) {
        GlStateManager._glUseProgram(program);
        original.call(program);
    }
}
