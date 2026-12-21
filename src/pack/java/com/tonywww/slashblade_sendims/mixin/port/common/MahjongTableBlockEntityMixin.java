package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.riichimahjongforge.mahjongcore.MahjongYakuAdvancements;
import com.riichimahjongforge.mahjongtable.MahjongTableBlockEntity;
import com.riichimahjongforge.mahjongtable.MahjongTableHumanPlayer;
import com.themahjong.TheMahjongMatch;
import com.themahjong.TheMahjongRound;
import com.themahjong.driver.MahjongPlayerInterface;
import com.themahjong.driver.MatchPhase;
import com.themahjong.driver.TheMahjongDriver;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.themahjong.yaku.*;
import java.util.Random;
import com.riichimahjongforge.cuterenderer.InteractKey;
import com.riichimahjongforge.mahjongtable.MahjongTableBlock;
import com.riichimahjongforge.mahjongtable.MahjongTableBlockEntity.ResultAnimStage;
import com.riichimahjongforge.mahjongtable.MahjongTableBlockEntity.State;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;
import com.llamalad7.mixinextras.sugar.Local;
import com.tonywww.slashblade_sendims.compat.port.MahjongRecords;
import com.tonywww.slashblade_sendims.compat.port.MahjongSettings;

@Pseudo
@Mixin(targets = {"com.riichimahjongforge.mahjongtable.MahjongTableBlockEntity"}, remap = false, priority = 1000)
public abstract class MahjongTableBlockEntityMixin extends BlockEntity implements MahjongSettings {
    protected MahjongTableBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow private TheMahjongDriver driver;
    @Shadow private List<MahjongTableBlockEntity.SeatInfo> seats;
    @Shadow private boolean lastPowered;
    @Shadow private ResultAnimStage resultAnimStage;
    @Shadow private State state;
    @Shadow protected abstract int seatOfOccupant(UUID id);
    @Shadow protected abstract void clearResultAnimState();
    @Shadow protected abstract boolean computeRenchan(MatchPhase.RoundEnded result);
    @Shadow protected abstract boolean driverIsTerminal();
    @Shadow public abstract void endGame();
    @Shadow public abstract void advanceRoundAfterResult();

    @Inject(method = "onCuteClick", at = @At("HEAD"), cancellable = true)
    private void sdbf$click(ServerPlayer player, InteractKey key, CallbackInfo ci) {
        if (sdbf$openWrenchMenu(player) || sdbf$finishEndedMatch()) ci.cancel();
        else if (resultAnimStage == ResultAnimStage.AWAITING_ADVANCE) {
            advanceRoundAfterResult();
            ci.cancel();
        }
    }

    @Inject(method = "onTableRightClick", at = @At("HEAD"), cancellable = true)
    private void sdbf$finishOnClick(ServerPlayer player, CallbackInfo ci) {
        if (sdbf$finishEndedMatch()) ci.cancel();
    }

    @Inject(method = "advanceRoundAfterResult", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/themahjong/driver/TheMahjongDriver;advanceRound(ZI)V"))
    private void sdbf$finishAfterRound(CallbackInfo ci) {
        sdbf$finishEndedMatch();
    }

    @Inject(method = "playFinalWinEffects", at = @At("HEAD"))
    private void sdbf$draw(ServerLevel level, MatchPhase.RoundEnded result, CallbackInfo ci) {
        sdbf$awardNagashi(level, result);
    }

    @Inject(method = "playFinalWinEffects", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/riichimahjongforge/mahjongcore/MahjongWinEffects;playWinEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;IZLjava/util/List;Ljava/util/List;)V"))
    private void sdbf$win(ServerLevel level, MatchPhase.RoundEnded result, CallbackInfo ci,
            @Local(index = 7) ServerPlayer player, @Local(index = 4) WinResult win) {
        sdbf$awardExtraYaku(player, win);
    }

    @Unique
    private boolean sdbf$finishEndedMatch() {
        if (driver == null || !driverIsTerminal()) return false;
        clearResultAnimState();
        endGame();
        return true;
    }

    @Unique
    private boolean sdbf$pendingMatchEnd() {
        return driver != null && resultAnimStage == ResultAnimStage.AWAITING_ADVANCE
                && driver.currentPhase() instanceof MatchPhase.RoundEnded ended
                && driver.match().advanceRound(new Random(0L), computeRenchan(ended), 0).state() == TheMahjongMatch.State.ENDED;
    }

    @Override
    public boolean sdbf$openWrenchMenu(ServerPlayer player) {
        if (!MahjongTableBlock.holdsWrench(player)) return false;
        if (sdbf$tryForceEnd(player)) return true;
        if (sdbf$pendingMatchEnd()) advanceRoundAfterResult();
        sdbf$finishEndedMatch();
        if (state == State.IDLE) {
            NetworkHooks.openScreen(player, (MahjongTableBlockEntity) (Object) this, m_58899_());
        } else {
            player.m_5661_(Component.m_237113_("对局或结算尚未结束，暂时无法打开设置。牌桌接收红石信号时，手持扳手潜行右键中央可强制终止。"), true);
        }
        return true;
    }

    @Unique
    private void sdbf$awardNagashi(ServerLevel level, MatchPhase.RoundEnded ended) {
        try {
            if (level == null || ended == null || !ended.winResults().isEmpty() || this.driver == null) return;
            TheMahjongMatch match = this.driver.match();
            if (match == null || !match.ruleSet().nagashiManganAllowed()) return;
            Optional<TheMahjongRound> current = match.currentRound();
            if (current.isEmpty()) return;
            TheMahjongRound round = current.get();
            if (!round.liveWall().isEmpty()) return;
            int count = Math.min(round.players().size(), this.seats.size());
            for (int seat = 0; seat < count; seat++) {
                if (!round.isNagashiManganEligible(seat)) continue;
                UUID id = this.seats.get(seat).occupant().orElse(null);
                if (id == null) continue;
                ServerPlayer player = level.m_7654_().m_6846_().m_11259_(id);
                MahjongYakuAdvancements.awardForWin(player, 0, false, List.of("nagashi_mangan"));
            }
        } catch (RuntimeException ignored) {
            // Advancement failures must not interrupt the result display.
        }
    }

    @Unique
    private static void sdbf$awardExtraYaku(ServerPlayer player, WinResult win) {
        if (player == null || win == null) return;
        List<String> extras = MahjongRecords.sdbf$extraYaku(win);
        if (!extras.isEmpty()) MahjongYakuAdvancements.awardForWin(player, 0, false, extras);
    }

    @Unique
    private boolean sdbf$tryForceEnd(ServerPlayer player) {
        if (player == null || !player.m_6144_() || this.driver == null || !this.lastPowered) return false;
        if (this.seatOfOccupant(player.m_20148_()) < 0 && !player.m_20310_(2)) {
            player.m_5661_(Component.m_237113_("只有入座玩家或管理员可以强制终止本局麻将。"), true);
            return true;
        }
        ArrayList<ServerPlayer> notify = new ArrayList<>();
        notify.add(player);
        if (this.f_58857_ instanceof ServerLevel level) {
            MatchPhase finished = new MatchPhase.RoundEnded(List.of());
            int players = this.driver.match().playerCount();
            for (int seat = 0; seat < players; seat++) {
                MahjongPlayerInterface seated = this.driver.playerAt(seat);
                if (!(seated instanceof MahjongTableHumanPlayer human)) continue;
                try {
                    // Same path as a normal phase change: take back a delivered drawn tile.
                    human.tickAfterAdvance(level, (MahjongTableBlockEntity) (Object) this, seat, finished);
                } catch (RuntimeException ignored) {
                    // Ending the match must still succeed.
                }
            }
            for (MahjongTableBlockEntity.SeatInfo info : this.seats) {
                UUID id = info.occupant().orElse(null);
                if (id == null) continue;
                ServerPlayer occupant = level.m_7654_().m_6846_().m_11259_(id);
                if (occupant != null && !notify.contains(occupant)) notify.add(occupant);
            }
        }
        this.clearResultAnimState();
        this.endGame();
        Component message = Component.m_237113_("[麻将] " + player.m_7755_().getString() + " 强制终止了本局。");
        for (ServerPlayer target : notify) target.m_5661_(message, false);
        return true;
    }
}
