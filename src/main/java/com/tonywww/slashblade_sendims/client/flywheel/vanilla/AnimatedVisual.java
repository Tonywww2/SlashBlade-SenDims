package com.tonywww.slashblade_sendims.client.flywheel.vanilla;

import com.google.common.collect.MapMaker;
import com.tonywww.slashblade_sendims.client.flywheel.vanilla.VanillaVisuals.Kind;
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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.level.block.entity.EnchantmentTableBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

final class AnimatedVisual extends AbstractBlockEntityVisual<BlockEntity> implements SimpleDynamicVisual {
    private static final ConcurrentMap<BlockEntity, AnimatedVisual> VISUALS =
            new MapMaker().weakKeys().weakValues().makeMap();
    private static final SimpleBlockEntityVisualizer<BlockEntity> OWNER =
            new SimpleBlockEntityVisualizer<>(AnimatedVisual::new, entity -> false);
    private static final String[] TYPES = {
            "minecraft:enchanting_table", "minecraft:lectern", "minecraft:banner", "minecraft:conduit",
            "easymagic:enchanting_table", "quark:matrix_enchanting", "biomemakeover:altar", "biomemakeover:tapestry"
    };

    static void register(boolean enabled) {
        for (var name : TYPES) {
            var type = BuiltInRegistries.BLOCK_ENTITY_TYPE.get(ResourceLocation.parse(name));
            if (type == null) continue;
            var current = VisualizerRegistry.getVisualizer(type);
            if (enabled && current == null) VisualizerRegistry.setVisualizer(type, OWNER);
            if (!enabled && current == OWNER) VisualizerRegistry.setVisualizer(type, null);
        }
    }

    private volatile VanillaParts requested;
    private volatile int light;
    private volatile boolean drawing, relight = true;
    private VanillaParts bound;
    private TransformedInstance[] instances;
    private Model[] meshes;
    private final Matrix4f base = new Matrix4f();
    private final Quaternionf rotation = new Quaternionf();
    private BookMotion.Frame book;
    private int visible, shownLight;
    private float lastTime = Float.NaN;
    private int lastWind = -1;
    private float eyeYaw, eyePitch;
    private boolean eyeOpen;

    private AnimatedVisual(VisualizationContext context, BlockEntity entity, float partialTick) {
        super(context, entity, partialTick);
        VISUALS.put(entity, this);
    }

    static boolean prepare(BlockEntity entity, Kind kind, int light) {
        var visual = VISUALS.get(entity);
        if (visual == null || VisualizerRegistry.getVisualizer(entity.getType()) != OWNER) return false;
        if (kind == Kind.BOOK && !(entity instanceof EnchantmentTableBlockEntity || entity instanceof BookMotion)) return false;
        if (kind == Kind.CONDUIT && !(entity instanceof ConduitBlockEntity)) return false;
        var target = visual.requested;
        var state = entity.getBlockState();
        if (visual.light != light) visual.light = light;
        if (target == null || target.state() != state || target.kind() != kind) {
            if (target == null && kind == Kind.LECTERN && state.hasProperty(LecternBlock.HAS_BOOK)
                    && !state.getValue(LecternBlock.HAS_BOOK)) return false;
            visual.requested = VanillaParts.prepare(kind, state);
        }
        return visual.drawing;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var target = requested;
        if (target == null || blockEntity.isRemoved() || blockEntity.getBlockState() != target.state()
                || VisualizerRegistry.getVisualizer(blockEntity.getType()) != OWNER
                || !pos.closerToCenterThan(context.camera().getPosition(), 64)) {
            if (drawing) {
                trim(0);
                drawing = false;
            }
            return;
        }

        if (relight || !drawing) {
            relight = false;
            light = computePackedLight();
        }
        int packed = light;
        boolean dirty = !drawing || bound != target || shownLight != packed;
        if (bound != target) {
            int slots = target.kind() == Kind.CONDUIT ? 4 : target.models().length;
            if (instances == null || instances.length != slots) {
                release();
                instances = new TransformedInstance[slots];
                meshes = new Model[slots];
            }
            bound = target;
        }
        shownLight = packed;
        switch (target.kind()) {
            case BOOK -> animateBook(context.partialTick(), dirty);
            case LECTERN -> {
                if (dirty) {
                    float yaw = target.state().getValue(LecternBlock.FACING).getClockWise().toYRot();
                    center(1.0625F).rotateY(-yaw * Mth.DEG_TO_RAD).rotateZ(67.5F * Mth.DEG_TO_RAD)
                            .translate(0, -0.125F, 0);
                    show(0, 0);
                }
            }
            case BANNER, TAPESTRY -> banner(context.partialTick(), dirty);
            case CONDUIT -> conduit((ConduitBlockEntity) blockEntity, context, dirty);
        }
        drawing = true;
    }

    private Matrix4f center(float height) {
        return base.translation(visualPos.getX(), visualPos.getY(), visualPos.getZ()).translate(0.5F, height, 0.5F);
    }

    private void animateBook(float tick, boolean dirty) {
        if (book == null) book = new BookMotion.Frame();
        if (blockEntity instanceof EnchantmentTableBlockEntity table) {
            book.sample(tick, table.time, table.oRot, table.rot, table.oFlip, table.flip, table.oOpen, table.open);
        } else {
            ((BookMotion) blockEntity).sdbf$bookMotion(book, tick);
        }
        if (!dirty && lastTime == book.time) return;
        lastTime = book.time;
        center(0.75F).translate(0, 0.1F + Mth.sin(book.time * 0.1F) * 0.01F, 0)
                .rotateY(-book.yaw).rotateZ(80 * Mth.DEG_TO_RAD);
        show(0, 0);
        show(1, 1).translate(0, 0, -1 / 16F).rotateY(Mth.PI + book.open);
        show(2, 2).translate(0, 0, 1 / 16F).rotateY(-book.open);
        base.translate(book.offset, 0, 0);
        show(3, 3).rotateY(book.open);
        show(4, 4).rotateY(-book.open);
        show(5, 5).rotateY(book.first);
        show(6, 6).rotateY(book.second);
    }

    private void banner(float tick, boolean dirty) {
        boolean tapestry = bound.kind() == Kind.TAPESTRY;
        if (dirty) {
            var state = bound.state();
            if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                float yaw = state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
                center(-0.16666667F).rotateY(-yaw * Mth.DEG_TO_RAD).translate(0, -0.3125F, -0.4375F);
            } else {
                int steps = state.getValue(BlockStateProperties.ROTATION_16);
                float yaw = tapestry ? steps * 22.5F : RotationSegment.convertToDegrees(steps);
                center(0.5F).rotateY(-yaw * Mth.DEG_TO_RAD);
            }
            float scale = tapestry ? 0.66F : 0.6666667F;
            base.scale(scale, -scale, -scale);
            show(0, 0);
        }
        if (tapestry) {
            long phase = pos.getX() * 7L + pos.getY() * 9L + pos.getZ() * 13L + level.getGameTime();
            float time = (Math.floorMod(phase, 100L) + tick) / 100;
            if (dirty || lastTime != time) {
                lastTime = time;
                show(1, 1).translate(0, -2, 0).rotateX((-0.0125F + 0.01F * Mth.cos(Mth.TWO_PI * time)) * Mth.PI);
            }
        }
    }

    private void conduit(ConduitBlockEntity tile, DynamicVisual.Context context, boolean dirty) {
        if (!tile.isActive()) {
            float yaw = tile.getActiveRotation(0);
            if (dirty || visible != 1 || yaw != lastTime) {
                trim(1);
                lastWind = -1;
                lastTime = yaw;
                center(0.5F).rotateY(yaw * Mth.DEG_TO_RAD);
                show(0, 0);
            }
            return;
        }

        float tick = context.partialTick();
        float time = tile.tickCount + tick;
        float pulse = Mth.sin(time * 0.1F) / 2 + 0.5F;
        float height = 0.3F + (pulse * pulse + pulse) * 0.2F;
        // Restore slots in order after leaving the view distance. A hidden cage must be made visible
        // before the two wind layers extend the visible range.
        boolean moving = dirty || visible != 4 || time != lastTime;
        if (moving) {
            lastTime = time;
            center(height);
            float axis = 0.4082483F;
            show(0, 1).rotate(rotation.rotationAxis(tile.getActiveRotation(tick), axis, 2 * axis, axis));
        }
        int wind = tile.tickCount / 66 % 3;
        if (dirty || lastWind != wind) {
            lastWind = wind;
            int texture = wind == 1 ? 3 : 2;
            center(0.5F);
            if (wind == 1) base.rotateX(Mth.HALF_PI);
            if (wind == 2) base.rotateZ(Mth.HALF_PI);
            show(1, texture);
            center(0.5F).scale(0.875F).rotate(rotation.rotationXYZ(Mth.PI, 0, Mth.PI));
            show(2, texture);
        }
        var camera = context.camera();
        if (moving || eyeOpen != tile.isHunting() || eyeYaw != camera.getYRot() || eyePitch != camera.getXRot()) {
            eyeOpen = tile.isHunting();
            eyeYaw = camera.getYRot();
            eyePitch = camera.getXRot();
            center(height);
            show(3, eyeOpen ? 5 : 4).scale(0.5F).rotate(rotation.rotationYXZ(
                    -eyeYaw * Mth.DEG_TO_RAD, eyePitch * Mth.DEG_TO_RAD, Mth.PI)).scale(1.3333334F);
        }
    }

    // All writes are in the frame plan. Flywheel consumes changed transforms after the plan completes.
    private Matrix4f show(int slot, int index) {
        var mesh = bound.models()[index];
        var part = instances[slot];
        if (meshes[slot] != mesh) {
            var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, mesh);
            if (part == null) instances[slot] = part = instancer.createInstance();
            else instancer.stealInstance(part);
            meshes[slot] = mesh;
        }
        if (slot >= visible) {
            part.setVisible(true);
            visible = slot + 1;
        }
        part.overlay(OverlayTexture.NO_OVERLAY).light(shownLight).setChanged();
        return part.pose.set(base);
    }

    private void trim(int count) {
        while (visible > count) instances[--visible].setVisible(false);
    }

    @Override public void updateLight(float partialTick) { relight = true; }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (int i = 0; i < visible; ++i) consumer.accept(instances[i]);
    }

    private void release() {
        if (instances != null) for (var part : instances) if (part != null) part.delete();
        visible = 0;
    }

    @Override
    protected void _delete() {
        VISUALS.remove(blockEntity, this);
        release();
    }
}
