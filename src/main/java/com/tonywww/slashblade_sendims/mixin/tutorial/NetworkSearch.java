package com.tonywww.slashblade_sendims.mixin.tutorial;

import appeng.client.gui.me.common.Repo;
import appeng.client.gui.me.search.RepoSearch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Use the terminal's own filter for pinned entries, which bypass the regular search results. */
@Mixin(value = Repo.class, remap = false)
public interface NetworkSearch {
    @Accessor("search") RepoSearch sdbf$getSearch();
}
