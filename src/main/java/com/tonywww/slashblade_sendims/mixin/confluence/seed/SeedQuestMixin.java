package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.confluence.mod.client.handler.ClientPacketHandler;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.worldgen.secret_seed.SecretSeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = Quest.class, remap = false)
public abstract class SeedQuestMixin {
    @Unique
    private boolean sendims$isSeedNote() {
        return ((Quest)(Object)this).id == 0x07AD019059FA1308L;
    }

    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true, require = 1)
    private void sendims$hidePlainWorldNote(TeamData data, CallbackInfoReturnable<Boolean> cir) {
        if (sendims$isSeedNote() && ModSecretSeeds.VALUES.stream().noneMatch(s -> s.match(ClientPacketHandler.getSecretFlag())))
            cir.setReturnValue(false);
    }

    @Inject(method = "getDescription", at = @At("HEAD"), cancellable = true, require = 1)
    private void sendims$currentWorldRules(CallbackInfoReturnable<List<Component>> cir) {
        if (!sendims$isSeedNote()) return;
        long flags = ClientPacketHandler.getSecretFlag();
        List<Component> lines = new ArrayList<>();
        for (SecretSeed s : ModSecretSeeds.VALUES) {
            if (!s.match(flags)) continue;
            String path = s.getId().getPath();
            if (!lines.isEmpty()) lines.add(Component.empty());
            lines.add(Component.translatable("sdbf.seed.title." + path).withStyle(ChatFormatting.GOLD));
            if (s == ModSecretSeeds.DONT_DIG_UP && ModSecretSeeds.GET_FIXED_BOI.match(flags))
                path = "dont_dig_up_zenith";
            lines.add(Component.translatable("sdbf.seed.guide." + path));
        }
        cir.setReturnValue(lines);
    }
}
