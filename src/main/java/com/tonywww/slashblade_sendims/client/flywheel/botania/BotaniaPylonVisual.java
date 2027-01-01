package com.tonywww.slashblade_sendims.client.flywheel.botania;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import vazkii.botania.client.core.handler.ClientTickHandler;
import vazkii.botania.client.model.GaiaPylonModel;
import vazkii.botania.client.model.ManaPylonModel;
import vazkii.botania.client.model.NaturaPylonModel;
import vazkii.botania.client.model.PylonModel;
import vazkii.botania.client.render.block_entity.PylonBlockEntityRenderer;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.block.block_entity.BotaniaBlockEntities;
import vazkii.botania.common.block.block_entity.PylonBlockEntity;
import vazkii.botania.common.helper.VecHelper;

import java.util.Random;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

/** Botania 457 shares a block entity type across all three pylons. Only the four outer plates use entityTranslucent. */
public final class BotaniaPylonVisual extends AbstractBlockEntityVisual<PylonBlockEntity> implements SimpleDynamicVisual {
    private static final ConcurrentMap<PylonBlockEntity, BotaniaPylonVisual> VISUALS =
            new MapMaker().weakKeys().weakValues().makeMap();
    private static final RendererReloadCache<PylonModel, Ring> RINGS = new RendererReloadCache<>(BotaniaPylonVisual::bake);

    private record Ring(Block block, Model model) {}

    private final int phase;
    private PylonModel source;
    private volatile Ring requested;
    private volatile boolean drawing;
    private volatile boolean relight = true;
    private Ring bound;
    private TransformedInstance ring;
    private float lastTime = Float.NaN;

    public static void register(boolean enabled) {
        var type = BotaniaBlockEntities.PYLON;
        if (enabled) {
            SimpleBlockEntityVisualizer.builder(type).factory(BotaniaPylonVisual::new).neverSkipVanillaRender().apply();
        } else {
            VisualizerRegistry.setVisualizer(type, null);
        }
    }

    private BotaniaPylonVisual(VisualizationContext context, PylonBlockEntity pylon, float partialTick) {
        super(context, pylon, partialTick);
        phase = new Random(pos.hashCode()).nextInt(360);
        VISUALS.put(pylon, this);
    }

    /** Called by the world renderer. Let Botania draw until a frame actually has an instance. */
    public static boolean replacesRing(PylonBlockEntity pylon, PylonModel model) {
        var visual = VISUALS.get(pylon);
        if (visual == null) return false;
        if (visual.source != model) {
            // Only the render thread ever touches Botania's model parts. Publish the finished mesh to Flywheel.
            visual.requested = RINGS.get(model);
            visual.source = model;
        }
        return visual.drawing;
    }

    private static Ring bake(PylonModel model) {
        Block block;
        ResourceLocation texture;
        if (model.getClass() == ManaPylonModel.class) {
            block = BotaniaBlocks.manaPylon;
            texture = PylonBlockEntityRenderer.MANA_TEXTURE;
        } else if (model.getClass() == NaturaPylonModel.class) {
            block = BotaniaBlocks.naturaPylon;
            texture = PylonBlockEntityRenderer.NATURA_TEXTURE;
        } else if (model.getClass() == GaiaPylonModel.class) {
            block = BotaniaBlocks.gaiaPylon;
            texture = PylonBlockEntityRenderer.GAIA_TEXTURE;
        } else {
            return null;
        }

        var out = new QuadRecorder();
        model.renderRing(new PoseStack(), out, 0, OverlayTexture.NO_OVERLAY);
        var material = SimpleMaterial.builder().texture(texture).mipmap(false).backfaceCulling(false)
                .cutout(CutoutShaders.ONE_TENTH).transparency(Transparency.TRANSLUCENT).build();
        return new Ring(block, out.model(material));
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var target = requested;
        if (target == null || !pos.closerToCenterThan(context.camera().getPosition(), 64)
                || blockEntity.isRemoved() || !blockEntity.getBlockState().is(target.block())) {
            if (drawing) {
                ring.setVisible(false);
                drawing = false;
            }
            return;
        }

        boolean changed = bound != target;
        if (changed) {
            var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, target.model());
            if (ring == null) ring = instancer.createInstance();
            else instancer.stealInstance(ring);
            bound = target;
        }
        if (!drawing) ring.setVisible(true);
        float time = ClientTickHandler.ticksInGame + context.partialTick() + phase;
        if (!drawing || relight) {
            relight = false;
            ring.light(computePackedLight());
        } else if (!changed && time == lastTime) {
            return;
        }

        // The apparent sine translation after renderRing in 457 is popped before renderCrystal.
        ring.pose.translation(visualPos.getX() + 0.5F, visualPos.getY() + 1.5F, visualPos.getZ() + 0.5F)
                .scale(1, -1, -1).rotateY(VecHelper.toRadians(time * 1.5F));
        ring.setChanged();
        lastTime = time;
        drawing = true;
    }

    @Override
    public void updateLight(float partialTick) {
        // Flywheel can run this in parallel with beginFrame. Only the frame mutates the instance.
        relight = true;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (drawing) consumer.accept(ring);
    }

    @Override
    protected void _delete() {
        VISUALS.remove(blockEntity, this);
        if (ring != null) ring.delete();
    }
}
