package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.tracen.umapyoi.utils.ClientUtils;
import net.tracen.umapyoi.registry.races.Race;
import net.tracen.umapyoi.registry.races.tags.RaceTag;
import net.tracen.umapyoi.api.UmapyoiAPI;

@Pseudo
@Mixin(targets = {"net.tracen.umapyoi.item.UmaRaceTicketItem"}, remap = false, priority = 1000)
public abstract class UmaRaceTicketItemMixin {
    @Redirect(method = "getRace(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;)Lnet/tracen/umapyoi/registry/races/Race;",
            at = @At(value = "INVOKE", target = "Lnet/tracen/umapyoi/utils/ClientUtils;getRaceRegistry()Lnet/minecraft/core/Registry;"))
    private static Registry<?> sdbf$raceRegistry(ItemStack item, Level world) {
        if (world != null) return UmapyoiAPI.getRaceRegistry(world);
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER)
            return ServerLifecycleHooks.getCurrentServer().m_206579_().m_175515_(Race.REGISTRY_KEY);
        return ClientUtils.getRaceRegistry();
    }

    @Redirect(method = "m_7373_", at = @At(value = "INVOKE", target = "Lnet/tracen/umapyoi/utils/ClientUtils;getRaceTagRegistry()Lnet/minecraft/core/Registry;"))
    private Registry<?> sdbf$tagRegistry(ItemStack item, Level world, List<?> tooltip, TooltipFlag flag) {
        if (world != null) return UmapyoiAPI.getRaceTagRegistry(world);
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER)
            return ServerLifecycleHooks.getCurrentServer().m_206579_().m_175515_(RaceTag.REGISTRY_KEY);
        return ClientUtils.getRaceTagRegistry();
    }
}
