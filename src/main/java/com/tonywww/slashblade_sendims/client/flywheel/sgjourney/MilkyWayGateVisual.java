package com.tonywww.slashblade_sendims.client.flywheel.sgjourney;

import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import com.tonywww.slashblade_sendims.client.flywheel.sgjourney.MilkyWayGateParts.Look;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.LightTexture;
import net.povstalec.sgjourney.common.block_entities.stargate.MilkyWayStargateEntity;
import net.povstalec.sgjourney.common.blocks.stargate.AbstractStargateBaseBlock;
import net.povstalec.sgjourney.common.init.BlockEntityInit;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Ring, dial, symbols and chevrons of a Milky Way gate. Instances are replaced when the gate's look changes, which
 * is checked once per tick, and only the turning dial writes anything per frame.
 */
public final class MilkyWayGateVisual extends RangedVisual<MilkyWayStargateEntity> implements SimpleDynamicVisual {
    private static final MilkyWayGateParts PARTS = MilkyWayGateParts.INSTANCE;

    private final List<TransformedInstance> all = new ArrayList<>();
    /** Dial and symbols. */
    private final List<TransformedInstance> turning = new ArrayList<>();
    /** Everything but the glowing parts. */
    private final List<TransformedInstance> lit = new ArrayList<>();
    private final Matrix4f frame = new Matrix4f();
    private Look look;
    private float angle;
    private long checked;
    /** Light updates run beside {@link #beginFrame}, so they only leave a note for it. */
    private volatile boolean relight;

    private MilkyWayGateVisual(VisualizationContext context, MilkyWayStargateEntity gate, float partialTick) {
        super(context, gate, partialTick);
        checked = level.getGameTime();
        look = PARTS.look(gate);
        angle = gate.getRotationDegrees(partialTick);
        build();
    }

    public static void register(boolean enabled) {
        var type = BlockEntityInit.MILKY_WAY_STARGATE.get();
        if (!enabled) {
            VisualizerRegistry.setVisualizer(type, null);
            return;
        }
        // The renderer still draws wormhole, iris and cover blocks. MilkyWayGateMixin takes the rest out of it.
        SimpleBlockEntityVisualizer.builder(type).factory(MilkyWayGateVisual::new).neverSkipVanillaRender().apply();
    }

    @Override
    protected int viewDistance() {
        return 128;
    }

    @Override
    protected void rangeChanged() {
        for (var instance : all) instance.setVisible(near);
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        if (!near) return;
        if (relight) {
            relight = false;
            int light = computePackedLight();
            for (var instance : lit) instance.light(light).setChanged();
        }
        float now = blockEntity.getRotationDegrees(context.partialTick());
        boolean turned = now != angle;
        angle = now;
        if (checked != level.getGameTime()) {
            checked = level.getGameTime();
            var current = PARTS.look(blockEntity);
            if (!current.equals(look)) {
                look = current;
                build();
                return;
            }
        }
        if (turned) {
            var pose = dialPose();
            for (var instance : turning) instance.setTransform(pose).setChanged();
        }
    }

    private void build() {
        clear();
        var center = blockEntity.getRelativeCenter();
        frame.translation((float) (visualPos.getX() + center.x), (float) (visualPos.getY() + center.y - (look.sunk() ? 0.25 : 0)),
                (float) (visualPos.getZ() + center.z));
        frame.rotate(Axis.YP.rotationDegrees(-blockState.getValue(AbstractStargateBaseBlock.FACING).toYRot()));
        switch (blockState.getValue(AbstractStargateBaseBlock.ORIENTATION)) {
            case UPWARD -> frame.rotate(Axis.XP.rotationDegrees(-90));
            case DOWNWARD -> frame.rotate(Axis.XP.rotationDegrees(90));
            default -> {}
        }

        add(PARTS.ring(look.texture()), 0, frame, false);
        var dial = dialPose();
        turning.add(add(PARTS.dial(look.texture()), 0, dial, false));
        for (var symbols : look.symbols()) {
            var instance = add(PARTS.symbols(symbols), 1, dial, symbols.glows());
            instance.colorArgb(symbols.argb());
            turning.add(instance);
        }
        for (var chevron : look.chevrons()) {
            var pose = new Matrix4f(frame).rotate(Axis.ZP.rotationDegrees(-40 * chevron.slot())).translate(0, 3.34375F, 0);
            add(PARTS.chevron(chevron.shape()), 0, pose, false);
            if (chevron.glow() != null) add(PARTS.chevron(chevron.glow()), 1, pose, true);
        }
    }

    private Matrix4f dialPose() {
        return new Matrix4f(frame).rotate(Axis.ZP.rotationDegrees(angle));
    }

    private TransformedInstance add(Model model, int order, Matrix4fc pose, boolean glows) {
        var instance = instancerProvider().instancer(InstanceTypes.TRANSFORMED, model, order).createInstance();
        instance.setTransform(pose).light(glows ? LightTexture.FULL_BRIGHT : computePackedLight()).setChanged();
        instance.setVisible(near);
        all.add(instance);
        if (!glows) lit.add(instance);
        return instance;
    }

    private void clear() {
        for (var instance : all) instance.delete();
        all.clear();
        turning.clear();
        lit.clear();
    }

    @Override
    public void updateLight(float partialTick) {
        relight = true;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        all.forEach(consumer);
    }

    @Override
    protected void _delete() {
        clear();
    }
}
