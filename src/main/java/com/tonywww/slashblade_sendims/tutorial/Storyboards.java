package com.tonywww.slashblade_sendims.tutorial;

import com.google.gson.Gson;
import com.tonywww.slashblade_sendims.mixin.tutorial.PonderScenes;
import mods.flammpfeil.slashblade.entity.BladeStandEntity;
import net.createmod.catnip.gui.ScreenOpener;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.registries.ForgeRegistries;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Objects;

public final class Storyboards {
    private record Scene(String id, String item, int size, float scale, String title, Shot[] shots) {}
    private record Shot(int[] at, int[][] show, String text, String icon, String click,
                        String drop, String replace, String mob, boolean success,
                        int[] hide, int turn, boolean fall, int ticks) {}
    private final Scene[] scenes;

    private Storyboards() {
        try (var stream = Objects.requireNonNull(Storyboards.class.getResourceAsStream("/assets/sdbf_guide/scenes.json"));
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            scenes = new Gson().fromJson(reader, Scene[].class);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot load tutorial scenes", e);
        }
    }

    static boolean showing(net.minecraft.client.gui.screens.Screen screen) {
        return screen instanceof net.createmod.ponder.foundation.ui.AbstractPonderScreen;
    }

    private static int guide(PonderScene scene) {
        if (!"sdbf_guide".equals(scene.getNamespace())) return -1;
        int n = AutoRules.index(scene.getLocation());
        return AutoRules.valid(n) && AutoRules.ALL[n].ponder() ? n : -1;
    }

    static void open(ResourceLocation target) {
        int n = AutoRules.index(target);
        if (!AutoRules.valid(n) || !AutoRules.ALL[n].ponder()) return;
        if (!AutoClient.unlocked(n)) {
            AutoClient.lockedMessage();
            return;
        }
        if (!PonderIndex.getSceneAccess().doScenesExistForId(target)) return;
        var ui = PonderUI.of(target);
        var pages = ((PonderScenes) ui).sdbf$getScenes();
        for (int i = 0; i < pages.size(); i++) {
            if (guide(pages.get(i)) != n) continue;
            // A direct handbook / Home request should start on this guide, even on a shared item.
            if (i > 0) Collections.rotate(pages.subList(0, i + 1), 1);
            ScreenOpener.open(ui);
            return;
        }
    }

    /** Ponder pauses the integrated server and also ticks adjacent pages during transitions. */
    public static void rendered(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof PonderUI ui) || Minecraft.getInstance().screen != ui) return;
        PonderScene active = ui.getActiveScene();
        if (!active.isFinished()) return;
        int n = guide(active);
        if (n >= 0 && AutoClient.unread(n)) AutoClient.sceneRead(n);
    }

    public static void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        for (Scene scene : new Storyboards().scenes) {
            var item = new ResourceLocation(scene.item);
            if (ForgeRegistries.ITEMS.containsKey(item))
                helper.forComponents(item).addStoryBoard(scene.id, (s, u) -> play(scene, s, u));
        }
    }

    private static ItemStack stack(String id) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }
    private static Selection area(SceneBuildingUtil u, int[] v) {
        return v.length == 3 ? u.select().position(new BlockPos(v[0],v[1],v[2]))
            : u.select().fromTo(v[0],v[1],v[2],v[3],v[4],v[5]);
    }
    private static void play(Scene scene, SceneBuilder s, SceneBuildingUtil u) {
        s.title(scene.id, scene.title);
        s.configureBasePlate(0, 0, scene.size);
        s.scaleSceneView(scene.scale);
        s.showBasePlate();
        s.idle(12);
        for (Shot shot : scene.shots) {
            var at = new BlockPos(shot.at[0], shot.at[1], shot.at[2]);
            var point = u.vector().topOf(at);
            if (shot.turn != 0) { s.rotateCameraY(shot.turn); s.idle(24); }
            if (shot.hide != null) { s.world().hideSection(area(u, shot.hide), Direction.UP); s.idle(15); }
            for (int[] v : shot.show) {
                var region = area(u,v);
                if (shot.fall) {
                    var piece = s.world().showIndependentSection(region, Direction.DOWN);
                    s.idle(16);
                    s.world().moveSection(piece, new Vec3(0, -2, 0), 9);
                    s.idle(10);
                } else s.world().showSection(region, Direction.DOWN);
            }
            if (shot.show.length != 0) s.idle(14);
            if ("stand".equals(shot.mob)) {
                s.world().createEntity(level -> {
                    var stand = BladeStandEntity.createInstanceFromPos(level, at.above(), Direction.UP,
                        stack("slashblade:bladestand_1").getItem());
                    stand.setItem(stack("slashblade:slashblade"), false);
                    return stand;
                });
            } else if (shot.mob != null) {
                var type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(shot.mob));
                if (type != null) s.world().createEntity(level -> {
                    var mob = Objects.requireNonNull(type.create(level));
                    mob.setPos(point.x, point.y, point.z);
                    return mob;
                });
            }
            if (shot.icon != null) {
                var tip = s.overlay().showControls(point, Pointing.DOWN, 54);
                if (shot.click.contains("sneak")) tip.whileSneaking();
                if (shot.click.contains("right")) tip.rightClick();
                if (shot.click.contains("left")) tip.leftClick();
                if (!shot.icon.isEmpty()) tip.withItem(stack(shot.icon));
            }
            if (shot.drop != null)
                s.world().createItemEntity(point.add(0,.25,0), Vec3.ZERO, stack(shot.drop));
            if (shot.replace != null) {
                var block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(shot.replace));
                if (block != null && block != Blocks.AIR) s.world().setBlock(at, block.defaultBlockState(), true);
            }
            if (shot.success) s.effects().indicateSuccess(at);
            s.overlay().showOutline(shot.success ? PonderPalette.GREEN : PonderPalette.BLUE,
                "lesson", u.select().position(at), 55);
            s.overlay().showText(shot.ticks).pointAt(u.vector().centerOf(at)).placeNearTarget()
                .attachKeyFrame().text(shot.text);
            s.idle(shot.ticks + 5);
        }
        s.markAsFinished();
    }
}
