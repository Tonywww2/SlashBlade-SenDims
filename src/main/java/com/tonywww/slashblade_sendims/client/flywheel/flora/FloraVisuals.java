package com.tonywww.slashblade_sendims.client.flywheel.flora;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import org.joml.Quaternionf;
import vazkii.botania.api.block.PetalApothecary;
import vazkii.botania.client.core.handler.ClientTickHandler;
import vazkii.botania.common.block.block_entity.BotaniaBlockEntities;
import vazkii.botania.common.block.block_entity.BreweryBlockEntity;
import vazkii.botania.common.block.block_entity.PetalApothecaryBlockEntity;
import vazkii.botania.common.block.block_entity.RunicAltarBlockEntity;
import vazkii.botania.common.block.block_entity.corporea.CorporeaIndexBlockEntity;
import vazkii.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

import static vazkii.botania.common.helper.VecHelper.toRadians;

/** Flywheel finishes drawing before Botania's BER. The BER publishes meshes for the next frame only. */
public final class FloraVisuals extends AbstractBlockEntityVisual<BlockEntity> implements SimpleDynamicVisual {
    private static final ConcurrentMap<BlockEntity, FloraVisuals> LIVE =
            new MapMaker().weakKeys().weakValues().makeMap();
    private static final SimpleBlockEntityVisualizer<BlockEntity> VISUALIZER =
            new SimpleBlockEntityVisualizer<>(FloraVisuals::new, be -> false);
    private static final float AXIS = (float) Math.sin(Math.toRadians(45));
    private static final Quaternionf TILT = new Quaternionf().rotateAxis(toRadians(60), AXIS, 0, AXIS);

    private final Quaternionf rotation = new Quaternionf();
    private final TransformedInstance[] parts;
    private volatile FloraModels requested;
    private volatile boolean drawing;
    private volatile boolean relight = true;
    private FloraModels bound;
    private float lastTime = Float.NaN;
    private float lastX, lastY;
    private int light;

    public static void register(boolean enabled) {
        set(BotaniaBlockEntities.CORPOREA_INDEX, enabled);
        set(BotaniaBlockEntities.BREWERY, enabled);
        set(BotaniaBlockEntities.SPREADER, enabled);
        set(BotaniaBlockEntities.RUNE_ALTAR, enabled);
        if (ModList.get().isLoaded("vanillin")) set(BotaniaBlockEntities.ALTAR, enabled);
    }

    private static void set(BlockEntityType<?> type, boolean enabled) {
        var current = VisualizerRegistry.getVisualizer(type);
        if (enabled && current == null) VisualizerRegistry.setVisualizer(type, VISUALIZER);
        else if (!enabled && current == VISUALIZER) VisualizerRegistry.setVisualizer(type, null);
    }

    private FloraVisuals(VisualizationContext context, BlockEntity be, float partialTick) {
        super(context, be, partialTick);
        int size = be instanceof RunicAltarBlockEntity ? 30 : be instanceof CorporeaIndexBlockEntity ? 3
                : be instanceof BreweryBlockEntity brewery ? brewery.inventorySize()
                : be instanceof PetalApothecaryBlockEntity altar ? altar.inventorySize() : 1;
        parts = new TransformedInstance[size];
        LIVE.put(be, this);
    }

    private static FloraVisuals find(BlockEntity be, int overlay) {
        if (be == null || overlay != OverlayTexture.NO_OVERLAY || !RenderSystem.isOnRenderThread()
                || be.isRemoved() || be.getLevel() != Minecraft.getInstance().level) return null;
        return LIVE.get(be);
    }

    public static boolean index(CorporeaIndexBlockEntity be, int overlay, ModelPart ring, ModelPart cube) {
        var v = find(be, overlay);
        if (v == null) return false;
        if (v.requested == null || v.requested.key() != ring) v.requested = FloraModels.index(ring, cube);
        return v.drawing;
    }

    public static boolean brewery(BreweryBlockEntity be, int overlay, ModelPart pole, ModelPart top,
                                   ModelPart bottom, ModelPart plate) {
        var v = find(be, overlay);
        if (v == null) return false;
        if (v.requested == null || v.requested.key() != pole)
            v.requested = FloraModels.brewery(pole, top, bottom, plate, v.parts.length);
        return v.drawing;
    }

    public static boolean cubes(RunicAltarBlockEntity be, int overlay, ModelPart cube) {
        var v = find(be, overlay);
        if (v == null) return false;
        if (v.requested == null || v.requested.key() != cube) v.requested = FloraModels.cubes(cube);
        return v.drawing;
    }

    public static boolean core(ManaSpreaderBlockEntity be, int overlay, BlockState state, BakedModel core) {
        var v = find(be, overlay);
        if (v == null) return false;
        if (v.requested == null || v.requested.key() != core || v.requested.state() != state)
            v.requested = FloraModels.core(state, core);
        return v.drawing;
    }

    public static boolean petals(PetalApothecaryBlockEntity be, int overlay) {
        var v = find(be, overlay);
        if (v == null) return false;
        if (v.requested == null || !v.requested.matches(be)) v.requested = FloraModels.petals(be);
        return v.drawing;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var next = requested;
        if (next == null || next.models() == null || blockEntity.isRemoved()
                || !pos.closerToCenterThan(context.camera().getPosition(), 64)
                || next.state() != null && next.state() != blockEntity.getBlockState()
                || blockEntity instanceof PetalApothecaryBlockEntity pot
                && (pot.getFluid() != PetalApothecary.State.WATER || !next.matches(pot))) {
            if (drawing) {
                for (var part : parts) if (part != null) part.setVisible(false);
                drawing = false;
            }
            return;
        }

        float delta = context.partialTick();
        float time = ClientTickHandler.ticksInGame + (blockEntity instanceof RunicAltarBlockEntity
                ? ClientTickHandler.partialTicks : delta);
        float x = 0, y = 0;
        if (blockEntity instanceof CorporeaIndexBlockEntity index) {
            x = index.ticksWithCloseby + (index.hasCloseby ? delta : 0);
        } else if (blockEntity instanceof ManaSpreaderBlockEntity spreader) {
            x = spreader.rotationX;
            y = spreader.rotationY;
        }
        boolean bind = !drawing || bound != next;
        if (!bind && !relight && time == lastTime && lastX == x && lastY == y) return;
        if (bind || relight) {
            relight = false;
            light = blockEntity instanceof RunicAltarBlockEntity ? LightTexture.FULL_BRIGHT : computePackedLight();
            if (bind) bind(next);
            for (int i = 0; i < next.models().length; i++) parts[i].light(light);
        }
        if (blockEntity instanceof CorporeaIndexBlockEntity) {
            float angle = toRadians(time * 2);
            float rise = (float) ((Math.cos(x / 10F) * 0.5 + 0.5) * 0.25);
            parts[0].pose.translation(visualPos.getX() + .5F, visualPos.getY() + .5F + rise / 2,
                    visualPos.getZ() + .5F).rotateY(angle).rotate(TILT);
            for (int i = 1; i < 3; i++) parts[i].pose.set(parts[i - 1].pose).scale(.875F).rotate(TILT).rotateY(angle);
        } else if (blockEntity instanceof BreweryBlockEntity) {
            float height = (float) Math.sin(time / 40D) * .1F + .05F;
            float angle = time / 16F;
            float step = (float) (2 * Math.PI) / (parts.length - 1);
            for (int i = 0; i < parts.length; i++) {
                var pose = parts[i].pose.translation(visualPos.getX() + .5F, visualPos.getY() + 1.5F,
                        visualPos.getZ() + .5F).scale(1, -1, -1).translate(0, height, 0);
                if (i == 0) pose.rotateY(toRadians(-angle * 25));
                else {
                    pose.translate(0, (float) Math.sin(time / 20D + (i - 1) * 40F) * .2F - .2F, 0).rotateY(angle);
                    angle += step;
                }
            }
        } else if (blockEntity instanceof ManaSpreaderBlockEntity) {
            parts[0].pose.translation(visualPos.getX() + .5F, visualPos.getY() + .5F, visualPos.getZ() + .5F)
                    .rotateY(toRadians(x + 90)).rotateX(toRadians(y)).rotateY(toRadians(time % 360F))
                    .translate(-.5F, -.5F + (float) Math.sin(time / 20D) * .05F, -.5F);
        } else if (blockEntity instanceof RunicAltarBlockEntity) {
            for (int j = 0; j < 15; j++) orbit(time - 1.3D * j, j, 2, true);
        } else {
            orbit(time * .5D, 0, next.models().length, false);
        }
        for (int i = 0; i < next.models().length; i++) parts[i].setChanged();
        lastTime = time;
        lastX = x;
        lastY = y;
        drawing = true;
    }

    private void bind(FloraModels target) {
        Model[] models = target.models();
        for (int i = 0; i < parts.length; i++) {
            if (i >= models.length) {
                if (parts[i] != null) parts[i].setVisible(false);
                continue;
            }
            if (parts[i] == null || bound == null || bound.models().length <= i || bound.models()[i] != models[i]) {
                var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, models[i]);
                if (parts[i] == null) parts[i] = instancer.createInstance();
                else instancer.stealInstance(parts[i]);
            }
            parts[i].setVisible(true);
        }
        bound = target;
    }

    // Both altars truncate the orbital angle to whole degrees before applying the tilted local spin.
    private void orbit(double time, int trail, int count, boolean rune) {
        float speed = rune ? .2F : .25F;
        float radius = rune ? .35F : 1.2F;
        float wobble = rune ? .05F : .1F;
        float rx = (float) (radius + wobble * Math.sin(time / 6));
        float rz = (float) (radius + wobble * Math.cos(time / 6));
        float ax = (float) Math.sin(time * speed) / 2;
        float ay = (float) Math.max(.6F, Math.sin(time * .1F) / 2 + .5);
        float az = (float) Math.cos(time * speed) / 2;
        for (int i = 0; i < count; i++) {
            float angle = toRadians((int) (time / speed % 360 + (360F / count) * i));
            float x = (float) (rx * Math.cos(angle));
            float z = (float) (rz * Math.sin(angle));
            float y = (float) Math.cos((time + 50 * i) / 5) / 10;
            var part = parts[trail * count + i];
            var pose = part.pose.translation(visualPos.getX() + .5F, visualPos.getY(), visualPos.getZ() + .5F);
            rotation.identity().rotateAxis(angle, ax, ay, az);
            if (rune) {
                pose.translate(-.025F, 1.35F, -.025F).translate(x, y, z).rotate(rotation);
                part.color(1F, 1F, 1F, trail == 0 ? 1F : (15 - trail) / 15F * .4F);
            } else {
                pose.translate(-.05F, .87F, 0).scale(.125F).translate(x, y, z)
                        .translate(.0625F, .0625F, .0625F).rotate(rotation).translate(-.0625F, -.0625F, -.0625F);
            }
        }
    }

    @Override public void updateLight(float partialTick) { relight = true; }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (drawing) for (int i = 0; i < bound.models().length; i++) consumer.accept(parts[i]);
    }

    @Override
    protected void _delete() {
        LIVE.remove(blockEntity, this);
        drawing = false;
        for (var part : parts) if (part != null) part.delete();
    }
}
