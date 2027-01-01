package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.function.BiConsumer;

/** Audited type AND renderer pairs only. Unrecognised replacements must keep the whole original draw. */
final class SnapshotRules {
    private SnapshotRules() {}

    enum Mode {
        FIXED(2, 20, true), PORT(2, 16, true), HEAD(3, 12, true), TANK(3, 10, true),
        CONTENTS(2, 10, true), TREE(3, 20, true),
        LID(3, 5, false), DISPLAY(3, 10, false), MACHINE(3, 6, false);

        final int probes, interval;
        final boolean whole;

        Mode(int probes, int interval, boolean whole) {
            this.probes = probes;
            this.interval = interval;
            this.whole = whole;
        }
    }

    record Rule(Mode mode, String renderer) {
        int interval() { return mode.interval; }
        int probes() { return mode.probes; }
        boolean whole() { return mode.whole; }
        int vertexLimit() { return mode == Mode.TREE ? 32768 : 8192; }

        boolean idle(BlockEntity owner) {
            if (owner instanceof LidBlockEntity lid && (lid.getOpenNess(0) != 0 || lid.getOpenNess(1) != 0)) return false;
            if (mode == Mode.HEAD || mode == Mode.MACHINE || mode == Mode.LID) {
                var state = owner.getBlockState();
                if (state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED)) return false;
                if (state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN)) return false;
                if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)) return false;
            }
            return true;
        }
    }

    private static void add(BiConsumer<String, Rule> consumer, Mode mode, String renderer, String... ids) {
        var rule = new Rule(mode, renderer);
        for (var id : ids) consumer.accept(id, rule);
    }

    static void forEach(BiConsumer<String, Rule> consumer) {
        add(consumer, Mode.TANK, "appeng.client.render.tesr.SkyStoneTankBlockEntityRenderer", "ae2:sky_tank");
        add(consumer, Mode.DISPLAY, "appeng.client.render.tesr.ModularTESR", "ae2:charger");
        add(consumer, Mode.DISPLAY, "appeng.client.render.crafting.CraftingMonitorRenderer", "ae2:crafting_monitor");
        add(consumer, Mode.HEAD, "net.minecraft.client.renderer.blockentity.SkullBlockRenderer",
                "minecraft:skull", "cataclysm:cataclysm_skull");
        add(consumer, Mode.FIXED, "net.minecraft.client.renderer.blockentity.BedRenderer",
                "minecraft:bed");
        add(consumer, Mode.CONTENTS, "net.minecraft.client.renderer.blockentity.CampfireRenderer",
                "minecraft:campfire", "ancient_aether:campfire");
        add(consumer, Mode.FIXED, "net.minecraft.client.renderer.blockentity.DecoratedPotRenderer",
                "minecraft:decorated_pot");
        add(consumer, Mode.MACHINE, "net.unusual.block_factorys_bosses.client.renderer.block.DragonBannerBlockRenderer",
                "block_factorys_bosses:dragon_banner");
        add(consumer, Mode.DISPLAY, "vazkii.botania.client.render.block_entity.TinyPotatoBlockEntityRenderer",
                "botania:tiny_potato");
        add(consumer, Mode.MACHINE, "vazkii.botania.client.render.block_entity.ManaPoolBlockEntityRenderer",
                "botania:mana_pool");
        add(consumer, Mode.CONTENTS, "vazkii.botania.client.render.block_entity.ManaPrismBlockEntityRenderer",
                "botania:prism");
        add(consumer, Mode.MACHINE, "vazkii.botania.client.render.block_entity.ManaPumpBlockEntityRenderer",
                "botania:pump");
        add(consumer, Mode.MACHINE, "vazkii.botania.client.render.block_entity.AvatarBlockEntityRenderer",
                "botania:avatar");
        add(consumer, Mode.CONTENTS, "vazkii.botania.client.render.block_entity.SparkTinkererBlockEntityRenderer",
                "botania:spark_changer");
        add(consumer, Mode.DISPLAY, "vazkii.botania.client.render.block_entity.CorporeaCrystalCubeBlockEntityRenderer",
                "botania:corporea_crystal_cube");
        add(consumer, Mode.MACHINE, "vazkii.botania.client.render.block_entity.CocoonBlockEntityRenderer",
                "botania:cocoon");
        add(consumer, Mode.MACHINE, "vazkii.botania.client.render.block_entity.TeruTeruBozuBlockEntityRenderer",
                "botania:teru_teru_bozu");
        add(consumer, Mode.MACHINE, "vazkii.botania.client.render.block_entity.HoveringHourglassBlockEntityRenderer",
                "botania:hourglass");
        add(consumer, Mode.MACHINE, "vazkii.botania.client.render.block_entity.AnimatedTorchBlockEntityRenderer",
                "botania:animated_torch");
        add(consumer, Mode.MACHINE, "vazkii.botania.client.render.block_entity.BellowsBlockEntityRenderer",
                "botania:bellows");
        add(consumer, Mode.CONTENTS, "vazkii.botania.client.render.block_entity.IncensePlateBlockEntityRenderer",
                "botania:incense_plate");
        add(consumer, Mode.DISPLAY, "de.maxhenkel.gravestone.tileentity.render.GravestoneRenderer",
                "gravestone:gravestone");
        add(consumer, Mode.MACHINE, "earth.terrarium.adastra.client.renderers.blocks.FlagBlockEntityRenderer",
                "ad_astra:flag");
        add(consumer, Mode.MACHINE, "dev.shadowsoffire.apotheosis.adventure.affix.reforging.ReforgingTableTileRenderer",
                "apotheosis:reforging_table");
        add(consumer, Mode.MACHINE, "dev.shadowsoffire.apotheosis.adventure.affix.augmenting.AugmentingTableTileRenderer",
                "apotheosis:augmenting_table");
        add(consumer, Mode.DISPLAY, "net.p3pp3rf1y.sophisticatedbackpacks.client.render.BackpackBlockEntityRenderer",
                "sophisticatedbackpacks:backpack");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.RendererAltar_of_Void",
                "cataclysm:altar_of_void");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.RendererAltar_of_Fire",
                "cataclysm:altar_of_fire");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.RendererAltar_of_Amethyst",
                "cataclysm:altar_of_amethyst");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.RendererAltar_of_Abyss",
                "cataclysm:altar_of_abyss");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.Cursed_Tombstone_Renderer",
                "cataclysm:cursed_tombstone");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.RendererAbyssal_Egg",
                "cataclysm:abyssal_egg");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.RendererEMP",
                "cataclysm:emp");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.Door_Of_Seal_Renderer",
                "cataclysm:door_of_seal");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.Goddess_Statue_Renderer",
                "cataclysm:goddess_statue");
        add(consumer, Mode.MACHINE, "com.github.L_Ender.cataclysm.client.render.blockentity.Boss_Respawn_Spawn_Renderer",
                "cataclysm:boss_respawner");
        add(consumer, Mode.FIXED, "quek.undergarden.client.render.blockentity.DepthrockBedRender",
                "undergarden:depthrock_bed");
        add(consumer, Mode.FIXED, "quek.undergarden.client.render.blockentity.GrongletRender",
                "undergarden:gronglet");
        add(consumer, Mode.FIXED, "com.ninni.species.client.renderer.update_2.block.FossilMountBlockEntityRenderer",
                "species:fossil_mount");
        add(consumer, Mode.FIXED, "com.ninni.species.client.renderer.update_3.block.MobHeadBlockEntityRenderer",
                "species:mob_head");
        add(consumer, Mode.MACHINE, "com.ninni.species.client.renderer.update_3.block.SpectraliburPedestalBlockEntityRenderer",
                "species:spectralibur");
        add(consumer, Mode.FIXED, "baguchan.tofucraft.client.render.tileentity.TofuBedRenderer",
                "tofucraft:tofubed");
        add(consumer, Mode.CONTENTS, "baguchan.tofucraft.client.render.tileentity.FoodPlateRender",
                "tofucraft:foodplate");
        add(consumer, Mode.FIXED, "baguchan.tofucraft.client.render.tileentity.TofunianStatueRender",
                "tofucraft:tofunian_statue");
        add(consumer, Mode.MACHINE, "cn.mcmod.sakura.client.render.StoneMortarRenderer",
                "sakura:stone_mortar");
        add(consumer, Mode.CONTENTS, "cn.mcmod.sakura.client.render.ObonRender",
                "sakura:obon");
        add(consumer, Mode.CONTENTS, "cn.mcmod.sakura.client.render.ChoppingBoardRender",
                "sakura:chopping_board");
        add(consumer, Mode.MACHINE, "com.enderio.base.client.renderer.block.EnderSkullRenderer",
                "enderio:ender_skull");
        add(consumer, Mode.TANK, "com.enderio.machines.client.rendering.blockentity.FluidTankBER",
                "enderio:fluid_tank", "enderio:pressurized_fluid_tank");
        add(consumer, Mode.MACHINE, "com.enderio.machines.client.rendering.blockentity.CapacitorBankBER",
                "enderio:basic_capacitor_bank", "enderio:advanced_capacitor_bank", "enderio:vibrant_capacitor_bank");
        add(consumer, Mode.DISPLAY, "com.jaquadro.minecraft.storagedrawers.client.renderer.BlockEntityDrawersRenderer",
                "storagedrawers:standard_drawers_1", "storagedrawers:standard_drawers_2", "storagedrawers:standard_drawers_4", "storagedrawers:fractional_drawers_2", "storagedrawers:fractional_drawers_3");
        add(consumer, Mode.DISPLAY, "com.jaquadro.minecraft.storagedrawers.client.renderer.BlockEntityFramingRenderer",
                "storagedrawers:framing_table");
        add(consumer, Mode.DISPLAY, "net.tracen.umapyoi.client.renderer.blockentity.ThreeGoddessBlockRender",
                "umapyoi:three_goddess");
        add(consumer, Mode.DISPLAY, "net.tracen.umapyoi.client.renderer.blockentity.UmaStatuesBlockRender",
                "umapyoi:uma_statues");
        add(consumer, Mode.MACHINE, "net.tracen.umapyoi.client.renderer.blockentity.GateRender",
                "umapyoi:gate_entity");
        add(consumer, Mode.LID, "xfacthd.framedblocks.client.render.block.FramedChestRenderer",
                "framedblocks:framed_chest");
        add(consumer, Mode.DISPLAY, "xfacthd.framedblocks.client.render.block.FramedItemFrameRenderer",
                "framedblocks:framed_item_frame");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.PressureTubeModuleRenderer",
                "pneumaticcraft:pressure_tube", "pneumaticcraft:advanced_pressure_tube", "pneumaticcraft:reinforced_pressure_tube");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.AirCannonRenderer",
                "pneumaticcraft:air_cannon");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.ManualCompressorRenderer",
                "pneumaticcraft:manual_compressor");
        add(consumer, Mode.DISPLAY, "me.desht.pneumaticcraft.client.render.blockentity.ChargingStationRenderer",
                "pneumaticcraft:charging_station");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.ElevatorBaseRenderer",
                "pneumaticcraft:elevator_base");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.PressureChamberInterfaceRenderer",
                "pneumaticcraft:pressure_chamber_interface");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.VacuumPumpRenderer",
                "pneumaticcraft:vacuum_pump");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.PneumaticDoorBaseRenderer",
                "pneumaticcraft:pneumatic_door_base");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.PneumaticDoorRenderer",
                "pneumaticcraft:pneumatic_door");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.AssemblyIOUnitRenderer",
                "pneumaticcraft:assembly_io_unit");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.AssemblyPlatformRenderer",
                "pneumaticcraft:assembly_platform");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.AssemblyDrillRenderer",
                "pneumaticcraft:assembly_drill");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.AssemblyLaserRenderer",
                "pneumaticcraft:assembly_laser");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.AssemblyControllerRenderer",
                "pneumaticcraft:assembly_controller");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.UniversalSensorRenderer",
                "pneumaticcraft:universal_sensor");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.AerialInterfaceRenderer",
                "pneumaticcraft:aerial_interface");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderLiquidHopper",
                "pneumaticcraft:liquid_hopper");
        add(consumer, Mode.CONTENTS, "me.desht.pneumaticcraft.client.render.blockentity.ProgrammerRenderer",
                "pneumaticcraft:programmer");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderLiquidCompressor",
                "pneumaticcraft:liquid_compressor");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderAdvancedLiquidCompressor",
                "pneumaticcraft:advanced_liquid_compressor");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderGasLift",
                "pneumaticcraft:gas_lift");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderRefineryController",
                "pneumaticcraft:refinery");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderRefineryOutput",
                "pneumaticcraft:refinery_output");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderThermopneumaticProcessingPlant",
                "pneumaticcraft:thermopneumatic_processing_plant");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderKeroseneLamp",
                "pneumaticcraft:kerosene_lamp");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.SentryTurretRenderer",
                "pneumaticcraft:sentry_turret");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderEtchingTank",
                "pneumaticcraft:etching_tank");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderFluidTank",
                "pneumaticcraft:small_tank", "pneumaticcraft:medium_tank", "pneumaticcraft:large_tank", "pneumaticcraft:huge_tank");
        add(consumer, Mode.CONTENTS, "me.desht.pneumaticcraft.client.render.blockentity.TagWorkbenchRenderer",
                "pneumaticcraft:tag_workbench");
        add(consumer, Mode.CONTENTS, "me.desht.pneumaticcraft.client.render.blockentity.DisplayTableRenderer",
                "pneumaticcraft:display_table");
        add(consumer, Mode.TANK, "me.desht.pneumaticcraft.client.render.fluid.RenderFluidMixer",
                "pneumaticcraft:fluid_mixer");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.SpawnerExtractorRenderer",
                "pneumaticcraft:spawner_extractor");
        add(consumer, Mode.MACHINE, "me.desht.pneumaticcraft.client.render.blockentity.SolarCompressorRenderer",
                "pneumaticcraft:solar_compressor");
        add(consumer, Mode.MACHINE, "com.benji.netherman.client.renderer.SamsoniteBellRenderer",
                "netherman:samsonite_bell");
        add(consumer, Mode.PORT, "de.maxhenkel.pipez.blocks.tileentity.render.ItemPipeRenderer",
                "pipez:item_pipe");
        add(consumer, Mode.PORT, "de.maxhenkel.pipez.blocks.tileentity.render.FluidPipeRenderer",
                "pipez:fluid_pipe");
        add(consumer, Mode.PORT, "de.maxhenkel.pipez.blocks.tileentity.render.EnergyPipeRenderer",
                "pipez:energy_pipe");
        add(consumer, Mode.PORT, "de.maxhenkel.pipez.blocks.tileentity.render.GasPipeRenderer",
                "pipez:gas_pipe");
        add(consumer, Mode.PORT, "de.maxhenkel.pipez.blocks.tileentity.render.UniversalPipeRenderer",
                "pipez:universal_pipe");
        add(consumer, Mode.TANK, "org.cyclops.integrateddynamics.client.render.blockentity.RenderBlockEntityDryingBasin",
                "integrateddynamics:drying_basin");
        add(consumer, Mode.MACHINE, "org.cyclops.integrateddynamics.client.render.blockentity.RenderBlockEntityEnergyBattery",
                "integrateddynamics:energy_battery");
        add(consumer, Mode.TANK, "org.cyclops.integrateddynamics.client.render.blockentity.RenderBlockEntitySqueezer",
                "integrateddynamics:squeezer");
        add(consumer, Mode.DISPLAY, "se.mickelus.tetra.blocks.workbench.WorkbenchTESR",
                "tetra:workbench");
        add(consumer, Mode.MACHINE, "se.mickelus.tetra.blocks.forged.hammer.HammerBaseRenderer",
                "tetra:hammer_base");
        add(consumer, Mode.MACHINE, "se.mickelus.tetra.blocks.forged.hammer.HammerHeadRenderer",
                "tetra:hammer_head");
        add(consumer, Mode.MACHINE, "se.mickelus.tetra.blocks.forged.extractor.CoreExtractorPistonRenderer",
                "tetra:extractor_piston");
        add(consumer, Mode.MACHINE, "se.mickelus.tetra.blocks.forged.container.ForgedContainerRenderer",
                "tetra:forged_container");
        add(consumer, Mode.MACHINE, "org.confluence.mod.client.renderer.block.EnemyBannerBlockRenderer",
                "confluence:enemy_banner_entity");
        add(consumer, Mode.MACHINE, "org.confluence.mod.client.renderer.block.WeatherVaneBlockRenderer",
                "confluence:weather_vane_entity");
        add(consumer, Mode.DISPLAY, "org.confluence.mod.client.renderer.block.TuffBoothBlockRenderer",
                "confluence:tuff_booth_entity");
        add(consumer, Mode.FIXED, "com.aetherteam.aether.client.renderer.blockentity.SkyrootBedRenderer",
                "aether:skyroot_bed");
        add(consumer, Mode.FIXED, "com.github.alexthe666.citadel.client.render.CitadelLecternRenderer",
                "citadel:lectern");
        add(consumer, Mode.HEAD, "twilightforest.client.renderer.tileentity.TrophyTileEntityRenderer",
                "twilightforest:trophy");
        add(consumer, Mode.MACHINE, "twilightforest.client.renderer.tileentity.CicadaTileEntityRenderer",
                "twilightforest:cicada");
        add(consumer, Mode.MACHINE, "twilightforest.client.renderer.tileentity.FireflyTileEntityRenderer",
                "twilightforest:firefly");
        add(consumer, Mode.MACHINE, "twilightforest.client.renderer.tileentity.MoonwormTileEntityRenderer",
                "twilightforest:moonworm");
        add(consumer, Mode.FIXED, "twilightforest.client.renderer.tileentity.SkullCandleTileEntityRenderer",
                "twilightforest:skull_candle");
        add(consumer, Mode.MACHINE, "twilightforest.client.renderer.tileentity.RedThreadRenderer",
                "twilightforest:red_thread");
        add(consumer, Mode.DISPLAY, "dan200.computercraft.client.render.TurtleBlockEntityRenderer",
                "computercraft:turtle_normal", "computercraft:turtle_advanced");
        add(consumer, Mode.DISPLAY, "dan200.computercraft.client.render.CustomLecternRenderer",
                "computercraft:lectern");
        add(consumer, Mode.CONTENTS, "net.povstalec.sgjourney.client.render.block_entity.zpm.ZPMHolderRenderer",
                "sgjourney:zpm_holder");
        add(consumer, Mode.CONTENTS, "net.povstalec.sgjourney.client.render.block_entity.zpm.ZPMPlugRenderer",
                "sgjourney:zpm_plug");
        add(consumer, Mode.CONTENTS, "net.povstalec.sgjourney.client.render.block_entity.zpm.ZPMPortRenderer",
                "sgjourney:zpm_port");
        add(consumer, Mode.CONTENTS, "net.povstalec.sgjourney.client.render.block_entity.zpm.ZPMHubRenderer",
                "sgjourney:zpm_hub");
        add(consumer, Mode.DISPLAY, "cy.jdkdigital.productivebees.client.render.block.AmberBlockEntityRenderer",
                "productivebees:amber");
        add(consumer, Mode.CONTENTS, "cy.jdkdigital.productivebees.client.render.block.BottlerBlockEntityRenderer",
                "productivebees:bottler");
        add(consumer, Mode.DISPLAY, "net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelRenderer",
                "sophisticatedstorage:barrel");
        add(consumer, Mode.DISPLAY, "net.p3pp3rf1y.sophisticatedstorage.client.render.LimitedBarrelRenderer",
                "sophisticatedstorage:limited_barrel");
        add(consumer, Mode.LID, "net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer",
                "sophisticatedstorage:chest");
        add(consumer, Mode.MACHINE, "net.p3pp3rf1y.sophisticatedstorage.client.render.TankRenderer",
                "sophisticatedstorage:tank");
        add(consumer, Mode.LID, "net.p3pp3rf1y.sophisticatedstorage.client.render.ShulkerBoxRenderer",
                "sophisticatedstorage:shulker_box");
        add(consumer, Mode.DISPLAY, "net.p3pp3rf1y.sophisticatedstorage.client.render.DecorationTableRenderer",
                "sophisticatedstorage:decoration_table");
        add(consumer, Mode.MACHINE, "igentuman.nc.client.block.kugelblitz.EXPLRenderer",
                "nuclearcraft:expl");
        add(consumer, Mode.TREE, "com.davenonymous.bonsaitrees3.client.BonsaiPotRenderer",
                "bonsaitrees3:bonsaipot");
        add(consumer, Mode.MACHINE, "com.brandon3055.draconicevolution.client.render.tile.RenderTileGenerator",
                "draconicevolution:generator");
        add(consumer, Mode.MACHINE, "com.brandon3055.draconicevolution.client.render.tile.RenderTileGrinder",
                "draconicevolution:grinder");
        add(consumer, Mode.DISPLAY, "com.brandon3055.draconicevolution.client.render.tile.RenderTileDisenchanter",
                "draconicevolution:disenchanter");
        add(consumer, Mode.DISPLAY, "com.brandon3055.draconicevolution.client.render.tile.RenderTileEnergyTransfuser",
                "draconicevolution:energy_transfuser");
        add(consumer, Mode.DISPLAY, "com.brandon3055.draconicevolution.client.render.tile.RenderTileStabilizedSpawner",
                "draconicevolution:stabilized_spawner");
        add(consumer, Mode.MACHINE, "com.brandon3055.draconicevolution.client.render.tile.RenderTilePotentiometer",
                "draconicevolution:potentiometer");
        add(consumer, Mode.MACHINE, "com.brandon3055.draconicevolution.client.render.tile.RenderTileReactorComponent",
                "draconicevolution:reactor_stabilizer", "draconicevolution:reactor_injector");
        add(consumer, Mode.MACHINE, "com.brandon3055.draconicevolution.client.render.tile.RenderTileEnergyCrystal",
                "draconicevolution:io_crystal", "draconicevolution:relay_crystal", "draconicevolution:wireless_crystal");
        add(consumer, Mode.MACHINE, "org.violetmoon.quark.addons.oddities.client.render.be.PipeRenderer",
                "quark:pipe");
        add(consumer, Mode.DISPLAY, "org.violetmoon.quark.addons.oddities.client.render.be.TinyPotatoRenderer",
                "quark:tiny_potato");
    }
}
