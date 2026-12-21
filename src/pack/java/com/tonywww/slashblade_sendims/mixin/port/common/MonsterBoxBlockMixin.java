package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.CreativeModeTab;
import org.violetmoon.quark.content.world.block.MonsterBoxBlock;

@Pseudo
@Mixin(targets = {"org.violetmoon.quark.content.world.block.MonsterBoxBlock"}, remap = false, priority = 1000)
public abstract class MonsterBoxBlockMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/violetmoon/quark/content/world/block/MonsterBoxBlock;setCreativeTab(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/level/ItemLike;Z)Lnet/minecraft/world/level/block/Block;"))
    private Block sdbf$regularTab(MonsterBoxBlock box, ResourceKey<CreativeModeTab> tab, ItemLike after, boolean flag) {
        return box.setCreativeTab(tab);
    }
}
