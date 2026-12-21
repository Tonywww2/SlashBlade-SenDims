package com.tonywww.slashblade_sendims.compat.port;

import java.util.Map;

/** The optional renderer's binder captures the pipeline even though its keys are weak. */
public final class PipelineRelease {
    private PipelineRelease() {}
    public static Map<?, ?> binders;
    public static void release(Object pipeline) {
        if (binders != null) binders.remove(pipeline);
    }
}
