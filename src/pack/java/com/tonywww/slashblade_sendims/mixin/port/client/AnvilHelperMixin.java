package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.lang.ref.WeakReference;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;

@Pseudo
@Mixin(targets = {"mezz.jei.library.plugins.vanilla.anvil.AnvilHelper"}, remap = false, priority = 1000)
public abstract class AnvilHelperMixin {
    @Unique private static volatile WeakReference<?>[] sdbf$menu;

    @Overwrite(remap = false)
    public static AnvilMenu getFakeAnvilMenu() {
        Player owner = Objects.requireNonNull(Minecraft.m_91087_().f_91074_);
        WeakReference<?>[] entry = sdbf$menu;
        if (entry != null && entry[0].get() == owner) {
            AnvilMenu cached = (AnvilMenu) entry[1].get();
            if (cached != null) return cached;
        }
        AnvilMenu menu = new AnvilMenu(0, new Inventory(owner));
        sdbf$menu = new WeakReference<?>[] {new WeakReference<>(owner), new WeakReference<>(menu)};
        return menu;
    }

    @Inject(method = "clearCache", at = @At("HEAD"))
    private static void sdbf$dropMenu(CallbackInfo ci) { sdbf$menu = null; }
}
