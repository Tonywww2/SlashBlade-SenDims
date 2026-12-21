package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Pseudo
@Mixin(targets = {"net.minecraft.util.profiling.ActiveProfiler"}, remap = false, priority = 1000)
public abstract class ActiveProfilerMixin {
    private volatile Thread sdbf$profilerOwner;
    private static final AtomicBoolean sdbf$reportedForeignWriter = new AtomicBoolean();

    private boolean sdbf$isProfilerOwner() {
        Thread current = Thread.currentThread();
        Thread owner = sdbf$profilerOwner;
        if (owner == null) {
            // Reload profilers can be constructed before their worker starts using them.
            synchronized (this) {
                if (sdbf$profilerOwner == null) {
                    sdbf$profilerOwner = current;
                }
                owner = sdbf$profilerOwner;
            }
        }
        if (owner == current) {
            return true;
        }
        if (sdbf$reportedForeignWriter.compareAndSet(false, true)) {
            org.slf4j.LoggerFactory.getLogger("SDBF/Profiler").warn(
                "[SDBF profiler guard] Rejected cross-thread profiler write. Owner={}, caller={}",
                owner.getName(), current.getName(),
                new IllegalStateException("Cross-thread ActiveProfiler caller")
            );
        }
        return false;
    }
    @Inject(method = {"m_7242_", "m_7241_", "m_6180_", "m_6521_", "m_142259_", "m_7238_", "m_6182_", "m_6523_", "m_183275_", "m_183536_"},
            at = @At("HEAD"), cancellable = true, require = 10)
    private void sdbf$checkWriter(CallbackInfo ci) {
        if (!sdbf$isProfilerOwner()) ci.cancel();
    }
}
