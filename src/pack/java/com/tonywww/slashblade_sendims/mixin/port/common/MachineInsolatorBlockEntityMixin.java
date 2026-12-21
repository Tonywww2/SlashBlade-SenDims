package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import cofh.core.util.helpers.FluidHelper;
import cofh.thermal.lib.util.recipes.internal.IMachineRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.function.Predicate;
import cofh.lib.common.fluid.FluidStorageCoFH;

@Pseudo
@Mixin(targets = {"cofh.thermal.expansion.common.block.entity.machine.MachineInsolatorBlockEntity"}, remap = false, priority = 1000)
public abstract class MachineInsolatorBlockEntityMixin extends cofh.thermal.lib.common.block.entity.MachineBlockEntity {
    protected MachineInsolatorBlockEntityMixin(net.minecraft.world.level.block.entity.BlockEntityType<?> type, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        super(type, pos, state);
    }

    @Shadow protected FluidStorageCoFH waterTank;

    @Redirect(method = "<init>", at = @At(value = "FIELD", target = "Lcofh/core/util/helpers/FluidHelper;IS_WATER:Ljava/util/function/Predicate;"))
    private Predicate<FluidStack> sdbf$allowedFluid() {
        return FluidHelper.IS_WATER.or(MachineInsolatorBlockEntityMixin::sdbf$isHydrogen);
    }

    @Inject(method = "cacheRecipe", at = @At("RETURN"), cancellable = true)
    private void sdbf$checkFluid(CallbackInfoReturnable<Boolean> ci) {
        if (ci.getReturnValueZ() && !sdbf$fluidMatches(curRecipe, waterTank.getFluidStack())) ci.setReturnValue(false);
    }

    private static boolean sdbf$isHydrogen(FluidStack stack) {
        if (stack.isEmpty()) return false;
        var tags = ForgeRegistries.FLUIDS.tags();
        return tags != null && tags.getTag(tags.createTagKey(new ResourceLocation("forge", "hydrogen"))).contains(stack.getFluid());
    }

    private static boolean sdbf$fluidMatches(IMachineRecipe recipe, FluidStack actual) {
        if (recipe == null) return false;
        var inputs = recipe.getInputFluids();
        if (inputs.isEmpty()) return true;
        FluidStack required = inputs.get(0);
        if (required.isEmpty()) return true;
        if (FluidHelper.IS_WATER.test(required)) return FluidHelper.IS_WATER.test(actual);
        // The single-item recipe manager expands tags into concrete fluids and indexes only the item.
        // Match the entire hydrogen tag here, not just whichever concrete fluid was indexed last.
        if (sdbf$isHydrogen(required)) return sdbf$isHydrogen(actual);
        return required.isFluidEqual(actual);
    }
}
