package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.themahjong.TheMahjongRuleSet;
import com.themahjong.TheMahjongTile;
import java.util.ArrayList;
import java.util.List;
import com.themahjong.yaku.*;
import com.tonywww.slashblade_sendims.compat.port.MahjongRecords;

@Pseudo
@Mixin(targets = {"com.themahjong.yaku.WinCalculator"}, remap = false, priority = 1000)
public abstract class WinCalculatorMixin {
    @Shadow static TheMahjongTile doraFromIndicator(TheMahjongTile tile, int players) {
        throw new AssertionError();
    }

    @Inject(method = "calculateBest(Ljava/util/List;Lcom/themahjong/yaku/WinContext;Ljava/util/List;Ljava/util/List;Ljava/util/List;IIIIIILcom/themahjong/TheMahjongRuleSet;I)Lcom/themahjong/yaku/WinResult;", at = @At("RETURN"))
    private static void sdbf$track(List<?> decompositions, WinContext context, List<TheMahjongTile> tiles,
            List<TheMahjongTile> dora, List<TheMahjongTile> ura, int players, int winner, int loser,
            int dealer, int honba, int riichi, TheMahjongRuleSet rules, int kita, CallbackInfoReturnable<WinResult> ci) {
        sdbf$record(ci.getReturnValue(), context, tiles, dora, ura, players, rules, kita);
    }

    @Unique
    private static WinResult sdbf$record(WinResult result, WinContext ctx, List<TheMahjongTile> tiles,
                                 List<TheMahjongTile> doraIndicators, List<TheMahjongTile> uraIndicators,
                                 int playerCount, TheMahjongRuleSet rules, int kitaCount) {
        if (result == null || tiles == null) return result;
        try {
            ArrayList<String> extras = new ArrayList<>();
            if (result.yakuman().isEmpty()) {
                if (!result.yaku().isEmpty()) {
                    int dora = sdbf$countIndicated(tiles, doraIndicators, playerCount);
                    if (rules != null && rules.kitaCountsAsDora()) dora += Math.max(0, kitaCount);
                    if (dora > 0) extras.add("dora");
                    int aka = 0;
                    for (TheMahjongTile tile : tiles) if (tile.redDora()) aka++;
                    if (aka > 0) extras.add("akadora");
                    if (sdbf$countIndicated(tiles, uraIndicators, playerCount) > 0) extras.add("uradora");
                }
            } else if (ctx != null && ctx.winningTile() != null) {
                TheMahjongTile winning = ctx.winningTile();
                int same = 0;
                for (TheMahjongTile tile : tiles) if (tile.matchesSuitRank(winning)) same++;
                // The winning tile completed the only pair: 13-sided Kokushi / tanki Suu Ankou.
                if (same == 2 && result.yakuman().contains(Yakuman.KOKUSHIMUSOU)) extras.add("kokushi_musou_juusanmen_machi");
                if (same == 2 && result.yakuman().contains(Yakuman.SUUANKOU)) extras.add("suu_ankou_tanki");
                if (result.yakuman().contains(Yakuman.CHUURENPOUTOU) && sdbf$pureNineGates(tiles, winning)) {
                    extras.add("junsei_chuuren_poutou");
                }
            }
            if (!extras.isEmpty()) MahjongRecords.sdbf$store(result, List.copyOf(extras));
        } catch (RuntimeException ignored) {
            // Achievement bookkeeping must never change scoring.
        }
        return result;
    }

    @Unique
    private static int sdbf$countIndicated(List<TheMahjongTile> tiles, List<TheMahjongTile> indicators, int playerCount) {
        if (indicators == null) return 0;
        int count = 0;
        for (TheMahjongTile indicator : indicators) {
            TheMahjongTile dora = doraFromIndicator(indicator, playerCount);
            for (TheMahjongTile tile : tiles) if (tile.matchesSuitRank(dora)) count++;
        }
        return count;
    }

    @Unique
    private static boolean sdbf$pureNineGates(List<TheMahjongTile> tiles, TheMahjongTile winning) {
        if (tiles.size() != 14 || winning.rank() < 1 || winning.rank() > 9) return false;
        int[] counts = new int[10];
        for (TheMahjongTile tile : tiles) {
            if (tile.suit() != winning.suit() || tile.rank() < 1 || tile.rank() > 9) return false;
            counts[tile.rank()]++;
        }
        counts[winning.rank()]--;
        for (int rank = 1; rank <= 9; rank++) {
            int expected = rank == 1 || rank == 9 ? 3 : 1;
            if (counts[rank] != expected) return false;
        }
        return true;
    }
}
