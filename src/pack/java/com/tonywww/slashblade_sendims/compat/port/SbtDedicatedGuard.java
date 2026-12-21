package com.tonywww.slashblade_sendims.compat.port;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import java.util.List;
import net.minecraftforge.fml.loading.FMLLoader;

/**
 * The upstream common mixin references client-only descriptors. It fails while Mixin
 * resolves metadata on a dedicated server, before postApply could fix its method.
 */
public final class SbtDedicatedGuard implements MixinCanceller {
    @Override
    public boolean shouldCancel(List<String> targets, String name) {
        return name.equals("net.yiran.sbtetra.core.mixins.slashblade.SlashBladeIngredientMixin")
                && FMLLoader.getDist().isDedicatedServer();
    }
}
