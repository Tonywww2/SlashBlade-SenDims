package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.tracen.umapyoi.api.UmapyoiAPI;
import net.tracen.umapyoi.item.ItemRegistry;
import net.tracen.umapyoi.registry.races.Race;
import net.tracen.umapyoi.utils.RaceRanking;
import com.tonywww.slashblade_sendims.compat.port.JewelOrder;

@Pseudo
@Mixin(targets = {"net.tracen.umapyoi.villager.itemlisting.RaceTicketItemListing"}, remap = false, priority = 1000)
public abstract class RaceTicketItemListingMixin {
    @Shadow @Final private int level;

    @Overwrite(remap = false)
    public MerchantOffer m_213663_(Entity pTrader, RandomSource pRandom) {
        Level world = pTrader != null ? pTrader.m_9236_() : null;
        if (world == null) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) {
                return null;
            }
            world = server.m_129783_();
        }
        RaceRanking ranking = RaceRanking.values()[this.level];
        Registry<Race> registry = UmapyoiAPI.getRaceRegistry(world);
        List<Race> candidates = new ArrayList<Race>();
        for (Race race : registry) {
            if (race.ranking() == ranking && !Objects.equals(race.texturePredicateOverride(), "champions")) {
                candidates.add(race);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        Race race = candidates.get(pRandom == null ? 0 : pRandom.m_188503_(candidates.size()));
        ItemStack result = ((Item) ItemRegistry.UMA_RACE_TICKET.get()).m_7968_();
        result.m_41784_().m_128359_("race", race.id().toString());
        int max = 5 * this.level;
        int price = Math.max(1, JewelOrder.roll(pRandom, max - 2, max));
        return new MerchantOffer(new ItemStack((ItemLike) ItemRegistry.JEWEL.get(), price), ItemStack.f_41583_, result, 12, 6 * this.level, 0.2F);
    }
}
