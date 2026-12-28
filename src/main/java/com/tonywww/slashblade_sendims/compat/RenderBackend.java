package com.tonywww.slashblade_sendims.compat;

/** Safe for early Mixin callbacks, without loading any renderer or Forge client classes. */
public final class RenderBackend {
    private RenderBackend() {}

    public static boolean vulkanActive() {
        // VulkanModForge publishes these after backend selection. A Vulkan installation can
        // still run OpenGL. Do not cache a negative result during early plugin discovery.
        return Boolean.getBoolean("vulkanmod.glRedirect.resolved")
                && Boolean.getBoolean("vulkanmod.glRedirect.client")
                && Boolean.getBoolean("vulkanmod.glRedirect.vulkanBackend");
    }
}
