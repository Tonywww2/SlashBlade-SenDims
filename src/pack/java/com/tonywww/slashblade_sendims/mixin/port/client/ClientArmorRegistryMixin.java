package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.*;
import me.desht.pneumaticcraft.common.pneumatic_armor.ArmorUpgradeRegistry;
import net.minecraft.resources.ResourceLocation;

@Pseudo
@Mixin(targets = {"me.desht.pneumaticcraft.client.pneumatic_armor.ClientArmorRegistry"}, remap = false, priority = 1000)
public abstract class ClientArmorRegistryMixin {
    @Shadow @Final private Map<ResourceLocation, ?> id2HandlerMap;
    @Shadow private List<?> clientUpgradeHandlers;

    @Inject(method = "getHandlersForSlot", at = @At("HEAD"), cancellable = true)
    private void sdbf$waitForRegistration(CallbackInfoReturnable<List<?>> ci) {
        if (clientUpgradeHandlers != null) return;
        for (var slot : ArmorUpgradeRegistry.ARMOR_SLOTS)
            for (var handler : ArmorUpgradeRegistry.getInstance().getHandlersForSlot(slot))
                if (id2HandlerMap.get(handler.getID()) == null) {
                    ci.setReturnValue(Collections.emptyList());
                    return;
                }
    }
}
