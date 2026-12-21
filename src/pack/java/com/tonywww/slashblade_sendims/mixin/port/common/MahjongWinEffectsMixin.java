package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.riichimahjongforge.mahjongcore.MahjongYakuAdvancements;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.themahjong.yaku.*;

@Pseudo
@Mixin(targets = {"com.riichimahjongforge.mahjongcore.MahjongWinEffects"}, remap = false, priority = 1000)
public abstract class MahjongWinEffectsMixin {
    @Inject(method = "playWinEffects", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/riichimahjongforge/mahjongcore/MahjongYakuAdvancements;awardForWin(Lnet/minecraft/server/level/ServerPlayer;IZLjava/util/List;)V"))
    private static void sdbf$yakuman(ServerLevel level, ServerPlayer player, String name, int han, boolean yakuman,
            List<String> yaku, List<String> yakumanNames, CallbackInfo ci) {
        MahjongYakuAdvancements.awardForWin(player, han, yakuman, yakumanNames);
    }

    @Inject(method = "canonicalYakuKey(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private static void sdbf$aliases(String key, CallbackInfoReturnable<String> ci) {
        if (key == null) return;
        switch (key) {
            case "chihou" -> ci.setReturnValue("chiihou");
            case "iipeiko" -> ci.setReturnValue("iipeikou");
            case "seat_wind" -> ci.setReturnValue("yakuhai_jikaze");
            case "round_wind" -> ci.setReturnValue("yakuhai_bakaze");
            case "ittsu" -> ci.setReturnValue("ikkitsuukan");
            case "chiitoi" -> ci.setReturnValue("chiitoitsu");
        }
    }
}
