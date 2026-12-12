package com.tonywww.slashblade_sendims.client.debug;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.debug.PlacementDebugger;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** 方块放置调试（PlacementDebugger）的客户端部分：放置或挖掘 1 秒后，记录客户端这个位置显示的是什么方块。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class PlacementDebuggerClient {
    private static final long DELAY_MILLIS = 1000L;
    private static final List<Check> CHECKS = new ArrayList<>();

    private record Check(BlockPos pos, long due, String label) {
    }

    private PlacementDebuggerClient() {
    }

    public static void follow(BlockPos pos, String label) {
        if (!PlacementDebugger.enabled) return;
        CHECKS.add(new Check(pos.immutable(), System.currentTimeMillis() + DELAY_MILLIS, label));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || CHECKS.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            CHECKS.clear();
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Check> iterator = CHECKS.iterator();
        while (iterator.hasNext()) {
            Check check = iterator.next();
            if (now < check.due()) continue;
            iterator.remove();
            PlacementDebugger.log("client view {} at {} after 1s: {}", check.label(), PlacementDebugger.pos(check.pos()),
                    PlacementDebugger.state(minecraft.level.getBlockState(check.pos())));
        }
    }
}
