package com.tonywww.slashblade_sendims.compat.thermal;

import cofh.thermal.core.util.managers.machine.CentrifugeRecipeManager;
import cofh.thermal.core.util.recipes.machine.CentrifugeRecipe;
import cofh.thermal.expansion.compat.jei.TExpJeiPlugin;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;

@JeiPlugin
public final class CombCentrifugeJei implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("slashblade_sendims", "thermal_combs");
    }

    private boolean deferred;

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!ModList.get().isLoaded("thermal_expansion") || !ModList.get().isLoaded("productivebees")) return;
        // Forge sends recipes before tags on login, but tags before recipes on /reload.
        // Never publish a partial list (even the fluid-only oil recipes need synchronized tags).
        deferred = !ClientTags.ready;
        if (!deferred) registration.addRecipes(TExpJeiPlugin.CENTRIFUGE_TYPE, displays());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        if (!deferred) return;
        deferred = false;
        Runnable publish = () -> runtime.getRecipeManager().addRecipes(TExpJeiPlugin.CENTRIFUGE_TYPE, displays());
        if (ClientTags.ready) publish.run();
        else ClientTags.pending = publish;
    }

    @Override
    public void onRuntimeUnavailable() {
        deferred = false;
        ClientTags.pending = null;
    }

    // Thermal rebuilds its recipe map at NORMAL priority. Only the client packet marks this connection ready.
    @Mod.EventBusSubscriber(modid = "slashblade_sendims", value = Dist.CLIENT)
    public static final class ClientTags {
        private static boolean ready;
        private static Runnable pending;

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onTags(TagsUpdatedEvent event) {
            if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.CLIENT_PACKET_RECEIVED) return;
            ready = true;
            Runnable publish = pending;
            pending = null;
            if (publish != null) publish.run();
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            ready = false;
            pending = null;
        }
    }

    private static List<CentrifugeRecipe> displays() {
        return CentrifugeRecipeManager.instance().getRecipeList().stream()
                .filter(CombCentrifugeRecipe.class::isInstance)
                .map(CombCentrifugeRecipe.class::cast)
                .sorted(Comparator.comparing(recipe -> recipe.id))
                .<CentrifugeRecipe>map(Display::new)
                .toList();
    }

    public static final class Display extends CentrifugeRecipe {
        public final CombCentrifugeRecipe recipe;

        private Display(CombCentrifugeRecipe recipe) {
            super(recipe.id, recipe.baseEnergy, 0, List.of(Ingredient.m_43927_(recipe.getInputItems().get(0))),
                    List.of(), recipe.getOutputItems(null), recipe.drops.stream().map(d -> d.chance() / 100F).toList(),
                    recipe.getOutputFluids(null));
            this.recipe = recipe;
        }
    }
}
