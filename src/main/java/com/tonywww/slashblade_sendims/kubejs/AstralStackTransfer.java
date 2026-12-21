package com.tonywww.slashblade_sendims.kubejs;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemStackedOnOtherEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;

/** One right click. Reserve space before rolling, and commit the carried slot before the inventory. */
public final class AstralStackTransfer {
    private final ItemStackedOnOtherEvent event;
    private final Player player;
    private final Slot slot;
    private final boolean reversed;
    private final boolean badge;
    private final ItemStack gem;
    private final ItemStack agent;
    private final int destination;

    public static boolean secondary(ItemStackedOnOtherEvent event) {
        return event.getClickAction() == ClickAction.SECONDARY && !event.getCarriedSlotAccess().get().isEmpty();
    }

    public AstralStackTransfer(ItemStackedOnOtherEvent event, boolean reversed, boolean badge) {
        this.event = event;
        this.player = event.getPlayer();
        this.slot = event.getSlot();
        this.reversed = reversed;
        this.badge = badge;
        var cursor = event.getCarriedSlotAccess().get();
        gem = reversed ? cursor : slot.getItem();
        agent = reversed ? slot.getItem() : cursor;
        destination = !badge && gem.getCount() > 1 ? player.getInventory().getFreeSlot() : -1;
    }

    public boolean canPlace(ItemStack preview) {
        if (!slot.isActive() || !slot.allowModification(player)) return false;
        if (badge) return !gem.isEmpty() || (preview != null && slot.mayPlace(preview));
        if (gem.getCount() > 1) return destination >= 0;
        return reversed || slot.mayPlace(preview);
    }

    public boolean commit(ItemStack output, ItemStack extracted) {
        if (player.level().isClientSide || output == null || output.isEmpty()
                || !slot.isActive() || !slot.allowModification(player)) return false;
        if (destination >= 0 && !player.getInventory().getItem(destination).isEmpty()) return false;
        var cursor = event.getCarriedSlotAccess();
        if (badge) {
            if (extracted != null && (extracted.isEmpty() || !slot.mayPlace(extracted))) return false;
            if (!cursor.set(output)) return false;
            slot.set(extracted != null ? extracted : gem.copyWithCount(gem.getCount() - 1));
        } else {
            if (!reversed && destination < 0 && !slot.mayPlace(output)) return false;
            var gemSlot = destination >= 0 ? gem.copyWithCount(gem.getCount() - 1) : output;
            var agentSlot = agent.copyWithCount(agent.getCount() - 1);
            if (!cursor.set(reversed ? gemSlot : agentSlot)) return false;
            if (destination >= 0) player.getInventory().setItem(destination, output);
            slot.set(reversed ? agentSlot : gemSlot);
        }
        slot.setChanged();
        player.getInventory().setChanged();
        return true;
    }

    public static void feedback(ItemStackedOnOtherEvent event, String[] ids, int ticks, String sound, float volume, float pitch) {
        var player = event.getPlayer();
        Set<Item> items = new HashSet<>();
        for (String id : ids) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
            if (item != null) items.add(item);
        }
        var cursor = event.getCarriedSlotAccess().get();
        if (!cursor.isEmpty()) items.add(cursor.getItem());
        if (event.getSlot().hasItem()) items.add(event.getSlot().getItem().getItem());
        for (Item item : items) player.getCooldowns().addCooldown(item, ticks);
        if (!player.level().isClientSide) {
            SoundEvent effect = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(sound));
            if (effect != null) player.playNotifySound(effect, player.getSoundSource(), volume, pitch);
        }
    }
}
