package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.compat.ShaderPackBladeRendering;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 拔刀剑所有 OBJ 模型（手持、腰间、掉落物、刀架、幻影剑、斩击特效）都经这四个方法交给各分组绘制。
 * 开着光影绘制世界时换成不可加速的顶点消费者，原因见 {@link ShaderPackBladeRendering}。
 */
@Mixin(value = WavefrontObject.class, remap = false)
public abstract class WavefrontObjectShaderPackMixin {
    @ModifyVariable(method = {"tessellateAll", "tessellateOnly", "tessellatePart", "tessellateAllExcept"},
            at = @At("HEAD"), argsOnly = true)
    private VertexConsumer sdbf$plainUnderShaderPack(VertexConsumer consumer) {
        return ShaderPackBladeRendering.wrap(consumer);
    }
}
