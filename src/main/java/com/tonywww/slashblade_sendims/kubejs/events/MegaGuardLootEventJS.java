package com.tonywww.slashblade_sendims.kubejs.events;

import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** A single credited roster entry. Scripts select loot, SenDims handles delivery and overflow. */
public final class MegaGuardLootEventJS extends EventJS {
    private final String site;
    private final String encounter;
    private final int rank;
    private final RandomSource random;
    private final List<ItemStack> loot = new ArrayList<>();

    private MegaGuardLootEventJS(String site, String encounter, int rank, RandomSource random) {
        this.site = site;
        this.encounter = encounter;
        this.rank = rank;
        this.random = random;
    }

    public String getSite() { return site; }
    public String getEncounter() { return encounter; }
    public int getRank() { return rank; }
    public int nextInt(int bound) { return random.nextInt(bound); }

    public void addLoot(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) loot.add(stack.copy());
    }

    @HideFromJS
    public static List<ItemStack> roll(String site, String encounter, int rank, RandomSource random) {
        if (!SBSDEvents.MegaGuardLoot.hasListeners()) return List.of();
        var event = new MegaGuardLootEventJS(site, encounter, rank, random);
        SBSDEvents.MegaGuardLoot.post(event);
        return event.loot;
    }
}
