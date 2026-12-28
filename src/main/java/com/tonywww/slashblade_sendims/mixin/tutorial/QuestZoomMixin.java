package com.tonywww.slashblade_sendims.mixin.tutorial;

import com.tonywww.slashblade_sendims.tutorial.Lessons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Observe only zoom input accepted by the map. FTB already checked the chapter, panel and modifiers. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.quests.QuestPanel", remap = false)
public abstract class QuestZoomMixin {
    // Observe the call site: smooth scrolling can cancel addZoom itself, and limits can leave the scale unchanged.
    @Inject(method = {"scrollPanel", "keyPressed"}, at = @At(value = "INVOKE",
            target = "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestScreen;addZoom(D)V"), require = 0)
    private void sendims$questZoom(CallbackInfoReturnable<Boolean> cir) {
        Lessons.questZoomed();
    }
}
