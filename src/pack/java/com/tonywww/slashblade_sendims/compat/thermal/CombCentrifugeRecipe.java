package com.tonywww.slashblade_sendims.compat.thermal;

import cofh.lib.common.fluid.FluidStorageCoFH;
import cofh.lib.common.inventory.ItemStorageCoFH;
import cofh.lib.util.crafting.ComparableItemStack;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermal.core.ThermalCore;
import cofh.thermal.core.util.managers.machine.CentrifugeRecipeManager;
import cofh.thermal.lib.util.managers.AbstractManager;
import cofh.thermal.lib.util.recipes.IMachineInventory;
import cofh.thermal.lib.util.recipes.internal.IMachineRecipe;
import cofh.thermal.lib.util.recipes.internal.SimpleMachineRecipe;
import cy.jdkdigital.productivebees.common.recipe.CentrifugeRecipe;
import cy.jdkdigital.productivebees.init.ModRecipeTypes;
import cy.jdkdigital.productivebees.init.ModTags;
import cy.jdkdigital.productivebees.util.BeeHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Thermal's recipe map already keys by exact item + NBT. Rebuild alongside the native recipes on every reload. */
public final class CombCentrifugeRecipe extends SimpleMachineRecipe {
    public record Drop(ItemStack item, int min, int max, int chance) {
        private int count(int rolls, float rate, boolean simulate) {
            if (simulate) return rolls * max * (int) Math.ceil(rate);
            int count = 0;
            for (int i = 0; i < rolls; i++) {
                int copies = (int) rate + (MathHelper.RANDOM.m_188501_() < rate % 1 ? 1 : 0);
                if (copies > 0) count += copies * (min + MathHelper.RANDOM.m_188503_(max - min + 1));
            }
            return count;
        }
    }

    public final ResourceLocation id;
    public final int baseEnergy;
    public final int rolls;
    public final boolean block;
    public final List<Drop> drops;

    private CombCentrifugeRecipe(ResourceLocation source, ItemStack input, boolean block, int rolls,
                                 List<Drop> drops, List<FluidStack> fluids, int baseEnergy) {
        super((int) (baseEnergy * CentrifugeRecipeManager.instance().getDefaultScale()), 0,
                List.of(input.m_255036_(1)), List.of(), drops.stream().map(Drop::item).toList(),
                drops.stream().map(d -> d.chance == 100 ? -1F : d.chance / 100F).toList(), fluids);
        this.id = ResourceLocation.fromNamespaceAndPath("slashblade_sendims", "centrifuge/" + source.m_135827_() + "/"
                + source.m_135815_() + (block ? "_block" : ""));
        this.baseEnergy = baseEnergy;
        this.rolls = rolls;
        this.block = block;
        this.drops = List.copyOf(drops);
    }

    public static Item sieve() {
        return ThermalCore.ITEMS.get("machine_output_augment");
    }

    public static boolean isCombBlock(ItemStack input) {
        return input.m_204117_(ModTags.Forge.COMBS) && isBeeItem(input);
    }

    private static boolean isBeeItem(ItemStack input) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(input.m_41720_());
        return id != null && id.m_135827_().equals("productivebees");
    }

    public static void install(RecipeManager manager, Map<ComparableItemStack, IMachineRecipe> recipes) {
        for (CentrifugeRecipe source : manager.m_44013_(ModRecipeTypes.CENTRIFUGE_TYPE.get())) {
            for (ItemStack input : source.ingredient.m_43908_()) {
                // Leave vanilla honeycomb and unrelated KubeJS centrifuge ingredients alone.
                if (!isBeeItem(input)) continue;
                if (input.m_204117_(ModTags.Forge.COMBS)) {
                    add(recipes, source, input, true, 1);
                } else if (input.m_204117_(ModTags.Forge.HONEYCOMBS)) {
                    add(recipes, source, input, false, 1);
                    ItemStack block = BeeHelper.getCombBlockFromHoneyComb(input);
                    if (!block.m_41619_()) add(recipes, source, block, true, 4);
                }
            }
        }
    }

    private static void add(Map<ComparableItemStack, IMachineRecipe> recipes, CentrifugeRecipe source,
                            ItemStack input, boolean block, int rolls) {
        ComparableItemStack key = AbstractManager.makeNBTComparable(input);
        // As in HeatedCentrifugeBlockEntity, a direct block recipe (e.g. blazing) beats four single rolls.
        IMachineRecipe existing = recipes.get(key);
        if (existing != null && !(existing instanceof CombCentrifugeRecipe old && old.rolls > rolls)) return;
        List<Drop> drops = new ArrayList<>();
        source.getRecipeOutputs().forEach((item, data) -> {
            if (block && item.m_204117_(ModTags.Forge.WAX)) return;
            int[] values = data.m_128648_();
            if (values[0] >= 0 && values[1] >= values[0] && values[2] > 0) {
                drops.add(new Drop(item.m_255036_(1), values[0], values[1], values[2]));
            }
        });
        // The Auxiliary Cactus may void secondary outputs. Keep resources first even in wax-first recipes.
        drops.sort(Comparator.comparing(drop -> drop.item().m_204117_(ModTags.Forge.WAX)));
        var fluid = source.getFluidOutputs();
        List<FluidStack> fluids = fluid == null || fluid.getFirst() == null || fluid.getSecond() <= 0
                ? List.of() : List.of(new FluidStack(fluid.getFirst(), fluid.getSecond() * rolls));
        if (drops.isEmpty() && fluids.isEmpty() || drops.size() > 4) return;
        int energy = CentrifugeRecipeManager.instance().getDefaultEnergy() * rolls;
        recipes.put(key, new CombCentrifugeRecipe(source.id, input, block, rolls, drops, fluids, energy));
    }

    // Thermal normally checks for one free item per slot. A block can produce up to four full rolls.
    // Plan on copies so a nearly full tank or stack never loses output or consumes the input.
    public boolean produce(IMachineInventory machine, List<? extends ItemStorageCoFH> slots,
                           FluidStorageCoFH tank, boolean voidSecondary, boolean simulate) {
        FluidStack fluid = outputFluids.isEmpty() ? FluidStack.EMPTY : outputFluids.get(0);
        if (!fluid.isEmpty() && tank.fill(fluid, FluidAction.SIMULATE) != fluid.getAmount()) return false;
        ItemStack[] plan = new ItemStack[slots.size()];
        for (int i = 0; i < plan.length; i++) plan[i] = slots.get(i).getItemStack().m_41777_();
        List<Float> rates = getOutputItemChances(machine);
        for (int j = 0; j < drops.size(); j++) {
            Drop drop = drops.get(j);
            int remaining = drop.count(rolls, rates.get(j), simulate);
            for (int pass = 0; pass < 2 && remaining > 0; pass++) {
                for (int i = 0; i < plan.length && remaining > 0; i++) {
                    ItemStack stack = plan[i];
                    if (pass == 0 ? !ItemStack.m_150942_(stack, drop.item) : !stack.m_41619_()) continue;
                    int limit = Math.min(drop.item.m_41741_(), slots.get(i).getCapacity());
                    int added = Math.min(remaining, limit - stack.m_41613_());
                    if (added <= 0) continue;
                    plan[i] = drop.item.m_255036_(stack.m_41613_() + added);
                    remaining -= added;
                }
            }
            if (remaining > 0 && !(voidSecondary && j > 0)) return false;
        }
        if (!simulate) {
            if (!fluid.isEmpty()) tank.fill(fluid, FluidAction.EXECUTE);
            for (int i = 0; i < plan.length; i++) slots.get(i).setItemStack(plan[i]);
        }
        return true;
    }
}
