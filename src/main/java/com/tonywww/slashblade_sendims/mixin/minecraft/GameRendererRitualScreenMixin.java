package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.client.leader.LeaderStatusCharacterRenderer;
import com.tonywww.slashblade_sendims.client.ritual.RitualScreenEffect;
import com.tonywww.slashblade_sendims.client.zenith.ZenithRiftScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 屏幕效果的挂点。
 * <ul>
 *   <li>仪式：renderLevel 返回之后、界面绘制之前。不用 Forge 的 AFTER_LEVEL：它在 LevelRenderer.renderLevel 内部，
 *       光影包的最终合成要到其后才完成。</li>
 *   <li>三个 SA 只处理世界画面。准星、血条与威胁提示始终实时绘制。</li>
 * </ul>
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererRitualScreenMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(FJLcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void sendims$ritualScreenEffect(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        RitualScreenEffect.render(partialTick);
        ZenithRiftScreen.render(partialTick);
        LeaderStatusCharacterRenderer.renderRefraction();
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui && mc.screen == null) {
            LeaderStatusCharacterRenderer.render(partialTick);
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;F)V"))
    private void sendims$leaderOverlay(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        if (renderLevel) {
            LeaderStatusCharacterRenderer.render(partialTick);
        }
    }
}
