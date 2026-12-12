package com.tonywww.slashblade_sendims.client.achievement;

import com.tonywww.slashblade_sendims.SenDims;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class PersonalAchievementView {
    private static final long QUEST_PREFIX = 0x5DBFA00100000000L;
    private static final long TASK_PREFIX = 0x5DBFA00200000000L;
    private static Map<Long, Status> statuses = Map.of();

    public record Status(long earnedAt, String detail) {
        public boolean earned() {
            return earnedAt > 0L;
        }
    }

    private PersonalAchievementView() {}

    public static void update(CompoundTag payload) {
        Map<Long, Status> next = new HashMap<>();
        for (String id : payload.getAllKeys()) {
            CompoundTag value = payload.getCompound(id);
            Status status = new Status(value.getLong("earnedAt"), value.getString("detail"));
            long suffix = Integer.toUnsignedLong(id.hashCode());
            next.put(QUEST_PREFIX | suffix, status);
            next.put(TASK_PREFIX | suffix, status);
        }
        statuses = Map.copyOf(next);
        ClientQuestFile file = ClientQuestFile.INSTANCE;
        if (file != null && file.selfTeamData != null) {
            file.selfTeamData.clearCachedProgress();
        }
    }

    @Nullable
    public static Status status(long id) {
        return statuses.get(id);
    }

    @Nullable
    public static Status status(TeamData data, long id) {
        if (data.getFile().isServerSide()) {
            return null;
        }
        ClientQuestFile file = ClientQuestFile.INSTANCE;
        return file != null && data == file.selfTeamData ? status(id) : null;
    }

    @SubscribeEvent
    public static void clear(ClientPlayerNetworkEvent.LoggingOut event) {
        statuses = Map.of();
    }
}
