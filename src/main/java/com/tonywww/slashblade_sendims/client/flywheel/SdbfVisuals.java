package com.tonywww.slashblade_sendims.client.flywheel;

import com.tonywww.slashblade_sendims.client.flywheel.ae2.InscriberVisual;
import com.tonywww.slashblade_sendims.client.flywheel.botania.BotaniaPylonVisual;
import com.tonywww.slashblade_sendims.client.flywheel.cataclysm.MechanicalAnvilVisual;
import com.tonywww.slashblade_sendims.client.flywheel.draconicevolution.DraconicItemVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.draconicevolution.DraconicVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.easyvillagers.TraderVisual;
import com.tonywww.slashblade_sendims.client.flywheel.productivebees.BeeVisual;
import com.tonywww.slashblade_sendims.client.flywheel.sgjourney.MilkyWayGateVisual;
import com.tonywww.slashblade_sendims.client.flywheel.sgjourney.TransportRingsVisual;
import com.tonywww.slashblade_sendims.client.flywheel.tetra.RackVisual;
import com.tonywww.slashblade_sendims.client.flywheel.tetra.ScrollVisual;
import com.tonywww.slashblade_sendims.client.flywheel.ae2.AeVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.netmusic.NetMusicVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.sign.SignVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.chests.ChestVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.botania.FlowerVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.easyvillagers.SceneVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.vanilla.VanillaVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.sgjourney.GateVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.flora.FloraVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.geo.GeoVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.showcase.ShowcaseVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.snapshot.SnapshotVisuals;
import com.tonywww.slashblade_sendims.client.performance.ClientPerformanceOptions;
import com.tonywww.slashblade_sendims.client.performance.EmptyRenderers;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fml.ModList;

import java.util.function.BooleanSupplier;

/**
 * Hand-written Flywheel replacements for block entity renderers. Flywheel only uses them while one of its
 * backends is running, so the original renderers stay registered and take over whenever it is off.
 */
public final class SdbfVisuals {
    // The visual classes link against optional mods. A lambda body only touches one when it runs.
    private static final Replacement[] REPLACEMENTS = {
            new Replacement("sgjourney", () -> ClientPerformanceOptions.flywheelTransportRings, on -> TransportRingsVisual.register(on)),
            new Replacement("sgjourney", () -> ClientPerformanceOptions.flywheelStargates, on -> MilkyWayGateVisual.register(on)),
            new Replacement("easy_villagers", () -> ClientPerformanceOptions.flywheelTraders, on -> TraderVisual.register(on)),
            new Replacement("draconicevolution", () -> ClientPerformanceOptions.flywheelDraconic, on -> DraconicVisuals.register(on)),
            new Replacement("cataclysm", () -> ClientPerformanceOptions.flywheelMechanicalAnvil, on -> MechanicalAnvilVisual.register(on)),
            new Replacement("ae2", () -> ClientPerformanceOptions.flywheelInscriber && ModList.get().isLoaded("vanillin"),
                    on -> InscriberVisual.register(on)),
            new Replacement("draconicevolution", () -> ClientPerformanceOptions.flywheelDraconicItems && ModList.get().isLoaded("vanillin"),
                    on -> DraconicItemVisuals.register(on)),
            new Replacement("productivebees", () -> ClientPerformanceOptions.flywheelProductiveBees && ModList.get().isLoaded("vanillin"),
                    on -> BeeVisual.register(on)),
            new Replacement("botania", () -> ClientPerformanceOptions.flywheelBotaniaPylons, on -> BotaniaPylonVisual.register(on)),
            new Replacement("tetra", () -> ClientPerformanceOptions.flywheelTetraScrolls, on -> ScrollVisual.register(on)),
            new Replacement("tetra", () -> ClientPerformanceOptions.flywheelTetraRacks && ModList.get().isLoaded("vanillin"),
                    on -> RackVisual.register(on)),
            new Replacement("ae2", () -> ClientPerformanceOptions.flywheelAeMachines, on -> AeVisuals.register(on)),
            new Replacement("netmusic", () -> ClientPerformanceOptions.flywheelNetMusic, on -> NetMusicVisuals.register(on)),
            new Replacement("minecraft", () -> ClientPerformanceOptions.flywheelSigns, on -> SignVisuals.register(on)),
            new Replacement("minecraft", () -> ClientPerformanceOptions.flywheelChests, on -> ChestVisuals.register(on)),
            new Replacement("botania", () -> ClientPerformanceOptions.flywheelFlowers, on -> FlowerVisuals.register(on)),
            new Replacement("easy_villagers", () -> ClientPerformanceOptions.flywheelScenes, on -> SceneVisuals.register(on)),
            new Replacement("minecraft", () -> ClientPerformanceOptions.flywheelMotion, on -> VanillaVisuals.register(on)),
            new Replacement("sgjourney", () -> ClientPerformanceOptions.flywheelMotion, on -> GateVisuals.register(on)),
            new Replacement("botania", () -> ClientPerformanceOptions.flywheelMotion, on -> FloraVisuals.register(on)),
            new Replacement("geckolib", () -> ClientPerformanceOptions.flywheelGeo, on -> GeoVisuals.register(on)),
            new Replacement("vanillin", () -> ClientPerformanceOptions.flywheelDisplays, on -> ShowcaseVisuals.register(on)),
            new Replacement("minecraft", () -> ClientPerformanceOptions.flywheelMotion, on -> RotorVisuals.register(on)),
            new Replacement("minecraft", () -> ClientPerformanceOptions.flywheelSnapshots, on -> SnapshotVisuals.register(on)),
    };
    private static volatile boolean ready;
    private static boolean flywheel;
    private static boolean skipEmpty;

    private SdbfVisuals() {}

    /** Main thread, once all block entity types and client configs exist. */
    public static void init() {
        flywheel = ModList.get().isLoaded("flywheel");
        EmptyRenderers.init();
        ready = true;
        apply();
    }

    /** Config reloads arrive on the file watcher thread. */
    public static void refresh() {
        if (!ready) return;
        var minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            // Rebuilding the sections moves block entities between Flywheel and their own renderer.
            if (apply()) minecraft.levelRenderer.allChanged();
        });
    }

    /** For renderers that hand only part of their work to Flywheel: whether it is drawing that part right now. */
    public static boolean draws(BlockEntity blockEntity) {
        return flywheel && VisualizationManager.supportsVisualization(blockEntity.getLevel())
                && VisualizerRegistry.getVisualizer(blockEntity.getType()) != null;
    }

    public static boolean snapshotsEnabled() {
        return flywheel && ClientPerformanceOptions.flywheelSnapshots;
    }

    private static boolean apply() {
        boolean changed = skipEmpty != ClientPerformanceOptions.skipEmptyRenderers;
        skipEmpty = ClientPerformanceOptions.skipEmptyRenderers;
        if (flywheel) for (var replacement : REPLACEMENTS) changed |= replacement.apply();
        return changed;
    }

    private interface Registration {
        void set(boolean enabled);
    }

    private static final class Replacement {
        private final String mod;
        private final BooleanSupplier option;
        private final Registration registration;
        private boolean enabled;

        private Replacement(String mod, BooleanSupplier option, Registration registration) {
            this.mod = mod;
            this.option = option;
            this.registration = registration;
        }

        private boolean apply() {
            boolean wanted = option.getAsBoolean() && ModList.get().isLoaded(mod);
            if (wanted == enabled) return false;
            registration.set(enabled = wanted);
            return true;
        }
    }
}
