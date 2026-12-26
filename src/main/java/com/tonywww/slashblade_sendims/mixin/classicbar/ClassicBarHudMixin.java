package com.tonywww.slashblade_sendims.mixin.classicbar;

import com.tonywww.slashblade_sendims.client.classicbar.ClassicBarHud;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfar.classicbar.impl.BarInfo;
import tfar.classicbar.impl.overlays.templates.BarOverlayImpl;

@Mixin(value = BarOverlayImpl.class, remap = false)
public abstract class ClassicBarHudMixin {
    @Shadow @Final protected BarInfo barInfo;
    @Unique private ClassicBarHud sendims$hud;

    // Run after ClassicBar's visibility check and Forge's overlay setup. Returning true
    // keeps the original priority and the exact leftHeight / rightHeight accounting.
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Ltfar/classicbar/impl/overlays/templates/BarOverlayImpl;renderBar(Lnet/minecraftforge/client/gui/overlay/ForgeGui;Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;III)V"),
            cancellable = true)
    private void sendims$renderGauge(ForgeGui gui, GuiGraphics graphics, Player player, int width, int height,
                                     int offset, CallbackInfoReturnable<Boolean> result) {
        if (!SenDimsConfig.CLASSIC_BAR_HUD.get()) {
            sendims$hud = null;
            return;
        }
        if (sendims$hud == null) {
            sendims$hud = new ClassicBarHud((BarOverlayImpl) (Object) this, barInfo);
        }
        if (sendims$hud.render(graphics, player, width, height, offset)) {
            result.setReturnValue(true);
        }
    }
}
