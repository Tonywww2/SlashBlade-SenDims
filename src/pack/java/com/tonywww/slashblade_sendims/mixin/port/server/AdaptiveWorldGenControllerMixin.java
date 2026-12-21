package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;

@Pseudo
@Mixin(targets = {"com.ishland.c2me.base.common.AdaptiveWorldGenController"}, remap = false, priority = 1000)
public abstract class AdaptiveWorldGenControllerMixin {
    @Overwrite(remap = false)
    private static long totalGcMillis() {
        long total = 0;
        for (GarbageCollectorMXBean collector : ManagementFactory.getGarbageCollectorMXBeans()) {
            String name = collector.getName();
            // ZGC cycle timers include concurrent work. Its separate pause beans measure stalls.
            if (name.startsWith("ZGC ") && name.endsWith("Cycles")) continue;
            long elapsed = collector.getCollectionTime();
            if (elapsed > 0) total += elapsed;
        }
        return total;
    }
}
