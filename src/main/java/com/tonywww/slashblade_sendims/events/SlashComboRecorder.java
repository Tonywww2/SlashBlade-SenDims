package com.tonywww.slashblade_sendims.events;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.api.ComboHitContext;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 斩击实体加入服务端世界时记下发出者当时的招式（见 ComboHitContext）。
 * 拔刀剑原版的 doSlash 和 SenDims、附属模组生成斩击的地方都先设发出者再加入世界，所以统一在这里记；
 * 从存档读回的斩击不记。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SlashComboRecorder {
    private SlashComboRecorder() {
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof EntitySlashEffect slash && !event.loadedFromDisk() && !event.getLevel().isClientSide()) {
            ComboHitContext.record(slash);
        }
    }
}
