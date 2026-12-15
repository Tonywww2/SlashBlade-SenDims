package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.events.SuperSlashArtsReleaseEvent;
import com.tonywww.slashblade_sendims.network.LeaderParryFeedbackPacket;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import net.minecraft.world.item.ItemStack;
import mods.flammpfeil.slashblade.ability.SuperSlashArts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SuperSlashArts.class, remap = false)
public class SuperSlashArtsMixin {
    @Inject(method = "releaseSSA(Lnet/minecraft/server/level/ServerPlayer;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void onReleaseSSA(ServerPlayer entity, CallbackInfo ci) {
        if (MinecraftForge.EVENT_BUS.post(new SuperSlashArtsReleaseEvent(entity))) {
            ci.cancel();
        }
    }

    // releaseSSA can pass its input/AP event and still fail weapon or combo-priority checks.
    // The native Super path does not post PerformSlashArtEvent. Wait for the committed transition.
    @Inject(method = "lambda$releaseSSA$6", at = @At(value = "INVOKE",
            target = "Lmods/flammpfeil/slashblade/capability/slashblade/ISlashBladeState;updateComboSeq(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/resources/ResourceLocation;)V",
            shift = At.Shift.AFTER), remap = false)
    private static void sendims$onSuperCombo(ItemStack stack, ServerPlayer player, ISlashBladeState state,
                                              CallbackInfo ci) {
        if (state.getLastActionTime() == player.level().getGameTime()
                && !ComboStateRegistry.NONE.getId().equals(state.getComboSeq())) {
            LeaderParryFeedbackPacket.sendMotion(player, LeaderParryFeedbackPacket.Effect.SUPER);
        }
    }
}
