package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.tracen.umapyoi.item.ItemRegistry;
import com.tonywww.slashblade_sendims.compat.port.JewelOrder;

@Pseudo
@Mixin(targets = {"net.tracen.umapyoi.villager.itemlisting.RandomPriceOrderItemListing"}, remap = false, priority = 1000)
public abstract class RandomPriceOrderItemListingMixin {
    @Shadow @Final private ItemStack itemStack;
    @Shadow @Final private int baseEmeraldCost;
    @Shadow @Final private int minCount;
    @Shadow @Final private int maxCount;
    @Shadow @Final private int maxUses;
    @Shadow @Final private int villagerXp;
    @Shadow @Final private float priceMultiplier;

    @Overwrite(remap = false)
    public MerchantOffer m_213663_(Entity pTrader, RandomSource pRand) {
        ItemStack result = this.itemStack.m_41777_();
        result.m_41764_(Math.min(JewelOrder.roll(pRand, this.minCount, this.maxCount), 64));
        ItemStack price = new ItemStack((ItemLike) ItemRegistry.JEWEL.get(), Math.min(JewelOrder.roll(pRand, this.baseEmeraldCost + 5, this.baseEmeraldCost + 19), 64));
        return new MerchantOffer(price, result, this.maxUses, this.villagerXp, this.priceMultiplier);
    }
}
