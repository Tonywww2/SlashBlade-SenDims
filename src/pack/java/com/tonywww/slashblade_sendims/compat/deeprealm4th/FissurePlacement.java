package com.tonywww.slashblade_sendims.compat.deeprealm4th;

import net.minecraft.resources.ResourceLocation;

/**
 * Marks the worldgen thread while a Stone Coffin Fissure is being placed in the fourth layer.
 * The fissure is 90 blocks deep and the land there is at most 62 blocks thick.
 */
public final class FissurePlacement {
    public static final ResourceLocation ID = new ResourceLocation("elder_bosses", "stone_coffin_fissure");
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    private FissurePlacement() {
    }

    public static boolean active() {
        return ACTIVE.get() != null;
    }

    public static void begin() {
        ACTIVE.set(Boolean.TRUE);
    }

    public static void end() {
        ACTIVE.remove();
    }
}
