package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.*;
import java.util.stream.Stream;
import mods.flammpfeil.slashblade.recipe.RequestDefinition;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;
import net.yiran.sbtetra.SlashBladeTetra;
import net.yiran.sbtetra.Config.Server;
import net.yiran.sbtetra.craft.SBTIngredientManager;
import net.yiran.sbtetra.item.ISlashBladeTetra;

@Pseudo
@Mixin(targets = {"mods.flammpfeil.slashblade.recipe.SlashBladeIngredient"}, remap = false, priority = 1000)
public abstract class SbtDedicatedIngredientMixin extends Ingredient {
    @Shadow @Final private RequestDefinition request;
    @Shadow @Final private Set<Item> items;
    @Unique private ItemStack[] sdbf$cachedCandidates;

    protected SbtDedicatedIngredientMixin(Stream<? extends Ingredient.Value> values) {
        super(values);
    }

    @WrapOperation(method = "test(Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;contains(Ljava/lang/Object;)Z"))
    private boolean sdbf$replacement(Set<Item> accepted, Object candidate, Operation<Boolean> original) {
        if (original.call(accepted, candidate)) return true;
        if (!(candidate instanceof Item item) || sdbf$blocked(item)) return false;
        return SBTIngredientManager.getItems().contains(item) && sdbf$canReplace();
    }

    @Unique
    private static boolean sdbf$blocked(Item item) {
        var id = ForgeRegistries.ITEMS.getKey(item);
        return id != null && Server.CantWrapperItems.get().contains(id.toString());
    }

    @Unique
    private boolean sdbf$canReplace() {
        for (Item item : items) if (new ItemStack(item).m_204117_(SlashBladeTetra.REPLACEMENT)) return true;
        return false;
    }

    // Ingredient#getItems is inherited. Dedicated servers build candidates without
    // looking up a client world or a ClientPacketListener.
    @Override
    public ItemStack[] m_43908_() {
        if (sdbf$cachedCandidates != null) return sdbf$cachedCandidates;
        ItemStack[] base = super.m_43908_();
        if (!sdbf$canReplace()) return sdbf$cachedCandidates = base;
        List<ItemStack> result = new ArrayList<>(Arrays.asList(base));
        for (Item item : SBTIngredientManager.getItems()) {
            if (Server.SPEC.isLoaded() && sdbf$blocked(item)) continue;
            ItemStack stack = new ItemStack(item);
            ISlashBladeTetra.putDefaultModule(stack);
            request.initItemStack(stack);
            if (!stack.m_41619_() && request.test(stack)) result.add(stack);
        }
        return sdbf$cachedCandidates = result.toArray(new ItemStack[0]);
    }
}
