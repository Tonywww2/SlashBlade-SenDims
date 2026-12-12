package com.tonywww.slashblade_sendims.mixin.nc;

import igentuman.nc.handler.sided.capability.FluidCapabilityHandler;
import igentuman.nc.handler.sided.capability.NcFluidTank;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NuclearCraft 机器界面里拿着流体容器点流体槽时，原来的服务端处理有三处会多出流体：
 * <p>
 * 一、往机器里倒之后，放回手上的是数据包里的原物品，而不是容器处理器给出的结果（getContainer）。桶和大多数模组的容器
 * 直接改原物品，看不出问题；气动工艺的储罐（以及液体漏斗、记忆棒）每次倒出都另外生成一个新物品，原物品不变，
 * 于是机器收到了流体，手上的储罐还是满的。
 * <p>
 * 二、从机器里装时对手上的整组物品操作。气动工艺的空储罐能叠 64 个，它的处理器不检查数量，装一次整组都满。
 * <p>
 * 三、操作的是客户端在数据包里发来的物品，不是服务端记录的手上物品，改过的客户端可以直接发一个装满的容器。
 * <p>
 * 这里整个替换这个方法：只认服务端记录的手上物品，每次只取出一个来操作；先模拟两边各能转移多少，再从一边取出、放进另一边，
 * 最后把手上那一个换成处理器给出的结果。手上原本是一组时，结果放进背包，放不下就掉在脚下。
 * 哪种流体能进哪个槽、能不能从界面放进去，仍按 NuclearCraft 自己的判断。
 */
@Mixin(value = FluidCapabilityHandler.class, remap = false)
public abstract class FluidCapabilityHandlerItemClickMixin {
    @Inject(method = "handleFluidItemClick", at = @At("HEAD"), cancellable = true, remap = false)
    private void sdbf$handleFluidItemClick(int slotId, ItemStack ignoredClientStack, ServerPlayer player, CallbackInfo ci) {
        ci.cancel();
        FluidCapabilityHandler self = (FluidCapabilityHandler) (Object) this;
        if (slotId < 0 || slotId >= self.tanks.size()) return;
        AbstractContainerMenu menu = player.containerMenu;
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) return;
        ItemStack single = carried.copyWithCount(1);
        IFluidHandlerItem item = single.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElse(null);
        if (item == null || item.getTanks() < 1) return;
        NcFluidTank tank = self.tanks.get(slotId);
        FluidStack inItem = item.getFluidInTank(0);
        boolean moved;
        if (!inItem.isEmpty() && self.isValidSlotFluid(slotId, inItem) && self.isValidForInputSlot(slotId, inItem)) {
            moved = sdbf$pourIntoSlot(self, slotId, item, inItem);
        } else if (inItem.isEmpty() || inItem.isFluidEqual(tank.getFluid())) {
            moved = sdbf$fillFromTank(tank, item);
        } else {
            return;
        }
        if (!moved) return;
        ItemStack result = item.getContainer();
        if (carried.getCount() == 1) {
            menu.setCarried(result);
        } else {
            carried.shrink(1);
            menu.setCarried(carried);
            ItemHandlerHelper.giveItemToPlayer(player, result);
        }
    }

    /** 物品 → 机器。桶这类只能整桶倒的容器，机器装不下一整桶时 drain 返回空，什么都不动。 */
    @Unique
    private static boolean sdbf$pourIntoSlot(FluidCapabilityHandler handler, int slotId, IFluidHandlerItem item, FluidStack inItem) {
        FluidStack drainable = item.drain(inItem.copy(), FluidAction.SIMULATE);
        if (drainable.isEmpty()) return false;
        int accepted = drainable.getAmount() - handler.insertFluidInternal(slotId, drainable.copy(), false).getAmount();
        if (accepted <= 0) return false;
        FluidStack drained = item.drain(new FluidStack(drainable, accepted), FluidAction.EXECUTE);
        if (drained.isEmpty()) return false;
        FluidStack left = handler.insertFluidInternal(slotId, drained, true);
        if (!left.isEmpty()) item.fill(left, FluidAction.EXECUTE);
        return true;
    }

    /** 机器 → 物品。先从机器取出，再装进物品；物品没装下的部分还回机器。 */
    @Unique
    private static boolean sdbf$fillFromTank(NcFluidTank tank, IFluidHandlerItem item) {
        FluidStack tankFluid = tank.getFluid();
        if (tankFluid.isEmpty()) return false;
        int fillable = item.fill(tankFluid.copy(), FluidAction.SIMULATE);
        if (fillable <= 0) return false;
        FluidStack drainable = tank.drain(fillable, FluidAction.SIMULATE);
        if (drainable.isEmpty() || item.fill(drainable.copy(), FluidAction.SIMULATE) != drainable.getAmount()) return false;
        FluidStack drained = tank.drain(drainable.getAmount(), FluidAction.EXECUTE);
        int filled = item.fill(drained.copy(), FluidAction.EXECUTE);
        if (filled < drained.getAmount()) tank.fill(new FluidStack(drained, drained.getAmount() - filled), FluidAction.EXECUTE);
        return filled > 0;
    }
}
