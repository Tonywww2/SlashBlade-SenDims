package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.client.WindowTitle;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 窗口标题换成整合包名称和版本号，见 WindowTitle。 */
@Mixin(Minecraft.class)
public abstract class MinecraftWindowTitleMixin {
    @Inject(method = "createTitle", at = @At("RETURN"), cancellable = true)
    private void sendims$packTitle(CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(WindowTitle.apply(cir.getReturnValue()));
    }
}
