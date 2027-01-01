package com.tonywww.slashblade_sendims.client.flywheel.geo;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.IdentityHashMap;
import java.util.Map;

/** Keep the original BER registered: its callbacks drive the animation and all non-cube passes. */
public final class GeoVisuals {
    private static volatile Map<BlockEntityType<?>, String> targets = Map.of();

    private GeoVisuals() {}

    /** Client setup and option reload on the main thread, together with SdbfVisuals. */
    public static void register(boolean enabled) {
        Map<BlockEntityType<?>, String> next = new IdentityHashMap<>();
        if (enabled) {
            add(next, "block_factorys_bosses:plank",
                    "net.unusual.block_factorys_bosses.geckolib.PlankBlockEntityRenderer");
            add(next, "block_factorys_bosses:rope_roll",
                    "net.unusual.block_factorys_bosses.client.renderer.block.RopeRollBlockEntityRenderer");
            add(next, "block_factorys_bosses:underworld_arena_door",
                    "net.unusual.block_factorys_bosses.client.renderer.block.HugeDoorBlockEntityRenderer");
            add(next, "confluence:altar_block_entity",
                    "org.confluence.mod.client.renderer.block.AltarBlockRenderer");
            add(next, "confluence:bewitching_table_entity",
                    "org.confluence.mod.client.renderer.block.BewitchingTableBlockRenderer");
            add(next, "confluence:boss_conjuring_entity",
                    "org.confluence.mod.client.renderer.block.BossConjuringDeviceRenderer");
            add(next, "confluence:cooking_pot_entity",
                    "software.bernie.geckolib.renderer.GeoBlockRenderer");
            add(next, "confluence:environmental_machine",
                    "org.confluence.mod.client.renderer.block.EnvironmentalMachineRenderer");
            add(next, "confluence:extractinator_entity",
                    "org.confluence.mod.client.renderer.block.ExtractinatorBlockRenderer");
            add(next, "confluence:garden_gnome",
                    "software.bernie.geckolib.renderer.GeoBlockRenderer");
            add(next, "confluence:life_crystal_block_entity",
                    "software.bernie.geckolib.renderer.GeoBlockRenderer");
            add(next, "confluence:lifecrystal_boulder_entity",
                    "software.bernie.geckolib.renderer.GeoBlockRenderer");
            add(next, "confluence:loom_entity",
                    "org.confluence.mod.client.renderer.block.LoomBlockRenderer");
            add(next, "confluence:plantera_bulb_entity",
                    "software.bernie.geckolib.renderer.GeoBlockRenderer");
            add(next, "confluence:relic_entity",
                    "org.confluence.mod.client.renderer.block.IgnoreEnvironmentLightGeoBlockRenderer");
            add(next, "confluence:safe_entity",
                    "software.bernie.geckolib.renderer.GeoBlockRenderer");
            add(next, "confluence:sky_mill_entity",
                    "org.confluence.mod.client.renderer.block.SkyMillBlockRenderer");
            add(next, "confluence:void_vault_entity",
                    "software.bernie.geckolib.renderer.GeoBlockRenderer");
            add(next, "darkerdepths:paranoia_altar",
                    "com.naterbobber.darkerdepths.client.render.renderers.ParanoiaAltarBlockEntityRenderer");
            add(next, "darkerdepths:tomb",
                    "com.naterbobber.darkerdepths.client.render.renderers.TombBlockEntityRenderer");
            add(next, "darkerdepths:void_soul_jar",
                    "com.naterbobber.darkerdepths.client.render.renderers.VoidSoulJarBlockEntityRenderer");
            add(next, "netherman:altar",
                    "com.benji.netherman.client.renderer.AltarRenderer");
            add(next, "netherman:eye_block",
                    "com.benji.netherman.client.renderer.EyeRenderer");
            add(next, "netherman:face_puzzle_left_down",
                    "com.benji.netherman.client.renderer.FacePuzzleLeftDownRenderer");
            add(next, "netherman:face_puzzle_left_up",
                    "com.benji.netherman.client.renderer.FacePuzzleLeftUpRenderer");
            add(next, "netherman:face_puzzle_right_down",
                    "com.benji.netherman.client.renderer.FacePuzzleRightDownRenderer");
            add(next, "netherman:face_puzzle_right_up",
                    "com.benji.netherman.client.renderer.FacePuzzleRightUpRenderer");
            add(next, "netherman:grand_door",
                    "com.benji.netherman.client.renderer.GrandDoorRenderer");
            add(next, "netherman:maze_door",
                    "com.benji.netherman.client.renderer.MazeDoorRenderer");
            add(next, "netherman:pointed_blackstone",
                    "com.benji.netherman.client.renderer.PointedBlackstoneRenderer");
            add(next, "netherman:traphive",
                    "com.benji.netherman.client.renderer.TraphiveRenderer");
            add(next, "netherman:voidnether_corner",
                    "com.benji.netherman.client.renderer.VoidNetherCornerRenderer");
            add(next, "netherman:voidnether_mid",
                    "com.benji.netherman.client.renderer.VoidNetherMidRenderer");
            add(next, "netherman:voidnether_midcorner",
                    "com.benji.netherman.client.renderer.VoidNetherMidCornerRenderer");
            add(next, "terra_furniture:chest_entity",
                    "org.confluence.terra_furniture.client.renderer.block.TFChestRenderer");
            add(next, "terra_furniture:clock_entity",
                    "org.confluence.terra_furniture.api.client.renderer.block.BaseFunctionalGeoBER");
            add(next, "terra_furniture:hanging_pot_entity",
                    "org.confluence.terra_furniture.api.client.renderer.block.BaseFunctionalGeoBER");
            add(next, "terra_furniture:large_chandelier_entity",
                    "org.confluence.terra_furniture.api.client.renderer.block.MultiRenderTypeGeoBER");
            add(next, "terra_furniture:one_leg_table_entity",
                    "org.confluence.terra_furniture.client.renderer.block.OneLegTableGeoRenderer");
            add(next, "terra_furniture:pin_wheel_entity",
                    "org.confluence.terra_furniture.api.client.renderer.block.BaseFunctionalGeoBER");
            add(next, "terra_furniture:plastic_chair_entity",
                    "org.confluence.terra_furniture.api.client.renderer.block.BaseFunctionalGeoBER");
            add(next, "terra_furniture:tent_block_entity",
                    "org.confluence.terra_furniture.api.client.renderer.block.BaseFunctionalGeoBER");
        }
        targets = next;
        if (RenderSystem.isOnRenderThread()) GeoBatch.reset();
    }

    private static void add(Map<BlockEntityType<?>, String> map, String id, String renderer) {
        var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(new ResourceLocation(id));
        if (type != null) map.put(type, renderer);
    }

    static boolean enabled() {
        return !targets.isEmpty();
    }

    static boolean matches(BlockEntityType<?> type, Class<?> renderer) {
        return renderer.getName().equals(targets.get(type));
    }
}
