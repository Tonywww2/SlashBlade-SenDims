package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import mods.flammpfeil.slashblade.SlashBladeConfig;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.data.Team;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class BladeLockOn {
    private static final boolean CONFLUENCE = ModList.get().isLoaded("confluence");

    private BladeLockOn() {}

    public static boolean allows(ServerPlayer owner, Entity candidate) {
        if (candidate instanceof PartEntity<?> part) candidate = part.getParent();
        if (!(candidate instanceof Player target)) return true;
        // ServerPlayer.canHarmPlayer also respects the server's PvP switch.
        return owner != target && SlashBladeConfig.PVP_ENABLE.get()
                && !target.isSpectator() && !target.isCreative()
                && owner.canHarmPlayer(target) && !owner.isAlliedTo(target)
                && (!CONFLUENCE || Confluence.allows(owner, target));
    }

    private static final class Confluence {
        static boolean allows(Player owner, Player target) {
            var from = PlayerSpecialData.of(owner);
            if (!from.isPvP()) return false;
            var to = PlayerSpecialData.of(target);
            // WHITE means no team, including when both players are unassigned.
            return to.isPvP() && (from.getTeam() == Team.WHITE || from.getTeam() != to.getTeam());
        }
    }

    // A valid lock can become invalid while the player holds the lock key.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBladeUpdate(SlashBladeEvent.UpdateEvent event) {
        if (!event.isSelected() || !(event.getEntity() instanceof ServerPlayer owner)) return;
        var state = event.getSlashBladeState();
        if (state == null || state.getTargetEntityId() < 0) return;
        if (!allows(owner, state.getTargetEntity(event.getLevel()))) {
            state.setTargetEntityId(null);
        }
    }
}
