package com.tonywww.slashblade_sendims.client.flywheel.geo;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.client.compat.ShaderPackState;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import com.tonywww.slashblade_sendims.client.performance.RenderResourceEpoch;
import dev.engine_room.flywheel.api.backend.Backend;
import dev.engine_room.flywheel.api.backend.BackendManager;
import dev.engine_room.flywheel.api.backend.Engine;
import dev.engine_room.flywheel.api.backend.RenderContext;
import dev.engine_room.flywheel.api.instance.InstancerProvider;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.task.Plan;
import dev.engine_room.flywheel.api.task.TaskExecutor;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;

import java.util.ArrayList;
import java.util.IdentityHashMap;

/**
 * Flywheel 1.0.4 draws the regular visual manager before BERs. Use a lazy, independent engine
 * between afterEntities and beforeCrumbling so each bone uses this pass's GeckoLib pose.
 * All mutable state, including the synchronous frame plan, belongs to the render thread.
 */
public final class GeoBatch {
    private static final TaskExecutor DIRECT = new TaskExecutor() {
        @Override public int threadCount() { return 1; }
        @Override public void execute(Runnable task) { task.run(); }
    };
    private static final Matrix4f toOrigin = new Matrix4f();
    private static final Matrix4f transform = new Matrix4f();
    private static final IdentityHashMap<RenderType, Layer> layers = new IdentityHashMap<>();
    private static final ArrayList<Pool> active = new ArrayList<>();
    private static RenderContext frame;
    private static Backend backend;
    private static Engine engine;
    private static InstancerProvider instances;
    private static Plan<RenderContext> plan;
    private static long epoch;
    private static boolean failed;
    private static int pools;
    private static int slotsAllocated;
    private static int submitted;

    private GeoBatch() {}

    public static void reset() {
        if (!RenderSystem.isOnRenderThread()) return;
        frame = null;
        failed = false;
        layers.clear();
        active.clear();
        pools = submitted = slotsAllocated = 0;
        instances = null;
        plan = null;
        backend = null;
        var previous = engine;
        engine = null;
        if (previous != null) previous.delete();
    }

    public static void begin(RenderContext context) {
        if (!RenderSystem.isOnRenderThread()) return;
        if (frame != null || epoch != RenderResourceEpoch.current()
                || backend != null && backend != BackendManager.currentBackend()) reset();
        epoch = RenderResourceEpoch.current();
        if (failed || !GeoVisuals.enabled() || !BackendManager.isBackendOn()
                || context.level() != Minecraft.getInstance().level
                || ShaderPackState.VULKAN || ShaderPackState.packInUse() || ShaderPackState.shadowPass()) return;
        var manager = VisualizationManager.get(context.level());
        if (manager == null) return;

        // PoseStack contains the camera rotation and camera-relative block translation.
        // Flywheel's FrameUniforms reads the origin of the level's regular visualization manager.
        var origin = manager.renderOrigin();
        var camera = context.camera().getPosition();
        toOrigin.set(context.stack().last().pose()).invert()
                .translateLocal((float) (camera.x - origin.getX()), (float) (camera.y - origin.getY()),
                        (float) (camera.z - origin.getZ()));
        if (!toOrigin.isFinite()) return;
        submitted = 0;
        frame = context;
    }

    public static boolean accepts(BlockEntity be, Class<?> renderer, PoseStack pose, MultiBufferSource buffers,
                                  VertexConsumer out) {
        // Combined destruction consumers, GUI previews, off-screen renders and decorated buffers stay vanilla.
        return frame != null && !failed && frame.stack() == pose && be.getLevel() == frame.level()
                && buffers == frame.buffers().bufferSource() && out instanceof BufferBuilder
                && GeoVisuals.matches(be.getType(), renderer);
    }

    public static <T extends GeoAnimatable> boolean submit(GeoRenderer<T> renderer, GeoBone bone, RenderType type,
            PoseStack pose, int light, int overlay, float r, float g, float b, float a) {
        if (frame == null || type == null || a != 1 || submitted >= 16384) return false;
        try {
            Layer layer = layers.get(type);
            if (layer == null) {
                if (layers.size() >= 512) return false;
                var texture = renderer.getTextureLocation(renderer.getAnimatable());
                layer = new Layer(material(type, texture));
                layers.put(type, layer);
            }
            if (layer.material == null) return false;
            toOrigin.mul(pose.last().pose(), transform);
            if (!transform.isFinite() || transform.determinant3x3() <= 0.0000001f) return false;

            Pool pool = layer.bones.get(bone);
            if (pool == null) {
                if (pools >= 4096) return false;
                // The mixin has consumed its token. This calls the original cube emitter with an
                // identity parent, preserving UVs, mirrored faces, cube pivots and flat-quad normals.
                var recorder = new QuadRecorder();
                renderer.renderCubesOfBone(new PoseStack(), bone, recorder, 0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
                var mesh = recorder.build();
                if (mesh.vertexCount() == 0 || mesh.vertexCount() % 4 != 0) return false;
                pool = new Pool(new SingleMeshModel(mesh, layer.material));
                layer.bones.put(bone, pool);
                pools++;
            }
            if (engine == null) {
                backend = BackendManager.currentBackend();
                engine = backend.createEngine(frame.level());
                instances = engine.createVisualizationContext().instancerProvider();
                plan = engine.createFramePlan();
            }
            if (pool.used == pool.slots.size() && slotsAllocated >= 16384) return false;
            pool.show(light, overlay, r, g, b, a);
            submitted++;
            return true;
        } catch (RuntimeException | LinkageError error) {
            // Previously accepted bones must still be flushed. Unaccepted bones go straight to GeckoLib.
            failed = true;
            LogUtils.getLogger().warn("Disabling GeckoLib batching until the next renderer reload", error);
            return false;
        }
    }

    private static Material material(RenderType type, ResourceLocation texture) {
        if (texture == null) return null;
        var builder = SimpleMaterial.builder().texture(texture).mipmap(false);
        if (type == RenderType.entitySolid(texture)) return builder.build();
        builder.cutout(CutoutShaders.ONE_TENTH);
        if (type == RenderType.entityCutout(texture)) return builder.build();
        if (type == RenderType.entityCutoutNoCull(texture) || type == RenderType.entityCutoutNoCull(texture, false))
            return builder.backfaceCulling(false).build();
        // Preserve translucent ordering, eyes/emissive shaders, outlines and special blend states.
        return null;
    }

    public static void finish(RenderContext context) {
        if (!RenderSystem.isOnRenderThread() || frame == null || context != frame) return;
        frame = null;
        if (engine == null) return;
        try {
            for (int i = active.size() - 1; i >= 0; i--) {
                Pool pool = active.get(i);
                if (pool.finish()) {
                    int last = active.size() - 1;
                    active.set(i, active.get(last));
                    active.remove(last);
                }
            }
            if (submitted != 0) {
                plan.execute(DIRECT, context);
                engine.render(context);
            }
        } catch (RuntimeException | LinkageError error) {
            reset();
            failed = true;
            LogUtils.getLogger().warn("GeckoLib Flywheel pass failed, restoring original rendering", error);
        }
    }

    private static final class Layer {
        final Material material;
        final IdentityHashMap<GeoBone, Pool> bones = new IdentityHashMap<>();
        Layer(Material material) { this.material = material; }
    }

    /** A draw slot belongs to one bone mesh, never to a world, block entity or animation controller. */
    private static final class Pool {
        final Model model;
        final ArrayList<TransformedInstance> slots = new ArrayList<>();
        int used;
        int visible;

        Pool(Model model) { this.model = model; }

        void show(int light, int overlay, float r, float g, float b, float a) {
            if (used == slots.size()) {
                slots.add(instances.instancer(InstanceTypes.TRANSFORMED, model).createInstance());
                slotsAllocated++;
            }
            var instance = slots.get(used);
            if (used >= visible) instance.setVisible(true);
            if (used >= visible || !instance.pose.equals(transform, 0.000001f)
                    || instance.light != light || instance.overlay != overlay
                    || instance.red != (byte) (r * 255) || instance.green != (byte) (g * 255)
                    || instance.blue != (byte) (b * 255)) {
                instance.setTransform(transform);
                instance.light(light);
                instance.overlay(overlay);
                instance.color(r, g, b, a);
                instance.setChanged();
            }
            if (used == 0 && visible == 0) active.add(this);
            used++;
        }

        boolean finish() {
            for (int i = used; i < visible; i++) slots.get(i).setVisible(false);
            visible = used;
            used = 0;
            return visible == 0;
        }
    }
}
