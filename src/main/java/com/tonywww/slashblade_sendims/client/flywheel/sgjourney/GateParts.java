package com.tonywww.slashblade_sendims.client.flywheel.sgjourney;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.model.Mesh;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.povstalec.sgjourney.client.models.block_entity.AndromedaStargateModel;
import net.povstalec.sgjourney.client.models.block_entity.ClassicStargateModel;
import net.povstalec.sgjourney.client.models.block_entity.PegasusStargateModel;
import net.povstalec.sgjourney.client.models.block_entity.TollanStargateModel;
import net.povstalec.sgjourney.client.models.block_entity.UniverseStargateModel;
import net.povstalec.sgjourney.client.render.SGJourneyRenderTypes;
import net.povstalec.sgjourney.client.resourcepack.stargate_variant.*;
import net.povstalec.sgjourney.common.block_entities.stargate.*;

import java.util.ArrayList;
import java.util.List;

/** Render-thread adapters for the SGJourney 0.6.56 models. Their private bake poses stay at zero rotation. */
final class GateParts {
    record Part(Model base, Model encoded, Model engaged, boolean turns, int slot, float radius) {}

    private static final Universe UNIVERSE = new Universe();
    private static final Classic CLASSIC = new Classic();
    private static final Tollan TOLLAN = new Tollan();
    private static final Pegasus PEGASUS = new Pegasus();
    private static final Andromeda ANDROMEDA = new Andromeda();
    private static final GateParts UNSUPPORTED = new GateParts();
    private static final RendererReloadCache<ClientStargateVariant<?>, GateParts> CACHE =
            new RendererReloadCache<>(GateParts::bake);

    // An unspecified Universe variant inherits a live client option. Keep the two geometries distinct.
    private static final RendererReloadCache<ClientStargateVariant<?>, GateParts> FRONT_ONLY =
            new RendererReloadCache<>(GateParts::bake);

    final List<Part> parts = new ArrayList<>(11);

    static GateParts get(ClientStargateVariant<?> variant) {
        if (variant instanceof UniverseStargateVariant v && v.onlyFrontRotates()) return FRONT_ONLY.get(v);
        return CACHE.get(variant);
    }

    private static GateParts bake(ClientStargateVariant<?> variant) {
        try {
            var result = new GateParts();
            if (variant instanceof UniverseStargateVariant v) {
                UNIVERSE.side(result, v, true);
                UNIVERSE.side(result, v, false);
            } else if (variant instanceof ClassicStargateVariant v) {
                CLASSIC.bake(result, v);
            } else if (variant instanceof TollanStargateVariant v) {
                TOLLAN.bake(result, v);
            } else if (variant instanceof PegasusStargateVariant v) {
                var out = new QuadRecorder();
                PEGASUS.renderRing(null, v, 0, new PoseStack(), out, null, 0, 0);
                result.generic(v, out);
            } else if (variant instanceof AndromedaStargateVariant v) {
                var out = new QuadRecorder();
                ANDROMEDA.renderRing(null, v, 0, new PoseStack(), out, null, 0, 0);
                result.generic(v, out);
            } else return UNSUPPORTED;
            return result;
        } catch (RuntimeException failure) {
            LogUtils.getLogger().warn("Keeping SGJourney renderer for {}", variant.texture(), failure);
            return UNSUPPORTED;
        }
    }

    // Preserve SGJourney's sprite resolution, active address, digital spin, incoming and boot sequences.
    static void symbols(AbstractStargateEntity<?> gate, ClientStargateVariant<?> variant, float tick,
                        PoseStack pose, MultiBufferSource buffers, int light) {
        if (gate instanceof TollanStargateEntity) return;
        var out = buffers.getBuffer(SGJourneyRenderTypes.stargate(variant.texture()));
        if (gate instanceof UniverseStargateEntity g && variant instanceof UniverseStargateVariant v) {
            UNIVERSE.symbols(g, v, pose, out, buffers, light, g.getRotationDegrees(tick));
        } else if (gate instanceof ClassicStargateEntity g && variant instanceof ClassicStargateVariant v) {
            CLASSIC.renderSymbols(g, v, pose, out, buffers, light, g.getRotationDegrees(tick));
        } else if (gate instanceof PegasusStargateEntity g && variant instanceof PegasusStargateVariant v) {
            PEGASUS.renderSymbols(g, v, pose, out, buffers, light, 0);
        } else if (gate instanceof AndromedaStargateEntity g && variant instanceof AndromedaStargateVariant v) {
            ANDROMEDA.renderSymbols(g, v, pose, out, buffers, light, 0);
        }
    }

    private void ring(ClientStargateVariant<?> variant, QuadRecorder out, boolean turns) {
        var mesh = checked(out);
        var material = SimpleMaterial.builder().texture(variant.texture()).mipmap(false).build();
        parts.add(new Part(new SingleMeshModel(mesh, material), null, null, turns, -1, 0));
    }

    private static Mesh checked(QuadRecorder out) {
        var mesh = out.build();
        if (mesh.vertexCount() == 0) throw new IllegalStateException("Empty stargate part");
        return mesh;
    }

    private static Model chevron(Mesh mesh, ResourceLocation texture, boolean glow) {
        return new SingleMeshModel(mesh, SimpleMaterial.builder().texture(texture).mipmap(false)
                .cutout(CutoutShaders.ONE_TENTH).polygonOffset(glow).build());
    }

    private void chevrons(ClientStargateVariant<?> v, Mesh solid, Mesh glow, float radius, boolean turns) {
        var base = chevron(solid, v.texture(), false);
        var encoded = chevron(glow, v.getOverlayTexture(false), true);
        var engaged = chevron(glow, v.getOverlayTexture(true), true);
        // The Universe model switches all nine chevrons together and bakes them as one piece per side.
        int count = v instanceof UniverseStargateVariant ? 1 : 9;
        for (int i = 0; i < count; i++) parts.add(new Part(base, encoded, engaged, turns, i, radius));
    }

    private void generic(GenericStargateVariant<?> v, QuadRecorder out) {
        ring(v, out, false);
        var common = MilkyWayGateParts.INSTANCE;
        for (int slot = 0; slot < 9; slot++) {
            boolean movie = slot == 0 && v.stargateModel().useMovieStargatePrimaryChevron();
            parts.add(new Part(common.chevron(shape(v.texture(), false, movie)),
                    common.chevron(shape(v.getOverlayTexture(false), true, movie)),
                    common.chevron(shape(v.getOverlayTexture(true), true, movie)), false, slot, 3.34375F));
        }
    }

    private static MilkyWayGateParts.ChevronShape shape(ResourceLocation texture, boolean glow, boolean movie) {
        return new MilkyWayGateParts.ChevronShape(texture, glow, false, false, false, movie);
    }

    private static final class Universe extends UniverseStargateModel {
        void side(GateParts result, UniverseStargateVariant v, boolean front) {
            boolean turns = front || !v.onlyFrontRotates();
            var out = new QuadRecorder();
            if (front) renderOuterRingFront(null, v, new PoseStack(), out, null, 0, 0);
            else renderOuterRingBack(null, v, new PoseStack(), out, null, 0, 0);
            result.ring(v, out, turns);
            var pose = new PoseStack();
            if (!front) pose.mulPose(Axis.YP.rotationDegrees(180));
            var locks = new QuadRecorder();
            for (int i = 0; i < 9; i++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees((front ? -40 : 40) * i));
                pose.translate(0, 3.15625F, 0);
                renderChevronLight(null, pose, locks, null, 0, i, false);
                renderOuterChevron(null, pose, locks, null, 0, i, false);
                pose.popPose();
            }
            var mesh = checked(locks);
            result.chevrons(v, mesh, mesh, 0, turns);
        }

        void symbols(UniverseStargateEntity g, UniverseStargateVariant v, PoseStack pose,
                     VertexConsumer out, MultiBufferSource buffers, int light, float rotation) {
            renderSymbols(g, v, pose, out, buffers, light, rotation);
        }
    }

    private static final class Classic extends ClassicStargateModel {
        void bake(GateParts result, ClassicStargateVariant v) {
            var outer = new QuadRecorder();
            renderOuterRing(new PoseStack(), outer, null, 0);
            result.ring(v, outer, false);
            var inner = new QuadRecorder();
            renderSpinnyRing(null, v, new PoseStack(), inner, null, 0);
            result.ring(v, inner, true);
            result.chevrons(v, lock(false), lock(true), 3.4375F, false);
        }

        private Mesh lock(boolean glow) {
            var out = new QuadRecorder();
            var pose = new PoseStack();
            renderChevronLight(pose, out, null, 0, glow);
            renderOuterChevron(pose, out, null, 0, glow);
            return checked(out);
        }

        @Override
        public void renderSymbols(ClassicStargateEntity g, ClassicStargateVariant v, PoseStack pose,
                                  VertexConsumer out, MultiBufferSource buffers, int light, float rotation) {
            if (g != null) super.renderSymbols(g, v, pose, out, buffers, light, rotation);
        }
    }

    private static final class Tollan extends TollanStargateModel {
        void bake(GateParts result, TollanStargateVariant v) {
            var outer = new QuadRecorder();
            renderOuterRing(new PoseStack(), outer, null, 0);
            result.ring(v, outer, false);
            var out = new QuadRecorder();
            renderChevronLight(new PoseStack(), out, null, 0, false);
            var mesh = checked(out);
            result.chevrons(v, mesh, mesh, 2.501F, false);
        }
    }

    // GenericStargateModel finishes its ring with a virtual renderSymbols call. Skip that only while baking.
    private static final class Pegasus extends PegasusStargateModel {
        @Override
        public void renderSymbols(PegasusStargateEntity g, PegasusStargateVariant v, PoseStack pose,
                                  VertexConsumer out, MultiBufferSource buffers, int light, float rotation) {
            if (g != null) super.renderSymbols(g, v, pose, out, buffers, light, rotation);
        }
    }

    private static final class Andromeda extends AndromedaStargateModel {
        @Override
        public void renderSymbols(AndromedaStargateEntity g, AndromedaStargateVariant v, PoseStack pose,
                                  VertexConsumer out, MultiBufferSource buffers, int light, float rotation) {
            if (g != null) super.renderSymbols(g, v, pose, out, buffers, light, rotation);
        }
    }
}
