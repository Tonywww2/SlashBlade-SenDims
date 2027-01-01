package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import it.unimi.dsi.fastutil.objects.ObjectBooleanImmutablePair;
import it.unimi.dsi.fastutil.objects.ObjectBooleanPair;
import net.minecraft.world.level.levelgen.WorldOptions;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.mixed.IWorldOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.OptionalLong;

@Mixin(value = ModSecretSeeds.class, remap = false)
public abstract class PackSeedListMixin {
    // Flags are assigned from list indices. Remove only after all 13 have been assigned.
    // Keep BY_ID intact for decoding old loot conditions and world options.
    @Inject(method = "<clinit>", at = @At("TAIL"), require = 1)
    private static void sendims$removeVoidPreset(CallbackInfo ci) {
        ModSecretSeeds.VALUES.remove(ModSecretSeeds.SKYBLOCK);
    }

    @Inject(method = "matchSeed", at = @At("HEAD"), cancellable = true, require = 1)
    private static void sendims$stripSkyblock(String input, WorldOptions options,
            CallbackInfoReturnable<ObjectBooleanPair<WorldOptions>> cir) {
        if (!input.toLowerCase(java.util.Locale.ROOT).contains("sky")) return;
        ArrayList<String> kept = new ArrayList<>();
        boolean removed = false;
        for (String token : input.split("\\|")) {
            if (ModSecretSeeds.SKYBLOCK.match(token.strip().toLowerCase(java.util.Locale.ROOT))) removed = true;
            else if (!token.isBlank()) kept.add(token.strip());
        }
        if (!removed) return;
        var pair = ModSecretSeeds.tryMatch(String.join("|", kept), ModSecretSeeds.VALUES);
        var seed = pair.key();
        if (seed.isEmpty() && pair.rightLong() == 0 && kept.size() == 1)
            seed = WorldOptions.parseSeed(kept.get(0));
        var copy = IWorldOptions.of(options).confluence$copyWithoutSecretFlag()
                .withSeed(seed.isPresent() ? seed : OptionalLong.of(WorldOptions.randomSeed()));
        IWorldOptions.of(copy).confluence$withSecretFlag(pair.rightLong());
        // Signal handled even if the only token left was the numeric terrain seed.
        cir.setReturnValue(new ObjectBooleanImmutablePair<>(copy, true));
    }
}
