package com.tonywww.slashblade_sendims.client.flywheel.rotors;

import com.google.common.collect.MapMaker;
import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorVisuals.Kind;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.Util;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

final class RotorVisual extends AbstractBlockEntityVisual<BlockEntity> implements SimpleDynamicVisual {
    private static final ConcurrentMap<BlockEntity, RotorVisual> LIVE =
            new MapMaker().weakKeys().weakValues().makeMap();
    private static final SimpleBlockEntityVisualizer<BlockEntity> OWNER =
            new SimpleBlockEntityVisualizer<>(RotorVisual::new, entity -> false);
    private static final Quaternionf TILT = new Quaternionf().setAngleAxis(1.0471976F, 0.70710677F, 0, 0.70710677F);
    private volatile RotorModels requested;
    private volatile boolean drawing, relight = true;
    private volatile float speed, scale = -1;
    private volatile int light;
    private RotorModels bound;
    private TransformedInstance[] parts;
    private int shownLight, count;
    private float previous, previousScale;
    private final Matrix4f base = new Matrix4f();

    static void register(boolean enabled) {
        for (var kind : Kind.values()) {
            var type = BuiltInRegistries.BLOCK_ENTITY_TYPE.get(ResourceLocation.parse(kind.id));
            if (type == null) continue;
            var owner = VisualizerRegistry.getVisualizer(type);
            if (enabled && owner == null) VisualizerRegistry.setVisualizer(type, OWNER);
            if (!enabled && owner == OWNER) VisualizerRegistry.setVisualizer(type, null);
        }
    }

    private RotorVisual(VisualizationContext context, BlockEntity entity, float tick) {
        super(context, entity, tick);
        LIVE.put(entity, this);
    }

    static boolean prepare(BlockEntity entity, Kind kind, int light, float angle) {
        var visual = LIVE.get(entity);
        if (visual == null || VisualizerRegistry.getVisualizer(entity.getType()) != OWNER) return false;
        if (kind != Kind.FUSION && !(entity instanceof RotorMotion)) return false;
        boolean nuclear = kind == Kind.TURBINE || kind == Kind.FUSION;
        var data = nuclear ? entity.getModelData() : ModelData.EMPTY;
        if (data != ModelData.EMPTY && data.getProperties().isEmpty()) data = ModelData.EMPTY;
        var state = entity.getBlockState();
        var model = visual.requested;
        if (model == null || model.state() != state || model.data() != data || model.kind() != kind) {
            visual.requested = RotorModels.get(kind, state, data);
        }
        if (kind == Kind.TURBINE) {
            // These methods walk the multiblock and update controller caches. Never call them on a frame worker.
            var rotor = (RotorMotion) entity;
            visual.speed = rotor.sdbf$rotorMotion(0);
            visual.scale = rotor.sdbf$bladeScale();
        } else if (kind == Kind.FUSION) {
            visual.speed = angle;
        }
        int packed = nuclear ? 15728640 : light;
        if (visual.light != packed) visual.light = packed;
        return visual.drawing;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var target = requested;
        if (target == null || blockEntity.isRemoved() || blockEntity.getBlockState() != target.state()
                || VisualizerRegistry.getVisualizer(blockEntity.getType()) != OWNER
                || !pos.closerToCenterThan(context.camera().getPosition(), 64)) {
            setCount(0);
            drawing = false;
            return;
        }
        var kind = target.kind();
        if (kind != Kind.TURBINE && kind != Kind.FUSION && (relight || !drawing)) {
            relight = false;
            light = computePackedLight();
        }
        float value = switch (kind) {
            case FUSION -> speed;
            case TURBINE -> (float) (Util.getMillis() * (double) speed % 360D);
            default -> ((RotorMotion) blockEntity).sdbf$rotorMotion(context.partialTick());
        };
        float length = scale;
        int packed = light;
        if (drawing && bound == target && previous == value && previousScale == length && shownLight == packed) return;
        if (bound != target) {
            release();
            bound = target;
            parts = new TransformedInstance[kind == Kind.GRAVITY ? 5 : target.parts().length];
            for (int i = 0; i < parts.length; i++) {
                var model = target.parts()[kind == Kind.GRAVITY && i > 0 ? 1 : i];
                parts[i] = instancerProvider().instancer(InstanceTypes.TRANSFORMED, model).createInstance();
                parts[i].overlay(OverlayTexture.NO_OVERLAY);
            }
            count = parts.length;
        }
        previous = value;
        previousScale = length;
        shownLight = packed;
        setCount(kind == Kind.TURBINE && length < 0 ? 1 : parts.length);
        base.translation(visualPos.getX(), visualPos.getY(), visualPos.getZ());
        if (kind == Kind.GRAVITY || kind == Kind.OXYGEN) mount();
        switch (kind) {
            case GLOBE, OXYGEN -> parts[0].pose.set(base).translate(.5F, 0, .5F)
                    .rotateY(-value * Mth.DEG_TO_RAD).translate(-.5F, 0, -.5F);
            case GRAVITY -> gravity(value);
            case DOOR -> door(value);
            case FUSION -> parts[0].pose.set(base).translate(.5F, 0, .5F).rotateY(-value * Mth.DEG_TO_RAD)
                    .scale(1.4F, 1.25F, 1.4F).translate(-.5F, .135F, -.5F);
            case TURBINE -> turbine(value, length);
        }
        for (int i = 0; i < count; i++) parts[i].light(packed).setChanged();
        drawing = true;
    }

    private void mount() {
        var face = bound.state().getValue(ATTACH_FACE);
        if (face == AttachFace.CEILING) base.translate(0, 1, 1).rotateX(Mth.PI);
        if (face != AttachFace.WALL) return;
        switch (bound.state().getValue(HORIZONTAL_FACING)) {
            case NORTH -> base.translate(0, 0, 1);
            case SOUTH -> base.translate(1, 0, 0).rotateY(Mth.PI);
            case WEST -> base.translate(1, 0, 1).rotateY(Mth.HALF_PI);
            case EAST -> base.rotateY(270 * Mth.DEG_TO_RAD);
            default -> { }
        }
        base.rotateX(-Mth.HALF_PI);
    }

    private void gravity(float animation) {
        float a = animation * Mth.DEG_TO_RAD;
        float b = animation / 1.2F * Mth.DEG_TO_RAD;
        parts[0].pose.set(base).translate(.5F, .7F, .5F).rotateX(a).rotateY(a).rotateZ(a)
                .rotateY(b).rotate(TILT).rotate(TILT).rotateY(b).rotate(TILT).rotateY(b).translate(-.5F, -.7F, -.5F);
        for (int i = 0; i < 4; i++) {
            parts[i + 1].pose.set(base).translate(.5F, 0, .5F).rotateY(i * Mth.HALF_PI)
                    .translate(-.5F, 0, -.5F).translate(.27F, .27F, .27F)
                    .rotateX(Mth.sin(animation / 50F + i) * 10 * Mth.DEG_TO_RAD).translate(-.27F, -.27F, -.27F);
        }
    }

    private void door(float distance) {
        var facing = bound.state().getValue(HORIZONTAL_FACING);
        base.translate(.5F, 1, .5F).rotateY(facing.toYRot() * Mth.DEG_TO_RAD).translate(-.5F, 0, -.5F)
                .translate(distance, 0, .0625F);
        if (facing.getAxis() == Direction.Axis.Z) base.translate(0, 0, bound.reinforced() ? .375F : .6875F);
        parts[0].pose.set(base);
        var second = parts[1].pose.set(base).translate(-2 * distance, 0, 0);
        if (bound.flipped()) second.translate(-1.25F, 0, 0);
        else second.translate(.5F, 0, .5F).rotateY(Mth.PI).translate(-.5F, 0, -.5F).translate(0, 0, .8125F);
    }

    private void turbine(float degrees, float length) {
        var axis = bound.state().getValue(FACING).getAxis();
        base.translate(.5F, .5F, .5F);
        for (int i = 0; i < count; i++) {
            var pose = parts[i].pose.set(base);
            float angle = -(degrees + (i == 2 ? 90 : 0)) * Mth.DEG_TO_RAD;
            switch (axis) {
                case X -> pose.rotateX(angle);
                case Y -> pose.rotateY(angle);
                case Z -> pose.rotateZ(angle);
            }
            if (i != 0) {
                if (axis == Direction.Axis.Y) pose.scale(1, 1, length);
                else pose.scale(1, length, 1);
            }
            pose.translate(-.5F, -.5F, -.5F);
        }
    }

    private void setCount(int wanted) {
        while (count > wanted) parts[--count].setVisible(false);
        while (count < wanted) parts[count++].setVisible(true);
    }

    @Override public void updateLight(float partialTick) { relight = true; }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (int i = 0; i < count; i++) consumer.accept(parts[i]);
    }

    private void release() {
        if (parts != null) for (var part : parts) part.delete();
        count = 0;
    }

    @Override
    protected void _delete() {
        LIVE.remove(blockEntity, this);
        release();
    }
}
