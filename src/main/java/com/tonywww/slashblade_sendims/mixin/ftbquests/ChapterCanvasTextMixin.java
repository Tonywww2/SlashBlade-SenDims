package com.tonywww.slashblade_sendims.mixin.ftbquests;

import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keep canvas keys intact in quest data and resolve them on the viewing client. */
@Pseudo
@Mixin(targets = "com.quest_enhance.client.canvas.ChapterCanvasText$TextData", remap = false)
public abstract class ChapterCanvasTextMixin {
    @Shadow
    public abstract String text();

    @Inject(method = "component()Lnet/minecraft/network/chat/Component;", at = @At("RETURN"), cancellable = true)
    private void sdbf$localizeMapLabel(CallbackInfoReturnable<Component> result) {
        String key = text();
        if (key.startsWith("sdbf.quest.map.")) {
            result.setReturnValue(Component.translatable(key).setStyle(result.getReturnValue().getStyle()));
        }
    }
}
