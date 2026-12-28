package com.tonywww.slashblade_sendims.compat.port;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import com.tonywww.slashblade_sendims.compat.RenderBackend;
import java.util.List;

/** SlashBlade checks for the AR mod, but Vulkan skips AR's VertexConsumer extension.
 * Its group hook then casts the consumer before checking whether acceleration is enabled. */
public final class VulkanBladeGuard implements MixinCanceller {
    @Override
    public boolean shouldCancel(List<String> targets, String name) {
        return "mods.flammpfeil.slashblade.mixin.client.compat.ar.AcceleratedGroupObject".equals(name)
                && RenderBackend.vulkanActive();
    }
}
