package com.tonywww.slashblade_sendims.client.flywheel.netmusic;

import com.github.tartaricacid.netmusic.init.InitBlocks;
import com.github.tartaricacid.netmusic.tileentity.TileEntityBigMegaphone;
import com.github.tartaricacid.netmusic.tileentity.TileEntityMusicPlayer;
import com.google.common.collect.MapMaker;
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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

/** Keep both BERs available. Their body calls hand off only after a visual actually drew this frame. */
public final class NetMusicVisuals extends AbstractBlockEntityVisual<BlockEntity> implements SimpleDynamicVisual {
    private static final ConcurrentMap<BlockEntity, NetMusicVisuals> ACTIVE =
            new MapMaker().weakKeys().weakValues().makeMap();
    private static final SimpleBlockEntityVisualizer<BlockEntity> VISUALIZER =
            new SimpleBlockEntityVisualizer<>(NetMusicVisuals::new, tile -> false);

    private volatile NetMusicModels prepared;
    private volatile int packedLight;
    private volatile boolean drawing;

    private Model bodyModel, discModel;
    private TransformedInstance body, disc;
    private Direction facing;
    private boolean discVisible;
    private float angle;

    public static void register(boolean enabled) {
        register(InitBlocks.MUSIC_PLAYER_TE.get(), enabled);
        register(InitBlocks.BIG_MEGAPHONE_TE.get(), enabled);
    }

    private static void register(BlockEntityType<?> type, boolean enabled) {
        var current = VisualizerRegistry.getVisualizer(type);
        if (enabled && current == null) VisualizerRegistry.setVisualizer(type, VISUALIZER);
        else if (!enabled && current == VISUALIZER) VisualizerRegistry.setVisualizer(type, null);
    }

    private NetMusicVisuals(VisualizationContext context, BlockEntity tile, float partialTick) {
        super(context, tile, partialTick);
        ACTIVE.put(tile, this);
    }

    /** Called on the render thread, after Flywheel has finished its frame. */
    public static boolean replacesBody(BlockEntity tile, int light) {
        if (tile.getLevel() != Minecraft.getInstance().level) return false;
        var visual = ACTIVE.get(tile);
        if (visual == null || visual.level != tile.getLevel()) return false;
        if (visual.packedLight != light) visual.packedLight = light;
        var models = NetMusicModels.get(tile instanceof TileEntityMusicPlayer);
        if (visual.prepared != models) visual.prepared = models;
        return visual.drawing;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var models = prepared;
        if (models == null || models.body() == null || blockEntity.isRemoved()
                || !pos.closerToCenterThan(context.camera().getPosition(), 64)) {
            hide();
            return;
        }
        var state = blockEntity.getBlockState();
        if (!state.is(blockState.getBlock()) || !state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            hide();
            return;
        }

        var direction = state.getValue(HorizontalDirectionalBlock.FACING);
        boolean moved = !drawing || facing != direction;
        int light = packedLight;
        var model = blockEntity instanceof TileEntityBigMegaphone horn && horn.isBroadcasting()
                ? models.broadcasting() : models.body();
        if (model != bodyModel || moved || body.light != light) {
            if (model != bodyModel) {
                body = bind(body, model, 0);
                bodyModel = model;
            }
            if (!drawing) body.setVisible(true);
            if (moved) {
                facing = direction;
                positionBody(direction, models.disc() != null);
            }
            body.light(light).setChanged();
        }
        if (blockEntity instanceof TileEntityMusicPlayer player) {
            updateDisc(player, models, moved, light);
        }
        if (!drawing) drawing = true;
    }

    private TransformedInstance bind(TransformedInstance instance, Model model, int order) {
        var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, model, order);
        if (instance == null) {
            instance = instancer.createInstance();
            instance.overlay(OverlayTexture.NO_OVERLAY);
        } else {
            instancer.stealInstance(instance);
        }
        return instance;
    }

    private void positionBody(Direction direction, boolean player) {
        // The player's 0.75 scale also acts on the original (2/3, 1.5, 2/3) translation.
        int quarterTurns = direction.get2DDataValue();
        if (player) quarterTurns = 2 - quarterTurns;
        body.pose.translation(visualPos.getX() + .5F, visualPos.getY() + (player ? 1.125F : 1.5F),
                        visualPos.getZ() + .5F)
                .rotateY(quarterTurns * ((float) Math.PI / 2)).rotateZ((float) Math.PI);
        if (player) body.pose.scale(.75F);
    }

    private void updateDisc(TileEntityMusicPlayer player, NetMusicModels models, boolean moved, int light) {
        if (player.getPlayerInv().getStackInSlot(0).isEmpty()) {
            hideDisc();
            angle = 0;
            return;
        }
        // The BER uses wall time even when ticks are paused. Freeze each player's own last angle on stop.
        float next = player.isPlay() ? (float) (Math.PI / 20 * (System.currentTimeMillis() / 50.0 % 40)) : angle;
        if (discVisible && !moved && discModel == models.disc() && angle == next && disc.light == light) return;
        if (discModel != models.disc()) {
            disc = bind(disc, models.disc(), 1);
            discModel = models.disc();
        }
        if (!discVisible) disc.setVisible(true);
        angle = next;
        disc.pose.set(body.pose).translate(models.pivotX(), models.pivotY(), models.pivotZ()).rotateY(angle);
        disc.light(light).setChanged();
        discVisible = true;
    }

    @Override
    public void updateLight(float partialTick) {
        // Light updates can run in parallel with beginFrame. Only beginFrame mutates live instances.
        packedLight = computePackedLight();
    }

    private void hideDisc() {
        if (discVisible) disc.setVisible(false);
        discVisible = false;
    }

    private void hide() {
        if (!drawing) return;
        drawing = false;
        body.setVisible(false);
        hideDisc();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (!drawing) return;
        consumer.accept(body);
        if (discVisible) consumer.accept(disc);
    }

    @Override
    protected void _delete() {
        ACTIVE.remove(blockEntity, this);
        drawing = false;
        if (body != null) body.delete();
        if (disc != null) disc.delete();
    }
}
