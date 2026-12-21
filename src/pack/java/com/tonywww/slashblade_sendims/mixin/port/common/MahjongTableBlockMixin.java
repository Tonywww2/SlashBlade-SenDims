package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.riichimahjongforge.mahjongtable.MahjongTableBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import com.themahjong.yaku.*;
import com.riichimahjongforge.mahjongtable.MahjongTableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.llamalad7.mixinextras.sugar.Local;
import com.tonywww.slashblade_sendims.compat.port.MahjongSettings;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

@Pseudo
@Mixin(targets = {"com.riichimahjongforge.mahjongtable.MahjongTableBlock"}, remap = false, priority = 1000)
public abstract class MahjongTableBlockMixin {
    @Inject(method = "m_6227_", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21120_(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private void sdbf$settings(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> ci, @Local(index = 8) MahjongTableBlockEntity table) {
        if (player instanceof ServerPlayer server && MahjongTableBlock.isMaster(state)
                && ((MahjongSettings) (Object) table).sdbf$openWrenchMenu(server)) {
            ci.setReturnValue(InteractionResult.CONSUME);
        }
    }
}
