package com.tonywww.slashblade_sendims.kubejs;

import com.tonywww.slashblade_sendims.astralgem.AstralGems;
import com.tonywww.slashblade_sendims.kubejs.events.SBSDEvents;
import com.tonywww.slashblade_sendims.kubejs.events.TierRegisterEventJS;
import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;

public class SBSDPlugin extends KubeJSPlugin {

    public static void register(IEventBus bus) {
        bus.addListener(TierRegisterEventJS::tierRegisterHandler);
    }

    @Override
    public void registerEvents() {
        SBSDEvents.GROUP.register();
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        if (ModList.get().isLoaded("deeprealm_4th")) event.add("AstralGems", AstralGems.class);
    }
}
