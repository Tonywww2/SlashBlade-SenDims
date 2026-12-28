package com.tonywww.slashblade_sendims.mixin.thermal;

import cofh.lib.common.fluid.FluidStorageCoFH;
import cofh.lib.common.inventory.ItemStorageCoFH;
import cofh.thermal.expansion.common.block.entity.machine.MachineCentrifugeBlockEntity;
import cofh.thermal.lib.common.block.entity.MachineBlockEntity;
import com.tonywww.slashblade_sendims.compat.thermal.CombCentrifugeRecipe;
import com.tonywww.slashblade_sendims.registeries.SBSDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(value = MachineCentrifugeBlockEntity.class, remap = false)
public abstract class MachineCentrifugeBlockEntityMixin extends MachineBlockEntity {
    @Shadow protected ItemStorageCoFH inputSlot;
    @Shadow protected FluidStorageCoFH outputTank;

    protected MachineCentrifugeBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // Both the GUI slots and right-click installation use this validator.
    @Override
    protected Predicate<ItemStack> augValidator() {
        Predicate<ItemStack> thermal = super.augValidator();
        return stack -> stack.m_150930_(SBSDItems.HEATED_COMB_AUGMENT.get())
                ? !sendims$hasHeatedCombAugment() : thermal.test(stack);
    }

    @Unique
    private boolean sendims$hasHeatedCombAugment() {
        for (ItemStorageCoFH slot : augments) {
            if (slot.getItemStack().m_150930_(SBSDItems.HEATED_COMB_AUGMENT.get())) return true;
        }
        return false;
    }

    @Unique
    private boolean sendims$allowed(ItemStack input) {
        return !CombCentrifugeRecipe.isCombBlock(input) || sendims$hasHeatedCombAugment();
    }

    // Shared by the GUI, capabilities and the machine's automatic input transfer.
    @Inject(method = "lambda$new$0", at = @At("HEAD"), cancellable = true)
    private void sendims$checkInsertion(ItemStack input, CallbackInfoReturnable<Boolean> cir) {
        if (!sendims$allowed(input)) cir.setReturnValue(false);
    }

    // The input slot may already contain a block when the augment is removed or the chunk reloads.
    @Inject(method = "cacheRecipe", at = @At("HEAD"), cancellable = true)
    private void sendims$checkProcessing(CallbackInfoReturnable<Boolean> cir) {
        if (!sendims$allowed(inputSlot.getItemStack())) {
            clearRecipe();
            cir.setReturnValue(false);
        }
    }

    @Override
    public void tickServer() {
        // Loading an already active machine from NBT skips the normal augment slot callback.
        if (isActive && (curRecipe == null || curRecipe instanceof CombCentrifugeRecipe recipe && recipe.block)
                && !sendims$allowed(inputSlot.getItemStack())) {
            processOff();
        }
        super.tickServer();
    }

    @Override
    protected boolean validateOutputs() {
        if (!(curRecipe instanceof CombCentrifugeRecipe recipe)) return super.validateOutputs();
        return sendims$allowed(inputSlot.getItemStack())
                && recipe.produce(this, outputSlots(), outputTank, secondaryNullFeature, true);
    }

    @Override
    protected void processFinish() {
        if (curRecipe == null) cacheRecipe(); // Thermal does not persist the cached recipe.
        if (!(curRecipe instanceof CombCentrifugeRecipe)) {
            super.processFinish();
            return;
        }
        if (!validateInputs() || !(curRecipe instanceof CombCentrifugeRecipe recipe)
                || !recipe.produce(this, outputSlots(), outputTank, secondaryNullFeature, false)) {
            processOff();
            return;
        }
        resolveInputs();
        markDirtyFast();
    }
}
