package com.tonywww.slashblade_sendims.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Typed access to the shared local configuration. */
public final class ClientPerformanceConfig {
    public enum HealthBars { ALL, DAMAGED_OR_TARGETED, TARGETED }
    public enum SlashBladeVisualMode { OFF, TEXTURE, NAME_ONLY }

    public static final ForgeConfigSpec SPEC = SenDimsConfig.SPEC;
    public static final ForgeConfigSpec.EnumValue<HealthBars> HEALTH_BARS = SenDimsConfig.HEALTH_BARS;
    public static final ForgeConfigSpec.BooleanValue COMPACT_HEALTH_TEXT = SenDimsConfig.COMPACT_HEALTH_TEXT;
    public static final ForgeConfigSpec.BooleanValue ATTRIBUTE_ICONS = SenDimsConfig.ATTRIBUTE_ICONS;
    public static final ForgeConfigSpec.BooleanValue GRINDER_GEOMETRY = SenDimsConfig.GRINDER_GEOMETRY;
    public static final ForgeConfigSpec.IntValue GRINDER_CACHE_MIB = SenDimsConfig.GRINDER_CACHE_MIB;
    public static final ForgeConfigSpec.BooleanValue SLASHBLADE_OBJ = SenDimsConfig.SLASHBLADE_OBJ;
    public static final ForgeConfigSpec.BooleanValue SLASHBLADE_BATCHES = SenDimsConfig.SLASHBLADE_BATCHES;
    public static final ForgeConfigSpec.EnumValue<SlashBladeVisualMode> SLASHBLADE_VISUAL_MODE = SenDimsConfig.SLASHBLADE_VISUAL_MODE;
    public static final ForgeConfigSpec.IntValue CAMPFIRE_SMOKE_DISTANCE = SenDimsConfig.CAMPFIRE_SMOKE_DISTANCE;
    public static final ForgeConfigSpec.IntValue SPAWNER_CLIENT_TICK_DISTANCE = SenDimsConfig.SPAWNER_CLIENT_TICK_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue XAERO_WORLD_MAP_WRITE_RATE = SenDimsConfig.XAERO_WORLD_MAP_WRITE_RATE;
    public static final ForgeConfigSpec.BooleanValue DRACONIC_ENERGY_CORE_BOUNDS = SenDimsConfig.DRACONIC_ENERGY_CORE_BOUNDS;
    public static final ForgeConfigSpec.BooleanValue DRACONIC_TRANSPARENT_PASS = SenDimsConfig.DRACONIC_TRANSPARENT_PASS;
    public static final ForgeConfigSpec.BooleanValue DRACONIC_MODEL_GEOMETRY = SenDimsConfig.DRACONIC_MODEL_GEOMETRY;
    public static final ForgeConfigSpec.BooleanValue ID_CABLE_LIGHT = SenDimsConfig.ID_CABLE_LIGHT;
    public static final ForgeConfigSpec.BooleanValue ID_CABLE_OVERLAY = SenDimsConfig.ID_CABLE_OVERLAY;
    public static final ForgeConfigSpec.BooleanValue YSM_PLAYER_SHADOWS = SenDimsConfig.YSM_PLAYER_SHADOWS;

    public static final ForgeConfigSpec.BooleanValue STATIC_SHADOW_CACHE = SenDimsConfig.STATIC_SHADOW_CACHE;
    public static final ForgeConfigSpec.IntValue STATIC_SHADOW_TRAVEL = SenDimsConfig.STATIC_SHADOW_TRAVEL;
    public static final ForgeConfigSpec.IntValue STATIC_SHADOW_SUN_STEP = SenDimsConfig.STATIC_SHADOW_SUN_STEP;
    public static final ForgeConfigSpec.IntValue STATIC_SHADOW_MIN_CASTERS = SenDimsConfig.STATIC_SHADOW_MIN_CASTERS;
    public static final ForgeConfigSpec.IntValue FULL_SHADOW_RADIUS = SenDimsConfig.FULL_SHADOW_RADIUS;
    public static final ForgeConfigSpec.BooleanValue XAERO_SHADOW_BUDGET = SenDimsConfig.XAERO_SHADOW_BUDGET;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_TRANSPORT_RINGS = SenDimsConfig.FLYWHEEL_TRANSPORT_RINGS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_TRADERS = SenDimsConfig.FLYWHEEL_TRADERS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_STARGATES = SenDimsConfig.FLYWHEEL_STARGATES;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_DRACONIC = SenDimsConfig.FLYWHEEL_DRACONIC;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_MECHANICAL_ANVIL = SenDimsConfig.FLYWHEEL_MECHANICAL_ANVIL;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_INSCRIBER = SenDimsConfig.FLYWHEEL_INSCRIBER;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_DRACONIC_ITEMS = SenDimsConfig.FLYWHEEL_DRACONIC_ITEMS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_PRODUCTIVE_BEES = SenDimsConfig.FLYWHEEL_PRODUCTIVE_BEES;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_BOTANIA_PYLONS = SenDimsConfig.FLYWHEEL_BOTANIA_PYLONS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_TETRA_SCROLLS = SenDimsConfig.FLYWHEEL_TETRA_SCROLLS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_TETRA_RACKS = SenDimsConfig.FLYWHEEL_TETRA_RACKS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_AE_MACHINES = SenDimsConfig.FLYWHEEL_AE_MACHINES;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_NETMUSIC = SenDimsConfig.FLYWHEEL_NETMUSIC;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_SIGNS = SenDimsConfig.FLYWHEEL_SIGNS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_CHESTS = SenDimsConfig.FLYWHEEL_CHESTS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_FLOWERS = SenDimsConfig.FLYWHEEL_FLOWERS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_SCENES = SenDimsConfig.FLYWHEEL_SCENES;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_MOTION = SenDimsConfig.FLYWHEEL_MOTION;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_GEO = SenDimsConfig.FLYWHEEL_GEO;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_DISPLAYS = SenDimsConfig.FLYWHEEL_DISPLAYS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_SNAPSHOTS = SenDimsConfig.FLYWHEEL_SNAPSHOTS;
    public static final ForgeConfigSpec.BooleanValue SKIP_EMPTY_RENDERERS = SenDimsConfig.SKIP_EMPTY_RENDERERS;

    private ClientPerformanceConfig() {}
}
