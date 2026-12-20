package com.tonywww.slashblade_sendims.compat.ponder;

import com.tonywww.slashblade_sendims.tutorial.Storyboards;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.ForgeRegistries;

final class GuidePonderPlugin implements PonderPlugin {
    private static final String NAMESPACE = "sdbf_guide";
    private static final ResourceLocation GOLDEN_SWET_BALL = id("aether_redux:golden_swet_ball");
    private static final ResourceLocation TOFU_WAND = id("tofucraft:tofustick");
    private static final ResourceLocation RETURN_ACTIVATOR = id("minecraft:stick");
    private static final ResourceLocation HAMMER = id("tetra:modular_double");

    static void register() {
        PonderIndex.addPlugin(new GuidePonderPlugin());
        MinecraftForge.EVENT_BUS.addListener(Storyboards::rendered);
    }

    @Override
    public String getModId() {
        return NAMESPACE;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        Storyboards.registerScenes(helper);
        add(helper, GOLDEN_SWET_BALL, "summoning_ritual", GuidePonderPlugin::summoning);
        add(helper, TOFU_WAND, "portal_ritual", GuidePonderPlugin::portal);
        add(helper, id("minecraft:crying_obsidian"), "return_ritual", GuidePonderPlugin::returning);
        add(helper, id("tetra:basic_workbench"), "tetra_workbench", GuidePonderPlugin::workbench);
    }

    private static void add(PonderSceneRegistrationHelper<ResourceLocation> helper, ResourceLocation component,
                            String schematic, net.createmod.ponder.api.scene.PonderStoryBoard story) {
        if (ForgeRegistries.ITEMS.containsKey(component)) {
            helper.forComponents(component).addStoryBoard(schematic, story);
        }
    }

    private static void summoning(SceneBuilder scene, SceneBuildingUtil util) {
        start(scene, "summoning_ritual", "Build a summoning ritual");
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        caption(scene, util, pos(2, 1, 2), 85, "Place the A cross and C corners on the bottom layer.");
        scene.world().showSection(util.select().layer(2), Direction.DOWN);
        caption(scene, util, pos(2, 2, 2), 95, "Set B in the middle. The four A blocks go at the corners.");
        scene.world().showSection(util.select().layer(3), Direction.DOWN);
        caption(scene, util, pos(2, 3, 2), 85, "Finish the structure with a cross made of A blocks.");
        activation(scene, util, pos(2, 2, 2), GOLDEN_SWET_BALL);
    }

    private static void portal(SceneBuilder scene, SceneBuildingUtil util) {
        start(scene, "portal_ritual", "Build a portal ritual");
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        caption(scene, util, pos(2, 1, 2), 95, "Place a flat 3 by 3 platform of A blocks with B at the center. Here A is grilled tofu and B is moss.");
        activation(scene, util, pos(2, 1, 2), TOFU_WAND);
    }

    private static void returning(SceneBuilder scene, SceneBuildingUtil util) {
        start(scene, "return_ritual", "Use a return ritual");
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        BlockPos center = pos(2, 1, 2);
        caption(scene, util, center, 100, "At the destination, find the obsidian platform with crying obsidian in the middle.");
        var target = util.vector().topOf(center);
        scene.overlay().showControls(target, Pointing.DOWN, 45).rightClick().withItem(item(RETURN_ACTIVATOR));
        caption(scene, util, center, 100, "Right-click the crying obsidian with a stick to return to your Overworld spawn.");
        scene.effects().indicateSuccess(center);
        scene.idle(30);
        scene.markAsFinished();
    }

    private static void workbench(SceneBuilder scene, SceneBuildingUtil util) {
        start(scene, "tetra_workbench", "Turn a crafting table into a workbench");
        BlockPos table = pos(2, 1, 2);
        scene.world().showSection(util.select().position(table), Direction.DOWN);
        caption(scene, util, table, 80, "Start with a crafting table and a Tetra hammer.");
        scene.overlay().showControls(util.vector().topOf(table), Pointing.DOWN, 45).rightClick().withItem(hammer());
        caption(scene, util, table, 75, "Right-click the crafting table with your hammer.");
        var workbench = ForgeRegistries.BLOCKS.getValue(id("tetra:basic_workbench"));
        if (workbench != null && workbench != Blocks.AIR) {
            scene.world().setBlock(table, workbench.defaultBlockState(), true);
        }
        scene.effects().indicateSuccess(table);
        caption(scene, util, table, 95, "Open the workbench to modify individual parts of compatible equipment.");
        scene.markAsFinished();
    }

    private static void activation(SceneBuilder scene, SceneBuildingUtil util, BlockPos center, ResourceLocation activator) {
        var target = util.vector().centerOf(center);
        scene.overlay().showOutline(PonderPalette.BLUE, "core", util.select().position(center), 110);
        scene.overlay().showControls(target, Pointing.RIGHT, 45).whileSneaking().rightClick();
        caption(scene, util, center, 105, "Sneak and right-click B empty-handed or with the activator to preview missing blocks.");
        scene.overlay().showControls(target, Pointing.RIGHT, 45).rightClick().withItem(item(activator));
        caption(scene, util, center, 95, "With the structure complete, right-click B with the activator to start the ritual.");
        scene.effects().indicateSuccess(center);
        scene.idle(40);
        scene.markAsFinished();
    }

    private static void start(SceneBuilder scene, String key, String title) {
        scene.title(key, title);
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(12);
    }

    private static void caption(SceneBuilder scene, SceneBuildingUtil util, BlockPos at, int ticks, String text) {
        scene.overlay().showText(ticks).pointAt(util.vector().centerOf(at)).placeNearTarget().attachKeyFrame().text(text);
        scene.idle(ticks);
    }

    private static ItemStack hammer() {
        ItemStack stack = item(HAMMER);
        if (!stack.isEmpty()) {
            var tag = stack.getOrCreateTag();
            tag.putString("double/handle", "double/basic_handle");
            tag.putString("double/head_left", "double/basic_hammer_left");
            tag.putString("double/head_right", "double/basic_hammer_right");
            tag.putString("double/basic_handle_material", "basic_handle/stick");
            tag.putString("double/basic_hammer_left_material", "basic_hammer/stone");
            tag.putString("double/basic_hammer_right_material", "basic_hammer/stone");
        }
        return stack;
    }

    private static ItemStack item(ResourceLocation key) {
        var item = ForgeRegistries.ITEMS.getValue(key);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static BlockPos pos(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    private static ResourceLocation id(String value) {
        return new ResourceLocation(value);
    }
}
