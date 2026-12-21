package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.tracen.umapyoi.item.ItemRegistry;
import net.tracen.umapyoi.registry.UmaSkillRegistry;
import net.tracen.umapyoi.registry.skills.UmaSkill;
import net.tracen.umapyoi.utils.UmaSkillUtils;
import com.tonywww.slashblade_sendims.compat.port.JewelOrder;

@Pseudo
@Mixin(targets = {"net.tracen.umapyoi.villager.itemlisting.SkillBooksItemListing"}, remap = false, priority = 1000)
public abstract class SkillBooksItemListingMixin {
    @Shadow @Final private int villagerXp;

    @Overwrite(remap = false)
    public MerchantOffer m_213663_(Entity pTrader, RandomSource pRand) {
        Level world = pTrader == null ? null : pTrader.m_9236_();
        if (world == null) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) return null;
            world = server.m_129783_();
        }
        RegistryAccess registries = world.m_9598_();
        List<UmaSkill> skills = UmaSkillRegistry.GLOBAL.values(registries).stream().toList();
        if (skills.isEmpty()) {
            return null;
        }
        UmaSkill skill = skills.get(pRand == null ? 0 : pRand.m_188503_(skills.size()));
        ItemStack book = UmaSkillUtils.getSkillBook(skill, registries);
        int min = 16 * skill.getSkillLevel() + 2;
        int price = Math.max(1, Math.min(JewelOrder.roll(pRand, min, min + 4), 64));
        return new MerchantOffer(new ItemStack((ItemLike) ItemRegistry.JEWEL.get(), price), ItemStack.f_41583_, book, 12, this.villagerXp, 0.2F);
    }
}
