package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.level.Level;
import net.minecraft.core.Registry;
import net.tracen.umapyoi.api.UmapyoiAPI;
import net.minecraft.world.item.*;
import java.util.List;

@Pseudo
@Mixin(targets = {"net.tracen.umapyoi.item.SupportCardItem"}, remap = false, priority = 1000)
public abstract class SupportCardItemMixin {
    @Redirect(method = "m_7373_", at = @At(value = "INVOKE", target = "Lnet/tracen/umapyoi/utils/ClientUtils;getClientSupportCardRegistry()Lnet/minecraft/core/Registry;"))
    private Registry<?> sdbf$cardRegistry(ItemStack item, Level level, List<?> tooltip, TooltipFlag flag) {
        return UmapyoiAPI.getSupportCardRegistry(level);
    }
}
