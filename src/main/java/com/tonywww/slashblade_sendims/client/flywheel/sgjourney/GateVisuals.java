package com.tonywww.slashblade_sendims.client.flywheel.sgjourney;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.povstalec.sgjourney.client.resourcepack.stargate_variant.ClientStargateVariant;
import net.povstalec.sgjourney.common.block_entities.stargate.*;
import net.povstalec.sgjourney.common.blocks.stargate.AbstractStargateBlock;
import net.povstalec.sgjourney.common.blockstates.Orientation;
import net.povstalec.sgjourney.common.init.BlockEntityInit;
import org.joml.Matrix4f;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

/** The five non-Milky-Way gate types. Only SGJourney's model call is replaced, never the surrounding BER. */
public final class GateVisuals extends AbstractBlockEntityVisual<AbstractStargateEntity<?>> implements SimpleDynamicVisual {
    private static final ConcurrentMap<AbstractStargateEntity<?>, GateVisuals> ACTIVE =
            new MapMaker().weakKeys().weakValues().makeMap();
    private static final SimpleBlockEntityVisualizer<AbstractStargateEntity<?>> VISUALIZER =
            new SimpleBlockEntityVisualizer<>(GateVisuals::new, gate -> false);

    private final Matrix4f frame = new Matrix4f();
    private final Matrix4f dial = new Matrix4f();
    private volatile GateParts requested;
    private volatile int light;
    private volatile boolean drawing;
    private GateParts installed;
    private BlockState placed;
    private Piece[] pieces;
    private int lastMask, lastLight;
    private boolean lastConnected;
    private float lastRotation;

    public static void register(boolean enabled) {
        register(BlockEntityInit.UNIVERSE_STARGATE.get(), enabled);
        register(BlockEntityInit.CLASSIC_STARGATE.get(), enabled);
        register(BlockEntityInit.PEGASUS_STARGATE.get(), enabled);
        register(BlockEntityInit.ANDROMEDA_STARGATE.get(), enabled);
        register(BlockEntityInit.TOLLAN_STARGATE.get(), enabled);
    }

    private static void register(BlockEntityType<? extends AbstractStargateEntity<?>> type, boolean enabled) {
        var current = VisualizerRegistry.getVisualizer(type);
        if (enabled && current == null) VisualizerRegistry.setVisualizer(type, VISUALIZER);
        else if (!enabled && current == VISUALIZER) VisualizerRegistry.setVisualizer(type, null);
    }

    private GateVisuals(VisualizationContext context, AbstractStargateEntity<?> gate, float tick) {
        super(context, gate, tick);
        ACTIVE.put(gate, this);
    }

    /** Render thread. The first frame still belongs to SGJourney, including after a backend restart. */
    public static boolean replace(AbstractStargateEntity<?> gate, ClientStargateVariant<?> variant, float tick,
                                  PoseStack pose, MultiBufferSource buffers, int light) {
        var visual = ACTIVE.get(gate);
        if (visual == null || gate.getLevel() != Minecraft.getInstance().level || visual.level != gate.getLevel()) {
            return false;
        }
        var target = GateParts.get(variant);
        if (visual.light != light) visual.light = light;
        if (visual.requested != target) visual.requested = target;
        if (!visual.drawing) return false;
        GateParts.symbols(gate, variant, tick, pose, buffers, light);
        return true;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var target = requested;
        if (target == null || target.parts.isEmpty() || blockEntity.isRemoved()
                || !pos.closerToCenterThan(context.camera().getPosition(), 128)) {
            hide();
            return;
        }
        var state = blockEntity.getBlockState();
        if (!state.is(blockState.getBlock())) {
            hide();
            return;
        }
        if (installed != target) {
            release();
            pieces = new Piece[target.parts.size()];
            for (int i = 0; i < pieces.length; i++) pieces[i] = new Piece(target.parts.get(i));
            installed = target;
        }

        boolean moved = !drawing || placed != state;
        float rotation = blockEntity instanceof RotatingStargateEntity<?> rotating
                ? rotating.getRotationDegrees(context.partialTick()) : 0;
        boolean connected = blockEntity.isConnected();
        int mask = engagedMask(connected);
        int currentLight = light;
        boolean turned = moved || lastRotation != rotation;
        boolean relight = !drawing || lastLight != currentLight;
        boolean changed = moved || mask != lastMask || connected != lastConnected;
        if (!turned && !relight && !changed) return;

        if (moved) position(state);
        if (turned) dial.set(frame).rotateZ((float) Math.toRadians(rotation));
        for (var piece : pieces) {
            boolean transform = moved || (turned && piece.part.turns());
            if (transform || relight || (changed && piece.part.slot() >= 0)) {
                piece.update(transform, mask, connected, currentLight);
            }
        }
        placed = state;
        lastRotation = rotation;
        lastMask = mask;
        lastConnected = connected;
        lastLight = currentLight;
        drawing = true;
    }

    private int engagedMask(boolean connected) {
        if (blockEntity instanceof UniverseStargateEntity universe) {
            return connected || universe.getAddressBuffer().getLength() > 0 ? 1 : 0;
        }
        int mask = blockEntity.getAddress().hasPointOfOriginOrMaxLength() ? 1 : 0;
        int count = Math.min(8, blockEntity.chevronsRendered());
        for (int i = 1; i <= count; i++) mask |= 1 << AbstractStargateEntity.getChevron(blockEntity, i);
        return mask;
    }

    private void position(BlockState state) {
        var facing = state.getValue(AbstractStargateBlock.FACING);
        var orientation = state.getValue(AbstractStargateBlock.ORIENTATION);
        var center = blockEntity.getRelativeCenter();
        // Only Tollan offsets the horizontal gate along its facing. These five BERs do not use canSinkGate.
        double shift = blockEntity instanceof TollanStargateEntity && orientation != Orientation.REGULAR
                ? orientation.getIndex() * .5 : 0;
        frame.translation((float) (visualPos.getX() + center.x + shift * facing.getStepX()),
                        (float) (visualPos.getY() + center.y),
                        (float) (visualPos.getZ() + center.z + shift * facing.getStepZ()))
                .rotateY((float) Math.toRadians(-facing.toYRot()));
        if (orientation == Orientation.UPWARD) frame.rotateX((float) -Math.PI / 2);
        if (orientation == Orientation.DOWNWARD) frame.rotateX((float) Math.PI / 2);
    }

    private final class Piece {
        final GateParts.Part part;
        final TransformedInstance body;
        TransformedInstance glow;
        Model glowModel;
        boolean glowing;

        Piece(GateParts.Part part) {
            this.part = part;
            body = instancerProvider().instancer(InstanceTypes.TRANSFORMED, part.base(), 0).createInstance();
        }

        void update(boolean transform, int mask, boolean connected, int packedLight) {
            boolean on = part.slot() >= 0 && (mask & (1 << part.slot())) != 0;
            if (!drawing) body.setVisible(true);
            if (transform || (on != glowing && blockEntity instanceof ClassicStargateEntity)) {
                body.pose.set(part.turns() ? dial : frame);
                if (part.radius() != 0) {
                    float drop = on && blockEntity instanceof ClassicStargateEntity ? .25F : 0;
                    body.pose.rotateZ((float) Math.toRadians(-40 * part.slot())).translate(0, part.radius() - drop, 0);
                }
            }
            body.light(packedLight).setChanged();
            if (on) {
                var next = connected ? part.engaged() : part.encoded();
                if (next != glowModel) {
                    var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, next, 1);
                    if (glow == null) glow = instancer.createInstance();
                    else instancer.stealInstance(glow);
                    glowModel = next;
                }
                if (!glowing) glow.setVisible(true);
                glow.setTransform(body.pose).light(LightTexture.FULL_BRIGHT).setChanged();
            } else if (glowing) glow.setVisible(false);
            glowing = on;
        }

        void hide() {
            body.setVisible(false);
            if (glowing) glow.setVisible(false);
            glowing = false;
        }
    }

    @Override
    public void updateLight(float partialTick) {
        // This callback can run beside beginFrame. Only the frame writes instances and matrices.
        light = computePackedLight();
    }

    private void hide() {
        if (!drawing) return;
        drawing = false;
        for (var piece : pieces) piece.hide();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (!drawing) return;
        for (var piece : pieces) {
            consumer.accept(piece.body);
            if (piece.glowing) consumer.accept(piece.glow);
        }
    }

    private void release() {
        if (pieces == null) return;
        drawing = false;
        for (var piece : pieces) {
            piece.body.delete();
            if (piece.glow != null) piece.glow.delete();
        }
        pieces = null;
        installed = null;
    }

    @Override
    protected void _delete() {
        ACTIVE.remove(blockEntity, this);
        release();
    }
}
