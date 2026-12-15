package com.tonywww.slashblade_sendims.mixin.skyblockbuilder;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "de.melanx.skyblockbuilder.client.ScreenCustomizeSkyblock", remap = false)
public interface SkyblockPreviewScreenAccessor {
    @Accessor("parent")
    Screen sendims$getCreationScreen();
}
