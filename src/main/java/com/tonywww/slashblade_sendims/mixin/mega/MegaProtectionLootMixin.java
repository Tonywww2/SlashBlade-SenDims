package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaProtection;
import com.tonywww.slashblade_sendims.worldgen.mega.MegaProtectionBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RandomizableContainerBlockEntity.class)
public abstract class MegaProtectionLootMixin implements MegaProtectionBlocks.Supply {
    @Shadow protected ResourceLocation lootTable;

    @Override
    public boolean sendims$unopenedMegaSupply() {
        return lootTable != null && lootTable.getNamespace().equals("sdbf")
                && lootTable.getPath().startsWith("chests/mega/");
    }

    // Both Forge item handlers and vanilla hoppers can roll a barrel via getItem(null player).
    @Inject(method = "unpackLootTable", at = @At("HEAD"), cancellable = true)
    private void sendims$guardSupplyRoll(Player player, CallbackInfo ci) {
        if (!sendims$unopenedMegaSupply()) return;
        var container = (RandomizableContainerBlockEntity) (Object) this;
        if (container.getLevel() instanceof ServerLevel level
                && !MegaProtection.mayRoll(level, container.getBlockPos(), player)) ci.cancel();
    }
}
