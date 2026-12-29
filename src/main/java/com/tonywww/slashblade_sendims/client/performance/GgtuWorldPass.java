package com.tonywww.slashblade_sendims.client.performance;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

import java.lang.ref.WeakReference;

/** Render-thread state. A TextureTarget alone could also be a GUI or a preview. */
public final class GgtuWorldPass {
    private static WeakReference<RenderTarget> world = new WeakReference<>(null);
    private static WeakReference<ClientLevel> level = new WeakReference<>(null);
    private static boolean changed;
    private static boolean lastDepthScaled;

    private GgtuWorldPass() {}

    public static boolean prepare(RenderTarget target, ClientLevel current) {
        if (world.get() == target && level.get() == current) return false;
        world = new WeakReference<>(target);
        level = new WeakReference<>(current);
        changed = true;
        return true;
    }

    public static RenderTarget active() {
        RenderTarget target = world.get();
        return target != null && target == Minecraft.getInstance().getMainRenderTarget() ? target : null;
    }

    /** Wake the depth pass once on entry, exit, recreation or dimension change, even at rest. */
    public static boolean consumeDepthChange() {
        boolean scaled = active() != null;
        boolean refresh = changed || scaled != lastDepthScaled;
        lastDepthScaled = scaled;
        changed = false;
        return refresh;
    }
}
