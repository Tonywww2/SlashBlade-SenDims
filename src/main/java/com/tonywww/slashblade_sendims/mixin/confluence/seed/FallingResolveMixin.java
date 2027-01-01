package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.tonywww.slashblade_sendims.seed.BoulderRules;
import com.tonywww.slashblade_sendims.seed.SeedRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.util.LibUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.SlotContext;

import java.util.UUID;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.item.sponsor.BoredomsPactFallingResolve", remap = false)
public abstract class FallingResolveMixin {
    @Inject(method = "curioTick", at = @At("HEAD"), cancellable = true, require = 1)
    private void sendims$fallingResolve(SlotContext slot, ItemStack stack, CallbackInfo ci) {
        if (slot.entity() instanceof ServerPlayer player && SeedRules.boulders(player.level())) {
            BoulderRules.tick(player, stack);
            ci.cancel();
        }
    }

    @Inject(method = "getAttributeModifiers", at = @At("HEAD"), cancellable = true, require = 1)
    private void sendims$resolveAttributes(SlotContext slot, UUID id, ItemStack stack,
            CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir) {
        if (slot.entity() == null || !SeedRules.boulders(slot.entity().level())) return;
        int count = Math.max(0, Math.min(8, LibUtils.getItemStackNbtNoCopy(stack).getByte("count")));
        AttributeModifier bonus = new AttributeModifier(id, "boredoms_pact_falling_resolve",
                0.05 * count, AttributeModifier.Operation.MULTIPLY_BASE);
        cir.setReturnValue(ImmutableMultimap.of(
                LibAttributes.getAttackDamage().value(), bonus,
                LibAttributes.getMagicDamage().value(), bonus,
                LibAttributes.getRangedDamage().value(), bonus,
                LibAttributes.getSummonDamage().value(), bonus));
    }
}
