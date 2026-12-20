package com.tonywww.slashblade_sendims.mixin.tutorial;

import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** The compiled pages belong to this screen; never remove entries from Ponder's shared registry. */
@Mixin(value = PonderUI.class, remap = false)
public interface PonderScenes {
    @Accessor("scenes") List<PonderScene> sdbf$getScenes();
}
