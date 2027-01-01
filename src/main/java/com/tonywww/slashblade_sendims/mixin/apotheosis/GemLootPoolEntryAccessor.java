package com.tonywww.slashblade_sendims.mixin.apotheosis;

import dev.shadowsoffire.apotheosis.adventure.loot.GemLootPoolEntry;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityClamp;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.Gem;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(value = GemLootPoolEntry.class, remap = false)
public interface GemLootPoolEntryAccessor {
    @Accessor("gems") List<DynamicHolder<Gem>> sendims$gems();
    @Accessor("rarityLimit") RarityClamp.Simple sendims$rarityLimit();
}
