package com.tonywww.slashblade_sendims.client.performance;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.config.ClientPerformanceConfig;
import com.tonywww.slashblade_sendims.config.ClientPerformanceConfig.SlashBladeVisualMode;
import com.tonywww.slashblade_sendims.startup.StartupSettings;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/** Published once per config load/reload; hot vertex paths never query Forge's config maps. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientPerformanceOptions {
    public static final SlashBladeVisualMode slashbladeVisualMode = StartupSettings.INSTANCE.slashbladeVisualMode;
    public static volatile boolean diagnostics;
    public static volatile boolean grinderGeometry = true;
    public static volatile boolean slashbladeObj = true;
    public static volatile boolean slashbladeBatches = true;
    public static volatile boolean draconicEnergyCoreBounds = true;
    public static volatile boolean draconicTransparentPass = true;
    public static volatile boolean draconicModelGeometry = true;
    public static volatile boolean integratedDynamicsCableLight = true;
    public static volatile boolean integratedDynamicsCableOverlay = true;
    public static volatile boolean ysmPlayerShadows = false;
    public static volatile boolean staticShadowCache = false;
    public static volatile int staticShadowTravel = 4;
    public static volatile int staticShadowSunStep = 35;
    public static volatile int staticShadowMinCasters = 12;
    public static volatile int fullShadowRadius = 16;
    public static volatile boolean xaeroShadowBudget = true;
    public static volatile boolean flywheelTransportRings = true;
    public static volatile boolean flywheelTraders = true;
    public static volatile boolean flywheelStargates = true;
    public static volatile boolean flywheelDraconic = true;
    public static volatile boolean flywheelMechanicalAnvil = true;
    public static volatile boolean flywheelInscriber = true;
    public static volatile boolean flywheelDraconicItems = true;
    public static volatile boolean flywheelProductiveBees = true;
    public static volatile boolean flywheelBotaniaPylons = true;
    public static volatile boolean flywheelTetraScrolls = true;
    public static volatile boolean flywheelTetraRacks = true;
    public static volatile boolean flywheelAeMachines = true;
    public static volatile boolean flywheelNetMusic = true;
    public static volatile boolean flywheelSigns = true;
    public static volatile boolean flywheelChests = true;
    public static volatile boolean flywheelFlowers = true;
    public static volatile boolean flywheelScenes = true;
    public static volatile boolean flywheelMotion = true;
    public static volatile boolean flywheelGeo = true;
    public static volatile boolean flywheelDisplays = true;
    public static volatile boolean flywheelSnapshots = true;
    public static volatile boolean skipEmptyRenderers = true;
    public static volatile int grinderCacheBytes = 2 * 1024 * 1024;
    public static volatile int campfireSmokeDistance = 64;
    public static volatile int spawnerClientTickDistance = 64;
    public static volatile double xaeroWorldMapWriteRate = 1.0;

    private ClientPerformanceOptions() {}

    @SubscribeEvent
    public static void configChanged(ModConfigEvent event) {
        if (event.getConfig().getSpec() != ClientPerformanceConfig.SPEC) return;
        grinderGeometry = ClientPerformanceConfig.GRINDER_GEOMETRY.get();
        slashbladeObj = ClientPerformanceConfig.SLASHBLADE_OBJ.get();
        slashbladeBatches = ClientPerformanceConfig.SLASHBLADE_BATCHES.get();
        draconicEnergyCoreBounds = ClientPerformanceConfig.DRACONIC_ENERGY_CORE_BOUNDS.get();
        draconicTransparentPass = ClientPerformanceConfig.DRACONIC_TRANSPARENT_PASS.get();
        draconicModelGeometry = ClientPerformanceConfig.DRACONIC_MODEL_GEOMETRY.get();
        integratedDynamicsCableLight = ClientPerformanceConfig.ID_CABLE_LIGHT.get();
        integratedDynamicsCableOverlay = ClientPerformanceConfig.ID_CABLE_OVERLAY.get();
        ysmPlayerShadows = ClientPerformanceConfig.YSM_PLAYER_SHADOWS.get();
        staticShadowCache = ClientPerformanceConfig.STATIC_SHADOW_CACHE.get();
        staticShadowTravel = ClientPerformanceConfig.STATIC_SHADOW_TRAVEL.get();
        staticShadowSunStep = ClientPerformanceConfig.STATIC_SHADOW_SUN_STEP.get();
        staticShadowMinCasters = ClientPerformanceConfig.STATIC_SHADOW_MIN_CASTERS.get();
        fullShadowRadius = ClientPerformanceConfig.FULL_SHADOW_RADIUS.get();
        xaeroShadowBudget = ClientPerformanceConfig.XAERO_SHADOW_BUDGET.get();
        grinderCacheBytes = ClientPerformanceConfig.GRINDER_CACHE_MIB.get() * 1024 * 1024;
        campfireSmokeDistance = ClientPerformanceConfig.CAMPFIRE_SMOKE_DISTANCE.get();
        spawnerClientTickDistance = ClientPerformanceConfig.SPAWNER_CLIENT_TICK_DISTANCE.get();
        xaeroWorldMapWriteRate = ClientPerformanceConfig.XAERO_WORLD_MAP_WRITE_RATE.get();
        flywheelTransportRings = ClientPerformanceConfig.FLYWHEEL_TRANSPORT_RINGS.get();
        flywheelTraders = ClientPerformanceConfig.FLYWHEEL_TRADERS.get();
        flywheelStargates = ClientPerformanceConfig.FLYWHEEL_STARGATES.get();
        flywheelDraconic = ClientPerformanceConfig.FLYWHEEL_DRACONIC.get();
        flywheelMechanicalAnvil = ClientPerformanceConfig.FLYWHEEL_MECHANICAL_ANVIL.get();
        flywheelInscriber = ClientPerformanceConfig.FLYWHEEL_INSCRIBER.get();
        flywheelDraconicItems = ClientPerformanceConfig.FLYWHEEL_DRACONIC_ITEMS.get();
        flywheelProductiveBees = ClientPerformanceConfig.FLYWHEEL_PRODUCTIVE_BEES.get();
        flywheelBotaniaPylons = ClientPerformanceConfig.FLYWHEEL_BOTANIA_PYLONS.get();
        flywheelTetraScrolls = ClientPerformanceConfig.FLYWHEEL_TETRA_SCROLLS.get();
        flywheelTetraRacks = ClientPerformanceConfig.FLYWHEEL_TETRA_RACKS.get();
        flywheelAeMachines = ClientPerformanceConfig.FLYWHEEL_AE_MACHINES.get();
        flywheelNetMusic = ClientPerformanceConfig.FLYWHEEL_NETMUSIC.get();
        flywheelSigns = ClientPerformanceConfig.FLYWHEEL_SIGNS.get();
        flywheelChests = ClientPerformanceConfig.FLYWHEEL_CHESTS.get();
        flywheelFlowers = ClientPerformanceConfig.FLYWHEEL_FLOWERS.get();
        flywheelScenes = ClientPerformanceConfig.FLYWHEEL_SCENES.get();
        flywheelMotion = ClientPerformanceConfig.FLYWHEEL_MOTION.get();
        flywheelGeo = ClientPerformanceConfig.FLYWHEEL_GEO.get();
        flywheelDisplays = ClientPerformanceConfig.FLYWHEEL_DISPLAYS.get();
        flywheelSnapshots = ClientPerformanceConfig.FLYWHEEL_SNAPSHOTS.get();
        skipEmptyRenderers = ClientPerformanceConfig.SKIP_EMPTY_RENDERERS.get();
        SdbfVisuals.refresh();
    }
}
