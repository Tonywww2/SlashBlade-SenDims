package com.tonywww.slashblade_sendims.mixin.tutorial;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.Repo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MEStorageScreen.class, remap = false)
public interface NetworkView {
    @Accessor("repo") Repo sdbf$getRepo();
}
