package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.client.compat.ShaderPackSkyBackdrop;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 陨石、流星雨、灯笼夜、史莱姆雨和猪龙鱼公爵的天幕交给 {@link ShaderPackSkyBackdrop}，光影下不再穿过方块。 */
@Pseudo
@Mixin(targets = "org.confluence.mod.client.event.GameClientEvents", remap = false)
public abstract class SkyBackdropMixin {
    @WrapOperation(method = "renderLevelStage", at = {
            @At(value = "INVOKE", target = "Lorg/confluence/mod/client/handler/MeteorLandingHandler;render(Lnet/minecraftforge/client/event/RenderLevelStageEvent;Lnet/minecraft/client/player/LocalPlayer;)V"),
            @At(value = "INVOKE", target = "Lorg/confluence/mod/client/gameevent/ClientGameEventSystem;afterRenderSky(Lnet/minecraftforge/client/event/RenderLevelStageEvent;Lnet/minecraft/client/player/LocalPlayer;)V")
    }, require = 0)
    private static void sendims$deferEventSky(RenderLevelStageEvent event, LocalPlayer player, Operation<Void> original) {
        if (!ShaderPackSkyBackdrop.defer(() -> original.call(event, player))) original.call(event, player);
    }

    @WrapOperation(method = "renderLevelStage", at = @At(value = "INVOKE", target = "Lorg/confluence/mod/client/effect/biome/DukeFishronSkyRenderer;render(Lnet/minecraftforge/client/event/RenderLevelStageEvent;)V"), require = 0)
    private static void sendims$deferBossSky(RenderLevelStageEvent event, Operation<Void> original) {
        if (!ShaderPackSkyBackdrop.defer(() -> original.call(event))) original.call(event);
    }
}
