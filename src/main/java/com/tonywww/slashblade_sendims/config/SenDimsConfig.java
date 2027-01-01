package com.tonywww.slashblade_sendims.config;

import com.tonywww.slashblade_sendims.startup.StartupSettings;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

/** One local COMMON config; client preferences are not synchronized from a server. */
public final class SenDimsConfig {
    public enum AstralMedalMode { AUTO, REDUCED, OFF }
    public static final ForgeConfigSpec.EnumValue<AstralMedalMode> ASTRAL_MEDAL_MODE;
    public static final String FILE_NAME = StartupSettings.FILE_NAME;
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.ConfigValue<String> TARGET_DIMENSION;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CREATIVE_TAB_STRUCTURES;
    public static final ForgeConfigSpec.BooleanValue HOLY_SWORD_ENABLED;
    public static final ForgeConfigSpec.BooleanValue HOLY_SWORD_SKY_LIGHT;
    public static final ForgeConfigSpec.DoubleValue HOLY_SWORD_INTENSITY;
    public static final ForgeConfigSpec.IntValue HOLY_SWORD_MOTE_BUDGET;
    public static final ForgeConfigSpec.IntValue HOLY_SWORD_DETAIL_DISTANCE;
    public static final ForgeConfigSpec.BooleanValue RITUAL_ENABLED;
    public static final ForgeConfigSpec.BooleanValue RITUAL_SCREEN_EFFECTS;
    public static final ForgeConfigSpec.DoubleValue RITUAL_INTENSITY;
    public static final ForgeConfigSpec.DoubleValue RITUAL_SHADER_PACK_GLOW;
    public static final ForgeConfigSpec.IntValue RITUAL_MAX_DISTANCE;
    public static final ForgeConfigSpec.IntValue RITUAL_CANVAS_RESOLUTION;
    public static final ForgeConfigSpec.BooleanValue SA_CINEMA;
    public static final ForgeConfigSpec.BooleanValue SA_DOMAIN_SCREEN;
    public static final ForgeConfigSpec.DoubleValue SA_CAMERA;
    public static final ForgeConfigSpec.DoubleValue SA_ROLL;
    public static final ForgeConfigSpec.DoubleValue SA_BLUR;
    public static final ForgeConfigSpec.DoubleValue SA_INVERSION;
    public static final ForgeConfigSpec.DoubleValue SA_IMPACT_VOLUME;
    public static final ForgeConfigSpec.BooleanValue ZENITH_ENABLED;
    public static final ForgeConfigSpec.BooleanValue ZENITH_SCREEN_EFFECTS;
    public static final ForgeConfigSpec.DoubleValue ZENITH_FLASH_INTENSITY;
    public static final ForgeConfigSpec.BooleanValue ZENITH_BLADE_ANIMATION;
    public static final ForgeConfigSpec.BooleanValue BLADE_VFX_ENABLED;
    public static final ForgeConfigSpec.BooleanValue BLADE_VFX_TRAILS;
    public static final ForgeConfigSpec.BooleanValue BLADE_VFX_HITS;
    public static final ForgeConfigSpec.BooleanValue BLADE_VFX_SLASHES;
    public static final ForgeConfigSpec.BooleanValue BLADE_VFX_SLASH_ARTS;
    public static final ForgeConfigSpec.BooleanValue BLADE_VFX_SCREEN_EFFECTS;
    public static final ForgeConfigSpec.DoubleValue BLADE_VFX_INTENSITY;
    public static final ForgeConfigSpec.DoubleValue BLADE_VFX_SHAKE;
    public static final ForgeConfigSpec.IntValue BLADE_VFX_PARTICLE_BUDGET;
    public static final ForgeConfigSpec.IntValue BLADE_VFX_MAX_DISTANCE;
    public static final ForgeConfigSpec.EnumValue<ClientPerformanceConfig.HealthBars> HEALTH_BARS;
    public static final ForgeConfigSpec.BooleanValue COMPACT_HEALTH_TEXT;
    public static final ForgeConfigSpec.BooleanValue ATTRIBUTE_ICONS;
    public static final ForgeConfigSpec.BooleanValue GRINDER_GEOMETRY;
    public static final ForgeConfigSpec.IntValue GRINDER_CACHE_MIB;
    public static final ForgeConfigSpec.BooleanValue SLASHBLADE_OBJ;
    public static final ForgeConfigSpec.BooleanValue SLASHBLADE_BATCHES;
    public static final ForgeConfigSpec.EnumValue<ClientPerformanceConfig.SlashBladeVisualMode> SLASHBLADE_VISUAL_MODE;
    public static final ForgeConfigSpec.IntValue CAMPFIRE_SMOKE_DISTANCE;
    public static final ForgeConfigSpec.IntValue SPAWNER_CLIENT_TICK_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue XAERO_WORLD_MAP_WRITE_RATE;
    public static final ForgeConfigSpec.BooleanValue CLASSIC_BAR_HUD;
    public static final ForgeConfigSpec.BooleanValue CLASSIC_BAR_MOTION;
    public static final ForgeConfigSpec.BooleanValue DRACONIC_ENERGY_CORE_BOUNDS;
    public static final ForgeConfigSpec.BooleanValue DRACONIC_TRANSPARENT_PASS;
    public static final ForgeConfigSpec.BooleanValue DRACONIC_MODEL_GEOMETRY;
    public static final ForgeConfigSpec.BooleanValue ID_CABLE_LIGHT;
    public static final ForgeConfigSpec.BooleanValue ID_CABLE_OVERLAY;
    public static final ForgeConfigSpec.BooleanValue YSM_PLAYER_SHADOWS;
    public static final ForgeConfigSpec.IntValue FULL_SHADOW_RADIUS;
    public static final ForgeConfigSpec.BooleanValue STATIC_SHADOW_CACHE;
    public static final ForgeConfigSpec.IntValue STATIC_SHADOW_TRAVEL;
    public static final ForgeConfigSpec.IntValue STATIC_SHADOW_SUN_STEP;
    public static final ForgeConfigSpec.IntValue STATIC_SHADOW_MIN_CASTERS;
    public static final ForgeConfigSpec.BooleanValue XAERO_SHADOW_BUDGET;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_TRANSPORT_RINGS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_TRADERS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_STARGATES;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_DRACONIC;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_MECHANICAL_ANVIL;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_INSCRIBER;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_DRACONIC_ITEMS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_PRODUCTIVE_BEES;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_BOTANIA_PYLONS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_TETRA_SCROLLS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_TETRA_RACKS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_AE_MACHINES;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_NETMUSIC;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_SIGNS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_CHESTS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_FLOWERS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_SCENES;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_MOTION;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_GEO;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_DISPLAYS;
    public static final ForgeConfigSpec.BooleanValue FLYWHEEL_SNAPSHOTS;
    public static final ForgeConfigSpec.BooleanValue SKIP_EMPTY_RENDERERS;
    public static final ForgeConfigSpec.BooleanValue TF_CASTLE_PORTAL;
    public static final ForgeConfigSpec.ConfigValue<String> TF_PEDESTAL_ADVANCEMENT;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> TF_BOSS_SPAWNER_GATES;
    public static final ForgeConfigSpec.IntValue TF_ACID_RAIN_SLOWNESS;
    public static final ForgeConfigSpec.IntValue TF_ACID_RAIN_MINING_FATIGUE;
    public static final ForgeConfigSpec.IntValue TF_ACID_RAIN_EFFECT_TICKS;
    public static final ForgeConfigSpec.BooleanValue TF_THORNS_BREAKABLE;
    public static final ForgeConfigSpec.BooleanValue STARGATE_AUTOGEN;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> STARGATE_AUTOGEN_EXCLUDED;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> STARGATE_AUTOGEN_RINGS;
    public static final ForgeConfigSpec.ConfigValue<String> STARGATE_AUTOGEN_THEME_POOLS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        startup(builder);

        builder.push("performance");
        builder.push("neat");
        HEALTH_BARS = builder.comment("Additional Neat visibility filter. Existing Neat filters still apply.")
                .defineEnum("healthBars", ClientPerformanceConfig.HealthBars.ALL);
        COMPACT_HEALTH_TEXT = builder.comment("Hide duplicate maximum HP and percentage fields; keep current HP.")
                .define("compactHealthText", false);
        ATTRIBUTE_ICONS = builder.comment("Show Neat mob-type icons. Armor remains controlled by Neat's showArmor.")
                .define("attributeIcons", true);
        builder.pop();
        builder.push("rendering");
        ASTRAL_MEDAL_MODE = builder.comment("Back halo of the Astral Medal. AUTO changes detail with distance, REDUCED uses a single simplified layer, OFF hides the halo. Does not affect trial warnings.")
                .defineEnum("astralMedalMode", AstralMedalMode.AUTO);
        GRINDER_GEOMETRY = builder.comment("Cache static grinder sword geometry and streamline animated submission. False restores CCL rendering.")
                .define("draconicGrinderGeometry", true);
        GRINDER_CACHE_MIB = builder.comment("Hard geometry-array budget per grinder renderer, including all idle poses. Zero uses upstream rendering.")
                .defineInRange("grinderCacheMiB", 2, 0, 16);
        SLASHBLADE_OBJ = builder.comment("Reuse OBJ face math scratch data. Live vertices, UV, light and render override events are preserved.")
                .define("slashbladeObjSubmission", true);
        SLASHBLADE_BATCHES = builder.comment("Reuse matching SlashBlade triangle batches after checking pose, live geometry, light and shader attributes. Requires slashbladeObjSubmission.")
                .define("slashbladeBatches", true);
        SLASHBLADE_VISUAL_MODE = builder.worldRestart().comment(
                        "Client only. Restart Minecraft after changing this setting.",
                        "OFF loads and renders the normal models. TEXTURE and NAME_ONLY skip loading SlashBlade OBJ models.",
                        "TEXTURE shows flat items and blade names. NAME_ONLY shows blade names in place of blade sprites.")
                .defineEnum("slashbladeVisualMode", ClientPerformanceConfig.SlashBladeVisualMode.OFF);
        CAMPFIRE_SMOKE_DISTANCE = builder.comment("Campfires farther than this many blocks from the camera spawn no smoke. Vanilla campfire smoke ignores particle distance. Zero keeps vanilla.")
                .defineInRange("campfireSmokeDistance", 64, 0, 512);
        SPAWNER_CLIENT_TICK_DISTANCE = builder.comment("Spawners farther than this many blocks from the camera skip their client tick (mob spin and flame particles). Vanilla draws spawners within 64 blocks and spawns their particles within 32. Zero keeps vanilla.")
                .defineInRange("spawnerClientTickDistance", 64, 0, 512);
        XAERO_WORLD_MAP_WRITE_RATE = builder.comment("Xaero's World Map write speed and per-frame write budget multiplier. The minimap is unaffected. 1.0 keeps upstream behaviour.")
                .defineInRange("xaeroWorldMapWriteRate", 1.0, 0.1, 1.0);
        DRACONIC_ENERGY_CORE_BOUNDS = builder.comment("Give active energy cores a finite render box covering the core, stabilizers and beams, so cores outside the view are culled. The build guide keeps the infinite box.")
                .define("draconicEnergyCoreBounds", true);
        DRACONIC_TRANSPARENT_PASS = builder.comment("Brandon's Core transparent pass checks the block entity renderer type before computing render bounds; block entities without a transparent renderer skip the bounds.")
                .define("draconicTransparentPass", true);
        DRACONIC_MODEL_GEOMETRY = builder.comment("Write energy core, stabilizer and pylon meshes with CCL's own per-vertex math and format order, without the generic per-vertex pipeline, and reuse the pylon shell render type. False restores CCL rendering.")
                .define("draconicModelGeometry", true);
        ID_CABLE_LIGHT = builder.comment("Integrated Dynamics cable light emission reads the cable's light levels once instead of six capability lookups. Applies to the client and its integrated server.")
                .define("integratedDynamicsCableLight", true);
        ID_CABLE_OVERLAY = builder.comment("Skip the Integrated Dynamics cable block entity renderer when no part on the cable has an overlay renderer (display panels, omni-directional connectors).")
                .define("integratedDynamicsCableOverlay", true);
        YSM_PLAYER_SHADOWS = builder.comment("Render players in the shader shadow pass while Yes Steve Model is installed. False skips them there; without YSM or a shader pack nothing changes.")
                .define("ysmPlayerShadows", false);
        FULL_SHADOW_RADIUS = builder.comment("Keep full shadows within this many blocks. Selected distant models cast lower-detail shadows. Zero keeps full detail everywhere.")
                .defineInRange("fullShadowRadius", 16, 0, 256);
        STATIC_SHADOW_CACHE = builder.comment("Cache stable block entity shadows in the two SDBF shader packs. Experimental.")
                .define("staticShadowCache", false);
        STATIC_SHADOW_TRAVEL = builder.comment("Maximum camera travel in blocks per shadow anchor.")
                .defineInRange("staticShadowTravel", 4, 1, 8);
        STATIC_SHADOW_SUN_STEP = builder.comment("Rebuild once the light turns by this many hundredths of a degree.")
                .defineInRange("staticShadowSunStep", 35, 1, 100);
        STATIC_SHADOW_MIN_CASTERS = builder.comment("Minimum number of eligible stable block entities for a shadow layer.")
                .defineInRange("staticShadowMinCasters", 12, 1, 512);
        XAERO_SHADOW_BUDGET = builder.comment("Limit the world map write budget on shadow update frames. Large map changes can take longer to appear.")
                .define("xaeroShadowBudget", true);
        FLYWHEEL_TRANSPORT_RINGS = builder.comment("Draw Stargate Journey transport rings as Flywheel instances. False, or a Flywheel backend that is off, uses the original renderer.")
                .define("flywheelTransportRings", true);
        FLYWHEEL_TRADERS = builder.comment("Draw the villager and workstation inside Easy Villagers traders and auto traders as Flywheel instances. False, or a Flywheel backend that is off, uses the original renderer.")
                .define("flywheelTraders", true);
        FLYWHEEL_STARGATES = builder.comment("Draw the ring, dial, symbols and chevrons of Milky Way stargates as Flywheel instances. Wormhole, iris and cover blocks keep the original renderer. False, or a Flywheel backend that is off, uses it for everything.")
                .define("flywheelStargates", true);
        FLYWHEEL_DRACONIC = builder.comment("Draw Draconic Evolution's large stabilizers, energy pylons and the inner energy core as Flywheel instances. The core's shell and beams keep the original renderer. False, or a Flywheel backend that is off, uses it for everything.")
                .define("flywheelDraconic", true);
        FLYWHEEL_MECHANICAL_ANVIL = builder.comment("Draw Cataclysm's mechanical fusion anvil frame and three moving gears as Flywheel instances.")
                .define("flywheelMechanicalAnvil", true);
        FLYWHEEL_INSCRIBER = builder.comment("Draw AE2 inscriber presses and supported items using Flywheel and Vanillin.")
                .define("flywheelInscriber", true);
        FLYWHEEL_DRACONIC_ITEMS = builder.comment("Use Flywheel and Vanillin for placed items, fusion injectors and fusion core items. Special item renderers keep their original path.")
                .define("flywheelDraconicItems", true);
        FLYWHEEL_PRODUCTIVE_BEES = builder.comment("Instance Productive Bees feeding slabs, food and both centrifuge comb displays. Special items keep their original renderer.")
                .define("flywheelProductiveBees", true);
        FLYWHEEL_BOTANIA_PYLONS = builder.comment("Instance the rotating rings on Mana, Natura and Gaia pylons. Keep Botania crystal shaders and effects.")
                .define("flywheelBotaniaPylons", true);
        FLYWHEEL_TETRA_SCROLLS = builder.comment("Instance Tetra scrolls, glyphs and ribbons. Keep the original labels.")
                .define("flywheelTetraScrolls", true);
        FLYWHEEL_TETRA_RACKS = builder.comment("Instance ordinary items on Tetra racks. Modular tools and SlashBlades keep their original display.")
                .define("flywheelTetraRacks", true);
        FLYWHEEL_AE_MACHINES = builder.comment("Instance AE2 assemblers, storage indicators and cranks.")
                .define("flywheelAeMachines", true);
        FLYWHEEL_NETMUSIC = builder.comment("Instance NetMusic players, moving records and speakers. Preserve lyrics.")
                .define("flywheelNetMusic", true);
        FLYWHEEL_SIGNS = builder.comment("Instance sign boards. Keep all native text and glow rendering.")
                .define("flywheelSigns", true);
        FLYWHEEL_CHESTS = builder.comment("Instance supported modded chest bodies and lids.")
                .define("flywheelChests", true);
        FLYWHEEL_FLOWERS = builder.comment("Instance Botania floating flowers and islands.")
                .define("flywheelFlowers", true);
        FLYWHEEL_SCENES = builder.comment("Instance miniature villager scenes.")
                .define("flywheelScenes", true);
        FLYWHEEL_MOTION = builder.comment("Instance additional animated books, gates and mechanical parts.")
                .define("flywheelMotion", true);
        FLYWHEEL_GEO = builder.comment("Instance compatible GeckoLib block geometry.")
                .define("flywheelGeo", true);
        FLYWHEEL_DISPLAYS = builder.comment("Instance supported moving item displays.")
                .define("flywheelDisplays", true);
        FLYWHEEL_SNAPSHOTS = builder.comment("Cache only matching stable geometry from listed block renderers. Keep unsupported layers live.")
                .define("flywheelSnapshots", true);
        SKIP_EMPTY_RENDERERS = builder.comment("Leave Integrated Dynamics cables, AE2 cable buses and PneumaticCraft pressure tubes out of block entity rendering while they carry no part that uses it.")
                .define("skipEmptyRenderers", true);
        builder.pop();
        builder.push("hud");
        CLASSIC_BAR_HUD = builder.comment("Client only. Use SenDims blade gauges for ClassicBar's seven vanilla bars. False keeps ClassicBar's renderer.")
                .define("classicBarHud", true);
        CLASSIC_BAR_MOTION = builder.comment("Animate damage trails, warning rims and food previews. False keeps the cues static.")
                .define("classicBarMotion", true);
        builder.pop(2);

        builder.push("holySwordVisuals");
        HOLY_SWORD_ENABLED = builder.comment("Enable Caliburn/Excalibur visual effects. Client visuals only.").define("enabled", true);
        HOLY_SWORD_SKY_LIGHT = builder.comment("Show ceiling-clipped sword curtains and sky pillars.").define("skyLight", true);
        HOLY_SWORD_INTENSITY = builder.comment("Effect opacity. Standard depth-tested emissive materials support shader packs.")
                .defineInRange("intensity", 1.0, 0.15, 1.5);
        HOLY_SWORD_MOTE_BUDGET = builder.comment("Maximum motes drawn across all holy sword casts. No dynamic lights.")
                .defineInRange("moteBudget", 768, 0, 768);
        HOLY_SWORD_DETAIL_DISTANCE = builder.comment("Beyond this distance render only the main light silhouettes.")
                .defineInRange("detailDistance", 48, 16, 96);
        builder.pop();

        builder.push("ritualVisuals");
        RITUAL_ENABLED = builder.comment("Shader visuals for summoning, portal, map teleport and bedrock breaker rituals. Client visuals only.")
                .define("enabled", true);
        RITUAL_SCREEN_EFFECTS = builder.comment("Screen effects: teleport vortex, arrival flash and summon ripple.")
                .define("screenEffects", true);
        RITUAL_INTENSITY = builder.comment("Overall brightness of ritual visuals.")
                .defineInRange("intensity", 1.0, 0.25, 1.5);
        RITUAL_SHADER_PACK_GLOW = builder.comment("Baked halo strength while an Oculus shader pack is active; lower it if a shader pack's bloom overexposes the effects.")
                .defineInRange("shaderPackGlow", 1.0, 0.0, 1.0);
        RITUAL_MAX_DISTANCE = builder.comment("Maximum distance for ritual visuals. Summon sky beams are visible up to 160 blocks.")
                .defineInRange("maxDistance", 128, 32, 256);
        RITUAL_CANVAS_RESOLUTION = builder.comment("Edge length of the magic circle canvas: 512, 1024 or 2048.")
                .defineInRange("canvasResolution", 1024, 512, 2048);
        builder.pop();

        builder.push("slashArtDirection");
        SA_CINEMA = builder.comment("Opt in to directed shots in rear third person only. Moving, aiming or attacking gives the camera back.")
                .define("cinematicCamera", false);
        SA_DOMAIN_SCREEN = builder.comment("Caster-only refraction and domain lighting. Other players still see the world geometry.")
                .define("domainScreen", true);
        SA_CAMERA = builder.comment("Cinematic dolly and lens movement. Set to zero for a fixed viewpoint.")
                .defineInRange("cameraMotion", 1.0, 0.0, 1.0);
        SA_ROLL = builder.comment("Roll of the cinematic camera.")
                .defineInRange("cameraRoll", 1.0, 0.0, 1.0);
        SA_BLUR = builder.comment("Peripheral blur on cuts, never applied to HUD.")
                .defineInRange("edgeBlur", 0.72, 0.0, 1.0);
        SA_INVERSION = builder.comment("Local negative silhouettes and fractured planes.")
                .defineInRange("inversion", 0.8, 0.0, 1.0);
        SA_IMPACT_VOLUME = builder.comment("Added blade Foley and domain impacts. Vanilla player sound volume also applies.")
                .defineInRange("impactVolume", 0.90, 0.0, 1.0);
        builder.pop();

        builder.push("zenithVisuals");
        ZENITH_ENABLED = builder.comment("Visuals for the True Judgement Cut Slash Art (world slashes and screen effects). Client visuals only; damage is unaffected.")
                .define("enabled", true);
        ZENITH_SCREEN_EFFECTS = builder.comment("Screen layer: cut lines, frozen frame and shattering. Only the caster sees the screen layer.")
                .define("screenEffects", true);
        ZENITH_FLASH_INTENSITY = builder.comment("Strength of the white flashes. Lower it, or set 0, if bright flashes are uncomfortable.")
                .defineInRange("flashIntensity", 1.0, 0.0, 1.0);
        ZENITH_BLADE_ANIMATION = builder.comment("Animate the shader-drawn rift on the Zenith Rift blade, guard and sheath. When off, one still frame is drawn.")
                .define("bladeAnimation", true);
        builder.pop();

        builder.push("bladeVfx");
        BLADE_VFX_ENABLED = builder.comment("New blade trails, hit feedback, slash crescents and Slash Art effects for the named blades listed in",
                        "assets/slashblade_sendims/blade_vfx/blades.json. Other blades keep SlashBlade's original effects.",
                        "On a server this also decides whether SlashBlade's original hit particles are removed for those blades.")
                .define("enabled", true);
        BLADE_VFX_TRAILS = builder.comment("Ribbon trail that follows the blade during attacks. Client only.")
                .define("trails", true);
        BLADE_VFX_HITS = builder.comment("Hit flash, sparks and embers. Client only.")
                .define("hits", true);
        BLADE_VFX_SLASHES = builder.comment("Redrawn slash crescents (the SlashBlade slash effect entity). Client only.")
                .define("slashes", true);
        BLADE_VFX_SLASH_ARTS = builder.comment("New Slash Art effects. Client only.")
                .define("slashArts", true);
        BLADE_VFX_SCREEN_EFFECTS = builder.comment("Impact frames and screen flashes of late Slash Arts. Client only.")
                .define("screenEffects", true);
        BLADE_VFX_INTENSITY = builder.comment("Overall brightness of the new blade effects. Client only.")
                .defineInRange("intensity", 1.0, 0.25, 1.5);
        BLADE_VFX_SHAKE = builder.comment("Camera shake on critical hits, combo finishers and Slash Art impacts; 0 turns it off. Client only.")
                .defineInRange("cameraShake", 1.0, 0.0, 2.0);
        BLADE_VFX_PARTICLE_BUDGET = builder.comment("Maximum live hit particles. Client only.")
                .defineInRange("particleBudget", 1500, 200, 6000);
        BLADE_VFX_MAX_DISTANCE = builder.comment("Trails, slashes and hits farther than this from the camera are skipped. Client only.")
                .defineInRange("maxDistance", 64, 16, 160);
        builder.pop();

        builder.push("structureQuill");
        CREATIVE_TAB_STRUCTURES = builder.comment("Structure IDs whose preconfigured quills are shown in the creative mode tab.",
                        "Tooltip translation keys are generated as structure.<namespace>.<path>.", "Changing this value requires a client restart.")
                .defineList("creativeTabStructures", List.of("minecraft:stronghold"), SenDimsConfig::isResourceId);
        builder.pop();

        builder.push("draconicEvolution");
        TARGET_DIMENSION = builder.comment("The only dimension where Draconic Evolution chaos islands may affect world generation.",
                        "Changing this value requires a server restart.")
                .define("targetDimension", "sdbf:inside_the_end", SenDimsConfig::isResourceId);
        builder.pop();

        builder.push("twilightProgression");
        TF_CASTLE_PORTAL = builder.comment("Send players entering the Twilight Forest to the portal in the nearest Final Castle, and send them back to the portal they came from.")
                .define("finalCastlePortal", true);
        TF_PEDESTAL_ADVANCEMENT = builder.comment("Advancement a nearby player needs before a trophy pedestal removes the stronghold shields. Twilight Forest default: twilightforest:progress_lich.")
                .define("trophyPedestalAdvancement", "twilightforest:progress_naga", SenDimsConfig::isResourceId);
        TF_BOSS_SPAWNER_GATES = builder.comment("Boss spawners only count nearby players who have the advancement. Format: <entity id>=<advancement id>.")
                .defineList("bossSpawnerGates", List.of(
                        "twilightforest:minoshroom=twilightforest:mazebreaker",
                        "twilightforest:hydra=twilightforest:progress_labyrinth",
                        "twilightforest:naga=twilightforest:progress_hydra",
                        "twilightforest:knight_phantom=twilightforest:progress_trophy_pedestal",
                        "twilightforest:ur_ghast=twilightforest:progress_knights",
                        "twilightforest:lich=twilightforest:progress_ur_ghast",
                        "twilightforest:alpha_yeti=twilightforest:progress_lich",
                        "twilightforest:snow_queen=twilightforest:progress_yeti"
                ), SenDimsConfig::isSpawnerGate);
        TF_ACID_RAIN_SLOWNESS = builder.comment("Slowness amplifier added by the acid rain biome penalty. -1 disables it.")
                .defineInRange("acidRainSlowness", 1, -1, 9);
        TF_ACID_RAIN_MINING_FATIGUE = builder.comment("Mining Fatigue amplifier added by the acid rain biome penalty. -1 disables it.")
                .defineInRange("acidRainMiningFatigue", 1, -1, 9);
        TF_ACID_RAIN_EFFECT_TICKS = builder.comment("Duration of those effects in ticks. The penalty is refreshed every second.")
                .defineInRange("acidRainEffectTicks", 100, 20, 1200);
        TF_THORNS_BREAKABLE = builder.comment("Players can break Twilight Forest thorns instead of making them grow more thorns. Hardness is set by the modpack.")
                .define("thornsBreakable", true);
        builder.pop();

        builder.push("stargateAutogen");
        STARGATE_AUTOGEN = builder.comment("When a Stargate dials a solar system that has no Stargate, build one in the first eligible dimension of that system. Requires Stargate Journey.")
                .define("enabled", true);
        STARGATE_AUTOGEN_EXCLUDED = builder.comment("Dimensions that never receive a generated Stargate. Dimensions whose path ends in _orbit are always skipped.")
                .defineList("excludedDimensions", List.of("ae2:spatial_storage", "sgjourney:destiny"), SenDimsConfig::isResourceId);
        STARGATE_AUTOGEN_RINGS = builder.comment("Search distance from the dimension origin in blocks. Format: <dimension>=<min>-<max>. Other dimensions use 48-256.")
                .defineList("searchRings", List.of("minecraft:the_end=1100-1600"), SenDimsConfig::isSearchRing);
        STARGATE_AUTOGEN_THEME_POOLS = builder.comment("Template pool prefix for themed pedestals. <prefix><namespace>/<path> is used for that dimension when it exists;",
                        "otherwise the Stargate Journey pedestal, or the Pegasus Stargate for Pegasus-only systems.")
                .define("themePoolPrefix", "sdbf:stargate/autogen/", SenDimsConfig::isResourceId);
        builder.pop();
        SPEC = builder.build();
    }

    private SenDimsConfig() {}

    private static boolean isResourceId(Object value) {
        return value instanceof String id && ResourceLocation.tryParse(id) != null;
    }

    private static boolean isSearchRing(Object value) {
        if (!(value instanceof String entry)) {
            return false;
        }
        int split = entry.indexOf('=');
        int dash = entry.indexOf('-', split + 1);
        if (split <= 0 || dash <= split || !isResourceId(entry.substring(0, split))) {
            return false;
        }
        try {
            int min = Integer.parseInt(entry.substring(split + 1, dash).trim());
            int max = Integer.parseInt(entry.substring(dash + 1).trim());
            return min >= 0 && max >= min;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean isSpawnerGate(Object value) {
        if (!(value instanceof String entry)) {
            return false;
        }
        int split = entry.indexOf('=');
        return split > 0 && isResourceId(entry.substring(0, split)) && isResourceId(entry.substring(split + 1));
    }

    private static void startup(ForgeConfigSpec.Builder builder) {
        builder.comment("Read before Forge config loading. All startup changes require a full game restart.")
                .push("startup");
        builder.worldRestart().comment("Enable this whole group. -Dsendims.startup.enabled=false temporarily overrides it.")
                .define("enabled", true);
        builder.worldRestart().comment("Cache Mixin opcode names using an already installed agent.").define("opcodeNameCache", true);
        builder.worldRestart().comment("Use the low-allocation OBJ parser with upstream syntax fallback.").define("objParser", true);
        builder.worldRestart().comment("Prepare OBJ models asynchronously on the existing game executor.").define("parallelObjPreparation", true);
        builder.worldRestart().comment("0 automatically chooses at most four OBJ preparation jobs.").defineInRange("objWorkers", 0, 0, 8);
        builder.worldRestart().comment("Cache parsed OBJ data on disk, keyed by resource content.").define("objDiskCache", true);
        builder.worldRestart().comment("Disk cache budget in MiB; 0 disables cache reads and writes.").defineInRange("objCacheMiB", 128, 0, 1024);
        builder.worldRestart().comment("Larger OBJ sources use the original parser with serialized fallback.").defineInRange("objMaxSourceMiB", 16, 1, 64);
        builder.worldRestart().comment("Reuse model locations during model preparation.").define("modelLocationCache", true);
        builder.worldRestart().comment("Maximum model-location entries; all are released after preparation.").defineInRange("modelLocationEntries", 262144, 0, 1048576);
        builder.worldRestart().comment("Batch model JSON input tasks on the existing game executor.").define("modelInputBatches", true);
        builder.worldRestart().comment("0 automatically chooses at most eight jobs per JSON input category.").defineInRange("modelWorkers", 0, 0, 32);
        builder.worldRestart().comment("Defer Sounds config previews on startup; keep quest HUD images eager.").define("lazyConfigImages", true);
        builder.pop();
    }
}
